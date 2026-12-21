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

    @Test fun kilogramsAreStoredAsWholeGrams() {
        assertEquals(625L, parseKilograms("0.625"))
        assertEquals(625L, parseKilograms(".625"))
        assertEquals(1L, parseKilograms("0.001"))
        assertEquals(1000L, parseKilograms("1"))
        assertEquals(1200L, parseKilograms("1.2"))
        assertEquals(1020L, parseKilograms("1.02"))
        assertEquals(99_999L, parseKilograms(" 99.999 "))
        listOf("", ".", "0", "0.000", "-1", "0.6255", "1.", "100", "+1", "2e1", "0,5", "99999999999999999999")
            .forEach { assertNull(it, parseKilograms(it)) }
    }

    @Test fun customKilogramsQuoteTheSameAmountAsStoredGrams() {
        val item = Product(1, "Sample", 28000)
        val quote = price(item, Mode.WEIGHT, requireNotNull(parseKilograms("0.625")))
        assertEquals(17500L, quote?.amount)
        assertEquals("0.625 kg", weight(requireNotNull(quote).grams))
    }

    @Test fun displayFractions() {
        assertEquals(listOf("¼ kg", "½ kg", "¾ kg", "1 kg", "1½ kg", "0.675 kg", "1.01 kg", "0.001 kg"),
            listOf(250L, 500L, 750L, 1000L, 1500L, 675L, 1010L, 1L).map(::weight))
    }
}
