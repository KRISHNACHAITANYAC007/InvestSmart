package com.example.investsmart.deployment;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SyntheticDatabaseTargetTests {
    private String url(String port){return "jdbc:mysql://127.0.0.1:"+port+"/investsmart_release_synthetic?allowPublicKeyRetrieval=true&useSSL=false";}
    @Test void retainedAndNoncanonicalPortsAreRejectedBeforeDatasourceCreation(){
        for(String port:new String[]{"3306","13309","13311","13313","03306","0","65536","99999"})
            assertThrows(IllegalStateException.class,()->SyntheticDatabaseTarget.require(url(port)));
    }
    @Test void missingForeignAndAmbiguousTargetsCannotPass(){
        for(String target:new String[]{"",url("52759").replace("127.0.0.1","localhost"),url("52759").replace("release_synthetic","private_market"),url("52759")+"&databaseName=owner",url("52759").replace("127.0.0.1","user:password@127.0.0.1")})
            assertThrows(IllegalStateException.class,()->SyntheticDatabaseTarget.require(target));
        assertThrows(IllegalStateException.class,()->SyntheticDatabaseTarget.require(null));
    }
    @Test void exactDisposableLoopbackDatabaseIsPermitted(){assertDoesNotThrow(()->SyntheticDatabaseTarget.require(url("52759")));}
}
