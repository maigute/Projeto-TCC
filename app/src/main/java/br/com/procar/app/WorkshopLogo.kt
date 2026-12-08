// Copyright (c) 2026 ProCar. Todos os direitos reservados. Uso sujeito à licença em LICENSE.

package br.com.procar.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.net.Uri
import androidx.core.content.ContextCompat
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * Logo da oficina no cabeçalho do PDF. Cada oficina usa a sua; sem logo própria, sai a do ProCar.
 *
 * A imagem é reduzida no aparelho (no máximo [MAX_SIDE] px) e gravada no Firestore como bytes
 * (settings/logo), para valer em todos os celulares da oficina sem precisar do Firebase Storage
 * (pago). Uma cópia fica em cache local, para o PDF ser gerado mesmo sem internet.
 */
object WorkshopLogo {
    const val MAX_SIDE = 512
    /** Limite do arquivo gravado (as Security Rules recusam acima de ~500 KB). */
    const val MAX_BYTES = 400_000

    private fun cacheFile(context: Context) = File(context.filesDir, "branding/logo.img")

    /**
     * Lê a imagem escolhida, reduz e devolve os bytes prontos para gravar (PNG mantém transparência;
     * se ficar grande demais, vira JPEG com fundo branco). Devolve null se não for uma imagem válida.
     */
    fun prepare(context: Context, uri: Uri): ByteArray? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) } ?: return null
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE) sample *= 2
        val decoded = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return null

        val scale = minOf(1f, MAX_SIDE.toFloat() / maxOf(decoded.width, decoded.height))
        val bitmap = if (scale < 1f) {
            Bitmap.createScaledBitmap(decoded, (decoded.width * scale).toInt(), (decoded.height * scale).toInt(), true)
                .also { if (it !== decoded) decoded.recycle() }
        } else decoded

        try {
            val png = bitmap.encode(Bitmap.CompressFormat.PNG, 100)
            if (png.size <= MAX_BYTES) return png
            // Foto em vez de logo: JPEG sobre fundo branco fica bem menor
            val flat = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.RGB_565)
            Canvas(flat).apply { drawColor(android.graphics.Color.WHITE); drawBitmap(bitmap, 0f, 0f, null) }
            for (quality in intArrayOf(85, 70, 55)) {
                val jpg = flat.encode(Bitmap.CompressFormat.JPEG, quality)
                if (jpg.size <= MAX_BYTES) return jpg.also { flat.recycle() }
            }
            flat.recycle()
            return null
        } finally {
            bitmap.recycle()
        }
    }

    private fun Bitmap.encode(format: Bitmap.CompressFormat, quality: Int): ByteArray =
        ByteArrayOutputStream().use { compress(format, quality, it); it.toByteArray() }

    /** Atualiza a cópia local (null apaga: volta a logo padrão). */
    fun updateCache(context: Context, bytes: ByteArray?) {
        val file = cacheFile(context)
        if (bytes == null) file.delete() else file.apply { parentFile?.mkdirs() }.writeBytes(bytes)
    }

    /** Logo para o PDF: a da oficina (cache) ou, se não houver, o ícone do ProCar desenhado do vetor. */
    fun loadForPdf(context: Context, maxSide: Int = 240): Bitmap {
        val file = cacheFile(context)
        val custom = if (file.exists()) runCatching { decodeSafely(file.readBytes(), maxSide) }.getOrNull() else null
        return custom ?: defaultLogo(context, maxSide)
    }

    /**
     * Decodifica a logo vinda do servidor já reduzida. Lê só o cabeçalho antes: uma imagem de poucos KB
     * pode declarar 20000×20000 px ("bomba de descompressão") e derrubar o app em todos os celulares.
     */
    fun decodeSafely(bytes: ByteArray, maxSide: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
    }

    /** O ícone do app (fundo grafite + engrenagem e chave), nítido em qualquer tamanho. */
    private fun defaultLogo(context: Context, size: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        listOf(R.drawable.ic_launcher_background, R.drawable.ic_launcher_foreground).forEach { id ->
            ContextCompat.getDrawable(context, id)?.apply { setBounds(0, 0, size, size); draw(canvas) }
        }
        return bitmap
    }
}
