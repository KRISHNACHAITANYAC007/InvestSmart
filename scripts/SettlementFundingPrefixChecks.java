package com.example.investsmart.settlement;

import java.math.BigDecimal;

/** Exhaustive small-balance oracle; each timestamp bucket is unordered. */
public class SettlementFundingPrefixChecks {
    private static BigDecimal n(int paise){return BigDecimal.valueOf(paise,2);}
    public static void main(String[] args){
        int count=0;
        for(int cap=0;cap<=20;cap++)for(int current=0;current<=cap+1;current++)
            for(int added=0;added<=20;added++)for(int removed=0;removed<=20;removed++){
                int next=current+added-removed;
                boolean valid=current<=cap&&next>=0&&next<=cap;
                try{
                    var result=SettlementFundingInvariant.prefix(n(current),n(cap),n(added),n(removed));
                    if(!valid||result.compareTo(n(next))!=0)throw new AssertionError("accepted "+count);
                }catch(IllegalStateException ex){if(valid)throw new AssertionError("rejected "+count,ex);}
                count++;
            }
        System.out.println(count+"/"+count+" funding prefix checks PASS");
    }
}
