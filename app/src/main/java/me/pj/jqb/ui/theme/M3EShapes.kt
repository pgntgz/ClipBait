package me.pj.jqb.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon

/**
 * Curated semantic subset of official Material 3 Expressive [MaterialShapes].
 */
enum class M3EShapePreset(
    val key: String,
    val labelZh: String,
    val labelEn: String
) {
    CIRCLE("circle", "正圆", "Circle"),
    CLOVER_4("clover_4", "四叶草", "Clover 4"),
    COOKIE_9("cookie_9", "九瓣曲奇", "Cookie 9"),
    SOFT_BURST("soft_burst", "柔光星芒", "Soft Burst"),
    ARCH("arch", "圆顶拱门", "Arch"),
    COOKIE_6("cookie_6", "六瓣花饼", "Cookie 6"),
    GEM("gem", "切面宝石", "Gem"),
    SUNNY("sunny", "晴日花轮", "Sunny"),
    SQUARE("square", "圆润方框", "Square"),
    FLOWER("flower", "绽放花瓣", "Flower"),
    HEART("heart", "柔心徽章", "Heart"),
    SLANTED("slanted", "斜切方卡", "Slanted");

    fun label(isEn: Boolean): String = if (isEn) labelEn else labelZh

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    fun toPolygon(): RoundedPolygon = when (this) {
        CIRCLE -> MaterialShapes.Circle
        CLOVER_4 -> MaterialShapes.Clover4Leaf
        COOKIE_9 -> MaterialShapes.Cookie9Sided
        SOFT_BURST -> MaterialShapes.SoftBurst
        ARCH -> MaterialShapes.Arch
        COOKIE_6 -> MaterialShapes.Cookie6Sided
        GEM -> MaterialShapes.Gem
        SUNNY -> MaterialShapes.Sunny
        SQUARE -> MaterialShapes.Square
        FLOWER -> MaterialShapes.Flower
        HEART -> MaterialShapes.Heart
        SLANTED -> MaterialShapes.Slanted
    }

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Composable
    fun toComposeShape(): Shape = toPolygon().toShape()

    companion object {
        fun fromKey(key: String?): M3EShapePreset {
            return entries.firstOrNull { it.key == key } ?: CLOVER_4
        }
    }
}

enum class UiShapeStyle(
    val key: String,
    val labelZh: String,
    val labelEn: String,
    val subtitleZh: String,
    val subtitleEn: String
) {
    EXPRESSIVE("expressive", "饱满", "Expressive", "大圆角", "Generous"),
    BALANCED("balanced", "标准", "Balanced", "适中圆角", "Standard"),
    CRISP("crisp", "利落", "Crisp", "小圆角", "Compact");

    fun label(isEn: Boolean): String = if (isEn) labelEn else labelZh
    fun subtitle(isEn: Boolean): String = if (isEn) subtitleEn else subtitleZh

    fun toMaterialShapes(): Shapes = when (this) {
        EXPRESSIVE -> Shapes(
            extraSmall = RoundedCornerShape(6.dp),
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(20.dp),
            large = RoundedCornerShape(28.dp),
            extraLarge = RoundedCornerShape(36.dp)
        )
        BALANCED -> Shapes(
            extraSmall = RoundedCornerShape(4.dp),
            small = RoundedCornerShape(8.dp),
            medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(24.dp),
            extraLarge = RoundedCornerShape(32.dp)
        )
        CRISP -> Shapes(
            extraSmall = RoundedCornerShape(3.dp),
            small = RoundedCornerShape(6.dp),
            medium = RoundedCornerShape(10.dp),
            large = RoundedCornerShape(14.dp),
            extraLarge = RoundedCornerShape(18.dp)
        )
    }

    companion object {
        fun fromKey(key: String?): UiShapeStyle {
            return entries.firstOrNull { it.key == key } ?: EXPRESSIVE
        }
    }
}

/**
 * crDroid-inspired Settings Hub icon style choices (consistent with OnlyChat).
 */
enum class SettingsIconStyle(
    val key: String,
    val labelZh: String,
    val labelEn: String,
    val subtitleZh: String,
    val subtitleEn: String
) {
    UNIFIED_TONAL("unified_tonal", "统一纯色", "Unified", "同一形状，统一色调", "Single shape & tone"),
    COLORFUL_UNIFIED("colorful_unified", "多彩统一", "Colorful", "同一形状，分类配色", "Single shape, tinted"),
    MINIMAL_PLAIN("minimal_plain", "纯图标", "Minimal", "无背景底托", "Icon only"),
    OUTLINED_FRAME("outlined_frame", "线框", "Outlined", "统一几何描边", "Geometric outline"),
    EXPRESSIVE_VARIED("expressive_varied", "多彩百变", "Varied", "每类不同形状与底色", "Unique shape & tone");

    fun label(isEn: Boolean): String = if (isEn) labelEn else labelZh
    fun subtitle(isEn: Boolean): String = if (isEn) subtitleEn else subtitleZh

    companion object {
        fun fromKey(key: String?): SettingsIconStyle {
            return entries.firstOrNull { it.key == key } ?: COLORFUL_UNIFIED
        }
    }
}

@Composable
fun SemanticVectorMedallion(
    icon: ImageVector,
    shapePreset: M3EShapePreset,
    containerColor: Color,
    contentColor: Color,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    val shape = shapePreset.toComposeShape()
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun SettingsCategoryIcon(
    icon: ImageVector,
    variedShape: M3EShapePreset,
    unifiedShape: M3EShapePreset,
    iconStyle: SettingsIconStyle,
    variedContainerColor: Color,
    variedContentColor: Color,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    when (iconStyle) {
        SettingsIconStyle.MINIMAL_PLAIN -> {
            Box(
                modifier = modifier.size(size),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(23.dp)
                )
            }
        }
        SettingsIconStyle.OUTLINED_FRAME -> {
            val shape = unifiedShape.toComposeShape()
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .border(
                        width = 1.25.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                        shape = shape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        SettingsIconStyle.UNIFIED_TONAL -> {
            SemanticVectorMedallion(
                icon = icon,
                shapePreset = unifiedShape,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                size = size,
                iconSize = iconSize,
                modifier = modifier
            )
        }
        SettingsIconStyle.COLORFUL_UNIFIED -> {
            SemanticVectorMedallion(
                icon = icon,
                shapePreset = unifiedShape,
                containerColor = variedContainerColor,
                contentColor = variedContentColor,
                size = size,
                iconSize = iconSize,
                modifier = modifier
            )
        }
        SettingsIconStyle.EXPRESSIVE_VARIED -> {
            SemanticVectorMedallion(
                icon = icon,
                shapePreset = variedShape,
                containerColor = variedContainerColor,
                contentColor = variedContentColor,
                size = size,
                iconSize = iconSize,
                modifier = modifier
            )
        }
    }
}
