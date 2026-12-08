// Copyright (c) 2026 ProCar. Todos os direitos reservados. Uso sujeito à licença em LICENSE.

package br.com.procar.app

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

/**
 * Digitação da placa: só passa o que cabe em cada posição. O formato é LLL N A NN
 * (3 letras, 1 número, 1 letra ou número, 2 números), que cobre a placa antiga (ABC-1234)
 * e a Mercosul (ABC-1D23). Qualquer outra tecla é ignorada; o hífen é só da máscara.
 */
fun filterPlateInput(input: String): String {
    val out = StringBuilder()
    for (ch in input.uppercase()) {
        if (out.length >= 7) break
        val fits = when (out.length) {
            0, 1, 2 -> ch in 'A'..'Z'
            3 -> ch in '0'..'9'
            4 -> ch in 'A'..'Z' || ch in '0'..'9'
            else -> ch in '0'..'9'
        }
        if (fits) out.append(ch)
    }
    return out.toString()
}

/**
 * Formato canônico da placa, usado para GRAVAR e para MOSTRAR: "abc1d23" -> "ABC-1D23".
 * Se não tiver 7 caracteres (dado antigo ou incompleto), devolve só em maiúsculas.
 */
fun String.formatPlate(): String {
    val clean = filter { it.isLetterOrDigit() }.uppercase()
    return if (clean.length == 7) "${clean.take(3)}-${clean.substring(3)}" else trim().uppercase()
}

fun String.isValidPlate(): Boolean {
    val clean = filter { it.isLetterOrDigit() }.uppercase()
    return clean.matches(Regex("^[A-Z]{3}[0-9][A-Z0-9][0-9]{2}$"))
}

class PlateVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text.uppercase()
        val out = if (raw.length > 3) "${raw.take(3)}-${raw.substring(3)}" else raw

        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                if (offset <= 3) return offset
                if (offset <= 7) return offset + 1
                return out.length
            }

            override fun transformedToOriginal(offset: Int): Int {
                if (offset <= 3) return offset
                if (offset <= 8) return (offset - 1).coerceAtLeast(0).coerceAtMost(raw.length)
                return raw.length
            }
        }
        return TransformedText(AnnotatedString(out), mapping)
    }
}

