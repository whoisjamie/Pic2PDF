package com.neopulsar.pic2pdf.core.utils

object CreditCalculator {
    fun calculateRemainingCredits(current: Int, cost: Int = 1): Int {
        if (current < cost)
                return current // Or throw exception, but for now just return current (transaction
        // failed)
        return current - cost
    }

    fun canCreatePdf(current: Int, cost: Int = 1): Boolean {
        return current >= cost
    }
}
