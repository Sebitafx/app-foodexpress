import {useState,useEffect,useRef} from "react";
import {createRoot} from "react-dom/client";
import {LayoutGrid,Utensils,ChefHat,History,ChartColumn,ShoppingBag,MapPin,Search,Plus,Minus,Trash2,RefreshCw,X,Pizza,CupSoda,IceCreamBowl,ArrowRight,Check,Clock3,ReceiptText,Zap} from "lucide-react";
import {AndroidDownload} from "./AndroidDownload";
import {basket,change,match,money,Cart,Product,Order,State} from "./menu";
import "./style.css";

function Burger(){
 return <svg aria-hidden="true" viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round"><path d="M3 10a9 7 0 0 1 18 0ZM3 17h18q0 4-4 4H7q-4 0-4-4Zm-1-3 5-1 4 2 5-2 6 1M9 7h.1M14 6h.1"/></svg>
}
const filters=["Todo","Hamburguesas","Pizzas","Bebidas","Postres"];
const icons=[LayoutGrid,Burger,Pizza,CupSoda,IceCreamBowl];
const tabs=["Menú","Cocina","Historial","Ventas"];
const navIcons=[Utensils,ChefHat,History,ChartColumn];
const states=["Pendiente","En preparación","Entregado"];
const initial:State={products:[],orders:[],sales:0,today:""};
const photo=(id:number)=>"/fotos/food"+id+".jpg";
function App(){
 const [data,set]=useState(initial);
 const [tab,go]=useState(0);
 const [cat,pick]=useState(0);
 const [query,find]=useState("");
 const [history,search]=useState("");
 const [cart,update]=useState<Cart>({});
 const [name,rename]=useState("");
 const [error,fail]=useState("");
 const [busy,wait]=useState(false);
 const [last,track]=useState(0);
 const [drawer,show]=useState(false);
 const [online,connect]=useState(false);
 const seq=useRef(0),writing=useRef(false),token=useRef("");
 const {orders,products,sales,today}=data;
 const {count,rows,sum,valid}=basket(products,cart);
 const live=orders.filter(o=>o.status!==states[2]);
 const sold=orders.filter(o=>o.delivered?.startsWith(today));
 const items=products.filter(p=>(!cat||p.category===filters[cat])&&match(p.name+" "+p.description,query));
 const edit=(p:Product,d:number)=>{update(old=>change(old,p,d));token.current=""};
 function navigate(t:number){go(t);show(false);search("");window.scrollTo(0,0)}
 async function request(path="state",body?:object){
   if(writing.current)return;
   const id=++seq.current;
   if(body){writing.current=true;wait(true)}
   try{
    const r=await fetch("/api/"+path,body?{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify(body)}:{cache:"no-store"});
    if(id!==seq.current)return;
    const payload=await r.json();
    if(id!==seq.current)return;
    if(!r.ok){
      if(r.status>=500)throw Error();
      fail(r.status===409?payload.detail:"Revisa las cantidades y tu nombre.");return;
    }
    if(body)fail("");else fail(old=>old.startsWith("Sin conexión")?"":old);
    connect(true);set(payload);
    if(path==="orders"){
      track(payload.confirmed);update({});rename("");token.current="";navigate(2);
    }
   }catch{if(id===seq.current){connect(false);fail("Sin conexión. Actualiza los pedidos antes de volver a confirmar.")}}
   finally{if(body){writing.current=false;wait(false)}}
 }
 useEffect(()=>{void request();const timer=setInterval(()=>{if(!document.hidden)void request()},5000);return()=>clearInterval(timer)},[]);
 function send(){
   if(!valid||!name.trim()||busy||!online)return;
   if(!token.current)token.current=crypto.randomUUID();
   void request("orders",{customer:name.trim(),items:rows.map(p=>({id:p.id,qty:cart[p.id]})),token:token.current});
 }
 function orderRow(o:Order){
   const s=states.indexOf(o.status);
   return <article className="receipt" key={o.id}>
     <div className="between"><strong>Pedido #{o.id}</strong><span className={"state s"+s}>{o.status}</span></div>
     <h3>{o.customer}</h3><div className="muted time"><Clock3/>{o.created.slice(0,10).split("-").reverse().join("/")} · {o.created.slice(11,16)}</div>
     <ul>{o.items.map(i=><li className="between" key={i.id}><span>{i.qty} × {i.name}</span><b>{money(i.price*i.qty)}</b></li>)}</ul>
     <div className="between"><span>Total</span><strong>{money(o.total)}</strong></div>
     {tab===1&&s<2&&<button className="cta" disabled={!online||busy} onClick={()=>request("advance",{id:o.id,status:o.status})}>{s===0?"Empezar preparación":"Marcar entregado"}<ArrowRight/></button>}
   </article>
 }
 const notice=error&&<div className="warning" role="alert">{error}</div>;
 return <>
 <header><div className="wrap top">
   <button className="brand" onClick={()=>navigate(0)}><i><Zap fill="white"/></i>Food<span>Express</span></button>
   <nav>{tabs.map((t,i)=>{const Icon=navIcons[i];return <button key={t} aria-label={t} aria-current={tab===i?"page":undefined} onClick={()=>navigate(i)}><Icon/>{t}{i===1&&live.length>0&&<small>{live.length}</small>}</button>})}</nav>
   <button aria-label={"Carrito "+count} className="cartButton" onClick={()=>{go(0);show(window.innerWidth<=940);window.scrollTo(0,0)}}><ShoppingBag/>Carrito <b>{count}</b></button>
 </div></header>
 <main className="wrap">
   <div className="between location"><span><MapPin/> Cafetería universitaria</span><button disabled={busy} onClick={()=>request()}><RefreshCw/>Actualizar</button></div>
   {!drawer&&notice}
   {tab===0?<div className="layout">
   <section>
     <h1>¿Qué se te <em>antoja?</em></h1>
     <div className="search"><Search/><input type="search" aria-label="Buscar productos" placeholder="Busca tu plato o bebida favorita" value={query} onChange={e=>find(e.target.value)}/></div>
     <div className="filters">{filters.map((t,i)=>{const Icon=icons[i];return <button key={t} aria-pressed={cat===i} onClick={()=>pick(i)}><Icon/>{t}</button>})}</div>
     <div className="gridMenu">{items.map(p=>{
      const n=cart[p.id]||0;
      return <article key={p.id} className="food">
        <img src={photo(p.id)} alt={p.name}/>
        {!p.stock&&<span className="out">Agotado</span>}
        <div className="info"><h3>{p.name}</h3><p className="muted">{p.description}</p>
        <div className="between"><strong>{money(p.price)}</strong>
        <button className="add" aria-label={"Agregar "+p.name} disabled={busy||!online||n>=p.stock} onClick={()=>edit(p,1)}>{n>0&&n}<Plus/></button></div></div>
      </article>})}</div>
     {!items.length&&<p className="blank">{products.length?"No hay productos para esta búsqueda.":online?"Sin productos":"Consultando el menú…"}</p>}
   </section>
   {drawer&&<button className="veil" aria-label="Cerrar fondo" onClick={()=>show(false)}/>}
   <section className={"basket "+(drawer?"opened":"")}>
     <div className="between"><h2><ShoppingBag/>Tu pedido</h2><button className="close" aria-label="Cerrar carrito" onClick={()=>show(false)}><X/></button><span className="units">{count} {count===1?"unidad":"unidades"}</span></div>
     {!count?<div className="empty"><div><ShoppingBag/><Plus/></div><b>Tu carrito está vacío</b><p>Agrega algo del menú para comenzar.</p></div>:
     rows.map(p=><div className="row" key={p.id}><img src={photo(p.id)} alt=""/><div><b>{p.name}</b><div className="counter">
       <button aria-label={"Restar "+p.name} disabled={busy} onClick={()=>edit(p,-1)}><Minus/></button>{cart[p.id]}
       <button aria-label={"Sumar "+p.name} disabled={busy||cart[p.id]>=p.stock} onClick={()=>edit(p,1)}><Plus/></button>
       <button aria-label={"Eliminar "+p.name} disabled={busy} onClick={()=>edit(p,-cart[p.id])}><Trash2/></button>
       </div></div><b>{money(cart[p.id]*p.price)}</b></div>)}
     {!valid&&count>0&&<p className="warning">El stock cambió. Reduce la cantidad o elimina el producto.</p>}
     {count>0&&<label>Nombre del cliente<input maxLength={40} disabled={busy} value={name} placeholder="Usa un alias de prueba" onChange={e=>{token.current="";rename(e.target.value)}}/></label>}
     {drawer&&notice}
     <div className="between total">Total <strong>{money(sum)}</strong></div>
     <button disabled={!valid||!name.trim()||busy||!online} onClick={send} className="cta">Confirmar pedido<ArrowRight/></button>
   </section></div>:<>
   <h1>{["","Cola de cocina","Historial de pedidos","Ventas del día"][tab]}</h1>
   {tab===2&&last>0&&<p className="confirmed"><Check/>Pedido #{last} registrado</p>}
   {tab===2&&<div className="search"><Search/><input aria-label="Buscar pedido" placeholder="Buscar por número o nombre" value={history} onChange={e=>search(e.target.value)}/></div>}
   {tab===3&&<><p className="muted">{today.split("-").reverse().join("/")} · Hora de Lima</p><div className="metrics">
   {[["Ventas de hoy",money(sales)],["Pedidos entregados",sold.length],["Ticket promedio",money(sold.length?Math.round(sales/sold.length):0)]].map(([t,n])=><section key={t}>{t}<strong>{n}</strong></section>)}</div></>}
   <div className="orders">{(tab===1?live:tab===2?orders.filter(o=>match("#"+o.id+" "+o.customer,history)):sold).map(orderRow)}</div>
   <div className="blank"><ReceiptText/>No hay pedidos para mostrar.</div></>}
   <AndroidDownload/>
   <footer>FoodExpress · Demo universitaria · Usa solo datos ficticios</footer>
 </main>
 </>
}
createRoot(document.getElementById("root")!).render(<App/>);
