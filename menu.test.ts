import {expect,test} from "vitest";
import {money,basket,change,match} from "./menu";
const p={id:1,name:"Clásica",description:"",category:"Hamburguesas",price:1500,stock:2};
test("el pedido del campus",()=>{
 const products=[p,{...p,id:9,price:500}];
 expect(money(basket(products,{1:2,9:1}).sum)).toBe("S/ 35.00");
 expect(basket(products,{1:3}).valid).toBe(false);
 expect(basket(products,{}).valid).toBe(false);
 expect(change({1:2},p,1)).toEqual({1:2});
 expect(change({1:1},p,-1)).toEqual({});
 expect(change({}, {...p,stock:0},1)).toEqual({});
 expect(match("Clásica de la casa"," clasica")).toBe(true);
});
