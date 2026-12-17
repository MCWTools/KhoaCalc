package com.khoa.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class ExpressionEngineTest {
    @Test fun precedence() {
        assertEquals(BigDecimal("14"), ExpressionEngine().evaluate("2+3*4"))
    }
    @Test fun parentheses() {
        assertEquals(BigDecimal("20"), ExpressionEngine().evaluate("(2+3)*4"))
    }
    @Test fun power() {
        assertEquals(BigDecimal("256"), ExpressionEngine().evaluate("2^8"))
    }
    @Test fun variableAndAns() {
        val engine = ExpressionEngine(mapOf("A" to BigDecimal("25")), BigDecimal("7"))
        assertEquals(BigDecimal("57"), engine.evaluate("A*2+Ans"))
    }
    @Test fun cosineUsesArbitraryPrecisionPath() {
        val value = ExpressionEngine(precisionDigits = 70, angleMode = "DEG").evaluate("cos(60)")
        assertTrue(value.subtract(BigDecimal("0.5")).abs() < BigDecimal("1e-65"))
    }
    @Test fun logarithmUsesArbitraryPrecisionPath() {
        val value = ExpressionEngine(precisionDigits = 70).evaluate("ln(e)")
        assertTrue(value.subtract(BigDecimal.ONE).abs() < BigDecimal("1e-65"))
    }
    @Test fun degreeModeIsActuallyApplied() {
        val value = ExpressionEngine(precisionDigits = 60, angleMode = "DEG").evaluate("sin(30)")
        assertTrue(value.subtract(BigDecimal("0.5")).abs() < BigDecimal("1e-55"))
    }
    @Test fun radianModeIsApplied() {
        val value = ExpressionEngine(precisionDigits = 60, angleMode = "RAD").evaluate("sin(pi/2)")
        assertTrue(value.subtract(BigDecimal.ONE).abs() < BigDecimal("1e-55"))
    }
}
