package pe.factory.mobile

import androidx.compose.ui.test.*
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*
import org.json.JSONObject

class OrderTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private fun await(text: String) {
        ui.waitUntil(30000) { ui.onAllNodesWithText(text,substring = true).fetchSemanticsNodes().isNotEmpty() }
    }
    private fun tap(tag: String) {
        ui.waitUntil(15000) { ui.onAllNodes(hasTestTag(tag) and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        val control = ui.onNodeWithTag(tag).performScrollTo().assertIsEnabled()
        if (tag == "send") {
            // El teclado virtual altera las coordenadas durante la animación de cierre.
            control.assertHasClickAction().performSemanticsAction(SemanticsActions.OnClick)
        } else {
            control.performClick()
        }
    }
    private fun tab(n: Int) { ui.onNodeWithTag("tab$n").performClick() }
    @Test fun orderAcrossClients() {
        await("En línea")
        tab(1)
        ui.onNodeWithTag("send").assertIsNotEnabled()
        tab(0)
        tap("add1")
        tap("add1")
        ui.onNodeWithTag("search").performTextInput("Gaseosa")
        tap("add9")
        tab(1)
        await("S/ 35.00")
        ui.onNodeWithTag("name").performTextInput("Luna")
        ui.onNodeWithTag("name").assertTextContains("Luna").performImeAction()
        ui.waitForIdle()
        tap("send")
        ui.waitUntil(30000) {
            ui.onAllNodesWithText("Pedido #1",substring=true).fetchSemanticsNodes().isNotEmpty() ||
            ui.onAllNodesWithText("Resultado incierto",substring=true).fetchSemanticsNodes().isNotEmpty()
        }
        ui.onNodeWithText("Pedido #1",substring=true).assertExists()
        val db=LocalDb.open(ui.activity.applicationContext)
        assertTrue(db.snapshots().read()!!.body.contains("Luna"))
        db.close()
        val limit=System.currentTimeMillis()+60000
        do {
            val state = JSONObject(Api.sync(null,null).body)
            val order = state.getJSONArray("orders").getJSONObject(0)
            assertEquals(3500,order.getInt("total"))
            if(order.getString("status")=="En preparación") break
            Thread.sleep(1000)
        } while(System.currentTimeMillis()<limit)
        ui.waitUntil(15000) { ui.onAllNodes(hasText("Actualizar") and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText("Actualizar").performClick()
        await("En preparación")
        tab(3)
        tap("advance1")
        await("Sin pedidos activos")
        tab(4)
        await("S/ 35.00")
        val local=Api.debugBase
        try {
            Api.debugBase="http://127.0.0.1:1"
            ui.waitUntil(15000) { ui.onAllNodes(hasText("Actualizar") and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
            ui.onNodeWithText("Actualizar").performClick()
            await("Solo lectura")
            await("S/ 35.00")
        } finally {
            Api.debugBase=local
        }
        ui.waitUntil(15000) { ui.onAllNodes(hasText("Actualizar") and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText("Actualizar").performClick()
        await("En línea")
    }
}
