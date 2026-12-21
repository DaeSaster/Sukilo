package com.sukilo.pos

import org.junit.Assert.*
import org.junit.Test

class AmountsTest {
    @Test fun exactCentavos() {
        assertEquals(10002L, parseMoney("100.02"))
        assertEquals(1L, parseMoney("0.01"))
        assertEquals(1250L, parseMoney("12.5"))
        assertEquals(10000L, parseMoney(" 100 "))
        assertEquals("₱1,500.05", money(150005))
        assertEquals("₱100", money(10000))
        for (value in listOf(1L, 250L, 999999L, 99_999_999_999_999_999L)) {
            assertEquals(value, parseMoney(decimal(value)))
        }
    }

    @Test fun rejectInvalidMoney() {
        listOf("", "0", "0.00", "-1", "+1", ".", "1.", "1.005", "3e1", "1,23", "NaN",
            "12345678901234567890").forEach { assertNull(it, parseMoney(it)) }
    }

    @Test fun wholeGrams() {
        assertEquals(675L, parseGrams("675"))
        assertEquals(99_999L, parseGrams("99999"))
        listOf("", "0", "-1", "0.5", "100000", "+1", "99999999999999999999")
            .forEach { assertNull(it, parseGrams(it)) }
    }

    @Test fun displayFractions() {
        assertEquals(listOf("¼ kg", "½ kg", "¾ kg", "1 kg", "1½ kg", "675 g"),
            listOf(250L, 500L, 750L, 1000L, 1500L, 675L).map(::weight))
    }
}
