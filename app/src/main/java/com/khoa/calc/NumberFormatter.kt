package com.khoa.calc

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

enum class NumberFormatMode { NORMAL, SUFFIX, SCIENTIFIC, ENGINEERING, AUTOMATIC }

object NumberFormatter {
    fun format(value: BigDecimal, mode: NumberFormatMode, digits: Int = 10): String {
        if (value.compareTo(BigDecimal.ZERO) == 0) return "0"
        val n = value.toDouble()
        val abs = kotlin.math.abs(n)
        val chosen = if (mode == NumberFormatMode.AUTOMATIC)
            if (abs >= 1000 || abs < 0.001) NumberFormatMode.SCIENTIFIC else NumberFormatMode.NORMAL else mode
        return when (chosen) {
            NumberFormatMode.NORMAL -> value.round(digits).stripTrailingZeros().toPlainString()
            NumberFormatMode.SUFFIX -> suffix(value, digits)
            NumberFormatMode.SCIENTIFIC -> scientific(n, digits, 0)
            NumberFormatMode.ENGINEERING -> scientific(n, digits, 3)
            NumberFormatMode.AUTOMATIC -> error("unreachable")
        }
    }
    private fun suffix(v: BigDecimal, digits: Int): String {
        val units = listOf("", "K", "M", "B", "T", "Qa")
        var index = 0; var n = v.toDouble()
        while (kotlin.math.abs(n) >= 1000 && index < units.lastIndex) { n /= 1000; index++ }
        return "${n.toBigDecimal().round(digits).stripTrailingZeros().toPlainString()}${units[index]}"
    }
    private fun scientific(n: Double, digits: Int, engineering: Int): String {
        val exponent = if (n == 0.0) 0 else floor(log10(kotlin.math.abs(n))).toInt()
        val adjusted = if (engineering == 0) exponent else floor(exponent / 3.0).toInt() * 3
        val mantissa = n / 10.0.pow(adjusted)
        return "${mantissa.toBigDecimal().round(digits).stripTrailingZeros().toPlainString()} × 10^$adjusted"
    }
    private fun BigDecimal.round(digits: Int) = round(java.math.MathContext(digits.coerceIn(1, 50), RoundingMode.HALF_UP))
}
