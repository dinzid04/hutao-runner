package id.dinzid.hutaorunner.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun FileTypeIcon(
    isDirectory: Boolean,
    extension: String,
    modifier: Modifier = Modifier
) {
    val ext = extension.uppercase()
    if (isDirectory) {
        Box(
            modifier = modifier.size(38.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(30.dp)) {
                val w = size.width
                val h = size.height
                val tabPath = Path().apply {
                    moveTo(w * 0.08f, h * 0.24f)
                    quadraticTo(w * 0.08f, h * 0.14f, w * 0.18f, h * 0.14f)
                    lineTo(w * 0.39f, h * 0.14f)
                    lineTo(w * 0.49f, h * 0.25f)
                    lineTo(w * 0.86f, h * 0.25f)
                    quadraticTo(w * 0.94f, h * 0.25f, w * 0.94f, h * 0.34f)
                    lineTo(w * 0.94f, h * 0.80f)
                    quadraticTo(w * 0.94f, h * 0.88f, w * 0.84f, h * 0.88f)
                    lineTo(w * 0.16f, h * 0.88f)
                    quadraticTo(w * 0.08f, h * 0.88f, w * 0.08f, h * 0.80f)
                    close()
                }
                drawPath(tabPath, color = Color(0xFF0A84FF), style = Fill)
                drawRoundRect(
                    color = Color(0xFF40A9FF),
                    topLeft = Offset(w * 0.08f, h * 0.32f),
                    size = Size(w * 0.86f, h * 0.56f),
                    cornerRadius = CornerRadius(4.dp.toPx())
                )
            }
        }
        return
    }

    when (ext) {
        "JS", "CJS", "MJS" -> {
            Box(
                modifier = modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color(0xFFF7DF1E)),
                contentAlignment = Alignment.BottomEnd
            ) {
                Text(
                    text = "JS",
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF1A1A1A),
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
        "TS", "TSX" -> {
            Box(
                modifier = modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color(0xFF3178C6)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (ext == "TSX") "TSX" else "TS",
                    fontFamily = FontFamily.SansSerif,
                    fontSize = if (ext == "TSX") 10.5.sp else 13.5.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
            }
        }
        "JSON" -> {
            Box(
                modifier = modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color(0xFF15803D)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "{ }",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }
        }
        "MD", "MARKDOWN" -> {
            Box(
                modifier = modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color(0xFF24292F)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "M↓",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }
        }
        "PNG", "JPG", "JPEG", "WEBP", "GIF", "SVG" -> {
            Box(
                modifier = modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color(0xFFFDECEE)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(20.dp)) {
                    val w = size.width
                    val h = size.height
                    drawCircle(color = Color(0xFFC4252B), radius = w * 0.14f, center = Offset(w * 0.30f, h * 0.30f))
                    val mtn = Path().apply {
                        moveTo(w * 0.08f, h * 0.86f)
                        lineTo(w * 0.42f, h * 0.44f)
                        lineTo(w * 0.64f, h * 0.68f)
                        lineTo(w * 0.78f, h * 0.54f)
                        lineTo(w * 0.94f, h * 0.86f)
                        close()
                    }
                    drawPath(mtn, color = Color(0xFFC4252B), style = Fill)
                }
            }
        }
        "MP3", "OGG", "WAV", "M4A", "MP4", "WEBM" -> {
            Box(
                modifier = modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color(0xFF7C3AED)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(18.dp)) {
                    val tri = Path().apply {
                        moveTo(size.width * 0.25f, size.height * 0.16f)
                        lineTo(size.width * 0.84f, size.height * 0.50f)
                        lineTo(size.width * 0.25f, size.height * 0.84f)
                        close()
                    }
                    drawPath(tri, color = Color.White, style = Fill)
                }
            }
        }
        "GO" -> {
            Box(
                modifier = modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color(0xFF00ADD8)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "GO",
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
            }
        }
        "SH", "BASH" -> {
            Box(
                modifier = modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color(0xFF334155)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "\$_",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF4ADE80)
                )
            }
        }
        else -> {
            Box(
                modifier = modifier.size(36.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(26.dp)) {
                    val w = size.width
                    val h = size.height
                    val doc = Path().apply {
                        moveTo(w * 0.18f, h * 0.08f)
                        lineTo(w * 0.62f, h * 0.08f)
                        lineTo(w * 0.84f, h * 0.30f)
                        lineTo(w * 0.84f, h * 0.92f)
                        lineTo(w * 0.18f, h * 0.92f)
                        close()
                    }
                    drawPath(doc, color = Color(0xFF64748B), style = Stroke(width = 1.8.dp.toPx(), join = StrokeJoin.Round, cap = StrokeCap.Round))
                    drawLine(Color(0xFF64748B), Offset(w * 0.30f, h * 0.50f), Offset(w * 0.70f, h * 0.50f), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(Color(0xFF64748B), Offset(w * 0.30f, h * 0.68f), Offset(w * 0.58f, h * 0.68f), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
                }
            }
        }
    }
}
