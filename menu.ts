export type Product={id:number;name:string;category:string;description:string;stock:number;price:number};
export type Order={id:number;customer:string;status:string;items:{id:number;name:string;qty:number;price:number}[];total:number;created:string;delivered:string|null};
export type State={products:Product[];orders:Order[];today:string;sales:number;confirmed?:number};
export type Cart=Record<number,number>;
export const money=(cents:number)=>"S/ "+(cents/100).toFixed(2);
const clean=(s:string)=>s.normalize("NFD").replace(/[\u0300-\u036f]/g,"").toLowerCase().trim();
export const match=(s:string,q:string)=>clean(s).includes(clean(q));
export function change(cart:Cart,p:Product,delta:number){
 const next={...cart};
 const qty=(cart[p.id]||0)+delta;
 if(qty<=0)delete next[p.id];
 else if(delta<0||qty<=p.stock)next[p.id]=qty;
 return next;
}
export function basket(products:Product[],cart:Cart){
 const rows=products.filter(p=>cart[p.id]>0);
 const count=rows.reduce((n,p)=>n+cart[p.id],0);
 const sum=rows.reduce((n,p)=>n+cart[p.id]*p.price,0);
 return {rows,count,sum,valid:count>0&&rows.every(p=>cart[p.id]<=p.stock)};
}
