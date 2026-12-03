package com.fingrad.app.domain

import kotlin.math.abs
import kotlin.math.roundToLong

/** Supported currencies. Amounts are stored in minor units (1/100 of the main unit). */
enum class Currency(
    val code: String,
    val symbol: String,
    val title: String,
    val prefix: Boolean = false,
) {
    UZS("UZS", "сум", "Узбекский сум"),
    RUB("RUB", "₽", "Российский рубль"),
    KZT("KZT", "₸", "Казахстанский тенге"),
    USD("USD", "$", "Доллар США", prefix = true),
    EUR("EUR", "€", "Евро"),
    UAH("UAH", "₴", "Украинская гривна"),
    BYN("BYN", "Br", "Белорусский рубль"),
    KGS("KGS", "сом", "Киргизский сом"),
    TJS("TJS", "смн", "Таджикский сомони"),
    AZN("AZN", "₼", "Азербайджанский манат"),
    GEL("GEL", "₾", "Грузинский лари"),
    TRY("TRY", "₺", "Турецкая лира");

    companion object {
        fun of(code: String?): Currency = entries.firstOrNull { it.code == code } ?: UZS
    }
}

object Money {
    private const val NBSP = ' '

    fun groupDigits(value: Long): String {
        val s = abs(value).toString()
        val sb = StringBuilder(s.length + s.length / 3)
        s.forEachIndexed { i, ch ->
            if (i > 0 && (s.length - i) % 3 == 0) sb.append(NBSP)
            sb.append(ch)
        }
        return sb.toString()
    }

    /** Full amount, e.g. "1 250 000 сум", "−$12,50". */
    fun format(minor: Long, currency: Currency, showPlus: Boolean = false): String {
        val sign = when {
            minor < 0 -> "−"
            showPlus && minor > 0 -> "+"
            else -> ""
        }
        val absMinor = abs(minor)
        // Kopecks are noise on big amounts (and on computed values like daily limits): round them away.
        val rounded = absMinor >= 1_000_000
        val whole = if (rounded) (absMinor + 50) / 100 else absMinor / 100
        val frac = if (rounded) 0 else absMinor % 100
        val number = buildString {
            append(groupDigits(whole))
            if (frac != 0L) append(',').append(frac.toString().padStart(2, '0'))
        }
        return if (currency.prefix) "$sign${currency.symbol}$number" else "$sign$number$NBSP${currency.symbol}"
    }

    /** Amount without currency symbol. */
    fun plain(minor: Long): String {
        val absMinor = abs(minor)
        val frac = absMinor % 100
        val base = groupDigits(absMinor / 100) + if (frac != 0L) "," + frac.toString().padStart(2, '0') else ""
        return if (minor < 0) "−$base" else base
    }

    /** Short amount for charts: "1,2 млн", "350 тыс". */
    fun compact(minor: Long, currency: Currency? = null): String {
        val v = abs(minor) / 100.0
        val sign = if (minor < 0) "−" else ""
        val body = when {
            v >= 1_000_000_000 -> one(v / 1_000_000_000) + " млрд"
            v >= 1_000_000 -> one(v / 1_000_000) + " млн"
            v >= 10_000 -> groupDigits((v / 1000).roundToLong()) + " тыс"
            else -> groupDigits(v.roundToLong())
        }
        return when {
            currency == null -> sign + body
            currency.prefix -> sign + currency.symbol + body
            else -> "$sign$body$NBSP${currency.symbol}"
        }
    }

    private fun one(v: Double): String {
        val r = (v * 10).roundToLong()
        return if (r % 10 == 0L) (r / 10).toString() else "${r / 10},${r % 10}"
    }

    /** Parses user input such as "12 500,5" or "12500.50" into minor units. Returns null when empty/invalid. */
    fun parse(input: String): Long? {
        val cleaned = input.replace(NBSP.toString(), "").replace(" ", "").replace(',', '.')
        if (cleaned.isEmpty() || cleaned == ".") return null
        val parts = cleaned.split('.')
        if (parts.size > 2) return null
        val whole = parts[0].ifEmpty { "0" }.toLongOrNull() ?: return null
        val fracStr = parts.getOrNull(1)?.take(2)?.padEnd(2, '0') ?: "00"
        val frac = fracStr.toLongOrNull() ?: return null
        return whole * 100 + frac
    }

    /** Converts minor units back to an editable string ("12500,5"). */
    fun toInput(minor: Long): String {
        if (minor == 0L) return ""
        val whole = abs(minor) / 100
        val frac = abs(minor) % 100
        return if (frac == 0L) whole.toString() else "$whole," + frac.toString().padStart(2, '0').trimEnd('0')
    }

    fun percent(part: Long, total: Long): Int =
        if (total <= 0) 0 else ((part.toDouble() / total) * 100).roundToLong().toInt()

    fun usd(value: Double): String {
        val cents = (value * 100).roundToLong()
        return format(cents, Currency.USD)
    }

    fun cryptoAmount(value: Double): String {
        val s = when {
            value == 0.0 -> "0"
            abs(value) >= 1000 -> String.format(java.util.Locale.US, "%,.2f", value).replace(",", " ")
            abs(value) >= 1 -> String.format(java.util.Locale.US, "%.4f", value)
            else -> String.format(java.util.Locale.US, "%.6f", value)
        }
        val trimmed = if (s.contains('.')) s.trimEnd('0').trimEnd('.') else s
        return trimmed.replace('.', ',')
    }
}
