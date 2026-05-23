package com.neopulsar.pic2pdf.core.model

enum class ImagesPerPage(val count: Int, val cols: Int, val rows: Int) {
    ONE(1, 1, 1),
    TWO(2, 1, 2),
    FOUR(4, 2, 2),
    SIX(6, 2, 3)
}
