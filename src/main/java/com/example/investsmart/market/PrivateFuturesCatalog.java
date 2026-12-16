package com.example.investsmart.market;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.math.BigDecimal;
import java.util.*;
import tools.jackson.core.*;
import tools.jackson.core.json.JsonFactory;
import tools.jackson.databind.*;
import tools.jackson.databind.json.JsonMapper;

/** Read-only provider contract metadata. No price, settlement or execution authority. */
final class PrivateFuturesCatalog {
    static final int MAX_BYTES=128*1024;
    private static final JsonMapper JSON=JsonMapper.builder(JsonFactory.builder()
        .streamReadConstraints(StreamReadConstraints.builder().maxNestingDepth(8).maxStringLength(2048).maxNumberLength(64).build())
        .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION).build())
        .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS,DeserializationFeature.FAIL_ON_TRAILING_TOKENS).build();
    private static final DateTimeFormatter SYMBOL_DATE=DateTimeFormatter.ofPattern("dd MMM yy",Locale.ENGLISH);
    record Contract(String instrumentKey,String underlyingKey,String tradingSymbol,LocalDate expiry,int lotSize,
                    String providerTickSize,String tickUnitStatus) {}
    static boolean validSymbol(String symbol){return symbol!=null&&symbol.matches("[A-Z0-9][A-Z0-9&-]{0,29}");}
    static List<Contract> parse(byte[] bytes,String symbol,LocalDate today){
        if(!validSymbol(symbol)||today==null||bytes==null||bytes.length==0||bytes.length>MAX_BYTES)throw invalid();
        try{
            var root=JSON.readTree(bytes);var rows=root.path("data");var page=root.path("meta_data").path("page");
            if(!"success".equals(root.path("status").asText())||!rows.isArray()||rows.size()>30
                ||integer(page,"page_number")!=1||integer(page,"total_pages")!=1
                ||integer(page,"total_records")!=rows.size())throw invalid();
            var result=new ArrayList<Contract>();var keys=new HashSet<String>();var expiries=new HashSet<LocalDate>();
            String selectedUnderlying=null;
            for(var row:rows){
                if(!row.isObject())throw invalid();
                if(!symbol.equals(text(row,"underlying_symbol",30)))continue;
                if(!"NSE".equals(text(row,"exchange",3))||!"NSE_FO".equals(text(row,"segment",10))
                    ||!"FUT".equals(text(row,"instrument_type",3)))throw invalid();
                String key=text(row,"instrument_key",32), underlying=text(row,"underlying_key",50);
                String token=text(row,"exchange_token",20),type=text(row,"underlying_type",10);
                if(!key.matches("NSE_FO\\|[0-9]{1,15}")||!key.equals("NSE_FO|"+token))throw invalid();
                if("NIFTY".equals(symbol)||"BANKNIFTY".equals(symbol)){
                    String expected="NIFTY".equals(symbol)?"NSE_INDEX|Nifty 50":"NSE_INDEX|Nifty Bank";
                    if(!"INDEX".equals(type)||!expected.equals(underlying))throw invalid();
                }else if(!"EQUITY".equals(type)||!underlying.matches("NSE_EQ\\|IN[A-Z0-9]{10}"))throw invalid();
                if(selectedUnderlying!=null&&!selectedUnderlying.equals(underlying))throw invalid();
                selectedUnderlying=underlying;
                var expiry=LocalDate.parse(text(row,"expiry",10));
                if(expiry.isBefore(today)||expiry.isAfter(today.plusMonths(12)))throw invalid();
                String tradingSymbol=text(row,"trading_symbol",100);
                if(!tradingSymbol.equals(symbol+" FUT "+expiry.format(SYMBOL_DATE).toUpperCase(Locale.ROOT)))throw invalid();
                int lot=integer(row,"lot_size");
                if(lot<1||lot>1_000_000_000||!keys.add(key)||!expiries.add(expiry))throw invalid();
                var tick=row.path("tick_size");
                if(!tick.isNumber())throw invalid();
                BigDecimal raw=tick.decimalValue();
                if(raw.signum()<=0||raw.precision()>18||raw.scale()>8||raw.scale() < -8)throw invalid();
                // Search documentation gives a numeric minimum movement but no explicit unit.
                // Do not convert, label as INR, or pass this value into paper-trade pricing.
                result.add(new Contract(key,underlying,tradingSymbol,expiry,lot,raw.toPlainString(),"UNVERIFIED"));
            }
            result.sort(Comparator.comparing(Contract::expiry));return List.copyOf(result);
        }catch(Exception failure){throw invalid();}
    }
    private static int integer(JsonNode node,String field){
        var value=node.path(field);if(!value.isNumber())throw invalid();return value.decimalValue().intValueExact();
    }
    private static String text(JsonNode node,String field,int max){
        var value=node.path(field);if(!value.isString()||value.asText().isBlank()||value.asText().length()>max)throw invalid();return value.asText();
    }
    private static IllegalArgumentException invalid(){return new IllegalArgumentException("Futures contract metadata unavailable or ambiguous.");}
}
