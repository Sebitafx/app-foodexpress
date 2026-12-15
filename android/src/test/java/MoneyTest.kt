package pe.factory.mobile

import org.junit.Assert.*
import org.junit.Test

class MoneyTest {
    @Test fun amount() {
        assertEquals("S/ 35.00",soles(1500*2+500))
        assertEquals("S/ 6.50",soles(650))
        assertFalse(validQuantity(-1,3))
        assertFalse(validQuantity(2,1))
        assertFalse(validQuantity(1,0))
        assertTrue(validQuantity(1,1))
    }
}
