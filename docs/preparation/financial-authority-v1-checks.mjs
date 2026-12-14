// Review-only exact arithmetic oracle; no market data, no runtime integration.
function checks() {
  let count=0;
  const equal=(label,actual,expected)=>{if(actual!==expected)throw new Error(label+": "+actual+" != "+expected);count++;};
  // Input in paise; rates in parts per million of principal. Exact numerator retained.
  const numerator=(paise,ppm)=>{if(paise<0n||ppm<0n)throw new Error("negative input");return paise*ppm;};
  const charge=(paise,ppm)=>{const n=numerator(paise,ppm);if(n%1000000n!==0n)throw new Error("unrounded fractional paise");return n/1000000n;};
  const amount=10000000n; // Rs 100,000
  equal("futures old",charge(amount,200n),2000n);
  equal("futures current",charge(amount,500n),5000n);
  equal("option sale old",charge(300000n,1000n),300n);
  equal("option sale current",charge(300000n,1500n),450n);
  equal("exercise old",charge(400000n,1250n),500n);
  equal("exercise current",charge(400000n,1500n),600n);
  equal("delivery equity each side",charge(amount,1000n),10000n);
  equal("intraday sell",charge(amount,250n),2500n);
  equal("equity oriented fund delivery sell",charge(amount,10n),100n);
  equal("delivery stamp",charge(amount,150n),1500n);
  equal("non-delivery stamp",charge(amount,30n),300n);
  equal("futures stamp",charge(amount,20n),200n);
  equal("options stamp",charge(amount,30n),300n);
  equal("debt stamp",charge(amount,1n),10n);
  equal("GST on illustrative taxable charge",charge(2000n,180000n),360n);
  equal("fractional paise retained",numerator(100n,1n),100n);
  let refused=false;try{charge(100n,1n)}catch{refused=true}equal("no implicit rounding",refused,true);
  refused=false;try{charge(-1n,1n)}catch{refused=true}equal("negative rejection",refused,true);
  const category=paise=>{if(paise<=0n)throw new Error("nonpositive bid");return paise<=20000000n?"RETAIL":paise<=100000000n?"SMALL_NII":"LARGE_NII";};
  equal("retail exact upper bound",category(20000000n),"RETAIL");
  equal("small NII lower bound",category(20000001n),"SMALL_NII");
  equal("small NII upper bound",category(100000000n),"SMALL_NII");
  equal("large NII lower bound",category(100000001n),"LARGE_NII");
  // SEBI ICDR illustrative example, not an allotment predictor.
  const lotCost=60000n*20n;const minLots=20000000n/lotCost+1n;
  equal("minimum NII lots example",minLots,17n);
  equal("minimum NII shares example",minLots*20n,340n);
  equal("minimum NII amount example",minLots*lotCost,20400000n);
  equal("available minimum allocations example",500000n/(minLots*20n),1470n);
  equal("share pool remainder",500000n%(minLots*20n),200n);
  const reserved=300000n,allocated=95000n,released=reserved-allocated;
  equal("partial refund",released,205000n);
  equal("reservation conservation",allocated+released,reserved);
  equal("zero allocation release",reserved-0n,reserved);
  equal("full allocation release",reserved-reserved,0n);
  const original=1000000n,free=original-reserved+released;
  equal("cash and cost conservation",free+allocated,original);
  return count;
}
console.log(`Financial authority review fixtures: ${checks()} assertions passed`);
