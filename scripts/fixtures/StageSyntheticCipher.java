import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
public final class StageSyntheticCipher {
    public static void main(String[] args) throws Exception {
        if (args.length==1 && "--verify-replacement".equals(args[0])) {
            byte[] payload=Base64.getDecoder().decode(new String(System.in.readAllBytes(),StandardCharsets.UTF_8));
            byte[] iv=java.util.Arrays.copyOfRange(payload,0,12);
            byte[] encrypted=java.util.Arrays.copyOfRange(payload,12,payload.length);
            Cipher verify=Cipher.getInstance("AES/GCM/NoPadding");
            byte[] old=MessageDigest.getInstance("SHA-256").digest("synthetic-stage-old-key-for-ci-only".getBytes(StandardCharsets.UTF_8));
            byte[] next=MessageDigest.getInstance("SHA-256").digest("synthetic-stage-new-key-for-ci-only".getBytes(StandardCharsets.UTF_8));
            verify.init(Cipher.DECRYPT_MODE,new SecretKeySpec(old,"AES"),new GCMParameterSpec(128,iv));
            try { verify.doFinal(encrypted); throw new AssertionError("Old key accepted"); }
            catch(javax.crypto.AEADBadTagException expected) {}
            verify.init(Cipher.DECRYPT_MODE,new SecretKeySpec(next,"AES"),new GCMParameterSpec(128,iv));
            if(!"synthetic fixture only".equals(new String(verify.doFinal(encrypted),StandardCharsets.UTF_8)))throw new AssertionError("Plaintext changed");
            return;
        }
        byte[] iv=new byte[12];
        byte[] key=MessageDigest.getInstance("SHA-256").digest("synthetic-stage-old-key-for-ci-only".getBytes(StandardCharsets.UTF_8));
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,iv));
        byte[] encrypted=cipher.doFinal("synthetic fixture only".getBytes(StandardCharsets.UTF_8));
        System.out.println(Base64.getEncoder().encodeToString(ByteBuffer.allocate(iv.length+encrypted.length).put(iv).put(encrypted).array()));
    }
}
