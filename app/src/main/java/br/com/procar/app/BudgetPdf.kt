// Copyright (c) 2026 ProCar. Todos os direitos reservados. Uso sujeito à licença em LICENSE.

package br.com.procar.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.graphics.toColorInt
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Tempo de retenção dos PDFs no aparelho (contêm dados pessoais do cliente). */
private const val PDF_RETENTION_MS = 24L * 60 * 60 * 1000

/** RN-006: todo orçamento tem validade padrão de 7 dias. */
const val BUDGET_VALIDITY_DAYS = 7

/** Data de validade (dd/MM/yyyy) = data do orçamento + [days]. Se a data for inválida, usa hoje. */
fun budgetValidUntil(budgetDate: String, days: Int = BUDGET_VALIDITY_DAYS): String {
    val fmt = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).apply { isLenient = false }
    val start = try { fmt.parse(budgetDate) } catch (e: Exception) { null } ?: Date()
    val cal = Calendar.getInstance().apply {
        time = start
        add(Calendar.DAY_OF_YEAR, days)
    }
    return fmt.format(cal.time)
}

private const val PAGE_W = 595
private const val PAGE_H = 842
private const val MARGIN = 40f
private const val CONTENT_RIGHT = PAGE_W - MARGIN
private const val CONTENT_BOTTOM = PAGE_H - 60f
private const val ROW_H = 22f

// Colunas da tabela de itens
private const val COL_ITEM_X = 50f
private const val COL_ITEM_W = 235f
private const val COL_TYPE_X = 295f
private const val COL_QTY_R = 400f
private const val COL_UNIT_R = 485f
private const val COL_TOTAL_R = CONTENT_RIGHT - 5f

private class Pager(private val doc: PdfDocument, private val footerText: String) {
    var number = 0
        private set
    private var page: PdfDocument.Page? = null
    lateinit var canvas: Canvas
        private set
    var y = 0f

    private val footerPaint = Paint().apply { textSize = 9f; color = Color.GRAY }

    fun newPage() {
        finish()
        number++
        page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, number).create())
        canvas = page!!.canvas
        y = MARGIN + 10f
    }

    /** Abre página nova se [height] não couber; [onNewPage] redesenha cabeçalhos repetidos. */
    fun ensureSpace(height: Float, onNewPage: () -> Unit = {}) {
        if (y + height > CONTENT_BOTTOM) {
            newPage()
            onNewPage()
        }
    }

    fun finish() {
        page?.let {
            canvas.drawText("$footerText · Página $number", MARGIN, PAGE_H - 30f, footerPaint)
            doc.finishPage(it)
        }
        page = null
    }
}

/** Gera o PDF do orçamento (RF-009). Aceita qualquer quantidade de itens: quebra em várias páginas. */
fun generateBudgetPdf(context: Context, budget: Budget, workshop: WorkshopSettings): File {
    val doc = PdfDocument()
    try {
        val pager = Pager(doc, "${workshop.name.ifBlank { "Oficina" }} · Gerado com ProCar")

        val title = paint(22f, bold = true).apply { textAlign = Paint.Align.RIGHT }
        val h1 = paint(16f, bold = true)
        val h2 = paint(12f, bold = true)
        val body = paint(10f)
        val bodyRight = paint(10f).apply { textAlign = Paint.Align.RIGHT }
        val muted = paint(9f).apply { color = Color.DKGRAY }
        val tableHead = paint(10f, bold = true).apply { color = Color.WHITE }
        val tableHeadRight = paint(10f, bold = true).apply { color = Color.WHITE; textAlign = Paint.Align.RIGHT }
        val fill = Paint()
        val line = Paint().apply { color = Color.LTGRAY; strokeWidth = 1f }

        pager.newPage()
        val c = pager.canvas

        // ---- Cabeçalho: logo + oficina (esquerda) e dados do orçamento (direita) ----
        // Logo da oficina (ou a do ProCar), encaixada num quadro de 80x80 sem distorcer
        WorkshopLogo.loadForPdf(context).let {
            val box = 80f
            val s = minOf(box / it.width, box / it.height)
            val w = it.width * s
            val h = it.height * s
            val left = MARGIN + (box - w) / 2f
            val top = MARGIN + (box - h) / 2f
            c.drawBitmap(it, null, android.graphics.RectF(left, top, left + w, top + h), Paint(Paint.FILTER_BITMAP_FLAG))
            it.recycle()
        }
        val textX = MARGIN + 95f

        var hy = MARGIN + 22f
        c.drawText(workshop.name.ifBlank { "Oficina" }, textX, hy, h1)
        if (workshop.phone.isNotBlank()) { hy += 16f; c.drawText("Tel.: ${formatPhone(workshop.phone)}", textX, hy, body) }
        if (workshop.address.isNotBlank()) { hy += 14f; c.drawText(workshop.address, textX, hy, body) }

        c.drawText("ORÇAMENTO", CONTENT_RIGHT, MARGIN + 22f, title)
        c.drawText("Nº ${budget.id.take(6).uppercase()}", CONTENT_RIGHT, MARGIN + 40f, bodyRight)
        c.drawText("Data: ${budget.date}", CONTENT_RIGHT, MARGIN + 54f, bodyRight)
        c.drawText("Válido até: ${budgetValidUntil(budget.date)}", CONTENT_RIGHT, MARGIN + 68f, bodyRight)

        pager.y = MARGIN + 110f
        c.drawLine(MARGIN, pager.y - 12f, CONTENT_RIGHT, pager.y - 12f, line)

        // ---- Cliente e veículo ----
        val client = budget.client
        c.drawText("CLIENTE", MARGIN, pager.y, h2)
        c.drawText("VEÍCULO", 320f, pager.y, h2)
        pager.y += 16f
        c.drawText(client?.name ?: "-", MARGIN, pager.y, body)
        c.drawText("${client?.vehicle.orEmpty()}  ·  ${client?.plate?.formatPlate().orEmpty()}".trim(), 320f, pager.y, body)
        pager.y += 14f
        client?.phone?.takeIf { it.isNotBlank() }?.let { c.drawText("Tel.: ${formatPhone(it)}", MARGIN, pager.y, body) }
        val details = listOfNotNull(
            client?.year?.takeIf { it.isNotBlank() }?.let { "Ano $it" },
            client?.mileage?.takeIf { it.isNotBlank() }?.let { "$it km" }
        ).joinToString("  ·  ")
        if (details.isNotBlank()) c.drawText(details, 320f, pager.y, body)
        pager.y += 14f
        if (!client?.email.isNullOrBlank()) { c.drawText(client!!.email, MARGIN, pager.y, body); pager.y += 14f }
        pager.y += 16f

        // ---- Tabela de itens (cabeçalho se repete a cada página) ----
        fun drawTableHeader() {
            val cv = pager.canvas
            fill.color = "#212121".toColorInt()
            cv.drawRect(MARGIN, pager.y - 15f, CONTENT_RIGHT, pager.y + 8f, fill)
            cv.drawText("Produto / Serviço", COL_ITEM_X, pager.y, tableHead)
            cv.drawText("Tipo", COL_TYPE_X, pager.y, tableHead)
            cv.drawText("Qtd.", COL_QTY_R, pager.y, tableHeadRight)
            cv.drawText("Val. unit.", COL_UNIT_R, pager.y, tableHeadRight)
            cv.drawText("Total", COL_TOTAL_R, pager.y, tableHeadRight)
            pager.y += ROW_H + 4f
        }
        drawTableHeader()

        budget.items.forEach { item ->
            pager.ensureSpace(ROW_H) { drawTableHeader() }
            val cv = pager.canvas
            cv.drawText(fit(item.name, body, COL_ITEM_W), COL_ITEM_X, pager.y, body)
            cv.drawText(if (item.type == ItemType.PECA) "Peça" else "Serviço", COL_TYPE_X, pager.y, muted)
            cv.drawText(item.quantity.toString(), COL_QTY_R, pager.y, bodyRight)
            cv.drawText(item.value.toCurrency(), COL_UNIT_R, pager.y, bodyRight)
            cv.drawText(item.totalValue.toCurrency(), COL_TOTAL_R, pager.y, bodyRight)
            cv.drawLine(MARGIN, pager.y + 8f, CONTENT_RIGHT, pager.y + 8f, line)
            pager.y += ROW_H
        }

        // ---- Totais (o bloco inteiro fica junto na mesma página) ----
        pager.ensureSpace(125f)
        pager.y += 12f
        val cv = pager.canvas
        val labelX = 360f
        // RF-005: subtotal de peças e de mão de obra (só o tipo que existe no orçamento)
        if (budget.partsSubTotal > 0) {
            cv.drawText("Peças:", labelX, pager.y, body)
            cv.drawText(budget.partsSubTotal.toCurrency(), COL_TOTAL_R, pager.y, bodyRight)
            pager.y += 16f
        }
        if (budget.laborSubTotal > 0) {
            cv.drawText("Mão de obra:", labelX, pager.y, body)
            cv.drawText(budget.laborSubTotal.toCurrency(), COL_TOTAL_R, pager.y, bodyRight)
            pager.y += 16f
        }
        cv.drawText("Subtotal:", labelX, pager.y, body)
        cv.drawText(budget.subTotal.toCurrency(), COL_TOTAL_R, pager.y, bodyRight)
        if (budget.appliedDiscount > 0) {
            pager.y += 16f
            cv.drawText("Desconto:", labelX, pager.y, body)
            cv.drawText("- ${budget.appliedDiscount.toCurrency()}", COL_TOTAL_R, pager.y, bodyRight)
        }
        pager.y += 28f
        fill.color = "#EEEEEE".toColorInt()
        cv.drawRect(labelX - 10f, pager.y - 18f, CONTENT_RIGHT, pager.y + 8f, fill)
        cv.drawText("TOTAL:", labelX, pager.y, h2)
        cv.drawText(budget.totalValue.toCurrency(), COL_TOTAL_R, pager.y, paint(13f, bold = true).apply { textAlign = Paint.Align.RIGHT })
        pager.y += 34f

        // ---- Prazo, observações e validade ----
        if (budget.estimatedDays.isNotBlank()) {
            pager.ensureSpace(20f)
            pager.canvas.drawText("Prazo estimado: ${budget.estimatedDays}", MARGIN, pager.y, body)
            pager.y += 20f
        }
        if (budget.observations.isNotBlank()) {
            pager.ensureSpace(32f)
            pager.canvas.drawText("Observações", MARGIN, pager.y, h2)
            pager.y += 16f
            wrap(budget.observations, body, CONTENT_RIGHT - MARGIN).forEach { l ->
                pager.ensureSpace(14f)
                pager.canvas.drawText(l, MARGIN, pager.y, body)
                pager.y += 14f
            }
            pager.y += 8f
        }
        pager.ensureSpace(24f)
        pager.canvas.drawText(
            "Orçamento válido por $BUDGET_VALIDITY_DAYS dias, até ${budgetValidUntil(budget.date)}.",
            MARGIN, pager.y, muted
        )
        pager.y += 28f

        // ---- Fotos do veículo (duas por linha, cada uma reduzida só para o tamanho que ocupa) ----
        val photos = VehiclePhotos.list(context, budget.id)
        if (photos.isNotEmpty()) {
            val gap = 12f
            val cellW = (CONTENT_RIGHT - MARGIN - gap) / 2f
            val cellH = cellW * 0.75f
            pager.ensureSpace(24f + cellH)
            pager.canvas.drawText("Fotos do veículo", MARGIN, pager.y, h2)
            pager.y += 12f
            photos.chunked(2).forEach { row ->
                pager.ensureSpace(cellH + gap)
                row.forEachIndexed { i, file ->
                    val bmp = VehiclePhotos.decodeScaled(file, 800) ?: return@forEachIndexed
                    val left = MARGIN + i * (cellW + gap)
                    // Encaixa a foto inteira na célula, mantendo a proporção
                    val s = minOf(cellW / bmp.width, cellH / bmp.height)
                    val w = bmp.width * s
                    val h = bmp.height * s
                    val dx = left + (cellW - w) / 2f
                    val dy = pager.y + (cellH - h) / 2f
                    pager.canvas.drawBitmap(bmp, null, android.graphics.RectF(dx, dy, dx + w, dy + h), Paint(Paint.FILTER_BITMAP_FLAG))
                    bmp.recycle()
                }
                pager.y += cellH + gap
            }
        }

        pager.finish()

        // Armazenamento interno (no Android 8/9 a pasta externa do app é legível por outros apps).
        // Subpasta própria: o FileProvider expõe só ela, e não a pasta inteira do app
        val dir = File(context.filesDir, "pdfs").apply { mkdirs() }
        val plate = budget.client?.plate?.filter { it.isLetterOrDigit() }.orEmpty().ifBlank { "orcamento" }
        // O PDF tem dados do cliente: os antigos (mais de 24 h) não ficam no aparelho.
        dir.listFiles { f -> f.extension == "pdf" && System.currentTimeMillis() - f.lastModified() > PDF_RETENTION_MS }
            ?.forEach { it.delete() }

        val file = File(dir, "Orcamento_${plate}_${budget.id.take(6)}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        return file
    }
    finally {
        doc.close()
    }
}

private fun paint(size: Float, bold: Boolean = false) = Paint().apply {
    isAntiAlias = true
    textSize = size
    color = Color.BLACK
    typeface = if (bold) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else Typeface.DEFAULT
}

/** Corta o texto com reticências para caber em [maxWidth]. */
private fun fit(text: String, paint: Paint, maxWidth: Float): String {
    if (paint.measureText(text) <= maxWidth) return text
    val ellipsis = "…"
    val count = paint.breakText(text, true, maxWidth - paint.measureText(ellipsis), null)
    return text.take(count).trimEnd() + ellipsis
}

/** Quebra o texto em linhas de até [maxWidth], respeitando as quebras do usuário. */
private fun wrap(text: String, paint: Paint, maxWidth: Float): List<String> {
    val lines = mutableListOf<String>()
    text.split("\n").forEach { paragraph ->
        var current = ""
        paragraph.split(" ").forEach { word ->
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = candidate
            } else {
                if (current.isNotEmpty()) lines += current
                current = fit(word, paint, maxWidth)
            }
        }
        lines += current
    }
    return lines
}

/** Telefone no formato brasileiro: (62) 99123-4567. Se não tiver 10 ou 11 dígitos, devolve como veio. */
fun formatPhone(raw: String): String {
    val d = raw.filter { it.isDigit() }
    return when (d.length) {
        11 -> "(${d.substring(0, 2)}) ${d.substring(2, 7)}-${d.substring(7)}"
        10 -> "(${d.substring(0, 2)}) ${d.substring(2, 6)}-${d.substring(6)}"
        else -> raw
    }
}

