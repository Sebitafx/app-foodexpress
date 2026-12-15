package pe.factory.mobile

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.text.Normalizer

private val images = listOf(R.drawable.food1, R.drawable.food2, R.drawable.food3, R.drawable.food4, R.drawable.food5, R.drawable.food6, R.drawable.food7, R.drawable.food8, R.drawable.food9, R.drawable.food10, R.drawable.food11, R.drawable.food12, R.drawable.food13, R.drawable.food14, R.drawable.food15)
private val orange=Color(0xFFB43900)
private val dark=Color(0xFF24201D)
private val filters=listOf("🍽 Todo","🍔 Hamburguesas","🍕 Pizzas","🥤 Bebidas","🍩 Postres")
private fun JSONArray.rows()=List(length()) { getJSONObject(it) }
private fun norm(s:String)=Normalizer.normalize(s.trim().lowercase(),Normalizer.Form.NFD).replace(Regex("\\p{M}+"),"")

fun validateSnapshot(json: JSONObject) {
    json.getInt("sales")
    json.getString("today")
    json.getJSONArray("products").rows().forEach {
        require(it.getInt("id") in 1..images.size)
        it.getString("name")
        it.getInt("stock")
        it.getInt("price")
    }
    json.getJSONArray("orders").rows().forEach {
        it.getString("status")
        it.getJSONArray("items")
    }
}

@Composable
private fun Tile(content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth(), shape=RoundedCornerShape(18.dp),
        colors=CardDefaults.cardColors(containerColor=Color.White)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement=Arrangement.spacedBy(6.dp), content=content)
    }
}

@Composable
private fun Heading(title:String) {
    Text(title,fontWeight=FontWeight.ExtraBold,fontSize=21.sp,color=dark)
}

@Composable
fun AppScreen(state: JSONObject, store: Store) {
    val products=state.getJSONArray("products").rows()
    val orders=state.getJSONArray("orders").rows()
    val today=state.getString("today")
    val sales=state.getInt("sales")
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var category by rememberSaveable { mutableIntStateOf(0) }
    var search by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    var cart by remember { mutableStateOf(mapOf<Int,Int>()) }
    var token by remember { mutableStateOf(UUID.randomUUID().toString()) }
    val canWrite=canEdit(store.online,store.busy)
    val focus=LocalFocusManager.current
    val selected=products.filter { cart.containsKey(it.getInt("id")) }
    val total=selected.sumOf { it.getInt("price")*cart.getValue(it.getInt("id")) }
    val valid=selected.isNotEmpty() && selected.all {
        validQuantity(cart.getValue(it.getInt("id")),it.getInt("stock"))
    }
    fun setQty(id:Int,n:Int) {
        cart=if(n<=0) cart-id else cart+(id to n)
        token=UUID.randomUUID().toString()
    }
    val labels=listOf("Menú","Carrito "+cart.values.sum(),"Historial","Cocina","Ventas")
    Row(Modifier.fillMaxWidth().padding(vertical=10.dp),horizontalArrangement=Arrangement.SpaceBetween) {
        labels.forEachIndexed { i,label ->
            Text(label, modifier=Modifier.clip(RoundedCornerShape(13.dp))
                .background(if(i==tab)dark else Color.Transparent)
                .testTag("tab$i").clickable { focus.clearFocus(); tab=i }
                .padding(horizontal=5.dp,vertical=10.dp),fontWeight=FontWeight.SemiBold,
                color=if(i==tab)Color.White else dark,fontSize=12.sp,maxLines=1)
        }
    }
    key(tab) {
        val scroll=rememberScrollState()
        Column(Modifier.fillMaxSize().verticalScroll(scroll),
            verticalArrangement=Arrangement.spacedBy(10.dp)) {
            when(tab) {
                0 -> {
                    Heading("¿Qué se te antoja?")
                    OutlinedTextField(search,{search=it},label={Text("Buscar productos")},
                        modifier=Modifier.fillMaxWidth().testTag("search"),singleLine=true,
                        shape=RoundedCornerShape(16.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                        filters.forEachIndexed { i,label ->
                            FilterChip(selected=category==i,onClick={category=i},label={Text(label)})
                        }
                    }
                    val visible=products.filter {
                        (category==0 || it.getString("category")==filters[category].substringAfter(" ")) &&
                            norm(it.getString("name")+" "+it.getString("description")).contains(norm(search))
                    }
                    if(visible.isEmpty())Text("Sin resultados")
                    visible.forEach { p ->
                        val id=p.getInt("id")
                        val qty=cart[id]?:0
                        val stock=p.getInt("stock")
                        Tile {
                            Row(verticalAlignment=Alignment.CenterVertically) {
                                Image(painterResource(images[id-1]),p.getString("name"),
                                    Modifier.size(100.dp).clip(RoundedCornerShape(14.dp)),contentScale=ContentScale.Crop)
                                Column(Modifier.padding(start=12.dp).weight(1f)) {
                                    Text(p.getString("name"),fontWeight=FontWeight.Bold)
                                    Text(p.getString("description"),fontSize=12.sp,lineHeight=16.sp)
                                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
                                        horizontalArrangement=Arrangement.SpaceBetween) {
                                        Text(soles(p.getInt("price")),fontWeight=FontWeight.Bold,color=orange)
                                        if(stock==0)Text("Agotado",fontSize=12.sp)
                                        else Button({focus.clearFocus();setQty(id,qty+1)},enabled=canWrite && qty<stock,
                                            modifier=Modifier.testTag("add$id"),contentPadding=PaddingValues(horizontal=12.dp)){
                                            Text(if(qty==0)"+" else "$qty +")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    Heading("Tu pedido")
                    if(selected.isEmpty())Text("Agrega productos desde el menú.")
                    selected.forEach { p ->
                        val id=p.getInt("id")
                        val qty=cart.getValue(id)
                        Tile {
                            Text(p.getString("name")+" · "+soles(p.getInt("price")*qty),fontWeight=FontWeight.Bold)
                            Row(verticalAlignment=Alignment.CenterVertically){
                                TextButton({setQty(id,qty-1)},enabled=!store.busy){Text("−")}
                                Text("$qty")
                                TextButton({setQty(id,qty+1)},enabled=canWrite && qty<p.getInt("stock")){Text("+")}
                                TextButton({setQty(id,0)},enabled=!store.busy){Text("Eliminar")}
                            }
                        }
                    }
                    if(!valid && selected.isNotEmpty())Text("Stock insuficiente. Revisa las cantidades.",color=orange)
                    OutlinedTextField(name,{name=it.take(40);token=UUID.randomUUID().toString()},
                        enabled=!store.busy,label={Text("Nombre del cliente")},singleLine=true,
                        modifier=Modifier.fillMaxWidth().testTag("name"),
                        keyboardOptions=KeyboardOptions(imeAction=ImeAction.Done),
                        keyboardActions=KeyboardActions(onDone={focus.clearFocus()}))
                    Heading("Total  "+soles(total))
                    Button({
                        focus.clearFocus()
                        val lines=JSONArray()
                        cart.forEach { (id,qty)->lines.put(JSONObject().put("id",id).put("qty",qty)) }
                        store.sync("orders",JSONObject().put("items",lines).put("customer",name.trim()).put("token",token)){
                            name="";cart=emptyMap();token=UUID.randomUUID().toString()
                            filter="";search="";category=0;tab=2
                        }
                    },enabled=valid && name.isNotBlank() && canWrite,modifier=Modifier.fillMaxWidth().testTag("send")){
                        Text("Confirmar pedido")
                    }
                    Text("Demo universitaria · Usa solo alias ficticios",fontSize=12.sp)
                }
                else -> {
                    val shown=orders.filter {
                        when(tab){
                            2->norm("#"+it.getInt("id")+" "+it.getString("customer")).contains(norm(filter))
                            3->it.getString("status")!="Entregado"
                            else->it.optString("delivered").startsWith(today)
                        }
                    }
                    Heading(when(tab){2->"Historial de pedidos";3->"Cola de cocina";else->"Ventas del día"})
                    if(tab==2)OutlinedTextField(filter,{filter=it},singleLine=true,
                        modifier=Modifier.fillMaxWidth(),label={Text("Buscar por número o nombre")})
                    if(tab==4)Tile {
                        Text("$today · Hora de Lima")
                        Heading(soles(sales))
                        Text("Pedidos entregados · "+shown.size)
                        Text("Ticket promedio · "+soles(if(shown.isEmpty())0 else (sales+shown.size/2)/shown.size))
                    }
                    if(shown.isEmpty())Text(if(tab==3)"Sin pedidos activos" else "Sin pedidos")
                    shown.forEach { order ->
                        val status=order.getString("status")
                        val id=order.getInt("id")
                        Tile {
                            Text("Pedido #$id · "+order.getString("customer"),fontWeight=FontWeight.Bold)
                            Text(status,color=when(status){
                                "Pendiente"->Color(0xFF986211)
                                "En preparación"->Color(0xFF1852AC)
                                else->Color(0xFF087142)
                            },fontWeight=FontWeight.SemiBold)
                            Text(order.getString("created").take(16).replace("T"," "),fontSize=12.sp)
                            order.getJSONArray("items").rows().forEach {
                                Text(it.getInt("qty").toString()+" × "+it.getString("name"))
                            }
                            Text("Total  "+soles(order.getInt("total")),fontWeight=FontWeight.Bold)
                            if(tab==3)Button({
                                store.sync("advance",JSONObject().put("id",id).put("status",status))
                            },modifier=Modifier.testTag("advance$id"),enabled=canWrite){
                                Text(if(status=="Pendiente")"Empezar preparación" else "Marcar entregado")
                            }
                        }
                    }
                }
            }
        }
    }
}
