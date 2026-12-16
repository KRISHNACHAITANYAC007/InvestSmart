// Gross hypothetical P/L only; no execution, fees or wallet mutations.
export function validPracticeLots(lots,lotSize){
    return typeof lots==="string"&&/^[1-9][0-9]{0,5}$/.test(lots)&&Number.isSafeInteger(lotSize)&&lotSize>0&&Number(lots)*lotSize<=1000000;
}
export function practicePnl(side,units,entry,exit){
    if(!["LONG","SHORT"].includes(side)||!Number.isSafeInteger(units)||units<1||units>1000000)return null;
    const scaled=value=>{
        if(typeof value!=="number"&&typeof value!=="string")return null;
        const s=String(value);if(!/^[0-9]{1,8}(\.[0-9]{1,4})?$/.test(s))return null;
        const [whole,fraction=""]=s.split(".");return BigInt(whole)*10000n+BigInt(fraction.padEnd(4,"0"));
    };
    const a=scaled(entry),b=scaled(exit);if(a===null||b===null||a<=0n||b<=0n)return null;
    return Number((b-a)*BigInt(units)*(side==="LONG"?1n:-1n))/10000;
}
