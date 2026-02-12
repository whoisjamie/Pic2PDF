package com.neopulsar.pic2pdf.core.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CreditCalculatorTest {

    @Test
    fun `calculateRemainingCredits should subtract cost`() {
        val current = 10
        val cost = 1
        val remaining = CreditCalculator.calculateRemainingCredits(current, cost)
        assertEquals(9, remaining)
    }

    @Test
    fun `calculateRemainingCredits should not subtract if insufficient funds`() {
        val current = 0
        val cost = 1
        val remaining = CreditCalculator.calculateRemainingCredits(current, cost)
        assertEquals(0, remaining)
    }

    @Test
    fun `canCreatePdf should return true if credits sufficient`() {
        assertTrue(CreditCalculator.canCreatePdf(1))
    }

    @Test
    fun `canCreatePdf should return false if credits insufficient`() {
        assertFalse(CreditCalculator.canCreatePdf(0))
    }
}
