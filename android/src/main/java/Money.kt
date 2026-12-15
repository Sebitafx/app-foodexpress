package pe.factory.mobile

fun soles(cents:Int)="S/ "+(cents/100)+"."+(cents%100).toString().padStart(2,'0')
fun validQuantity(qty:Int,stock:Int)= qty in 1..stock
