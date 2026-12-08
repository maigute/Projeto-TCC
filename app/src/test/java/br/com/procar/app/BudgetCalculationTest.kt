// Copyright (c) 2026 ProCar. Todos os direitos reservados. Uso sujeito à licença em LICENSE.

package br.com.procar.app

import org.junit.Test
import org.junit.Assert.*

class BudgetCalculationTest {

    @Test
    fun testBudgetItemTotalValue() {
        val item = BudgetItem(
            name = "Troca de Óleo",
            type = ItemType.SERVICO,
            value = 150.0,
            quantity = 2
        )
        assertEquals(300.0, item.totalValue, 0.001)
    }

    @Test
    fun testBudgetItemProfitForPart() {
        val item = BudgetItem(
            name = "Pastilha de Freio",
            type = ItemType.PECA,
            value = 200.0,
            quantity = 1,
            costPrice = 120.0,
            profit = 80.0
        )
        assertEquals(80.0, item.totalProfit, 0.001)
    }

    @Test
    fun testBudgetSubTotalAndFinalTotal() {
        val items = listOf(
            BudgetItem(name = "Serviço 1", type = ItemType.SERVICO, value = 100.0, quantity = 1),
            BudgetItem(name = "Peça 1", type = ItemType.PECA, value = 200.0, quantity = 2)
        )
        val budget = Budget(
            items = items,
            discount = 50.0
        )

        assertEquals(500.0, budget.subTotal, 0.001)
        assertEquals(450.0, budget.totalValue, 0.001)
    }

    private val joao = SavedClient(
        name = "João da Silva",
        phone = "62991234567",
        vehicles = listOf(
            Vehicle(model = "Gol", plate = "ABC1D23"),
            Vehicle(model = "Palio", plate = "XYZ9K88")
        )
    )

    @Test
    fun buscaEncontraPorNomeTelefonePlacaOuModelo() {
        assertTrue(joao.matches("joão"))
        assertTrue(joao.matches("99123"))
        assertTrue(joao.matches("(62) 99123"))
        assertTrue(joao.matches("abc1d23"))
        assertTrue(joao.matches("ABC-1D23"))
        assertTrue(joao.matches("palio"))
        assertTrue(joao.matches(""))
    }

    @Test
    fun buscaNaoEncontraClienteDiferente() {
        assertFalse(joao.matches("maria"))
        assertFalse(joao.matches("11888"))
        assertFalse(joao.matches("QQQ0000"))
        assertFalse(joao.matches("---"))
    }

    @Test
    fun orcamentoRecebeClienteEVeiculoEscolhidos() {
        // RN-001: o orçamento fica ligado ao cliente E ao veículo escolhido
        val client = joao.toBudgetClient(joao.vehicles[1])
        assertEquals(joao.id, client.id)
        assertEquals("Palio", client.vehicle)
        assertEquals("XYZ-9K88", client.plate) // a placa vai para o orçamento já padronizada, com hífen
        assertEquals("João da Silva", client.name)
    }

    @Test
    fun soOrcamentoEmAbertoPodeSerEditado() {
        // RN-003
        assertTrue(BudgetStatus.PENDENTE.isEditable)
        assertTrue(BudgetStatus.RASCUNHO.isEditable)
        assertTrue(BudgetStatus.ENVIADO.isEditable)
        assertFalse(BudgetStatus.APROVADO.isEditable)
        assertFalse(BudgetStatus.REPROVADO.isEditable)
        assertFalse(BudgetStatus.CONCLUIDO.isEditable)
    }

    @Test
    fun validadeEDeSeteDiasAPartirDaDataDoOrcamento() {
        // RN-006
        assertEquals("08/12/2026", budgetValidUntil("01/12/2026"))
        assertEquals("04/01/2027", budgetValidUntil("28/12/2026")) // virada de ano
        assertEquals("07/03/2028", budgetValidUntil("29/02/2028")) // ano bissexto
    }

    @Test
    fun dataInvalidaUsaHojeSemQuebrar() {
        assertTrue(budgetValidUntil("").matches(Regex("\\d{2}/\\d{2}/\\d{4}")))
        assertTrue(budgetValidUntil("31/02/2026").matches(Regex("\\d{2}/\\d{2}/\\d{4}")))
    }

    @Test
    fun orcamentoEnviadoContinuaEmAberto() {
        assertTrue(BudgetStatus.PENDENTE.isOpen)
        assertTrue(BudgetStatus.ENVIADO.isOpen)
        assertFalse(BudgetStatus.APROVADO.isOpen)
        assertFalse(BudgetStatus.CONCLUIDO.isOpen)
        assertTrue(BudgetStatus.PENDENTE.canTransitionTo(BudgetStatus.ENVIADO))
        assertTrue(BudgetStatus.ENVIADO.canTransitionTo(BudgetStatus.APROVADO))
        assertFalse(BudgetStatus.APROVADO.canTransitionTo(BudgetStatus.ENVIADO))
    }

    @Test
    fun saldoEEntradasMenosSaidas() {
        // RF-013
        val list = listOf(
            CashTransaction(value = 350.0, type = TransactionType.ENTRADA),
            CashTransaction(value = 780.0, type = TransactionType.ENTRADA),
            CashTransaction(value = 190.0, type = TransactionType.SAIDA, category = TransactionCategory.PECAS)
        )
        assertEquals(940.0, list.balance(), 0.001)
        assertEquals(0.0, emptyList<CashTransaction>().balance(), 0.001)
    }

    @Test
    fun estornoZeraOEfeitoDoLancamentoOriginal() {
        // RN-007: o estorno tem sinal oposto e mantém o original no histórico
        val original = CashTransaction(id = "a", value = 350.0, type = TransactionType.ENTRADA)
        val estorno = CashTransaction(id = "estorno_a", value = 350.0, type = TransactionType.SAIDA)
        assertEquals(0.0, listOf(original, estorno).balance(), 0.001)
    }

    @Test
    fun statusTemRotuloLegivel() {
        assertEquals("Concluído", BudgetStatus.CONCLUIDO.label)
        assertEquals("Enviado", BudgetStatus.ENVIADO.label)
    }

    @Test
    fun buscaIgnoraAcentoEMaiusculas() {
        assertTrue(joao.matches("JOAO"))
        assertTrue(joao.matches("joão"))
        assertTrue("José Conceição".normalizeForSearch() == "jose conceicao")
    }

    @Test
    fun buscaComVariasPalavrasExigeTodas() {
        assertTrue(joao.matches("joao gol"))        // nome + modelo
        assertTrue(joao.matches("gol 99123"))       // modelo + telefone
        assertTrue(joao.matches("silva abc-1d23"))  // nome + placa com hífen
        assertFalse(joao.matches("joao fusca"))     // um dos termos não existe
    }

    @Test
    fun buscaDeOrcamentoAchaPorClientePlacaTelefoneOuServico() {
        val b = Budget(
            client = Client(name = "João da Silva", phone = "62991234567", vehicle = "Gol", plate = "ABC1D23"),
            serviceName = "Troca de Óleo"
        )
        assertTrue(b.matchesSearch("joao"))
        assertTrue(b.matchesSearch("abc-1d23"))
        assertTrue(b.matchesSearch("99123"))
        assertTrue(b.matchesSearch("oleo"))
        assertTrue(b.matchesSearch("gol troca"))
        assertFalse(b.matchesSearch("maria"))
        assertTrue(b.matchesSearch(""))
    }

    @Test
    fun orcamentosOrdenamDoMaisNovoParaOMaisAntigo() {
        val velho = Budget(date = "01/11/2026")
        val novo = Budget(date = "20/11/2026")
        val semData = Budget(date = "")
        val ordenado = listOf(velho, semData, novo).sortedByDescending { it.dateMillis() }
        assertEquals(listOf(novo, velho, semData), ordenado)
    }

    @Test
    fun clientesAntigosEntramNoCadastroSemDuplicar() {
        val cadastrado = SavedClient(
            id = "c1", name = "João", phone = "62991234567",
            vehicles = listOf(Vehicle(id = "v1", model = "Gol", plate = "ABC1D23"))
        )
        val dosOrcamentos = listOf(
            // mesmo cliente e mesma placa (com hífen): não duplica nada
            Client(name = "João", phone = "(62) 99123-4567", vehicle = "Gol", plate = "ABC-1D23"),
            // mesmo cliente, outro veículo: entra como segundo veículo
            Client(name = "João", phone = "62991234567", vehicle = "Palio", plate = "XYZ9K88"),
            // cliente que só existia em orçamento antigo
            Client(name = "Maria", phone = "62988887777", vehicle = "Uno", plate = "QWE1R23")
        )
        val resultado = mergeClients(listOf(cadastrado), dosOrcamentos)

        assertEquals(2, resultado.size)
        val joaoMerged = resultado.first { it.name == "João" }
        assertEquals(2, joaoMerged.vehicles.size)
        assertEquals("c1", joaoMerged.id)
        assertEquals("Maria", resultado.first { it.id != "c1" }.name)
    }

    @Test
    fun clienteSemTelefoneNaoEhFundidoComOutroNome() {
        val resultado = mergeClients(
            emptyList(),
            listOf(
                Client(name = "Pedro", phone = "", vehicle = "Civic", plate = "AAA1A11"),
                Client(name = "Paulo", phone = "", vehicle = "Corsa", plate = "BBB2B22")
            )
        )
        assertEquals(2, resultado.size)
    }

    @Test
    fun historicoDoVeiculoVemPelaPlacaDoMaisNovoParaOMaisAntigo() {
        val fusca = Client(name = "José", vehicle = "Fusca", plate = "TTT-2565")
        val velho = Budget(client = fusca, serviceName = "Freio", date = "01/11/2026")
        val novo = Budget(client = fusca, serviceName = "Óleo", date = "20/11/2026")
        val outro = Budget(client = Client(name = "Ana", plate = "AAA1A11"), date = "10/11/2026")

        val historico = listOf(velho, outro, novo).forPlate("ttt2565")
        assertEquals(listOf(novo, velho), historico)
        assertTrue(listOf(velho).forPlate("").isEmpty())
    }

    @Test
    fun telefoneFormatadoNoPadraoBrasileiro() {
        assertEquals("(62) 99154-6522", formatPhone("62991546522"))
        assertEquals("(62) 3333-4444", formatPhone("6233334444"))
        assertEquals("123", formatPhone("123"))
    }

    @Test
    fun digitacaoDaPlacaSoAceitaOQueCabeEmCadaPosicao() {
        assertEquals("ABC1D23", filterPlateInput("abc1d23"))      // Mercosul
        assertEquals("ABC1234", filterPlateInput("ABC-1234"))      // antiga; o hífen é ignorado
        assertEquals("", filterPlateInput("1234567"))              // números não entram nas 3 primeiras
        assertEquals("AB", filterPlateInput("AB1"))                // o 3º precisa ser letra
        assertEquals("ABC1", filterPlateInput("ABCXYZ1"))         // a 4ª precisa ser número
        assertEquals("ABC1D23", filterPlateInput("ABC1D23999"))   // no máximo 7
        assertEquals("BC", filterPlateInput("ÁBC"))                // letra com acento não existe em placa: é ignorada
    }

    @Test
    fun placaValidaAceitaAntigaEMercosul() {
        assertTrue("ABC1D23".isValidPlate())
        assertTrue("abc-1d23".isValidPlate())
        assertTrue("ABC-1234".isValidPlate())
        assertFalse("ABC123".isValidPlate())     // curta
        assertFalse("1234567".isValidPlate())    // sem letras
        assertFalse("ABCD123".isValidPlate())    // 4ª posição não é número
        assertFalse("".isValidPlate())
    }

    @Test
    fun placaEPadronizadaComHifenParaGravarEMostrar() {
        assertEquals("ABC-1D23", "abc1d23".formatPlate())
        assertEquals("ABC-1D23", "ABC-1D23".formatPlate())
        assertEquals("ABC-1234", " abc 1234 ".formatPlate())
        assertEquals("ABC", "abc".formatPlate())   // incompleta: só maiúsculas, sem inventar hífen
        assertEquals("", "".formatPlate())
    }

    @Test
    fun clienteEscolhidoVaiParaOOrcamentoComPlataPadronizada() {
        val cliente = SavedClient(
            id = "c1", name = "José", phone = "62991546522",
            vehicles = listOf(Vehicle(id = "v1", model = "Fusca", plate = "ttt2565"))
        )
        assertEquals("TTT-2565", cliente.toBudgetClient(cliente.vehicles[0]).plate)
    }

    @Test
    fun mesmoCarroComESemHifenNaoDuplicaNoCadastro() {
        val cadastrado = SavedClient(
            id = "c1", name = "José", phone = "62991546522",
            vehicles = listOf(Vehicle(id = "v1", model = "Fusca", plate = "TTT-2565"))
        )
        val resultado = mergeClients(
            listOf(cadastrado),
            listOf(Client(name = "José", phone = "62991546522", vehicle = "Fusca", plate = "ttt2565"))
        )
        assertEquals(1, resultado.single().vehicles.size)
    }

    @Test
    fun oficinaNovaComecaVaziaEPrecisaSerCadastrada() {
        // Uma instalação nova não traz dados fictícios no cabeçalho do PDF
        val nova = WorkshopSettings()
        assertTrue(nova.name.isBlank() && nova.phone.isBlank() && nova.address.isBlank())
        assertFalse(nova.isValid())
    }

    @Test
    fun dadosDaOficinaExigemNomeETelefoneComDdd() {
        assertTrue(WorkshopSettings(name = "Oficina", phone = "", address = "").isValid())   // telefone é opcional
        assertTrue(WorkshopSettings(name = "Oficina", phone = "62999990000").isValid())
        assertTrue(WorkshopSettings(name = "Oficina", phone = "(62) 3333-4444").isValid())
        assertFalse(WorkshopSettings(name = "", phone = "62999990000").isValid())            // nome obrigatório
        assertFalse(WorkshopSettings(name = "Oficina", phone = "99999").isValid())           // sem DDD
    }

    @Test
    fun dinheiroSempreNoPadraoBrasileiroComMilharEVirgula() {
        // O NumberFormat usa espaço não separável entre R$ e o número: normaliza para comparar
        fun Double.br() = toCurrency().replace(' ', ' ')
        assertEquals("R$ 1.250,50", 1250.5.br())
        assertEquals("R$ 120,00", 120.0.br())
        assertEquals("R$ 0,00", 0.0.br())
        assertEquals("R$ 1.234.567,89", 1234567.89.br())
    }

    @Test
    fun valorNoCampoDeDigitacaoVoltaIgualAoLer() {
        assertEquals("120,00", 120.0.toInputString())
        assertEquals("1250,50", 1250.5.toInputString())
        assertEquals(120.0, 120.0.toInputString().parseMoney()!!, 0.001)
        assertEquals(1250.5, 1250.5.toInputString().parseMoney()!!, 0.001)
    }

    @Test
    fun descontoMaiorQueOSubtotalNuncaDeixaOTotalNegativo() {
        // Acontece quando se tiram itens depois de definir o desconto
        val orcamento = Budget(
            items = listOf(BudgetItem(name = "Serviço", value = 100.0, quantity = 1)),
            discount = 150.0
        )
        assertEquals(100.0, orcamento.appliedDiscount, 0.001)
        assertEquals(0.0, orcamento.totalValue, 0.001)
    }

    @Test
    fun descontoNegativoOuNormalContinuaCorreto() {
        val itens = listOf(BudgetItem(name = "Peça", value = 200.0, quantity = 2))
        assertEquals(0.0, Budget(items = itens, discount = -30.0).appliedDiscount, 0.001)
        assertEquals(350.0, Budget(items = itens, discount = 50.0).totalValue, 0.001)
    }

    @Test
    fun subtotalSeparaPecasDeMaoDeObra() {
        // RF-005
        val orcamento = Budget(
            items = listOf(
                BudgetItem(name = "Troca de óleo", type = ItemType.SERVICO, value = 120.0, quantity = 1),
                BudgetItem(name = "Filtro", type = ItemType.PECA, value = 40.0, quantity = 2),
                BudgetItem(name = "Pastilha", type = ItemType.PECA, value = 150.0, quantity = 1),
                BudgetItem(name = "Alinhamento", type = ItemType.SERVICO, value = 80.0, quantity = 1)
            ),
            discount = 30.0
        )
        assertEquals(230.0, orcamento.partsSubTotal, 0.001)   // 2 x 40 + 150
        assertEquals(200.0, orcamento.laborSubTotal, 0.001)   // 120 + 80
        assertEquals(430.0, orcamento.subTotal, 0.001)        // peças + mão de obra
        assertEquals(400.0, orcamento.totalValue, 0.001)      // menos o desconto
    }

    @Test
    fun subtotalDeUmTipoSoFicaZeroNoOutro() {
        val soServico = Budget(items = listOf(BudgetItem(name = "Revisão", type = ItemType.SERVICO, value = 350.0)))
        assertEquals(0.0, soServico.partsSubTotal, 0.001)
        assertEquals(350.0, soServico.laborSubTotal, 0.001)
        assertEquals(0.0, Budget().partsSubTotal + Budget().laborSubTotal, 0.001)
    }

    @Test
    fun placaIgnoraHifenEMaiusculas() {
        assertEquals("abc1d23", "ABC-1D23".plateKey())
        assertEquals("abc1d23", "abc 1d23".plateKey())
    }

    @Test
    fun emailValidoEInvalido() {
        assertTrue("dono@oficina.com.br".isValidEmail())
        assertTrue(" joao@gmail.com ".isValidEmail())
        assertFalse("".isValidEmail())
        assertFalse("joao".isValidEmail())
        assertFalse("joao@".isValidEmail())
        assertFalse("joao@gmail".isValidEmail())
        assertFalse("jo ao@gmail.com".isValidEmail())
    }

    @Test
    fun senhaForteTemOitoCaracteresComLetraENumero() {
        assertTrue("abc12345".isStrongPassword())
        assertTrue("Oficina2026".isStrongPassword())
        assertFalse("abc123".isStrongPassword())      // curta
        assertFalse("abcdefgh".isStrongPassword())    // sem número
        assertFalse("12345678".isStrongPassword())    // sem letra
        assertFalse("".isStrongPassword())
    }

    @Test
    fun perfisTemRotulo() {
        assertEquals("Proprietário", UserRole.PROPRIETARIO.label)
        assertEquals(3, UserRole.entries.size)
    }

    @Test
    fun aprovadoPodeSerConcluido() {
        assertTrue(BudgetStatus.APROVADO.canTransitionTo(BudgetStatus.CONCLUIDO))
    }

    @Test
    fun soAprovadoPodeSerConcluido() {
        listOf(BudgetStatus.RASCUNHO, BudgetStatus.ENVIADO, BudgetStatus.PENDENTE, BudgetStatus.REPROVADO)
            .forEach { assertFalse("$it não deveria concluir", it.canTransitionTo(BudgetStatus.CONCLUIDO)) }
    }

    @Test
    fun estadosFinaisNaoMudam() {
        BudgetStatus.values().forEach {
            assertFalse(BudgetStatus.CONCLUIDO.canTransitionTo(it))
            assertFalse(BudgetStatus.REPROVADO.canTransitionTo(it))
        }
    }

    @Test
    fun pendentePodeSerAprovadoOuReprovado() {
        assertTrue(BudgetStatus.PENDENTE.canTransitionTo(BudgetStatus.APROVADO))
        assertTrue(BudgetStatus.PENDENTE.canTransitionTo(BudgetStatus.REPROVADO))
    }

    @Test
    fun idDaEntradaNoCaixaEDeterministico() {
        // RN-005: o mesmo orçamento sempre gera o mesmo ID de lançamento (idempotência)
        assertEquals(BudgetViewModel.budgetEntryId("abc"), BudgetViewModel.budgetEntryId("abc"))
        assertNotEquals(BudgetViewModel.budgetEntryId("abc"), BudgetViewModel.budgetEntryId("xyz"))
    }

    @Test
    fun valorComVirgulaEhLidoCorretamente() {
        assertEquals(120.5, "120,50".parseMoney()!!, 0.001)
        assertEquals(120.5, "120.50".parseMoney()!!, 0.001)
        assertEquals(1250.5, "1.250,50".parseMoney()!!, 0.001)
        assertEquals(1250.0, "1.250.000".parseMoney()!!/1000.0, 0.001)
        assertEquals(350.0, "350".parseMoney()!!, 0.001)
        assertEquals(80.0, "R$ 80,00".parseMoney()!!, 0.001)
    }

    @Test
    fun valorInvalidoOuNegativoRetornaNulo() {
        assertNull("".parseMoney())
        assertNull("abc".parseMoney())
        assertNull("-10".parseMoney())
        assertNull("-10,50".parseMoney())
    }

    @Test
    fun testCurrencyFormatting() {
        val value = 1250.5
        val formatted = value.toCurrency()
        assertTrue(formatted.contains("R$"))
    }
}
