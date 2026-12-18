import java.util.*;
public class SecurityAcceptanceDeltaTest {
    static SecurityAcceptanceDelta.Snapshot snapshot(){
        Map<String,Map<String,Map<String,String>>> rows=new TreeMap<>();for(String t:SecurityAcceptanceDelta.PK.keySet())rows.put(t,new TreeMap<>());
        return new SecurityAcceptanceDelta.Snapshot(new TreeMap<>(Map.of("investsmart_original_rekey_stage.users.rows","fixed","investsmart_original_rekey_stage.auth_actions.ddl","schema")),rows,Set.of("user","owner"),Set.of("owner"),Set.of("user"));
    }
    static void row(SecurityAcceptanceDelta.Snapshot s,String table,String key,Map<String,String> row){s.rows().get(table).put(key,new TreeMap<>(row));}
    static void run(SecurityAcceptanceDelta.Snapshot a,SecurityAcceptanceDelta.Snapshot b,boolean expected)throws Exception{
        boolean passed=true;try{SecurityAcceptanceDelta.compare(a,b,10000,20000);}catch(IllegalStateException e){passed=false;}
        if(passed!=expected)throw new AssertionError("Unexpected transition result");
    }
    public static void main(String[] args)throws Exception{
        int n=0;var a=snapshot();var b=snapshot();run(a,b,true);n++;
        b.full().put("investsmart_original_rekey_stage.users.rows","tampered");run(a,b,false);n++;
        b=snapshot();b.full().put("investsmart_original_rekey_stage.auth_actions.ddl","tampered");run(a,b,false);n++;
        a=snapshot();b=snapshot();row(a,"security_events","old",Map.of("details","same"));run(a,b,false);n++;
        row(b,"security_events","old",Map.of("details","changed"));run(a,b,false);n++;
        a=snapshot();b=snapshot();row(b,"phone_credentials","new",Map.of("user_id","user"));run(a,b,false);n++;
        a=snapshot();b=snapshot();row(a,"auth_actions","id",Map.of("b:used","false","used","old","payload","old"));row(b,"auth_actions","id",Map.of("b:used","true","used","next","payload",SecurityAcceptanceDelta.fp((String)null)));run(a,b,true);n++;
        run(b,a,false);n++;
        a=snapshot();b=snapshot();row(a,"passkey_credentials","key",Map.of("user_id","user","public_key_cose","key","signature_count","one","n:signature_count","1"));row(b,"passkey_credentials","key",Map.of("user_id","user","public_key_cose","key","signature_count","two","n:signature_count","2"));run(a,b,true);n++;
        run(b,a,false);n++;
        b.rows().get("passkey_credentials").get("key").put("public_key_cose","evil");run(a,b,false);n++;
        a=snapshot();b=snapshot();row(b,"admin_credentials","other",Map.of("user_id","user"));run(a,b,false);n++;
        a=snapshot();b=snapshot();row(b,"phone_actions","new",Map.of("user_id","user","v:purpose","ENROLL"));run(a,b,false);n++;
        a=snapshot();b=snapshot();row(b,"admin_audit","new",Map.of("actor_id","user","target_id","owner","v:action_name","MFA_REPLACED"));run(a,b,false);n++;
        a=snapshot();b=snapshot();row(b,"security_events","new",Map.of("v:event_type","PASSWORD_CHANGED"));run(a,b,false);n++;
        System.out.println("PASS: authentication delta "+n+" positive/negative synthetic checks");
    }
}
