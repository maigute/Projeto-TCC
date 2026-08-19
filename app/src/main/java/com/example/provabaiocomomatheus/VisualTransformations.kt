package com.example.provabaiocomomatheus

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

class PhoneVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text
        var out = ""
        for (i in digits.indices) {
            if (i == 0) out += "("
            out += digits[i]
            if (i == 1) out += ") "
            if (i == 6) out += "-"
        }

        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                if (offset <= 0) return 0
                if (offset <= 2) return offset + 1
                if (offset <= 7) return offset + 3
                if (offset <= 11) return offset + 4
                return out.length
            }

            override fun transformedToOriginal(offset: Int): Int {
                if (offset <= 1) return 0
                if (offset <= 4) return (offset - 1).coerceAtMost(digits.length)
                if (offset <= 10) return (offset - 3).coerceAtMost(digits.length)
                return (offset - 4).coerceAtMost(digits.length)
            }
        }
        return TransformedText(AnnotatedString(out), mapping)
    }
}

class DateVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text
        var out = ""
        for (i in digits.indices) {
            out += digits[i]
            if (i == 1 || i == 3) out += "/"
        }

        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                if (offset <= 2) return offset
                if (offset <= 4) return offset + 1
                if (offset <= 8) return offset + 2
                return out.length
            }

            override fun transformedToOriginal(offset: Int): Int {
                if (offset <= 2) return offset
                if (offset <= 5) return (offset - 1).coerceAtMost(digits.length)
                return (offset - 2).coerceAtMost(digits.length)
            }
        }
        return TransformedText(AnnotatedString(out), mapping)
    }
}
