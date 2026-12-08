/** Fail-closed owned evidence reader. Superseded reads never republish stale state. */
export function createOwnedSnapshotLoader(client,url,validate,onChange) {
    let disposed=false, sequence=0, controller;
    const publish=value=>{if(!disposed)onChange(value);};
    async function reload(){
        if(disposed)return;
        const own=++sequence;
        controller?.abort();controller=new AbortController();
        publish({value:null,loading:true,failed:false});
        try{
            const {data}=await client.get(url,{signal:controller.signal});
            if(disposed||own!==sequence)return;
            if(!validate(data))throw new Error("Invalid owned evidence.");
            publish({value:data,loading:false,failed:false});
        }catch{
            if(disposed||own!==sequence)return;
            publish({value:null,loading:false,failed:true});
        }
    }
    function clear(){if(disposed)return;sequence++;controller?.abort();publish({value:null,loading:false,failed:false});}
    return {reload,clear,dispose(){disposed=true;sequence++;controller?.abort();}};
}
