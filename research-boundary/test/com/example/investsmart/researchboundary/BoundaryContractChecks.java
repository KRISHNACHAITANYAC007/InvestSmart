package com.example.investsmart.researchboundary;
import java.nio.charset.StandardCharsets;
public final class BoundaryContractChecks {
    static int checks;
    static final String DATA="event_time,available_at,value\n2026-01-01T00:00:00Z,2026-01-01T00:00:01Z,7.00\n";
    static String manifest(String data) {
        return "schema=boundary-v1\nsourceKind=SYNTHETIC\nsourceId=generated-fixture-v1\nrights=SYNTHETIC_NO_MARKET_DATA\ngeneratedAt=2026-01-01T00:00:00Z\nasOf=2026-01-01T00:03:00Z\ninitialVirtualCapital=100000.00\nseed=7\nadjustments=NONE_SYNTHETIC\nuniverse=SYNTHETIC_FIXED\nsha256="+BoundaryContract.digest(bytes(data))+"\n";
    }
    static byte[] bytes(String text){return text.getBytes(StandardCharsets.US_ASCII);}
    static void reject(String manifest, String data){try{BoundaryContract.validate(bytes(manifest),bytes(data));throw new AssertionError("unsafe input accepted");}catch(IllegalArgumentException expected){checks++;}}
    public static void main(String[] args) {
        String m=manifest(DATA);
        var valid=BoundaryContract.validate(bytes(m),bytes(DATA));
        if(valid.rows()!=1||!valid.capital().equals("100000.00")||valid.seed()!=7)throw new AssertionError(); checks++;
        if(!valid.equals(BoundaryContract.validate(bytes(m),bytes(DATA))))throw new AssertionError(); checks++;
        for(String source:new String[]{"UPSTOX","KITE","OWNER_PROVIDED","OFFICIAL_UNREVIEWED"})reject(m.replace("sourceKind=SYNTHETIC","sourceKind="+source),DATA);
        reject(m.replace("rights=SYNTHETIC_NO_MARKET_DATA","rights=API_ACCESS_ONLY"),DATA);
        reject(m+"sourceKind=SYNTHETIC\n",DATA);
        reject(m+"DB_URL=not-allowed\n",DATA);
        reject(m.replace("seed=7\n",""),DATA);
        reject(m.replace("seed=7","seed=-1"),DATA);
        reject(m.replace("100000.00","0.00"),DATA);
        reject(m.replace("100000.00","100000.001"),DATA);
        reject(m.replace("asOf=2026-01-01T00:03:00Z","asOf=2025-01-01T00:00:00Z"),DATA);
        reject(m,DATA.replace("7.00","8.00"));
        for(String changed:new String[]{DATA.replace("7.00",""),DATA.replace("7.00","NaN"),DATA.replace("7.00","7e0"),DATA.replace("available_at","missing"),DATA.replace("00:00:01Z","00:04:00Z"),DATA.replace("00:00:00Z,","00:02:00Z,"),DATA+DATA.split("\n")[1]+"\n",DATA.replace("7.00","7.00,extra")})reject(manifest(changed),changed);
        reject(m,"x".repeat(65537));
        System.out.println("{\"status\":\"PASS\",\"checks\":"+checks+"}");
    }
}
