# Independent equity sell capacity arithmetic verification — 14 December 2026

Reviewed initial source at 105cbbce79531365bcb6fc33fd2038905bf425a5. Its direct sell reservation sum was int-based; reproduced legacy arithmetic with held=1, pending=2147483647, paper=2147483647, protected=0, request=1: int sum wraps to -2 and the old availability test permits disposal despite insufficient shares. This is an arithmetic reproduction, not a demonstrated reachable database state.

Concurrent fix 6d63e6b552a5ca7dc5ccc31fc8b9bd7c27c168d1 changed both SQL aggregate result types to Long and added subtract-after-bound checks in OrderService.canSell. Latest observed candidate 5bef4cd35bb8f730b337fc6c3c18d3369976d828 isolates pure capacity tests and corrects the service reproduction. Preserved the concurrent implementation; no competing source patch. Exact OrderService Git blob f420bf66db4e791d91860d6c0dec93d34a9ae722 on both commits. Review: validate nullable/negative counts, positive request; each deduction bounded by remaining availability, hence no overflow on accepted inputs.

## Independent executed evidence

JDK 21.0.12.1: verbatim extracted canSell method in a minimal class, not full OrderService; compared 23,328 combinations with an independent BigInteger oracle, all PASS. Legacy overflow reproduced separately. The matrix includes null/negative held, pending and paper counts, negative protected count, zero and invalid requests, exact capacity, Integer.MAX_VALUE, counts beyond the integer range and Long.MAX_VALUE. No Maven/Spring/JPA/JdbcTemplate/MySQL execution; SQL conversion and actual rollback remain application-level. Source and application tests authored by concurrent work were not executed here. No financial gate promoted.

Reproduction: extract the exact canSell method from the pinned source and put it in a minimal class OrderService in package com.example.investsmart.service. Compile with the following Checks class and run java -cp classes com.example.investsmart.service.Checks.

```java
package com.example.investsmart.service;
public class Checks {
    private static long cases;
    public static void main(String[] args) {
        Integer[] held = {null,-1,0,1,10,Integer.MAX_VALUE};
        Long[] counts = {null,-1L,0L,1L,5L,10L,2147483647L,2147483648L,Long.MAX_VALUE};
        int[] requests = {-1,0,1,2,10,Integer.MAX_VALUE};
        for (Integer h: held) for (Long p: counts) for (Long q: counts)
        for (Long c: counts) if(c!=null) for(int r: requests){
            boolean expected = h != null && h >= 0 && p != null && p >= 0
                && q != null && q >= 0 && c >= 0 && r > 0;
            if(expected) expected = java.math.BigInteger.valueOf(h)
                .subtract(java.math.BigInteger.valueOf(p)).subtract(java.math.BigInteger.valueOf(q))
                .subtract(java.math.BigInteger.valueOf(c)).compareTo(java.math.BigInteger.valueOf(r))>=0;
            if(OrderService.canSell(h,p,q,c,r)!=expected)throw new AssertionError("Mismatch");
            cases++;
        }
        int legacyReserved = Integer.MAX_VALUE; legacyReserved += Integer.MAX_VALUE;
        if(!(1 - legacyReserved - 0L >= 1))throw new AssertionError("legacy reproduction");
        System.out.println(cases + "/" + cases + " exact-oracle comparisons PASS; legacy overflow reproduced separately");
    }
}
```

## Handoff delta

Add OrderServiceCapacityTests and combinedSellReservationsCannotWrapAndPermitDisposal in OrderServiceListingTests to the consolidated focused Maven execution. Recount exact tests on final candidate. Verify actual DB aggregate mapping, owner/listing/status scopes, no sale/cash/journal/holding mutation on rejected oversell, successful exact-capacity sale, and rollback; compare with AMO/paper reservations and protected shares. Preserve prior verified work. Current financial mission NOT exhausted; AMO/basket saved receipts, paper/intraday transitions, reporting and further authoritative evidence remain actionable as documented in the interim consolidated handoff. No Stage 5 interference, C02 replay, C03 activation, actual trades, spending or Quant/AI. SEC-03 OPEN; production NO-GO; 77/23/10 original acceptance retained. No owner action arising from this audit.
