package com.sukilo.pos

import java.util.Locale

private val pesoPattern = Regex("[0-9]{1,15}(?:[.][0-9]{1,2})?")
private val gramsPattern = Regex("[0-9]{1,5}")

fun parseMoney(text: String): Long? {
    val value = text.trim()
    if (!pesoPattern.matches(value)) return null
    val whole = value.substringBefore('.').toLong()
    val fraction = value.substringAfter('.', "").padEnd(2, '0').toLong()
    return (whole * 100L + fraction).takeIf { it > 0 }
}

fun parseGrams(text: String): Long? {
    val value = text.trim()
    return value.takeIf(gramsPattern::matches)?.toLong()?.takeIf { it in 1..99_999L }
}

fun decimal(cents: Long): String {
    val fraction = cents % 100
    return if (fraction == 0L) (cents / 100).toString()
    else "${cents / 100}.${fraction.toString().padStart(2, '0')}"
}

fun money(cents: Long): String {
    if (cents < 0) return "−" + money(Math.negateExact(cents))
    val pesos = String.format(Locale.US, "%,d", cents / 100)
    return "₱" + pesos + if (cents % 100 == 0L) "" else "." + decimal(cents).substringAfter('.')
}

fun weight(grams: Long): String {
    if (grams <= 0 || grams % 250 != 0L) return "$grams g"
    val kilos = if (grams >= 1000) (grams / 1000).toString() else ""
    val fraction = when (grams % 1000) {
        250L -> "¼"
        500L -> "½"
        750L -> "¾"
        else -> ""
    }
    return "$kilos$fraction kg"
}
