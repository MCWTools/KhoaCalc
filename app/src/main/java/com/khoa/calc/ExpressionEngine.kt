package com.khoa.calc

import org.apfloat.Apfloat
import org.apfloat.ApfloatMath
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Arbitrary-precision expression evaluator.
 *
 * Apfloat is used for the actual calculations, including transcendental functions.
 * BigDecimal alone does not provide sin/cos/log; converting those operations to Double
 * would silently cap their accuracy at roughly 15-16 significant decimal digits.
 */
class ExpressionEngine(
    private val variables: Map<String, BigDecimal> = emptyMap(),
    private val ans: BigDecimal = BigDecimal.ZERO,
    precisionDigits: Long = 80,
    private val angleMode: String = "DEG"
) {
    private val precision = precisionDigits.coerceIn(16L, 100_000L)
    private val zero = Apfloat("0", precision)
    private val one = Apfloat("1", precision)
    private lateinit var tokens: List<Token>
    private var index = 0

    fun evaluate(input: String): BigDecimal {
        tokens = Lexer(input).scan()
        index = 0
        val value = expression()
        if (peek().kind != Kind.END) fail("Unexpected token '${peek().text}'")
        val result = BigDecimal(value.toString()).stripTrailingZeros()
        return if (result.scale() < 0) result.setScale(0) else result
    }

    private fun expression(): Apfloat {
        var v = term()
        while (true) v = when {
            take("+") -> v.add(term())
            take("-") -> v.subtract(term())
            else -> return v
        }
    }

    private fun term(): Apfloat {
        var v = power()
        while (true) v = when {
            take("*") || take("×") -> v.multiply(power())
            take("/") || take("÷") -> {
                val d = power()
                if (d.compareTo(zero) == 0) fail("Division by zero")
                v.divide(d)
            }
            take("%") -> {
                val d = power()
                if (d.compareTo(zero) == 0) fail("Remainder by zero")
                v.mod(d)
            }
            else -> return v
        }
    }

    private fun power(): Apfloat {
        val base = unary()
        return if (take("^")) {
            val exponent = power()
            try {
                val integerExponent = if (ApfloatMath.truncate(exponent).compareTo(exponent) == 0) {
                    try { BigDecimal(exponent.toString()).longValueExact() } catch (_: ArithmeticException) { null }
                } else null
                if (integerExponent != null) ApfloatMath.pow(base, integerExponent)
                else ApfloatMath.pow(base, exponent)
            } catch (_: Exception) {
                fail("Power is outside the supported real-number domain")
            }
        } else base
    }

    private fun unary(): Apfloat {
        if (take("+")) return unary()
        if (take("-")) return unary().negate()
        return primary()
    }

    private fun primary(): Apfloat {
        val t = peek()
        if (take("(")) {
            val v = expression()
            expect(")")
            return v
        }
        if (t.kind == Kind.NUMBER) {
            index++
            return Apfloat(t.text, precision)
        }
        if (t.kind == Kind.IDENT) {
            index++
            return when (t.text.lowercase()) {
                "pi", "π" -> ApfloatMath.pi(precision)
                "e" -> ApfloatMath.exp(one)
                "ans" -> Apfloat(ans.toPlainString(), precision)
                else -> variables[t.text]?.let { Apfloat(it.toPlainString(), precision) }
                    ?: fail("Unknown variable '${t.text}'")
            }
        }
        if (take("√")) return sqrt(unary())
        if (t.kind == Kind.FUNCTION) {
            index++
            expect("(")
            val x = expression()
            expect(")")
            return function(t.text, x)
        }
        fail("Expected a number, variable, or parenthesis")
    }

    private fun function(name: String, x: Apfloat): Apfloat {
        val radians = if (angleMode.uppercase() == "DEG") {
            x.multiply(ApfloatMath.pi(precision)).divide(Apfloat("180", precision))
        } else x

        return try {
            when (name.lowercase()) {
                "sin" -> ApfloatMath.sin(radians)
                "cos" -> ApfloatMath.cos(radians)
                "tan" -> ApfloatMath.tan(radians)
                "asin" -> convertInverseAngle(ApfloatMath.asin(x))
                "acos" -> convertInverseAngle(ApfloatMath.acos(x))
                "atan" -> convertInverseAngle(ApfloatMath.atan(x))
                "sinh" -> ApfloatMath.sinh(x)
                "cosh" -> ApfloatMath.cosh(x)
                "tanh" -> ApfloatMath.tanh(x)
                "log" -> {
                    requirePositive(x, "log")
                    ApfloatMath.log(x).divide(ApfloatMath.log(Apfloat("10", precision)))
                }
                "ln" -> {
                    requirePositive(x, "ln")
                    ApfloatMath.log(x)
                }
                "sqrt" -> sqrt(x)
                else -> fail("Unsupported function '$name'")
            }
        } catch (e: IllegalArgumentException) {
            throw e
        } catch (_: Exception) {
            fail("Function '${name}' is undefined for this input")
        }
    }

    private fun convertInverseAngle(value: Apfloat): Apfloat =
        if (angleMode.uppercase() == "DEG") {
            value.multiply(Apfloat("180", precision)).divide(ApfloatMath.pi(precision))
        } else value

    private fun requirePositive(x: Apfloat, function: String) {
        if (x.compareTo(zero) <= 0) fail("$function is defined only for positive numbers")
    }

    private fun sqrt(x: Apfloat): Apfloat {
        if (x.compareTo(zero) < 0) fail("Square root of a negative real number requires Complex Mode")
        return ApfloatMath.sqrt(x)
    }

    private fun take(s: String): Boolean {
        if (peek().text == s) { index++; return true }
        return false
    }
    private fun expect(s: String) { if (!take(s)) fail("Expected '$s'") }
    private fun peek() = tokens[index]
    private fun fail(message: String): Nothing = throw IllegalArgumentException(message)

    private enum class Kind { NUMBER, IDENT, FUNCTION, SYMBOL, END }
    private data class Token(val text: String, val kind: Kind)

    private class Lexer(private val input: String) {
        private val functions = setOf("sin", "cos", "tan", "asin", "acos", "atan", "sinh", "cosh", "tanh", "log", "ln", "sqrt")
        fun scan(): List<Token> {
            val out = mutableListOf<Token>()
            var i = 0
            while (i < input.length) {
                val c = input[i]
                if (c.isWhitespace()) { i++; continue }
                if (c.isDigit() || c == '.') {
                    val start = i++
                    while (i < input.length && (input[i].isDigit() || input[i] == '.')) i++
                    if (i < input.length && (input[i] == 'e' || input[i] == 'E')) {
                        i++
                        if (i < input.length && (input[i] == '+' || input[i] == '-')) i++
                        val exponentStart = i
                        while (i < input.length && input[i].isDigit()) i++
                        require(i > exponentStart) { "Invalid scientific notation" }
                    }
                    val s = input.substring(start, i)
                    require(s.count { it == '.' } <= 1) { "Invalid number '$s'" }
                    out += Token(s, Kind.NUMBER); continue
                }
                if (c.isLetter()) {
                    val start = i++
                    while (i < input.length && input[i].isLetterOrDigit()) i++
                    val s = input.substring(start, i)
                    out += Token(s, if (s.lowercase() in functions) Kind.FUNCTION else Kind.IDENT)
                    continue
                }
                if (c in "+-*/%^()√×÷") { out += Token(c.toString(), Kind.SYMBOL); i++; continue }
                throw IllegalArgumentException("Unknown character '$c'")
            }
            out += Token("", Kind.END)
            return out
        }
    }
}
