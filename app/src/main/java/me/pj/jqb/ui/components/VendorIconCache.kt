package me.pj.jqb.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.util.concurrent.ConcurrentHashMap

/**
 * Fully offline, bundled vendor logo loader from `assets/vendor_icons/<vendorId>.png`.
 * Zero network requests, tiny total footprint (~130 KB for 30+ major vendors), crisp fit framing.
 */
object VendorIconCache {

    private val memoryCache = ConcurrentHashMap<String, ImageBitmap>()
    private val bitmapCache = ConcurrentHashMap<String, Bitmap>()
    private val missingSet = ConcurrentHashMap.newKeySet<String>()

    fun loadRawBitmap(context: Context, vendorId: String): Bitmap? {
        bitmapCache[vendorId]?.let { return it }
        if (vendorId in missingSet) return null
        return try {
            val bmp = context.assets.open("vendor_icons/$vendorId.png").use { stream ->
                BitmapFactory.decodeStream(stream)
            }
            if (bmp != null) {
                bitmapCache[vendorId] = bmp
                bmp
            } else {
                missingSet.add(vendorId)
                null
            }
        } catch (_: Throwable) {
            missingSet.add(vendorId)
            null
        }
    }

    fun getCachedBitmap(context: Context, vendorId: String): ImageBitmap? {
        memoryCache[vendorId]?.let { return it }
        val bmp = loadRawBitmap(context, vendorId) ?: return null
        val img = bmp.asImageBitmap()
        memoryCache[vendorId] = img
        return img
    }
}

@Composable
fun VendorBadgeIcon(
    vendorId: String,
    badgeLetter: String,
    highlightError: Boolean = false,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cachedIcon = remember(vendorId) {
        VendorIconCache.getCachedBitmap(context, vendorId)
    }

    val corner = (size.value * 0.26f).dp
    val shape = RoundedCornerShape(corner)
    if (cachedIcon != null) {
        Image(
            bitmap = cachedIcon,
            contentDescription = badgeLetter,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(shape)
        )
    } else {
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(
                    if (highlightError) MaterialTheme.colorScheme.errorContainer
                    else MaterialTheme.colorScheme.primaryContainer
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = badgeLetter,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = if (highlightError) MaterialTheme.colorScheme.onErrorContainer
                else MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}
