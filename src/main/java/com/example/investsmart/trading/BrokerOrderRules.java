package com.example.investsmart.trading;

import java.math.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.HexFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** CASH paper order rules. Unit mapping is trusted server configuration, never request input.
 * No mapping is inferred from tick magnitude or from another broker/endpoint. */
public final class BrokerOrderRules {
    public enum TickUnit { UNVERIFIED, PAISE, RUPEES }
    public record Terms(String eligibilityVersion,TickUnit unit,BigDecimal priceTick,int quantityStep,int maximumQuantity){
        public Terms {
            if(eligibilityVersion==null||!eligibilityVersion.matches("amo-listing-v1:[0-9a-f]{64}")||unit==null||unit==TickUnit.UNVERIFIED||priceTick==null
                ||priceTick.signum()<=0||priceTick.precision()>19||priceTick.scale()>2||priceTick.scale()<0||priceTick.compareTo(new BigDecimal("10000000"))>0
                ||quantityStep<1||maximumQuantity<quantityStep||maximumQuantity>1_000_000)throw unavailable();
            priceTick=priceTick.setScale(2,RoundingMode.UNNECESSARY);
        }
        public String version(){
            String material="paper-cash-contract-v1\n"+eligibilityVersion+"\n"+unit+"\n"+priceTick.toPlainString()+"\n"+quantityStep+"\n"+maximumQuantity;
            try{return "amo-contract-v1:"+HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(material.getBytes(StandardCharsets.UTF_8)));}
            catch(NoSuchAlgorithmException impossible){throw new IllegalStateException("SHA-256 unavailable.");}
        }
        public void validate(AfterMarketSubmission request){
            if(request==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Order details required.");
            if(request.quantity()>maximumQuantity||request.quantity()%quantityStep!=0)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Quantity is outside this paper contract's supported limits.");
            if(request.limitPrice().remainder(priceTick).signum()!=0)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Limit price must match the supported price tick.");
        }
    }
    public static Terms from(BrokerListingObservation observation,TickUnit unit){
        if(observation==null||unit==null||unit==TickUnit.UNVERIFIED)throw unavailable();
        var c=observation.classification();if(!observation.decision().available())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Listing is not eligible for this paper contract.");
        BigDecimal tick=unit==TickUnit.PAISE?c.rawTickSize().movePointLeft(2):c.rawTickSize();
        try{tick=tick.setScale(2,RoundingMode.UNNECESSARY);}catch(ArithmeticException precision){throw unavailable();}
        return new Terms(observation.decision().version(),unit,tick,c.lotSize(),Math.min(1_000_000,c.freezeQuantity()));
    }
    private static ResponseStatusException unavailable(){return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Verified paper contract price units or rules are unavailable.");}
    private BrokerOrderRules(){}
}
