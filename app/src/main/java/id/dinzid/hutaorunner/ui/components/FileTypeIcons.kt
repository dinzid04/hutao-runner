package id.dinzid.hutaorunner.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import id.dinzid.hutaorunner.R

@Composable
fun FileTypeIcon(
    isDirectory: Boolean,
    extension: String,
    fileName: String = "",
    modifier: Modifier = Modifier
) {
    val ext = extension.uppercase()
    val lowerName = fileName.lowercase()

    if (isDirectory) {
        Box(
            modifier = modifier.size(38.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(34.dp)) {
                val w = size.width
                val h = size.height
                val backFolder = Path().apply {
                    moveTo(w * 0.07f, h * 0.24f)
                    quadraticTo(w * 0.07f, h * 0.13f, w * 0.18f, h * 0.13f)
                    lineTo(w * 0.38f, h * 0.13f)
                    lineTo(w * 0.48f, h * 0.24f)
                    lineTo(w * 0.85f, h * 0.24f)
                    quadraticTo(w * 0.94f, h * 0.24f, w * 0.94f, h * 0.34f)
                    lineTo(w * 0.94f, h * 0.80f)
                    quadraticTo(w * 0.94f, h * 0.89f, w * 0.84f, h * 0.89f)
                    lineTo(w * 0.16f, h * 0.89f)
                    quadraticTo(w * 0.07f, h * 0.89f, w * 0.07f, h * 0.80f)
                    close()
                }
                drawPath(
                    path = backFolder,
                    brush = Brush.verticalGradient(listOf(Color(0xFF2F8CFF), Color(0xFF0A66E6))),
                    style = Fill
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFF69C0FF), Color(0xFF288CFF))),
                    topLeft = Offset(w * 0.07f, h * 0.31f),
                    size = Size(w * 0.87f, h * 0.58f),
                    cornerRadius = CornerRadius(5.dp.toPx())
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.42f),
                    start = Offset(w * 0.13f, h * 0.34f),
                    end = Offset(w * 0.88f, h * 0.34f),
                    strokeWidth = 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
        return
    }

    val deviconRes: Int? = when {
        lowerName == "package.json" || lowerName == "package-lock.json" -> R.drawable.ic_lang_node
        lowerName == "dockerfile" || lowerName == ".dockerignore" -> R.drawable.ic_lang_docker
        lowerName.startsWith(".git") -> R.drawable.ic_lang_git
        ext in listOf("JS", "CJS", "MJS") -> R.drawable.ic_lang_js
        ext == "TS" -> R.drawable.ic_lang_ts
        ext in listOf("TSX", "JSX") -> R.drawable.ic_lang_react
        ext == "JSON" -> R.drawable.ic_lang_json
        ext == "GO" || lowerName == "go.mod" || lowerName == "go.sum" -> R.drawable.ic_lang_go
        ext == "PY" -> R.drawable.ic_lang_python
        ext in listOf("HTML", "HTM") -> R.drawable.ic_lang_html
        ext in listOf("CSS", "SCSS") -> R.drawable.ic_lang_css
        ext in listOf("MD", "MARKDOWN") -> R.drawable.ic_lang_md
        ext in listOf("SH", "BASH", "ZSH") -> R.drawable.ic_lang_bash
        ext in listOf("KT", "KTS") -> R.drawable.ic_lang_kt
        ext == "JAVA" -> R.drawable.ic_lang_java
        ext in listOf("YML", "YAML") -> R.drawable.ic_lang_yaml
        else -> null
    }

    if (deviconRes != null) {
        val needsSoftPad = ext in listOf("MD", "MARKDOWN", "BASH", "SH", "JSON")
        Box(
            modifier = modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (needsSoftPad) Color(0x188E8E93) else Color.Transparent)
                .padding(if (needsSoftPad) 4.dp else 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = deviconRes),
                contentDescription = ext,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(32.dp)
            )
        }
        return
    }

    when (ext) {
        "ZIP", "TAR", "GZ", "TGZ", "RAR", "7Z", "JAR", "APK" -> {
            Box(
                modifier = modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFFF59E0B), Color(0xFFD97706)))),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(22.dp)) {
                    val w = size.width
                    val h = size.height
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(w * 0.14f, h * 0.10f),
                        size = Size(w * 0.72f, h * 0.80f),
                        cornerRadius = CornerRadius(3.dp.toPx()),
                        style = Stroke(width = 1.9.dp.toPx())
                    )
                    for (i in 0..3) {
                        val y = h * (0.24f + i * 0.14f)
                        val xOff = if (i % 2 == 0) w * 0.42f else w * 0.50f
                        drawRect(
                            color = Color.White,
                            topLeft = Offset(xOff, y),
                            size = Size(w * 0.10f, h * 0.08f)
                        )
                    }
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(w * 0.41f, h * 0.72f),
                        size = Size(w * 0.18f, h * 0.12f),
                        cornerRadius = CornerRadius(1.5.dp.toPx())
                    )
                }
            }
        }
        "PNG", "JPG", "JPEG", "WEBP", "GIF", "SVG" -> {
            Box(
                modifier = modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFFFF6B6E), Color(0xFFC4252B)))),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(20.dp)) {
                    val w = size.width
                    val h = size.height
                    drawCircle(color = Color.White, radius = w * 0.14f, center = Offset(w * 0.30f, h * 0.30f))
                    val mtn = Path().apply {
                        moveTo(w * 0.06f, h * 0.88f)
                        lineTo(w * 0.42f, h * 0.42f)
                        lineTo(w * 0.64f, h * 0.68f)
                        lineTo(w * 0.78f, h * 0.52f)
                        lineTo(w * 0.95f, h * 0.88f)
                        close()
                    }
                    drawPath(mtn, color = Color.White, style = Fill)
                }
            }
        }
        "MP3", "OGG", "WAV", "M4A", "MP4", "WEBM", "OPUS" -> {
            Box(
                modifier = modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF9333EA), Color(0xFF6D28D9)))),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(18.dp)) {
                    val tri = Path().apply {
                        moveTo(size.width * 0.25f, size.height * 0.16f)
                        lineTo(size.width * 0.85f, size.height * 0.50f)
                        lineTo(size.width * 0.25f, size.height * 0.84f)
                        close()
                    }
                    drawPath(tri, color = Color.White, style = Fill)
                }
            }
        }
        else -> {
            Box(
                modifier = modifier.size(38.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(28.dp)) {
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
                    drawPath(doc, color = Color(0xFF64748B), style = Stroke(width = 1.9.dp.toPx(), join = StrokeJoin.Round, cap = StrokeCap.Round))
                    drawLine(Color(0xFF64748B), Offset(w * 0.30f, h * 0.50f), Offset(w * 0.70f, h * 0.50f), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(Color(0xFF64748B), Offset(w * 0.30f, h * 0.68f), Offset(w * 0.58f, h * 0.68f), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
                }
            }
        }
    }
}
