package com.example.investsmart.trading;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
/** Trusted server settings only. No HTTP installation/upload surface. */
@ConfigurationProperties(prefix="investsmart.paper.amo")
public record AfterMarketSettings(List<SessionFile> sessions,BrokerOrderRules.TickUnit tickUnit,boolean contractUnitsReviewed){
    public record SessionFile(String exchange,String path,String source,String expectedVersion,boolean reviewed) {}
    public AfterMarketSettings{sessions=sessions==null?List.of():List.copyOf(sessions);tickUnit=tickUnit==null?BrokerOrderRules.TickUnit.UNVERIFIED:tickUnit;}
    public boolean verifiedUnits(){return contractUnitsReviewed&&tickUnit!=BrokerOrderRules.TickUnit.UNVERIFIED;}
}
