package com.example.investsmart.deployment;

import java.util.Set;
import java.util.regex.Pattern;

/** Test-only target guard; never permits retained owner or acceptance database ports. */
final class SyntheticDatabaseTarget {
    private static final Pattern URL=Pattern.compile("jdbc:mysql://127\\.0\\.0\\.1:([1-9][0-9]{0,4})/investsmart_release_synthetic\\?allowPublicKeyRetrieval=true&useSSL=false");
    static void require(String value) {
        var match=URL.matcher(value==null?"":value);
        if(!match.matches())throw new IllegalStateException("Only an isolated synthetic release database is allowed.");
        int port=Integer.parseInt(match.group(1));
        if(port>65535||Set.of(3306,13309,13311,13313).contains(port))
            throw new IllegalStateException("Retained database ports cannot be used for destructive tests.");
    }
    private SyntheticDatabaseTarget(){}
}
