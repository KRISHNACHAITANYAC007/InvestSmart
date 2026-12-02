package com.example.investsmart.market;

import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import tools.jackson.core.*;
import tools.jackson.core.json.JsonFactory;
import tools.jackson.databind.*;
import tools.jackson.databind.json.JsonMapper;

/** Strict bounded instrument-search decoding. Does not certify suspension status or broker permissions. */
final class UpstoxEquityClassificationParser {
    static final int MAX_BYTES=128*1024;
    private static final JsonMapper JSON=JsonMapper.builder(JsonFactory.builder()
        .streamReadConstraints(StreamReadConstraints.builder().maxNestingDepth(8).maxStringLength(2048).maxNumberLength(64).build())
        .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION).build())
        .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS,DeserializationFeature.FAIL_ON_TRAILING_TOKENS).build();
    static boolean validTarget(MarketInstrument target){
        if(target==null||!("NSE".equals(target.getExchange())||"BSE".equals(target.getExchange()))
            ||target.getIsin()==null||!target.getIsin().matches("[A-Z]{2}[A-Z0-9]{9}[0-9]")||target.getInstrumentKey()==null)return false;
        return target.getInstrumentKey().matches(target.getExchange()+"_EQ\\|[A-Z0-9]{1,100}");
    }
    static Optional<EquityListingClassification> parse(byte[] bytes,MarketInstrument target){
        if(!validTarget(target)||bytes==null||bytes.length==0||bytes.length>MAX_BYTES)throw invalid();
        try{
            var root=JSON.readTree(bytes);var rows=root.path("data");var page=root.path("meta_data").path("page");
            if(!"success".equals(root.path("status").asText())||!rows.isArray()||rows.size()>30
                ||!page.path("page_number").isIntegralNumber()||page.path("page_number").intValue()!=1
                ||!page.path("total_pages").isIntegralNumber()||page.path("total_pages").intValue()!=1)throw invalid();
            JsonNode selected=null;
            for(var row:rows){
                if(!row.isObject())throw invalid();
                if(target.getInstrumentKey().equals(row.path("instrument_key").asText())){
                    if(selected!=null)throw invalid();selected=row;
                }
            }
            if(selected==null)return Optional.empty();
            var row=selected;
            if(!target.getExchange().equals(text(row,"exchange",3))||!target.getIsin().equals(text(row,"isin",12)))throw invalid();
            String segment=text(row,"segment",16),type=text(row,"instrument_type",16),security=text(row,"security_type",24);
            if(!segment.matches("[A-Z_]+")||!type.matches("[A-Z_]+")||!security.matches("[A-Z_]+"))throw invalid();
            var tick=row.path("tick_size");if(!tick.isNumber()||tick.decimalValue().signum()<=0||tick.decimalValue().precision()>18||tick.decimalValue().scale()>8||tick.decimalValue().scale()< -8)throw invalid();
            var hash=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(row.toString().getBytes(StandardCharsets.UTF_8)));
            return Optional.of(new EquityListingClassification(target.getExchange(),target.getInstrumentKey(),target.getIsin(),segment,type,security,
                positiveInteger(row,"lot_size"),positiveInteger(row,"qty_multiplier"),positiveInteger(row,"freeze_quantity"),tick.decimalValue(),hash));
        }catch(Exception failure){throw invalid();}
    }
    private static String text(JsonNode row,String name,int max){var field=row.path(name);if(!field.isString()||field.asText().isBlank()||field.asText().length()>max)throw invalid();return field.asText();}
    private static int positiveInteger(JsonNode row,String name){var field=row.path(name);if(!field.isNumber())throw invalid();int value=field.decimalValue().intValueExact();if(value<1||value>1_000_000_000)throw invalid();return value;}
    private static IllegalArgumentException invalid(){return new IllegalArgumentException("Instrument classification evidence is unavailable or ambiguous.");}
}
