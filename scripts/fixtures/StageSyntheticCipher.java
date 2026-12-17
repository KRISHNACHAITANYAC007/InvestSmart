import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
public final class StageSyntheticCipher {
    public static void main(String[] args) throws Exception {
        byte[] iv=new byte[12];
        byte[] key=MessageDigest.getInstance("SHA-256").digest("synthetic-stage-old-key-for-ci-only".getBytes(StandardCharsets.UTF_8));
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,iv));
        byte[] encrypted=cipher.doFinal("synthetic fixture only".getBytes(StandardCharsets.UTF_8));
        System.out.println(Base64.getEncoder().encodeToString(ByteBuffer.allocate(iv.length+encrypted.length).put(iv).put(encrypted).array()));
    }
}
