// Independent exact arithmetic oracle, not an InvestSmart fee engine.
// NSE/FA/73061 (2026-02-27, effective 2026-03-01).
// Rate units: paise per crore INR, per side; amount units: paise.
// Fractions deliberately retained, no statutory rounding inferred.
function run() {
  let checks=0;
  function eq(a,b,label){if(a!==b)throw Error(label+": "+a+" != "+b);checks++;}
  const crorePaise=1000000000n;
  const rows=[
    ["cash",29700n,1000n,30699n,1n,30700n],
    ["futures",17300n,1000n,18299n,1n,18300n],
    ["options-premium",350300n,5000n,355299n,1n,355300n]
  ];
  for(const [name,oldFee,oldIpft,newFee,newIpft,total] of rows){
    eq(oldFee+oldIpft,total,name+" old total");
    eq(newFee+newIpft,total,name+" new total");
    eq(newFee-oldFee,oldIpft-newIpft,name+" redistribution");
    const amount=10000000n; // INR 1 lakh
    eq(amount*total/crorePaise,total/100n,name+" exact combined fee in paise");
    eq(amount*(newFee+newIpft),amount*total,name+" component numerator conservation");
    eq((2n*amount)*total,2n*(amount*total),name+" two equal sides");
    eq(amount*newIpft%crorePaise,10000000n,name+" fractional paise retained");
  }
  // RBI FAQ illustrative dated-G-sec example: face INR 10,000,
  // annual coupon 9.40%, 3/360 elapsed; exact rational paise.
  const numerator=1000000n*940n*3n,denominator=10000n*360n;
  eq(numerator/denominator,783n,"interest whole paise");
  eq(numerator%denominator,1200000n,"interest fractional remainder");
  eq(1002700n+numerator/denominator,1003483n,"illustrative dirty amount to whole paise");
  return checks;
}
console.log(run()+" independent exact arithmetic assertions passed");
