import java.io.*;
import java.nio.*;
import java.nio.channels.*;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import static java.nio.file.StandardOpenOption.*;

/** Immutable checkpoint objects. Trusted head must be maintained independently.
 * No automatic adoption of orphan objects, no startup authority. */
public final class SecurityAcceptanceCheckpointStore {
    record Head(long sequence,String digest) {
        Head { if(sequence<1 || !digest.matches("[a-f0-9]{64}")) throw new IllegalArgumentException("Invalid head"); }
    }
    static final int MAX=32*1024*1024;
    static byte[] pack(SecurityAcceptanceCheckpoint.Checkpoint c,byte[] key)throws Exception {
        byte[] body=SecurityAcceptanceCheckpoint.encode(c),tag=SecurityAcceptanceCheckpoint.tag(key,c);
        if(body.length>MAX)throw new IOException("Checkpoint too large");
        return ByteBuffer.allocate(4+body.length+32).putInt(body.length).put(body).put(tag).array();
    }
    static Path path(Path dir,Head h){return dir.resolve(h.digest()+".checkpoint");}
    static void verifyBytes(byte[] bytes,Head head,byte[] key)throws Exception {
        if(bytes.length<36||bytes.length>MAX+36)throw new SecurityException("Invalid length");
        ByteBuffer b=ByteBuffer.wrap(bytes);int n=b.getInt();if(n!=bytes.length-36)throw new SecurityException("Invalid frame");
        byte[] body=new byte[n],tag=new byte[32];b.get(body).get(tag);
        byte[] derived=SecurityAcceptanceCheckpoint.mac(key,"InvestSmart/SEC03/checkpoint/v1".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        try {if(!MessageDigest.isEqual(tag,SecurityAcceptanceCheckpoint.mac(derived,body)))throw new SecurityException("Invalid tag");}finally{Arrays.fill(derived,(byte)0);}
        var md=MessageDigest.getInstance("SHA-256");md.update(body);if(!HexFormat.of().formatHex(md.digest(tag)).equals(head.digest()))throw new SecurityException("Trusted digest mismatch");
        var in=new DataInputStream(new ByteArrayInputStream(body));int len=in.readInt();byte[] domain="SEC03-checkpoint-v1".getBytes(java.nio.charset.StandardCharsets.UTF_8);if(len!=domain.length||!Arrays.equals(in.readNBytes(len),domain)||in.readLong()!=head.sequence())throw new SecurityException("Trusted sequence mismatch");
    }
    static void read(Path dir,Head head,byte[] key)throws Exception {
        if(key.length<32||Files.isSymbolicLink(dir)||!Files.isDirectory(dir,LinkOption.NOFOLLOW_LINKS))throw new SecurityException("Invalid custody directory/key");
        Path p=path(dir,head);if(!Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS))throw new SecurityException("Missing checkpoint");
        try(var in=Files.newInputStream(p,LinkOption.NOFOLLOW_LINKS)){verifyBytes(in.readNBytes(MAX+37),head,key);}
    }
    static String field(DataInputStream in)throws Exception {
        int n=in.readInt();if(n<0||n>MAX)throw new SecurityException("Invalid field");
        byte[] b=in.readNBytes(n);if(b.length!=n)throw new EOFException();return new String(b,java.nio.charset.StandardCharsets.UTF_8);
    }
    static SecurityAcceptanceCheckpoint.Checkpoint load(Path dir,Head head,byte[] key)throws Exception {
        read(dir,head,key);byte[] bytes;try(var stream=Files.newInputStream(path(dir,head),LinkOption.NOFOLLOW_LINKS)){bytes=stream.readNBytes(MAX+37);}
        verifyBytes(bytes,head,key);
        var in=new DataInputStream(new ByteArrayInputStream(bytes));int length=in.readInt();
        byte[] body=in.readNBytes(length);var data=new DataInputStream(new ByteArrayInputStream(body));
        if(!field(data).equals("SEC03-checkpoint-v1"))throw new SecurityException();
        long sequence=data.readLong();String predecessor=field(data),session=field(data);long started=data.readLong(),ended=data.readLong();
        int count=data.readInt();if(count<1||count>1000000)throw new SecurityException();Map<String,String> values=new TreeMap<>();
        for(int i=0;i<count;i++)if(values.put(field(data),field(data))!=null)throw new SecurityException();
        if(data.available()!=0)throw new SecurityException();
        var c=new SecurityAcceptanceCheckpoint.Checkpoint(sequence,predecessor,session,started,ended,values);
        if(!Arrays.equals(body,SecurityAcceptanceCheckpoint.encode(c)))throw new SecurityException();return c;
    }
    static Head prepare(Path dir,Head previous,SecurityAcceptanceCheckpoint.Checkpoint c,byte[] key)throws Exception {
        if(previous!=null){read(dir,previous,key);if(c.sequence()!=Math.addExact(previous.sequence(),1)||!c.predecessor().equals(previous.digest()))throw new SecurityException("Invalid successor");}
        else if(c.sequence()!=1||!c.predecessor().equals("0".repeat(64)))throw new SecurityException("Invalid genesis");
        if(Files.isSymbolicLink(dir)||!Files.isDirectory(dir,LinkOption.NOFOLLOW_LINKS))throw new SecurityException("Invalid custody directory");
        Head h=new Head(c.sequence(),SecurityAcceptanceCheckpoint.digest(c,SecurityAcceptanceCheckpoint.tag(key,c)));byte[] bytes=pack(c,key);
        Path tmp=Files.createTempFile(dir,"pending-",".tmp");
        try {try(var ch=FileChannel.open(tmp,WRITE)){ByteBuffer b=ByteBuffer.wrap(bytes);while(b.hasRemaining())ch.write(b);ch.force(true);} // Hard-link publication is atomic and never overwrites an existing object.
            Files.createLink(path(dir,h),tmp);read(dir,h,key);return h;
        } finally {Files.deleteIfExists(tmp);}
    }
    interface Test {void run()throws Exception;}
    static void reject(Test t)throws Exception{try{t.run();}catch(SecurityException|IOException expected){return;}throw new AssertionError("Expected rejection");}
    public static void main(String[] args)throws Exception{
        if(!Arrays.equals(args,new String[]{"--self-test"}))throw new IllegalArgumentException("Self-test only");
        Path d=Files.createTempDirectory("sec03-store-test-");byte[] k=new byte[32];new SecureRandom().nextBytes(k);
        try{String zero="0".repeat(64),s=UUID.randomUUID().toString();var c=new SecurityAcceptanceCheckpoint.Checkpoint(1,zero,s,1,2,Map.of("test","one"));Head h=prepare(d,null,c,k);read(d,h,k);if(!load(d,h,k).equals(c))throw new AssertionError("Roundtrip mismatch");
        var next=new SecurityAcceptanceCheckpoint.Checkpoint(2,h.digest(),s,3,4,Map.of("test","two"));Head h2=prepare(d,h,next,k);read(d,h2,k);
        reject(()->prepare(d,h2,next,k));reject(()->prepare(d,h,new SecurityAcceptanceCheckpoint.Checkpoint(2,zero,s,3,4,Map.of("test","two")),k));
        reject(()->prepare(d,null,c,k));reject(()->read(d,new Head(2,h.digest()),k));
        byte[] original=Files.readAllBytes(path(d,h2));byte[] bad=original.clone();bad[10]^=1;Files.write(path(d,h2),bad);reject(()->read(d,h2,k));Files.write(path(d,h2),original);
        byte[] wrong=k.clone();wrong[0]^=1;reject(()->read(d,h2,wrong));Files.delete(path(d,h2));reject(()->read(d,h2,k));
        Files.writeString(d.resolve("pending-orphan.tmp"),"incomplete");read(d,h,k);
        System.out.println("PASS: 11 checkpoint storage checks; external trusted head required; no startup authorization");
        }finally{Arrays.fill(k,(byte)0);try(var paths=Files.list(d)){for(Path p:paths.toList())Files.delete(p);}Files.delete(d);}
    }
}
