package com.example.investsmart.deployment;

import com.example.investsmart.entity.User;
import com.example.investsmart.repository.UserRepository;
import com.example.investsmart.security.SecurityAccounts;
import com.example.investsmart.security.SecurityCrypto;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.*;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

/** Real MySQL transaction and lock acceptance, only in the generated release fixture. */
@EnabledIfEnvironmentVariable(named="V2_TEST_DB_URL",matches=".+")
@SpringBootTest(properties={"spring.jpa.hibernate.ddl-auto=validate","investsmart.security.initialize-schema=false","spring.sql.init.mode=never"})
@ActiveProfiles("test")
class MfaReplacementMySqlTests {
    @DynamicPropertySource static void database(DynamicPropertyRegistry registry){
        String url=System.getenv("V2_TEST_DB_URL");
        if(!url.matches("jdbc:mysql://127\\.0\\.0\\.1:[0-9]+/investsmart_release_synthetic\\?allowPublicKeyRetrieval=true&useSSL=false")
                ||url.startsWith("jdbc:mysql://127.0.0.1:3306/")||url.startsWith("jdbc:mysql://127.0.0.1:13309/")||url.startsWith("jdbc:mysql://127.0.0.1:13311/"))
            throw new IllegalStateException("MFA MySQL tests require the generated isolated release database.");
        registry.add("spring.datasource.url",()->url);
        registry.add("spring.datasource.username",()->System.getenv("V2_TEST_DB_USERNAME"));
        registry.add("spring.datasource.password",()->System.getenv("V2_TEST_DB_PASSWORD"));
    }
    @Autowired JdbcTemplate db; @Autowired UserRepository users; @Autowired SecurityAccounts accounts;
    @Autowired SecurityCrypto crypto; @Autowired PasswordEncoder passwords; @Autowired PlatformTransactionManager tx;
    private MockHttpServletRequest request(String session){
        var request=new MockHttpServletRequest();request.setRemoteAddr("198.51.100.8");request.setRequestURI("/auth/mfa-replacement/start");request.setAttribute("sessionId",session);return request;
    }
    @Test void concurrentStartsAndPostMutationRollbackThenCommitOnMySql84()throws Exception{
        assertTrue(db.queryForObject("SELECT VERSION()",String.class).startsWith("8.4."));
        assertEquals("investsmart_release_synthetic",db.queryForObject("SELECT DATABASE()",String.class));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM owner_admin",Integer.class),"Must start without an owner fixture");
        String password="synthetic secure passphrase", oldSecret=crypto.newTotpSecret(), oldRecovery=crypto.randomToken();
        User owner=new User();owner.setName("Synthetic owner");owner.setRole("ADMIN");owner.setEmailVerified(true);owner.setEmail(UUID.randomUUID()+"@example.invalid");owner.setPassword(passwords.encode(password));owner.setVirtualBalance(new BigDecimal("100.00"));
        owner=users.saveAndFlush(owner);long id=owner.getId();String email=owner.getEmail();
        try {
            db.update("INSERT INTO owner_admin(singleton_id,user_id) VALUES(1,?)",id);
            db.update("INSERT INTO admin_credentials(user_id,secret_cipher,last_step,recovery_hashes) VALUES(?,?,-1,?)",id,crypto.encrypt(oldSecret),crypto.fingerprint(oldRecovery));
            accounts.issue(owner,new MockHttpServletRequest(),new MockHttpServletResponse());
            String session=db.queryForObject("SELECT id FROM auth_sessions WHERE user_id=?",String.class,id);
            String code=SecurityCrypto.totp(oldSecret,Instant.now().getEpochSecond()/30);
            var gate=new CountDownLatch(1);
            SecurityAccounts.MfaReplacement setup;
            try(var pool=Executors.newFixedThreadPool(2)){
                Callable<SecurityAccounts.MfaReplacement> attempt=()->{
                    gate.await();try{return accounts.beginMfaReplacement(email,password,code,request(session));}
                    catch(ResponseStatusException rejected){assertTrue(Set.of(401,409).contains(rejected.getStatusCode().value()));return null;}
                };
                var first=pool.submit(attempt);var second=pool.submit(attempt);gate.countDown();
                var a=first.get(30,TimeUnit.SECONDS);var b=second.get(30,TimeUnit.SECONDS);
                assertTrue((a==null)!=(b==null),"Exactly one replacement may start");setup=a==null?b:a;
            }
            assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM auth_actions WHERE user_id=? AND purpose='MFA_REPLACE' AND used=FALSE",Integer.class,id));
            assertEquals(10,setup.recoveryCodes().size());
            String oldCipher=db.queryForObject("SELECT secret_cipher FROM admin_credentials WHERE user_id=?",String.class,id);
            String replacementCode=SecurityCrypto.totp(setup.secret(),Instant.now().getEpochSecond()/30);
            assertThrows(IllegalStateException.class,()->new TransactionTemplate(tx).executeWithoutResult(status->{
                accounts.finishMfaReplacement(email,setup.challenge(),replacementCode,request(session));
                assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM admin_audit WHERE actor_id=? AND action_name='MFA_REPLACED'",Integer.class,id));
                throw new IllegalStateException("Synthetic post-update rollback");
            }));
            assertTrue(oldCipher.equals(db.queryForObject("SELECT secret_cipher FROM admin_credentials WHERE user_id=?",String.class,id)));
            assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM auth_sessions WHERE user_id=? AND revoked=FALSE",Integer.class,id));
            assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM admin_audit WHERE actor_id=?",Integer.class,id));
            accounts.finishMfaReplacement(email,setup.challenge(),SecurityCrypto.totp(setup.secret(),Instant.now().getEpochSecond()/30),request(session));
            assertTrue(setup.secret().equals(crypto.decrypt(db.queryForObject("SELECT secret_cipher FROM admin_credentials WHERE user_id=?",String.class,id))));
            String hashes=db.queryForObject("SELECT recovery_hashes FROM admin_credentials WHERE user_id=?",String.class,id);
            assertFalse(hashes.contains(crypto.fingerprint(oldRecovery)));assertEquals(10,hashes.split(",").length);
            assertTrue(hashes.contains(crypto.fingerprint(setup.recoveryCodes().getFirst())));
            assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM auth_sessions WHERE user_id=? AND revoked=FALSE",Integer.class,id));
            assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM auth_actions WHERE user_id=? AND used=FALSE",Integer.class,id));
            assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM admin_audit WHERE actor_id=? AND action_name='MFA_REPLACED'",Integer.class,id));
            assertEquals(0,new BigDecimal("100.00").compareTo(users.findById(id).orElseThrow().getVirtualBalance()));
        } finally {
            db.update("DELETE FROM auth_actions WHERE user_id=?",id);db.update("DELETE FROM auth_sessions WHERE user_id=?",id);
            db.update("DELETE FROM admin_credentials WHERE user_id=?",id);db.update("DELETE FROM owner_admin WHERE user_id=?",id);
            db.update("DELETE FROM security_events WHERE user_id=?",id);db.update("DELETE FROM security_alerts WHERE user_id=?",id);
            db.update("DELETE FROM admin_audit WHERE actor_id=?",id);users.deleteById(id);
        }
    }
}
