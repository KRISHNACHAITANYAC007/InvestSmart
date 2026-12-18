import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** Pure checkpoint codec. External trusted head and lifecycle integration are mandatory. */
public final class SecurityAcceptanceCheckpoint {
    private static final byte[] DOMAIN="InvestSmart/SEC03/checkpoint/v1".getBytes(StandardCharsets.UTF_8);
    record Checkpoint(long sequence,String predecessor,String session,long started,long ended,Map<String,String> snapshot) {
        Checkpoint { snapshot=Map.copyOf(snapshot); if(sequence<1||!predecessor.matches("[a-f0-9]{64}")||!UUID.fromString(session).toString().equals(session)||started<0||ended<started||snapshot.isEmpty())throw new IllegalArgumentException("Invalid checkpoint metadata"); }
    }
    static byte[] mac(byte[] key,byte[] data)throws Exception { Mac m=Mac.getInstance("HmacSHA256");m.init(new SecretKeySpec(key,"HmacSHA256"));return m.doFinal(data); }
    static void field(DataOutputStream out,String s)throws IOException {byte[] b=s.getBytes(StandardCharsets.UTF_8);out.writeInt(b.length);out.write(b);}
    static byte[] encode(Checkpoint c)throws IOException {var b=new ByteArrayOutputStream();try(var out=new DataOutputStream(b)){field(out,"SEC03-checkpoint-v1");out.writeLong(c.sequence);field(out,c.predecessor);field(out,c.session);out.writeLong(c.started);out.writeLong(c.ended);out.writeInt(c.snapshot.size());for(var e:new TreeMap<>(c.snapshot).entrySet()){field(out,e.getKey());field(out,e.getValue());}}return b.toByteArray();}
    static byte[] tag(byte[] key,Checkpoint c)throws Exception {if(key.length<32)throw new IllegalArgumentException("Key too short");byte[] derived=mac(key,DOMAIN);try{return mac(derived,encode(c));}finally{Arrays.fill(derived,(byte)0);}}
    static String digest(Checkpoint c,byte[] tag)throws Exception {var d=MessageDigest.getInstance("SHA-256");d.update(encode(c));return HexFormat.of().formatHex(d.digest(tag));}
    static void verify(byte[] key,Checkpoint c,byte[] signature,long trustedSequence,String trustedDigest)throws Exception {if(c.sequence!=trustedSequence||!MessageDigest.isEqual(tag(key,c),signature)||!digest(c,signature).equals(trustedDigest))throw new SecurityException("Checkpoint authentication or trusted head mismatch");}
    static void reject(RunnableWithException r)throws Exception {try{r.run();}catch(SecurityException|IllegalArgumentException expected){return;}throw new AssertionError("Expected rejection");}
    interface RunnableWithException {void run()throws Exception;}
    public static void main(String[] args)throws Exception {if(!Arrays.equals(args,new String[]{"--self-test"}))throw new IllegalArgumentException("Self-test only");byte[] k=new byte[32];new SecureRandom().nextBytes(k);String p="0".repeat(64),s=UUID.randomUUID().toString();var c=new Checkpoint(1,p,s,1,2,Map.of("full.users.rows","a","identity.owner.x","true"));byte[] t=tag(k,c);String h=digest(c,t);verify(k,c,t,1,h);var altered=new Checkpoint(1,p,s,1,2,Map.of("full.users.rows","b","identity.owner.x","true"));reject(()->verify(k,altered,t,1,h));reject(()->verify(k,c,t,2,h));reject(()->verify(k,c,t,1,p));byte[] bad=t.clone();bad[0]^=1;reject(()->verify(k,c,bad,1,h));byte[] wrong=k.clone();wrong[0]^=1;reject(()->verify(wrong,c,t,1,h));reject(()->new Checkpoint(1,p,s,3,2,Map.of("a","b")));var reordered=new LinkedHashMap<String,String>();reordered.put("identity.owner.x","true");reordered.put("full.users.rows","a");if(!Arrays.equals(t,tag(k,new Checkpoint(1,p,s,1,2,reordered))))throw new AssertionError();Arrays.fill(k,(byte)0);Arrays.fill(wrong,(byte)0);System.out.println("PASS: 8 checkpoint codec checks; trusted head supplied externally; no persistence or startup authorization");}
}
