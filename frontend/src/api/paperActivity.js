/** Require the complete owned activity envelope before showing balances or actions. */
export function validPaperActivity(value) {
    if (!value || typeof value !== "object" || Array.isArray(value)) return false;
    const summary=value.summary;
    if (!summary || typeof summary !== "object" || Array.isArray(summary)) return false;
    if (!["reserved","principal","interest","fees","value"].every(key=>Object.hasOwn(summary,key))) return false;
    return ["orders","positions","intradayPositions","fills"].every(key=>Array.isArray(value[key])&&value[key].every(row=>row&&typeof row==="object"&&!Array.isArray(row)&&row.id!=null));
}
