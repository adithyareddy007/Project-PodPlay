package com.podplay.app.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.podplay.app.ui.components.*
import android.graphics.Bitmap
import android.os.Build
import android.util.LruCache
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.palette.graphics.Palette
import coil3.imageLoader
import coil3.request.*
import coil3.toBitmap
import kotlinx.coroutines.*

private data class Backdrop(val bitmap: Bitmap, val tint: Color)
private val backgrounds = LruCache<String, Backdrop>(16)

// Two separable triangular passes on the small pre-Android 12 image.
private fun soften(input: Bitmap): Bitmap {
    val size = 48
    val pixels = IntArray(size * size)
    Bitmap.createScaledBitmap(input, size, size, true).getPixels(pixels, 0, size, 0, 0, size, size)
    val temp = IntArray(pixels.size)
    repeat(2) {
        for (y in 0 until size) for (x in 0 until size) {
            var r = 0
            var g = 0
            var b = 0
            for (i in -8..8) {
                val weight = 9 - kotlin.math.abs(i)
                val p = pixels[y * size + (x + i).coerceIn(0, size - 1)]
                r += ((p shr 16) and 255) * weight
                g += ((p shr 8) and 255) * weight
                b += (p and 255) * weight
            }
            temp[x * size + y] = android.graphics.Color.rgb(r / 81, g / 81, b / 81)
        }
        temp.copyInto(pixels)
    }
    return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
}

@Composable
internal fun ArtworkBackdrop(url: String?, menu: Boolean = false) {
    val context = LocalContext.current
    val k = scale()
    val background by produceState<Backdrop?>(null, url) {
        if (url.isNullOrBlank()) { value = null; return@produceState }
        value = backgrounds.get(url) ?: withContext(Dispatchers.Default) {
            val request = ImageRequest.Builder(context).data(url).size(256).allowHardware(false).build()
            val bitmap = context.imageLoader.execute(request).image?.toBitmap() ?: return@withContext null
            val tint = Palette.from(bitmap).generate().getDominantColor(0xff0b0b0d.toInt())
            Backdrop(if (Build.VERSION.SDK_INT >= 31) bitmap else soften(bitmap), Color(tint))
                .also { backgrounds.put(url, it) }
        }
    }
    Crossfade(background, Modifier.fillMaxSize().background(Color(0xFF0B0B0D)), tween(400), label = "Cover") { art ->
        if (art != null) {
            val blur = if (Build.VERSION.SDK_INT >= 31) Modifier.blur((48*k).dp) else Modifier
            Image(art.bitmap.asImageBitmap(), null, Modifier.fillMaxSize().scale(1.35f).then(blur),
                contentScale = ContentScale.Crop)
            Canvas(Modifier.fillMaxSize()) {
                drawRect(Color.Black.copy(if (menu) .60f else .45f))
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(.65f))))
                drawRect(Brush.radialGradient(listOf(art.tint.copy(.2f), Color.Transparent),
                    androidx.compose.ui.geometry.Offset(size.width / 2, size.height * .2f), size.width * .9f))
            }
        }
    }
}

@Composable
internal fun GlassCard(focused: Boolean, modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    val k = scale()
    val shape = RoundedCornerShape((18*k).dp)
    Row(modifier.fillMaxWidth().height((60*k).dp).clip(shape)
        .background(Color.White.copy(if (focused) .16f else .08f))
        .border((1*k).dp, Color.White.copy(if (focused) .30f else .10f), shape)
        .padding(horizontal = (10*k).dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy((10*k).dp), content = content)
}

@Composable
internal fun GlassSheet(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    val k = scale()
    Column(modifier.clip(RoundedCornerShape(topStart = (24*k).dp, topEnd = (24*k).dp))
        .background(Color(0xFF1C1C1E).copy(.82f)).drawWithContent {
            drawContent()
            drawRect(Color.White.copy(.1f), size = androidx.compose.ui.geometry.Size(size.width, (1*k).dp.toPx()))
        }, content = content)
}
