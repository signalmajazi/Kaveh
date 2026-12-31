package ir.kaveh.browser.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/**
 * Builds a square black-and-white QR bitmap for any text (links, VLESS/VMess/Trojan/ss links,
 * subscription addresses). Returns null when the text is empty or cannot be encoded.
 */
fun qrBitmap(text: String, sizePx: Int = 720): Bitmap? {
    val clean = text.trim()
    if (clean.isEmpty()) return null
    val hints = mapOf<EncodeHintType, Any>(
        EncodeHintType.MARGIN to 1,
        EncodeHintType.CHARACTER_SET to "UTF-8",
        EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
    )
    val matrix = runCatching {
        QRCodeWriter().encode(clean, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
    }.getOrNull() ?: return null
    val width = matrix.width
    val height = matrix.height
    val pixels = IntArray(width * height)
    val black = android.graphics.Color.BLACK
    val white = android.graphics.Color.WHITE
    for (y in 0 until height) {
        val row = y * width
        for (x in 0 until width) {
            pixels[row + x] = if (matrix[x, y]) black else white
        }
    }
    return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
}

/** Shows a QR code for [text] on a quiet white plate so scanners read it on any theme. */
@Composable
fun QrImage(
    text: String,
    modifier: Modifier = Modifier,
    size: Dp = 230.dp,
    platePadding: Dp = 10.dp,
) {
    val bitmap = remember(text) { qrBitmap(text) }
    Box(
        modifier = modifier
            .background(Color.White, RoundedCornerShape(18.dp))
            .padding(platePadding),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = text,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(size),
            )
        }
    }
}