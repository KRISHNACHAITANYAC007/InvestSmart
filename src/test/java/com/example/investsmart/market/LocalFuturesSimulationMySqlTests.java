package com.example.investsmart.market;

import com.example.investsmart.settlement.FuturesAdapterMySqlFixture;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** The exact owner-local adapter tests against the managed MySQL schema, with synthetic data only.
 * Run separately from other MySQL classes to retain a distinct evidence record.
 */
@SpringBootTest(properties={"spring.sql.init.mode=always","spring.sql.init.schema-locations=file:deploy/mysql-init/001-app-schema.sql,file:deploy/mysql-init/002-security-schema.sql","spring.jpa.hibernate.ddl-auto=validate","investsmart.security.initialize-schema=false"})
@ActiveProfiles("test") @Import(LocalFuturesSimulationIntegrationTests.Config.class) @DirtiesContext
@EnabledIfEnvironmentVariable(named="V3_FUTURES_MYSQL",matches="true")
@ResourceLock("investsmart-journal-synthetic-lifecycle")
class LocalFuturesSimulationMySqlTests extends LocalFuturesSimulationIntegrationTests {
    private static String expectedUrl;
    @org.springframework.beans.factory.annotation.Autowired javax.sql.DataSource pooledSource;
    @org.junit.jupiter.api.BeforeEach @Override void setup(){
        org.junit.jupiter.api.Assertions.assertEquals(expectedUrl,
            org.junit.jupiter.api.Assertions.assertInstanceOf(com.zaxxer.hikari.HikariDataSource.class,pooledSource).getJdbcUrl());
        org.junit.jupiter.api.Assertions.assertEquals("investsmart_journal_synthetic",db.queryForObject("SELECT DATABASE()",String.class));
        super.setup();
    }
    @DynamicPropertySource static void mysql(DynamicPropertyRegistry registry)throws Exception{
        var source=FuturesAdapterMySqlFixture.start();expectedUrl=source.getUrl();
        registry.add("spring.datasource.url",source::getUrl);
        registry.add("spring.datasource.username",source::getUsername);
        registry.add("spring.datasource.password",source::getPassword);
        registry.add("spring.datasource.driver-class-name",()->"com.mysql.cj.jdbc.Driver");
        registry.add("spring.jpa.database-platform",()->"org.hibernate.dialect.MySQLDialect");
    }
    @AfterAll static void cleanup()throws Exception{FuturesAdapterMySqlFixture.cleanup();}
}
