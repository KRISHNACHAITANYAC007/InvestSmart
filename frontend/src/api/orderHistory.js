/** Read only the owner's legacy order history; unknown is not an empty history. */
export function createOrderHistoryLoader(client,onChange) {
    let disposed=false, sequence=0, controller;
    let state={orders:null,loading:true,error:""};
    function publish(changes){if(!disposed){state={...state,...changes};onChange(state);}}
    async function reload({invalidate=false}={}){
        if(disposed)return;
        const request=++sequence;
        controller?.abort();controller=new AbortController();
        if(invalidate)publish({orders:null,loading:true,error:""});
        else publish({loading:true,error:""});
        try{
            const {data}=await client.get("/orders/me",{signal:controller.signal});
            if(disposed||request!==sequence)return;
            if(!Array.isArray(data))throw new Error("Invalid order history.");
            publish({orders:data,loading:false,error:""});
        }catch{
            if(disposed||request!==sequence)return;
            publish({orders:null,loading:false,error:"Order history is unavailable. Refresh before relying on it."});
        }
    }
    return {reload,invalidate:()=>reload({invalidate:true}),dispose(){disposed=true;sequence++;controller?.abort();}};
}
