package com.neopulsar.pic2pdf.core.model

// These enums now live in the core model layer, so any feature can use them.
enum class PageSize {
    A4,
    LETTER
}

enum class ScaleMode {
    FIT,
    STRETCH,
    CROP
}

enum class PageOrientation {
    PORTRAIT,
    LANDSCAPE
}

enum class PdfMargin {
    NONE,
    SMALL,
    STANDARD
}
