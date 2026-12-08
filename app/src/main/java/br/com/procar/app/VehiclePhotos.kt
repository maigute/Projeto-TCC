// Copyright (c) 2026 ProCar. Todos os direitos reservados. Uso sujeito à licença em LICENSE.

package br.com.procar.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Fotos do veículo anexadas ao orçamento (avarias, painel, peça trocada). Ficam só neste aparelho,
 * em uma pasta privada do app por orçamento, e entram no PDF enviado ao cliente.
 * São reduzidas para no máximo 1280 px (JPEG 80%), para não encher a memória nem pesar no WhatsApp.
 */
object VehiclePhotos {
    const val MAX_PHOTOS = 6
    private const val MAX_SIDE = 1280
    private const val JPEG_QUALITY = 80

    fun dir(context: Context, budgetId: String): File =
        File(context.filesDir, "vehicle_photos/$budgetId").apply { mkdirs() }

    fun list(context: Context, budgetId: String): List<File> =
        dir(context, budgetId).listFiles { f -> f.extension == "jpg" && !f.name.startsWith("tmp_") }
            ?.sortedBy { it.name }
            .orEmpty()

    /** Arquivo temporário onde a câmera grava a foto original, e o Uri para a câmera escrever nele. */
    fun newCaptureTarget(context: Context, budgetId: String): Pair<File, Uri> {
        val file = File(dir(context, budgetId), "tmp_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
        return file to uri
    }

    /** Reduz, corrige a rotação (EXIF) e grava a foto definitiva. Apaga o original. */
    fun processCapture(context: Context, budgetId: String, raw: File): File? {
        if (!raw.exists() || raw.length() == 0L) { raw.delete(); return null }
        return try {
            val bitmap = decodeScaled(raw, MAX_SIDE) ?: return null
            val out = File(dir(context, budgetId), "foto_${System.currentTimeMillis()}.jpg")
            FileOutputStream(out).use { bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
            bitmap.recycle()
            out
        } finally {
            raw.delete()
        }
    }

    /** Lê a imagem já reduzida para [maxSide] e de pé (a câmera às vezes grava "deitada" com tag EXIF). */
    fun decodeScaled(file: File, maxSide: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
        val decoded = BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
            ?: return null

        val scale = maxSide.toFloat() / maxOf(decoded.width, decoded.height)
        val rotation = runCatching {
            when (ExifInterface(file.absolutePath).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        }.getOrDefault(0f)
        if (scale >= 1f && rotation == 0f) return decoded

        val matrix = Matrix().apply {
            if (scale < 1f) postScale(scale, scale)
            if (rotation != 0f) postRotate(rotation)
        }
        return Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
            .also { if (it !== decoded) decoded.recycle() }
    }
}

/**
 * Seção "Fotos do veículo". Com [editable], permite tirar e remover fotos (pede a permissão da câmera
 * na hora do primeiro uso). Sem fotos e sem edição, não mostra nada.
 */
@Composable
fun VehiclePhotosSection(budgetId: String, editable: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var photos by remember(budgetId) { mutableStateOf(VehiclePhotos.list(context, budgetId)) }
    var pending by remember { mutableStateOf<File?>(null) }
    var viewing by remember { mutableStateOf<File?>(null) }

    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val raw = pending ?: return@rememberLauncherForActivityResult
        pending = null
        scope.launch {
            val saved = withContext(Dispatchers.IO) {
                if (ok) VehiclePhotos.processCapture(context, budgetId, raw) else { raw.delete(); null }
            }
            if (ok && saved == null) Toast.makeText(context, "Não foi possível salvar a foto.", Toast.LENGTH_SHORT).show()
            photos = VehiclePhotos.list(context, budgetId)
        }
    }

    val openCamera = rememberPermissionAction(AppPermission.CAMERA) {
        try {
            val (file, uri) = VehiclePhotos.newCaptureTarget(context, budgetId)
            pending = file
            takePicture.launch(uri)
        } catch (e: Exception) {
            Toast.makeText(context, "Câmera indisponível neste aparelho.", Toast.LENGTH_LONG).show()
        }
    }

    if (!editable && photos.isEmpty()) return

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Fotos do veículo (${photos.size})",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = ProCarColors.TextPrimary,
                modifier = Modifier.weight(1f)
            )
            if (editable && photos.size < VehiclePhotos.MAX_PHOTOS) {
                FilledTonalButton(
                    onClick = openCamera,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = ProCarColors.Primary.copy(alpha = 0.14f),
                        contentColor = ProCarColors.Primary
                    )
                ) {
                    Icon(painterResource(R.drawable.ic_photo_camera), contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Tirar foto", fontWeight = FontWeight.Bold)
                }
            }
        }
        if (photos.isEmpty()) {
            Text(
                "Registre avarias, painel ou peças: as fotos vão junto no PDF para o cliente.",
                fontSize = 13.sp,
                color = ProCarColors.TextSecondary
            )
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(photos, key = { it.name }) { file ->
                    Box {
                        PhotoThumbnail(file, Modifier.size(96.dp).clickable { viewing = file })
                        if (editable) {
                            Surface(
                                color = ProCarColors.Surface.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(28.dp)
                            ) {
                                IconButton(onClick = {
                                    file.delete()
                                    photos = VehiclePhotos.list(context, budgetId)
                                }) {
                                    Icon(Icons.Default.Close, contentDescription = "Remover foto", tint = ProCarColors.TextPrimary, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    viewing?.let { file ->
        Dialog(onDismissRequest = { viewing = null }) {
            PhotoThumbnail(
                file,
                Modifier.fillMaxWidth().aspectRatio(3f / 4f).clickable { viewing = null },
                maxSide = 1280,
                contentScale = ContentScale.Fit
            )
        }
    }
}

@Composable
private fun PhotoThumbnail(
    file: File,
    modifier: Modifier,
    maxSide: Int = 300,
    contentScale: ContentScale = ContentScale.Crop
) {
    val image by produceState<ImageBitmap?>(null, file, maxSide) {
        value = withContext(Dispatchers.IO) { VehiclePhotos.decodeScaled(file, maxSide)?.asImageBitmap() }
    }
    Surface(color = ProCarColors.SurfaceHigh, shape = RoundedCornerShape(12.dp), modifier = modifier) {
        image?.let {
            Image(it, contentDescription = "Foto do veículo", contentScale = contentScale, modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)))
        }
    }
}
