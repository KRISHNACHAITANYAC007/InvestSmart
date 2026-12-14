import com.example.investsmart.settlement.ReservedUnitCapacity;
import java.math.BigInteger;
import java.util.Random;
public final class ReservedUnitCapacityChecks {
    private static int count;
    private static void check(boolean result) { count++; if (!result) throw new AssertionError("check "+count); }
    private static boolean oracle(long h,Long a,Long b,long p,long q){
        return h>=0&&a!=null&&a>=0&&b!=null&&b>=0&&p>=0&&q>0&&BigInteger.valueOf(h).compareTo(BigInteger.valueOf(a).add(BigInteger.valueOf(b)).add(BigInteger.valueOf(p)).add(BigInteger.valueOf(q)))>=0;
    }
    public static void main(String[] args){
        check(!ReservedUnitCapacity.fits(10,2147483647L,2147483647L,0,1));
        check(!ReservedUnitCapacity.fits(Long.MAX_VALUE,Long.MAX_VALUE,Long.MAX_VALUE,Long.MAX_VALUE,1));
        check(ReservedUnitCapacity.fits(Long.MAX_VALUE,Long.MAX_VALUE-3,1L,1,1));
        check(!ReservedUnitCapacity.fits(Long.MAX_VALUE,Long.MAX_VALUE-3,1L,1,2));
        check(!ReservedUnitCapacity.fits(10,null,0L,0,1));
        check(!ReservedUnitCapacity.fits(10,0L,null,0,1));
        check(ReservedUnitCapacity.fits(10,3L,2L,4,1));
        check(!ReservedUnitCapacity.fits(10,3L,2L,4,2));
        var random=new Random(20261214);
        long[] values={Long.MIN_VALUE,-1,0,1,2,10,100,Integer.MAX_VALUE,2147483648L,Long.MAX_VALUE-1,Long.MAX_VALUE};
        for(int i=0;i<20000;i++){
            long h=random.nextBoolean()?random.nextLong(100):values[random.nextInt(values.length)];
            Long a=random.nextBoolean()?random.nextLong(100):values[random.nextInt(values.length)];
            Long b=random.nextBoolean()?random.nextLong(100):values[random.nextInt(values.length)];
            long p=random.nextBoolean()?random.nextLong(100):values[random.nextInt(values.length)];
            long q=random.nextBoolean()?random.nextLong(100):values[random.nextInt(values.length)];
            check(ReservedUnitCapacity.fits(h,a,b,p,q)==oracle(h,a,b,p,q));
        }
        System.out.println("PASS "+count+" exact standalone checks");
    }
}
