// Copyright (c) 2026 ProCar. Todos os direitos reservados. Uso sujeito à licença em LICENSE.

package br.com.procar.app

import org.junit.Assert.assertEquals
import org.junit.Test

/** Telefones vindos da agenda chegam em vários formatos; o formulário quer só DDD + número. */
class ContactImportTest {

    @Test
    fun tiraCodigoDoPaisEFormatacao() {
        assertEquals("62991234567", normalizeBrazilianPhone("+55 (62) 99123-4567"))
        assertEquals("6232345678", normalizeBrazilianPhone("+55 62 3234-5678"))
    }

    @Test
    fun tiraZeroDeOperadora() {
        assertEquals("62991234567", normalizeBrazilianPhone("0 62 99123-4567"))
    }

    @Test
    fun numeroJaNormalizadoNaoMuda() {
        assertEquals("62991234567", normalizeBrazilianPhone("62991234567"))
    }
}
