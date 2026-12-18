import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.sql.*;
import java.util.*;

/** Read-only evidence collector. Stores hashes only; never a database dump. */
public final class SecurityAcceptanceBaseline {
    static final String URL="jdbc:mysql://127.0.0.1:13313/investsmart_original_rekey_stage";
    static final String UUID="6be63911-fa2c-11f1-a212-62cd83934af5";
    static final String STAGE="investsmart_original_rekey_stage", REF="investsmart_original_rekey_reference";
    static String hash(byte[] b)throws Exception{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b));}
    static String id(String s){if(!s.matches("[a-z0-9_]+"))throw new IllegalArgumentException();return "`"+s+"`";}
    static void value(DataOutputStream out,byte[] b)throws IOException{out.writeInt(b==null?-1:b.length);if(b!=null)out.write(b);}
    static SortedMap<String,String> collect(Connection db,String schema,int count)throws Exception{
        SortedMap<String,String> result=new TreeMap<>();List<String> tables=new ArrayList<>();
        try(var p=db.prepareStatement("SELECT TABLE_NAME,ENGINE,TABLE_TYPE FROM information_schema.tables WHERE TABLE_SCHEMA=? ORDER BY TABLE_NAME")){
            p.setString(1,schema);try(var rs=p.executeQuery()){while(rs.next()){
                if(!"InnoDB".equals(rs.getString(2))||!"BASE TABLE".equals(rs.getString(3)))throw new IllegalStateException();tables.add(rs.getString(1));
            }}
        }
        if(tables.size()!=count)throw new IllegalStateException();
        byte[] protectedBytes=Files.readAllBytes(Path.of("scripts/sec03-protected-tables.txt"));
        byte[] policyBytes=Files.readAllBytes(Path.of("scripts/sec03-auth-table-policy.json"));
        if(!hash(protectedBytes).equalsIgnoreCase("9577CAA5185263161E1F46F7F97DEBACBD2BE3B7280AB9BBAAEDB1793E547450")
            ||!hash(policyBytes).equalsIgnoreCase("8C562899062B6171FDD3B8D2CF2D28FEEEAB3CF4C0C8DE734167CD52B9B5A6D1"))throw new IllegalStateException();
        Set<String> expected=new TreeSet<>();
        for(String line:new String(protectedBytes,StandardCharsets.UTF_8).replace("\uFEFF", "").split("\\R"))if(!line.isBlank())expected.add(line.trim());
        var matcher=java.util.regex.Pattern.compile("\"([a-z_]+)\"\\s*:").matcher(new String(policyBytes,StandardCharsets.UTF_8));
        while(matcher.find())if(!expected.add(matcher.group(1)))throw new IllegalStateException();
        if(schema.equals(REF))expected.remove("security_key_epoch");
        if(!expected.equals(new TreeSet<>(tables)))throw new IllegalStateException();
        for(String table:tables){String q=id(schema)+"."+id(table),prefix=schema+"."+table;
            try(var s=db.createStatement();var rs=s.executeQuery("SHOW CREATE TABLE "+q)){if(!rs.next())throw new IllegalStateException();result.put(prefix+".ddl",hash(rs.getBytes(2)));}
            List<String> rows=new ArrayList<>();
            try(var s=db.createStatement();var rs=s.executeQuery("SELECT * FROM "+q)){
                int n=rs.getMetaData().getColumnCount();
                while(rs.next()){var bytes=new ByteArrayOutputStream();var out=new DataOutputStream(bytes);for(int i=1;i<=n;i++)value(out,rs.getBytes(i));rows.add(hash(bytes.toByteArray()));}
            }
            Collections.sort(rows);result.put(prefix+".rows",String.join(",",rows));
        }
        return result;
    }
    static void compare(Map<String,String> before,Map<String,String> after){
        // No blanket AUTH_CONTROLLED exemption: all changes require separate reviewed evidence.
        if(!before.equals(after))throw new IllegalStateException("Unreviewed database delta");
    }
    static void test()throws Exception{
        var a=Map.of("users.rows","a","users.ddl","d");compare(a,new TreeMap<>(a));int rejected=0;
        for(var b:List.of(Map.of("users.rows","b","users.ddl","d"),Map.of("users.rows","a"),Map.of("users.rows","a","users.ddl","e"),Map.of("users.rows","a","users.ddl","d","x","x"))){try{compare(a,b);}catch(IllegalStateException e){rejected++;}}
        var b=new ByteArrayOutputStream();value(new DataOutputStream(b),null);String nullHash=hash(b.toByteArray());b.reset();value(new DataOutputStream(b),new byte[0]);if(nullHash.equals(hash(b.toByteArray()))||rejected!=4)throw new IllegalStateException();
        System.out.println("PASS: baseline 6 synthetic checks (equality, update, deletion, schema, addition, null encoding)");
    }
    public static void main(String[] args){
        try{
            if(Arrays.equals(args,new String[]{"--self-test"})){test();return;}
            if(args.length!=2||!Set.of("capture","compare").contains(args[0]))throw new IllegalArgumentException();
            Path file=Path.of(args[1]).toAbsolutePath().normalize();
            Path allowed=Path.of(System.getenv("LOCALAPPDATA"),"InvestSmart-Security","Acceptance-Evidence").toAbsolutePath().normalize();
            if(!file.getParent().equals(allowed)||Files.isSymbolicLink(allowed)||Files.isSymbolicLink(file))throw new IllegalArgumentException();
            Console console=System.console();if(console==null)throw new IllegalStateException();
            char[] password=console.readPassword("Stage MySQL password (hidden): ");
            try(Connection db=DriverManager.getConnection(URL,"root",new String(password))){
                Arrays.fill(password,'\0');db.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);db.setReadOnly(true);db.setAutoCommit(false);
                try(var s=db.createStatement();var rs=s.executeQuery("SELECT @@server_uuid,VERSION(),DATABASE(),@@event_scheduler")){
                    if(!rs.next()||!UUID.equals(rs.getString(1))||!rs.getString(2).startsWith("9.7.2")||!STAGE.equals(rs.getString(3))||!"OFF".equals(rs.getString(4)))throw new IllegalStateException();
                }
                var snapshot=collect(db,STAGE,78);snapshot.putAll(collect(db,REF,77));
                try(var s=db.createStatement();var rs=s.executeQuery("SELECT id,key_tag,completed_at FROM security_key_epoch")){
                    if(!rs.next()||rs.getInt(1)!=1||rs.getString(2)==null||!rs.getString(2).matches("[a-f0-9]{64}")||rs.getTimestamp(3)==null||rs.next())throw new IllegalStateException();
                }
                db.rollback();Properties props=new Properties();props.putAll(snapshot);
                if(args[0].equals("capture")){
                    Files.createDirectories(allowed);try(var out=Files.newOutputStream(file,StandardOpenOption.CREATE_NEW,StandardOpenOption.WRITE)){props.store(out,"SEC03 hash evidence v1; immutable capture");}
                    System.out.println("PASS: read-only baseline captured; no data changed");
                }else{Properties prior=new Properties();try(var in=Files.newInputStream(file)){prior.load(in);}Map<String,String> old=new TreeMap<>();prior.forEach((k,v)->old.put((String)k,(String)v));compare(old,snapshot);System.out.println("PASS: complete stage/reference baseline unchanged");}
            }finally{Arrays.fill(password,'\0');}
        }catch(Exception failure){System.err.println("BLOCKED: baseline guard or unreviewed delta; no database writes performed");System.exit(1);}
    }
}
