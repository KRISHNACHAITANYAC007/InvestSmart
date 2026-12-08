const uuid=/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/;
const scheme=/^[a-z0-9_.:-]{1,100}$/;
const amount=/^(0|[1-9][0-9]{0,16})([.][0-9]{1,2})?$/;
const revision=/^(0|[1-9][0-9]{0,18})$/;
export const sipPageSize=25;
export const validSipId=v=>typeof v==='string'&&uuid.test(v)&&v.length===36;
export const validSipScheme=v=>typeof v==='string'&&scheme.test(v)&&!/[\r\n]/.test(v);
export const validSipAmount=v=>typeof v==='string'&&amount.test(v)&&!/[\r\n]/.test(v)&&BigInt(v.replace('.',''))>0n;
export const validSipRevision=v=>typeof v==='string'&&revision.test(v)&&!/[\r\n]/.test(v)&&BigInt(v)<=9223372036854775807n;
export function validSipDate(v){
    if(typeof v!=='string'||!/^\d{4}-\d{2}-\d{2}$/.test(v)||v.length!==10||v.startsWith('0000'))return false;
    const date=new Date(v+'T00:00:00Z');
    return Number.isFinite(date.getTime())&&date.toISOString().slice(0,10)===v;
}
export function validSipView(v){
    return !!v&&validSipId(v.id)&&validSipScheme(v.scheme)&&validSipAmount(v.amount)&&validSipRevision(v.revision)&&typeof v.active==='boolean'&&(v.active?validSipDate(v.nextDue):v.nextDue===null);
}
export function validSipPage(v,after=null){
    if(!v||!Array.isArray(v.schedules)||v.schedules.length>sipPageSize||(after!==null&&!validSipId(after)))return false;
    let previous=after;
    for(const row of v.schedules){
        if(!validSipView(row)||(previous!==null&&row.id<=previous))return false;
        previous=row.id;
    }
    return v.nextCursor===null||(v.schedules.length===sipPageSize&&validSipId(v.nextCursor)&&v.nextCursor===previous);
}
export function sipMutationMatches(result,operation,request,prior){
    if(!validSipView(result))return false;
    const equalAmount=(a,b)=>{const cents=v=>{const [w,f='']=v.split('.');return BigInt(w)*100n+BigInt(f.padEnd(2,'0'));};return cents(a)===cents(b);};
    if(operation==='create')return validSipAmount(request.amount)&&result.id===request.id&&result.scheme===request.scheme&&result.active&&result.revision==='0'&&equalAmount(result.amount,request.amount)&&result.nextDue===request.firstDue;
    if(!validSipView(prior)||!prior.active||request.revision!==prior.revision||result.id!==prior.id||result.scheme!==prior.scheme||BigInt(result.revision)!==BigInt(prior.revision)+1n)return false;
    if(operation==='cancel')return !result.active&&equalAmount(result.amount,prior.amount);
    return operation==='revise'&&validSipAmount(request.amount)&&result.active&&equalAmount(result.amount,request.amount)&&result.nextDue===request.nextDue;
}
