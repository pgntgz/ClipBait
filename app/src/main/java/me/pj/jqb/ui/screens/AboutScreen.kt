package me.pj.jqb.ui.screens

import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.pj.jqb.AppInfo
import me.pj.jqb.R
import me.pj.jqb.data.repo.ReleaseUpdateInfo
import me.pj.jqb.ui.components.tickHaptic
import me.pj.jqb.ui.isEnglishLocale
import me.pj.jqb.ui.theme.bouncyCombinedClickable
import me.pj.jqb.ui.tr
import kotlin.math.PI
import kotlin.math.sin

private val ABOUT_RAINBOW_STRIPES = listOf(
    Color(0xFFE40303),
    Color(0xFFFF8C00),
    Color(0xFFFFED00),
    Color(0xFF008026),
    Color(0xFF24408E),
    Color(0xFF732982),
)

private data class ClipBaitOssDependency(
    val name: String,
    val version: String,
    val license: String,
    val author: String,
    val purposeZh: String,
    val purposeEn: String,
    val url: String
)

private val CLIPBAIT_OSS_DEPENDENCIES = listOf(
    ClipBaitOssDependency(
        name = "Kotlin & Kotlinx Coroutines / Serialization",
        version = "2.3.21 / 1.9.0 / 1.11.0",
        license = "Apache-2.0",
        author = "JetBrains s.r.o.",
        purposeZh = "语言运行时、异步协程与 sing-box 风格 JSON 配置序列化",
        purposeEn = "Language runtime, coroutines, and JSON config serialization",
        url = "https://github.com/JetBrains/kotlin"
    ),
    ClipBaitOssDependency(
        name = "AndroidX Jetpack Compose & Material 3 Expressive",
        version = "BOM 2026.12.00 / M3 1.5.0",
        license = "Apache-2.0",
        author = "The Android Open Source Project",
        purposeZh = "原生声明式 UI、Material 3 Expressive 几何形状与弹簧动效系统",
        purposeEn = "Declarative UI, Material 3 Expressive shapes, and spring motion",
        url = "https://developer.android.com/jetpack/androidx/releases/compose"
    ),
    ClipBaitOssDependency(
        name = "AndroidX Room Database",
        version = "2.7.2",
        license = "Apache-2.0",
        author = "The Android Open Source Project",
        purposeZh = "本地拦截审计记录持久化与光荣榜聚合查询",
        purposeEn = "Local audit record persistence and Hall of Fame queries",
        url = "https://developer.android.com/jetpack/androidx/releases/room"
    ),
    ClipBaitOssDependency(
        name = "Xposed / LSPosed API",
        version = "82 (compileOnly)",
        license = "Apache-2.0",
        author = "rovo89 / LSPosed Contributors",
        purposeZh = "system_server 级剪贴板服务拦截、零信任防偷读与状态同步",
        purposeEn = "system_server ClipboardService interception and zero-trust gating",
        url = "https://github.com/LSPosed/LSPosed"
    ),
    ClipBaitOssDependency(
        name = "Material Symbols & Icons Extended",
        version = "BOM 2026.12.00",
        license = "Apache-2.0",
        author = "Google",
        purposeZh = "应用全套原生 Google Material 矢量图标",
        purposeEn = "Official Google Material vector icon suite",
        url = "https://fonts.google.com/icons"
    )
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AboutScreen(
    hapticEnabled: Boolean,
    bouncyEnabled: Boolean,
    updateInfo: ReleaseUpdateInfo?,
    isCheckingUpdate: Boolean,
    onCheckUpdate: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isEn = isEnglishLocale()
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    var showLicenseDialog by remember { mutableStateOf(false) }
    var showFullLicenseTextDialog by remember { mutableStateOf(false) }
    var selectedOss by remember { mutableStateOf<ClipBaitOssDependency?>(null) }

    val tiltState = remember { mutableStateOf(Offset.Zero) }
    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sensorManager == null || sensor == null) {
            return@DisposableEffect onDispose {}
        }
        val listener = object : SensorEventListener {
            private var smoothX = 0f
            private var smoothY = 0f
            override fun onSensorChanged(event: SensorEvent) {
                val nx = (event.values[0] / 9.81f).coerceIn(-1f, 1f)
                val ny = (event.values[1] / 9.81f).coerceIn(-1f, 1f)
                smoothX += 0.14f * (nx - smoothX)
                smoothY += 0.14f * (ny - smoothY)
                tiltState.value = Offset(smoothX, smoothY)
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        onDispose { sensorManager.unregisterListener(listener) }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "aboutRainbowWave")
    val shimmerPhaseState: State<Float> = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    val openUrl: (String) -> Unit = { url ->
        view.tickHaptic(hapticEnabled)
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    val copyText: (String, String) -> Unit = { text, label ->
        clipboard.setText(AnnotatedString(text))
        Toast.makeText(
            context,
            if (isEn) "Copied $label" else "已复制$label",
            Toast.LENGTH_SHORT
        ).show()
    }

    val heroCardBg = MaterialTheme.colorScheme.surfaceContainerLow

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = {
                        view.tickHaptic(hapticEnabled)
                        onBack()
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = tr("返回", "Back")
                        )
                    }
                },
                title = {
                    Text(
                        text = tr("关于 ClipBait", "About ClipBait"),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Unified Hero Brand Card with gyro-responsive rainbow wave (OnlyChat / QuietFlow family style)
            Surface(
                color = heroCardBg,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .bouncyCombinedClickable(
                        hapticEnabled = hapticEnabled,
                        bouncyEnabled = bouncyEnabled,
                        targetScale = 0.97f,
                        onLongClick = {
                            copyText(
                                "${AppInfo.APP_NAME} v${AppInfo.VERSION_NAME} (${AppInfo.VERSION_CODE})",
                                if (isEn) "version" else "版本号"
                            )
                        },
                        onClick = {}
                    )
            ) {
                Box(modifier = Modifier.clip(RoundedCornerShape(28.dp))) {
                    AboutGyroRainbowBackdrop(
                        tiltState = tiltState,
                        phaseState = shimmerPhaseState,
                        surfaceOverlayColor = heroCardBg,
                        modifier = Modifier.matchParentSize()
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(MaterialShapes.Clover4Leaf.toShape())
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Shield,
                                contentDescription = AppInfo.APP_NAME,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(40.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = AppInfo.APP_NAME,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "v${AppInfo.VERSION_NAME} (${AppInfo.VERSION_CODE})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = tr(
                                "安静的 system_server 剪贴板防火墙。不弹悬浮窗，把剪贴板主权还给你。",
                                "Quiet system_server clipboard firewall. No overlays — your clipboard stays yours."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        FilledTonalButton(
                            enabled = !isCheckingUpdate,
                            onClick = {
                                view.tickHaptic(hapticEnabled)
                                if (updateInfo?.hasUpdate == true) {
                                    openUrl(updateInfo.htmlUrl)
                                } else {
                                    onCheckUpdate()
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SystemUpdate,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = when {
                                    isCheckingUpdate -> tr("正在检查更新...", "Checking...")
                                    updateInfo?.hasUpdate == true -> tr(
                                        "发现新版本 v${updateInfo.remoteVersionName}",
                                        "Update available: v${updateInfo.remoteVersionName}"
                                    )
                                    else -> tr("检查更新", "Check for updates")
                                }
                            )
                        }
                    }
                }
            }

            // 2. GNU GPL v3.0+ Free Software Card
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(MaterialShapes.Cookie9Sided.toShape())
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f))
                                .bouncyCombinedClickable(
                                    hapticEnabled = hapticEnabled,
                                    bouncyEnabled = bouncyEnabled,
                                    targetScale = 0.88f,
                                    onLongClick = { showFullLicenseTextDialog = true },
                                    onClick = { showLicenseDialog = true }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_gnu_head),
                                contentDescription = "GNU",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(42.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = AppInfo.LICENSE,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tr(
                                    "自由开源软件 · 源码公开、可自由审查与修改",
                                    "Free & Open Source Software · Auditable & modifiable"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilledTonalButton(onClick = { openUrl(AppInfo.GPL_URL) }) {
                            Text(tr("GPL-3.0 全文", "GPL-3.0 Full Text"))
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier
                                    .padding(start = 6.dp)
                                    .size(16.dp)
                            )
                        }
                        TextButton(
                            onClick = {
                                view.tickHaptic(hapticEnabled)
                                showLicenseDialog = true
                            }
                        ) {
                            Text(tr("协议摘要", "License Summary"))
                        }
                    }
                }
            }

            // 3. Open-Source Tech Stack
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = tr(
                        "开源技术栈与第三方许可（${CLIPBAIT_OSS_DEPENDENCIES.size}）",
                        "Open-Source Stack & Licenses (${CLIPBAIT_OSS_DEPENDENCIES.size})"
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        CLIPBAIT_OSS_DEPENDENCIES.forEachIndexed { idx, dep ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bouncyCombinedClickable(
                                        hapticEnabled = hapticEnabled,
                                        bouncyEnabled = bouncyEnabled,
                                        targetScale = 0.98f,
                                        onLongClick = { copyText(dep.url, dep.name) },
                                        onClick = { selectedOss = dep }
                                    )
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = dep.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${if (isEn) dep.purposeEn else dep.purposeZh} · ${dep.version}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.78f)
                                ) {
                                    Text(
                                        text = dep.license,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (idx < CLIPBAIT_OSS_DEPENDENCIES.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                )
                            }
                        }
                    }
                }
            }

            // 4. Author & Contact Links (pgntgz family priority: Repo -> Issues -> Matrix -> Discord -> Email -> Website)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = tr("维护与联系", "Maintainer & Links"),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        AboutLinkRow(
                            icon = Icons.Outlined.Code,
                            title = tr("源码仓库", "Source Repository"),
                            subtitle = "pgntgz/ClipBait",
                            hapticEnabled = hapticEnabled,
                            bouncyEnabled = bouncyEnabled,
                            onLongClick = { copyText(AppInfo.SOURCE_URL, "URL") },
                            onClick = { openUrl(AppInfo.SOURCE_URL) }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        )
                        AboutLinkRow(
                            icon = Icons.Outlined.BugReport,
                            title = tr("问题反馈", "Issue Tracker"),
                            subtitle = "GitHub Issues",
                            hapticEnabled = hapticEnabled,
                            bouncyEnabled = bouncyEnabled,
                            onLongClick = { copyText(AppInfo.ISSUES_URL, "URL") },
                            onClick = { openUrl(AppInfo.ISSUES_URL) }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        )
                        AboutLinkRow(
                            icon = Icons.Outlined.Hub,
                            title = "Matrix",
                            subtitle = AppInfo.MATRIX_HANDLE,
                            hapticEnabled = hapticEnabled,
                            bouncyEnabled = bouncyEnabled,
                            onLongClick = { copyText(AppInfo.MATRIX_HANDLE, "Matrix") },
                            onClick = { openUrl(AppInfo.MATRIX_URL) }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        )
                        AboutLinkRow(
                            icon = Icons.Outlined.Forum,
                            title = "Discord",
                            subtitle = AppInfo.AUTHOR,
                            hapticEnabled = hapticEnabled,
                            bouncyEnabled = bouncyEnabled,
                            onLongClick = { copyText(AppInfo.DISCORD_URL, "Discord") },
                            onClick = { openUrl(AppInfo.DISCORD_URL) }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        )
                        AboutLinkRow(
                            icon = Icons.Outlined.Email,
                            title = tr("电子邮箱", "Email"),
                            subtitle = AppInfo.EMAIL,
                            hapticEnabled = hapticEnabled,
                            bouncyEnabled = bouncyEnabled,
                            onLongClick = { copyText(AppInfo.EMAIL, if (isEn) "email" else "邮箱") },
                            onClick = { openUrl("mailto:${AppInfo.EMAIL}") }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        )
                        AboutLinkRow(
                            icon = Icons.Outlined.Language,
                            title = tr("个人主页", "Website"),
                            subtitle = "pgntgz.org",
                            hapticEnabled = hapticEnabled,
                            bouncyEnabled = bouncyEnabled,
                            onLongClick = { copyText(AppInfo.WEBSITE_URL, "URL") },
                            onClick = { openUrl(AppInfo.WEBSITE_URL) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showFullLicenseTextDialog) {
        val fullLicenseText = remember(context) {
            try {
                context.assets.open("LICENSE").bufferedReader().use { it.readText() }
            } catch (_: Throwable) {
                "GNU General Public License v3.0\n\nSee ${AppInfo.GPL_URL}"
            }
        }
        AlertDialog(
            onDismissRequest = { showFullLicenseTextDialog = false },
            title = { Text("GNU GENERAL PUBLIC LICENSE (v3.0)") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 440.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = fullLicenseText,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace
                    )
                }
            },
            confirmButton = {
                FilledTonalButton(onClick = {
                    showFullLicenseTextDialog = false
                    openUrl(AppInfo.GPL_URL)
                }) {
                    Text(tr("在线查看完整版", "View Online"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showFullLicenseTextDialog = false }) {
                    Text(tr("关闭", "Close"))
                }
            }
        )
    }

    if (showLicenseDialog) {
        AlertDialog(
            onDismissRequest = { showLicenseDialog = false },
            title = { Text(AppInfo.LICENSE) },
            text = {
                Text(
                    text = tr(
                        "ClipBait 基于 GNU 通用公共许可证第 3 版（或更新版本）发布。\n\n你可以自由运行、学习、分享和修改本软件；若分发修改后的版本，须以相同许可证开源并保留版权声明。",
                        "ClipBait is released under the GNU General Public License v3.0 or later.\n\nYou are free to run, study, share, and modify this software under the same copyleft terms."
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showLicenseDialog = false }) {
                    Text(tr("知道了", "OK"))
                }
            }
        )
    }

    selectedOss?.let { dep ->
        AlertDialog(
            onDismissRequest = { selectedOss = null },
            title = { Text(dep.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = tr("版本：${dep.version}", "Version: ${dep.version}"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = tr("协议：${dep.license}", "License: ${dep.license}"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = tr("作者：${dep.author}", "Author: ${dep.author}"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isEn) dep.purposeEn else dep.purposeZh,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {
                FilledTonalButton(onClick = {
                    val url = dep.url
                    selectedOss = null
                    openUrl(url)
                }) {
                    Text(tr("访问主页", "Visit"))
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedOss = null }) {
                    Text(tr("关闭", "Close"))
                }
            }
        )
    }
}

@Composable
private fun AboutGyroRainbowBackdrop(
    tiltState: State<Offset>,
    phaseState: State<Float>,
    surfaceOverlayColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val tilt = tiltState.value
        val phase = phaseState.value
        val w = size.width
        val h = size.height
        val shiftX = tilt.x * 26f
        val shiftY = tilt.y * 18f
        val angle = -20f + tilt.x * 6f

        rotate(degrees = angle, pivot = Offset(w * 0.5f, h * 0.4f)) {
            val bandHeight = h * 0.145f
            val totalHeight = bandHeight * ABOUT_RAINBOW_STRIPES.size
            val topStart = -totalHeight * 0.18f + shiftY
            val stripeLeft = -w * 0.45f + shiftX
            val stripeRight = w * 1.45f + shiftX

            ABOUT_RAINBOW_STRIPES.forEachIndexed { idx, stripeColor ->
                val y0 = topStart + idx * bandHeight
                val wave1 = sin(phase + idx * 0.65f) * 6f
                val wave2 = sin(phase + idx * 0.65f + 2.0f) * 6f
                val path = Path().apply {
                    moveTo(stripeLeft, y0 + wave1)
                    cubicTo(
                        w * 0.15f + shiftX,
                        y0 + wave2,
                        w * 0.65f + shiftX,
                        y0 - wave1,
                        stripeRight,
                        y0 + wave2
                    )
                    lineTo(stripeRight, y0 + bandHeight + 1.5f + wave2)
                    cubicTo(
                        w * 0.65f + shiftX,
                        y0 + bandHeight + 1.5f - wave1,
                        w * 0.15f + shiftX,
                        y0 + bandHeight + 1.5f + wave2,
                        stripeLeft,
                        y0 + bandHeight + 1.5f + wave1
                    )
                    close()
                }
                drawPath(
                    path = path,
                    color = stripeColor.copy(alpha = 0.24f)
                )
            }
        }

        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    surfaceOverlayColor.copy(alpha = 0.46f),
                    surfaceOverlayColor.copy(alpha = 0.68f),
                    surfaceOverlayColor.copy(alpha = 0.92f)
                )
            ),
            size = size
        )
    }
}

@Composable
private fun AboutLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    hapticEnabled: Boolean,
    bouncyEnabled: Boolean,
    onLongClick: () -> Unit,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bouncyCombinedClickable(
                hapticEnabled = hapticEnabled,
                bouncyEnabled = bouncyEnabled,
                targetScale = 0.98f,
                onLongClick = onLongClick,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(19.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}
