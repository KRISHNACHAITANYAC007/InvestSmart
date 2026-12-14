package com.example.investsmart.settlement;

import java.math.BigDecimal;

/** Independent arithmetic checks, not application or database tests. */
public class SettlementFundingInvariantChecks {
    private static int count;
    private static BigDecimal n(long paise) { return BigDecimal.valueOf(paise, 2); }
    private static void check(boolean expected, Runnable action) {
        boolean accepted;
        try { action.run(); accepted = true; }
        catch (IllegalStateException e) { accepted = false; }
        if (accepted != expected) throw new AssertionError("case " + count);
        count++;
    }
    public static void main(String[] args) {
        for (int amount=1;amount<=12;amount++) for(int spent=0;spent<=amount;spent++)
            for(int released=0;released<=amount-spent;released++) {
                int active=amount-spent-released;
                BigDecimal a=n(amount), s=n(spent), r=n(released), m=n(active);
                String status=active==0?"CLOSED":"RESERVED";
                check(true,()->SettlementFundingInvariant.allocation(false,a,m,status,a,s,r));
                check(true,()->SettlementFundingInvariant.allocation(true,a,m,status,n(0),s,r));
                check(false,()->SettlementFundingInvariant.allocation(false,a,m.add(n(1)),status,a,s,r));
            }
        for(int original=1;original<=12;original++) for(int reserve=0;reserve<=original;reserve++)
            for(int before=0;before<=reserve;before++) for(int tied=0;tied<=reserve-before;tied++)
                for(int after=0;after<=reserve-before-tied;after++) {
                    int spent=reserve-before-tied-after;
                    BigDecimal o=n(original), r=n(reserve), b=n(before), t=n(tied), a=n(after), s=n(spent);
                    BigDecimal remaining=n(original-reserve+before);
                    check(true,()->SettlementFundingInvariant.pending(o,remaining,r,b));
                    check(false,()->SettlementFundingInvariant.pending(o,remaining.add(n(1)),r,b));
                    for(int post=0;post<=original+1;post++) {
                        BigDecimal p=n(post);
                        boolean valid=post>=original-reserve+before && post<=original-reserve+before+tied;
                        check(valid,()->SettlementFundingInvariant.terminal(o,p,r,b,t,a,s,n(0)));
                    }
                }
        System.out.println(count+"/"+count+" funding invariant checks PASS");
    }
}
