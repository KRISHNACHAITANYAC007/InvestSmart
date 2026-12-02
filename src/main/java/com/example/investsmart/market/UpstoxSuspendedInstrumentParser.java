package com.example.investsmart.market;

import java.io.*;
import java.security.*;
import java.util.*;
import java.util.zip.GZIPInputStream;
import tools.jackson.core.*;
import tools.jackson.core.json.JsonFactory;
import tools.jackson.databind.*;
import tools.jackson.databind.json.JsonMapper;

/** Full-file bounded decoding: never publish a partial exclusion set after malformed input. */
final class UpstoxSuspendedInstrumentParser {
    static final int MAX_COMPRESSED=2*1024*1024,MAX_EXPANDED=16*1024*1024,MAX_ROWS=20000;
    private static final JsonMapper JSON=JsonMapper.builder(JsonFactory.builder()
        .streamReadConstraints(StreamReadConstraints.builder().maxNestingDepth(8).maxStringLength(2048).maxNumberLength(64).build())
        .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION).build()).enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS).build();
    static SuspendedInstrumentSnapshot parse(byte[] compressed){
        if(compressed==null||compressed.length<2||compressed.length>MAX_COMPRESSED)throw invalid();
        try{
            byte[] bytes;try(var gzip=new GZIPInputStream(new ByteArrayInputStream(compressed))){bytes=gzip.readNBytes(MAX_EXPANDED+1);}
            if(bytes.length>MAX_EXPANDED)throw invalid();
            var rows=JSON.readTree(bytes);if(!rows.isArray()||rows.size()>MAX_ROWS)throw invalid();
            var keys=new HashSet<String>();
            for(var row:rows){
                var key=row.path("instrument_key");
                if(!row.isObject()||!key.isString()||!key.asText().matches("[A-Z0-9_]{1,20}\\|[A-Z0-9]{1,100}")||!keys.add(key.asText()))throw invalid();
            }
            return new SuspendedInstrumentSnapshot(keys,HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)));
        }catch(Exception failure){throw invalid();}
    }
    private static IllegalArgumentException invalid(){return new IllegalArgumentException("Suspended-instrument snapshot unavailable or incomplete.");}
}
