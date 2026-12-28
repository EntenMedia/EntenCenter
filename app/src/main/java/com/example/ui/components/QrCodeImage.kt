package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/**
 * Rendert einen scharfen, scannbaren QR-Code nativ auf Compose Canvas über ZXing Core.
 */
@Composable
fun QrCodeImage(
    content: String,
    size: Dp = 180.dp,
    contentDescriptionText: String = "QR-Code für Handy-Eingabe",
    modifier: Modifier = Modifier
) {
    val matrix = remember(content) {
        if (content.isBlank()) null
        else runCatching {
            val hints = mapOf(
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN to 1
            )
            QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 64, 64, hints)
        }.getOrNull()
    }

    Canvas(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .padding(8.dp)
            .semantics { contentDescription = contentDescriptionText }
    ) {
        val m = matrix ?: return@Canvas
        val w = m.width
        val h = m.height
        val cellW = this.size.width / w.toFloat()
        val cellH = this.size.height / h.toFloat()
        for (y in 0 until h) {
            for (x in 0 until w) {
                if (m.get(x, y)) {
                    drawRect(
                        color = Color.Black,
                        topLeft = Offset(x * cellW, y * cellH),
                        size = Size(cellW + 0.5f, cellH + 0.5f)
                    )
                }
            }
        }
    }
}
