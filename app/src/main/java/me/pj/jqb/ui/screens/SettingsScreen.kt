package me.pj.jqb.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import me.pj.jqb.AppInfo
import me.pj.jqb.HookState
import me.pj.jqb.model.ActionType
import me.pj.jqb.ui.MainViewModel
import me.pj.jqb.ui.components.PosterGenerationResult
import me.pj.jqb.ui.components.tickHaptic
import me.pj.jqb.ui.components.toggleHaptic
import me.pj.jqb.ui.isEnglishLocale
import me.pj.jqb.ui.theme.AppColorSeed
import me.pj.jqb.ui.theme.M3EShapePreset
import me.pj.jqb.ui.theme.Motion
import me.pj.jqb.ui.theme.SettingsCategoryIcon
import me.pj.jqb.ui.theme.SettingsIconStyle
import me.pj.jqb.ui.theme.UiShapeStyle
import me.pj.jqb.ui.theme.bouncyCombinedClickable
import me.pj.jqb.ui.tr

private enum class SettingsPage {
    HUB,
    PROTECTION,
    ALERTS_HALL,
    APPEARANCE,
    DATA_UPDATES,
    ABOUT
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val view = LocalView.current
    val hookState by viewModel.hookState.collectAsState()
    val hasUsagePermission by viewModel.hasUsagePermissionState.collectAsState()
    val config by viewModel.configState.collectAsState()
    val updateInfo by viewModel.updateInfo.collectAsState()
    val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsState()
    val isEn = isEnglishLocale()

    val settings = config.settings
    val hapticEnabled = settings.auditLog.hapticEnabled
    val bouncyEnabled = settings.bouncyMotionEnabled

    var currentPage by remember { mutableStateOf(SettingsPage.HUB) }
    var posterPreview by remember { mutableStateOf<PosterGenerationResult?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }

    BackHandler(enabled = currentPage != SettingsPage.HUB) {
        view.tickHaptic(hapticEnabled)
        currentPage = SettingsPage.HUB
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.setInterceptAlertMode("notification")
        } else {
            Toast.makeText(
                context,
                if (isEn) "Notification permission denied; switched to Toast" else "未授予通知权限，已切换为 Toast",
                Toast.LENGTH_SHORT
            ).show()
            viewModel.setInterceptAlertMode("toast")
        }
    }

    AnimatedContent(
        targetState = currentPage,
        transitionSpec = {
            if (targetState == SettingsPage.HUB) {
                (slideInHorizontally(Motion.spatialFast()) { -it / 4 } + fadeIn(Motion.effectsFast())) togetherWith
                    (slideOutHorizontally(Motion.spatialFast()) { it / 3 } + fadeOut(Motion.effectsFast()))
            } else {
                (slideInHorizontally(Motion.spatialFast()) { it / 3 } + fadeIn(Motion.effectsFast())) togetherWith
                    (slideOutHorizontally(Motion.spatialFast()) { -it / 4 } + fadeOut(Motion.effectsFast()))
            }
        },
        label = "SettingsSubPageTransition"
    ) { page ->
        when (page) {
            SettingsPage.HUB -> {
                SettingsHubPage(
                    viewModel = viewModel,
                    hookState = hookState,
                    isEn = isEn,
                    hapticEnabled = hapticEnabled,
                    bouncyEnabled = bouncyEnabled,
                    hasUpdate = updateInfo?.hasUpdate == true,
                    onNavigate = { target -> currentPage = target }
                )
            }

            SettingsPage.PROTECTION -> {
                ProtectionSubPage(
                    viewModel = viewModel,
                    isEn = isEn,
                    hapticEnabled = hapticEnabled,
                    bouncyEnabled = bouncyEnabled,
                    onBack = { currentPage = SettingsPage.HUB }
                )
            }

            SettingsPage.ALERTS_HALL -> {
                AlertsAndHallSubPage(
                    viewModel = viewModel,
                    hasUsagePermission = hasUsagePermission,
                    isEn = isEn,
                    hapticEnabled = hapticEnabled,
                    bouncyEnabled = bouncyEnabled,
                    onRequestNotificationPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            viewModel.setInterceptAlertMode("notification")
                        }
                    },
                    onPosterGenerated = { res -> posterPreview = res },
                    onBack = { currentPage = SettingsPage.HUB }
                )
            }

            SettingsPage.APPEARANCE -> {
                AppearanceSubPage(
                    viewModel = viewModel,
                    isEn = isEn,
                    hapticEnabled = hapticEnabled,
                    bouncyEnabled = bouncyEnabled,
                    onBack = { currentPage = SettingsPage.HUB }
                )
            }

            SettingsPage.DATA_UPDATES -> {
                DataAndUpdatesSubPage(
                    viewModel = viewModel,
                    updateInfo = updateInfo,
                    isCheckingUpdate = isCheckingUpdate,
                    isEn = isEn,
                    hapticEnabled = hapticEnabled,
                    bouncyEnabled = bouncyEnabled,
                    onRequestClearLogs = { showClearConfirm = true },
                    onBack = { currentPage = SettingsPage.HUB }
                )
            }

            SettingsPage.ABOUT -> {
                AboutScreen(
                    hapticEnabled = hapticEnabled,
                    bouncyEnabled = bouncyEnabled,
                    updateInfo = updateInfo,
                    isCheckingUpdate = isCheckingUpdate,
                    onCheckUpdate = {
                        viewModel.checkForUpdatesNow { res ->
                            res.onSuccess { info ->
                                Toast.makeText(
                                    context,
                                    if (info.hasUpdate) {
                                        if (isEn) "Update available: v${info.remoteVersionName}" else "发现新版本 v${info.remoteVersionName}"
                                    } else {
                                        if (isEn) "Already up to date" else "已是最新版本"
                                    },
                                    Toast.LENGTH_SHORT
                                ).show()
                            }.onFailure {
                                Toast.makeText(
                                    context,
                                    if (isEn) "Update check failed" else "检查更新失败",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    },
                    onBack = { currentPage = SettingsPage.HUB }
                )
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text(tr("清空所有拦截记录？", "Clear all intercept records?")) },
            text = {
                Text(
                    tr(
                        "此操作将清除光荣榜中的全部历史记录，规则与词库不受影响。",
                        "This clears all Hall of Fame records. Rules and decoy pools are kept."
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        view.tickHaptic(hapticEnabled, reject = true)
                        viewModel.clearAuditLogs()
                        showClearConfirm = false
                        Toast.makeText(
                            context,
                            if (isEn) "Records cleared" else "已清空记录",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(tr("清空", "Clear"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text(tr("取消", "Cancel"))
                }
            }
        )
    }

    posterPreview?.let { res ->
        AlertDialog(
            onDismissRequest = { posterPreview = null },
            title = {
                Text(
                    text = res.titleText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        bitmap = res.bitmap.asImageBitmap(),
                        contentDescription = res.titleText,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.FillWidth
                    )
                    Text(
                        text = tr(
                            "已保存至相册 Pictures/ClipBait/${res.fileName}",
                            "Saved to Pictures/ClipBait/${res.fileName}"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                if (res.savedUri != null) {
                    FilledTonalButton(
                        onClick = {
                            try {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "image/png"
                                    putExtra(Intent.EXTRA_STREAM, res.savedUri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(
                                    Intent.createChooser(
                                        shareIntent,
                                        if (isEn) "Share Poster" else "分享积分榜图"
                                    )
                                )
                            } catch (_: Exception) {
                            }
                        }
                    ) {
                        Text(tr("分享图片", "Share"))
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { posterPreview = null }) {
                    Text(tr("关闭", "Close"))
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsHubPage(
    viewModel: MainViewModel,
    hookState: HookState,
    isEn: Boolean,
    hapticEnabled: Boolean,
    bouncyEnabled: Boolean,
    hasUpdate: Boolean,
    onNavigate: (SettingsPage) -> Unit
) {
    val view = LocalView.current
    val config by viewModel.configState.collectAsState()
    val settings = config.settings
    val iconStyle = SettingsIconStyle.fromKey(settings.settingsIconStyle)
    val unifiedShape = M3EShapePreset.fromKey(settings.settingsIconShape)

    val defaultActionLabel = ActionType.fromKey(settings.defaultAction).label(isEn)
    val alertModeLabel = when (settings.auditLog.effectiveAlertMode()) {
        "toast" -> "Toast"
        "notification" -> tr("通知", "Notification")
        "dialog" -> tr("系统弹窗", "Dialog")
        else -> tr("静默", "Silent")
    }
    val themeSummary = buildString {
        append(
            when (settings.themeMode) {
                "light" -> tr("浅色", "Light")
                "dark" -> tr("深色", "Dark")
                else -> tr("跟随系统", "System")
            }
        )
        append(" · ")
        append(UiShapeStyle.fromKey(settings.uiShapeStyle).label(isEn))
        if (settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            append(" · Monet")
        }
    }
    val retentionSummary = if (settings.auditLog.retentionDays <= 0) {
        tr("永久保留", "Forever")
    } else {
        tr("保留 ${settings.auditLog.retentionDays} 天", "${settings.auditLog.retentionDays} days")
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr("设置", "Settings"), style = MaterialTheme.typography.titleLarge) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Live System Hook Status Banner
            item(key = "module_status") {
                ModuleStatusHeroCard(
                    hookState = hookState,
                    isPaused = settings.protectionPaused,
                    hapticEnabled = hapticEnabled,
                    bouncyEnabled = bouncyEnabled,
                    onResume = { viewModel.setProtectionPaused(false) },
                    onRecheck = { viewModel.recheckHookState() }
                )
            }

            // 2. Group 1: Core Protection & Alerts
            item(key = "group_core") {
                SettingsGroupContainer(title = tr("防护与审计", "Protection & Audit")) {
                    SettingsHubRow(
                        icon = Icons.Outlined.Shield,
                        variedShape = M3EShapePreset.CLOVER_4,
                        unifiedShape = unifiedShape,
                        iconStyle = iconStyle,
                        variedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        variedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        title = tr("防护与检测", "Protection & Detection"),
                        subtitle = tr(
                            "全局默认：$defaultActionLabel · 切台窗口 ${settings.smartDetect.resumeWindowMs}ms",
                            "Default: $defaultActionLabel · Window ${settings.smartDetect.resumeWindowMs}ms"
                        ),
                        hapticEnabled = hapticEnabled,
                        bouncyEnabled = bouncyEnabled,
                        onClick = { onNavigate(SettingsPage.PROTECTION) }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                    )
                    SettingsHubRow(
                        icon = Icons.Outlined.NotificationsActive,
                        variedShape = M3EShapePreset.SOFT_BURST,
                        unifiedShape = unifiedShape,
                        iconStyle = iconStyle,
                        variedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        variedContentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        title = tr("提醒与光荣榜", "Alerts & Hall of Fame"),
                        subtitle = tr(
                            "提醒：$alertModeLabel · 榜单与海报设置",
                            "Alert: $alertModeLabel · Standings & posters"
                        ),
                        hapticEnabled = hapticEnabled,
                        bouncyEnabled = bouncyEnabled,
                        onClick = { onNavigate(SettingsPage.ALERTS_HALL) }
                    )
                }
            }

            // 3. Group 2: Personalization & Data
            item(key = "group_personal") {
                SettingsGroupContainer(title = tr("个性化与维护", "Personalization & Data")) {
                    SettingsHubRow(
                        icon = Icons.Outlined.Palette,
                        variedShape = M3EShapePreset.COOKIE_9,
                        unifiedShape = unifiedShape,
                        iconStyle = iconStyle,
                        variedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        variedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        title = tr("外观与交互", "Appearance & Motion"),
                        subtitle = themeSummary,
                        hapticEnabled = hapticEnabled,
                        bouncyEnabled = bouncyEnabled,
                        onClick = { onNavigate(SettingsPage.APPEARANCE) }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                    )
                    SettingsHubRow(
                        icon = Icons.Outlined.Storage,
                        variedShape = M3EShapePreset.ARCH,
                        unifiedShape = unifiedShape,
                        iconStyle = iconStyle,
                        variedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        variedContentColor = MaterialTheme.colorScheme.onSurface,
                        title = tr("日志与更新", "Logs & Updates"),
                        subtitle = if (hasUpdate) {
                            tr("有新版本可用 · $retentionSummary", "Update available · $retentionSummary")
                        } else {
                            retentionSummary
                        },
                        hapticEnabled = hapticEnabled,
                        bouncyEnabled = bouncyEnabled,
                        onClick = { onNavigate(SettingsPage.DATA_UPDATES) }
                    )
                }
            }

            // 4. Group 3: About (Unified with OnlyChat / QuietFlow family)
            item(key = "group_about") {
                SettingsGroupContainer(title = tr("其他", "More")) {
                    SettingsHubRow(
                        icon = Icons.Outlined.Info,
                        variedShape = M3EShapePreset.FLOWER,
                        unifiedShape = unifiedShape,
                        iconStyle = iconStyle,
                        variedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        variedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        title = tr("关于 ClipBait", "About ClipBait"),
                        subtitle = "v${AppInfo.VERSION_NAME} (${AppInfo.VERSION_CODE}) · ${AppInfo.LICENSE}",
                        hapticEnabled = hapticEnabled,
                        bouncyEnabled = bouncyEnabled,
                        onClick = { onNavigate(SettingsPage.ABOUT) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ModuleStatusHeroCard(
    hookState: HookState,
    isPaused: Boolean,
    hapticEnabled: Boolean,
    bouncyEnabled: Boolean,
    onResume: () -> Unit,
    onRecheck: () -> Unit
) {
    val view = LocalView.current
    val isOk = hookState == HookState.ACTIVE && !isPaused
    val isWarn = (hookState == HookState.ACTIVE && isPaused) ||
        hookState == HookState.NEEDS_REBOOT ||
        hookState == HookState.CHECKING

    val targetContainer = when {
        isOk -> MaterialTheme.colorScheme.primaryContainer
        isWarn -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.errorContainer
    }
    val targetContent = when {
        isOk -> MaterialTheme.colorScheme.onPrimaryContainer
        isWarn -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.onErrorContainer
    }
    val containerColor by animateColorAsState(
        targetValue = targetContainer,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "HubStatusBg"
    )
    val contentColor by animateColorAsState(
        targetValue = targetContent,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "HubStatusFg"
    )

    val statusIcon = when {
        hookState == HookState.ACTIVE && isPaused -> Icons.Outlined.PauseCircle
        hookState == HookState.ACTIVE -> Icons.Outlined.CheckCircle
        hookState == HookState.CHECKING -> Icons.Outlined.HourglassTop
        hookState == HookState.NEEDS_REBOOT -> Icons.Outlined.RestartAlt
        else -> Icons.Outlined.Warning
    }
    val titleText = when {
        hookState == HookState.ACTIVE && isPaused -> tr("保护已暂停", "Protection Paused")
        hookState == HookState.ACTIVE -> tr("正在运行", "Active")
        hookState == HookState.CHECKING -> tr("正在检测...", "Checking...")
        hookState == HookState.NEEDS_REBOOT -> tr("待重启生效", "Reboot Required")
        else -> tr("未激活", "Inactive")
    }
    val bodyText = when {
        hookState == HookState.ACTIVE && isPaused -> tr(
            "已临时放行所有应用，原有规则均保留。",
            "All apps temporarily bypassed; rules preserved."
        )
        hookState == HookState.ACTIVE -> tr(
            "已挂载到 system_server，修改规则实时生效。",
            "Hooked into system_server. Changes apply immediately."
        )
        hookState == HookState.CHECKING -> tr(
            "正在检测系统服务连接状态...",
            "Checking connection to system_server..."
        )
        hookState == HookState.NEEDS_REBOOT -> tr(
            "请确认勾选「系统框架 (android)」并重启手机。",
            "Ensure System Framework (android) is checked and reboot."
        )
        else -> tr(
            "请在 LSPosed 中启用模块，仅勾选「系统框架 (android)」并重启。",
            "Enable in LSPosed with only System Framework checked, then reboot."
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .bouncyCombinedClickable(
                hapticEnabled = hapticEnabled,
                bouncyEnabled = bouncyEnabled,
                targetScale = 0.97f,
                onLongClick = { onRecheck() },
                onClick = { onRecheck() }
            ),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = RoundedCornerShape(24.dp)
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(MaterialShapes.Clover4Leaf.toShape())
                    .background(contentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = statusIcon,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = contentColor
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = contentColor
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = bodyText,
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor
                )
            }
            if (hookState == HookState.ACTIVE && isPaused) {
                TextButton(
                    onClick = {
                        view.tickHaptic(hapticEnabled, confirm = true)
                        onResume()
                    }
                ) {
                    Text(
                        text = tr("恢复", "Resume"),
                        color = contentColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                IconButton(
                    onClick = {
                        view.tickHaptic(hapticEnabled)
                        onRecheck()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = tr("刷新", "Refresh"),
                        tint = contentColor
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProtectionSubPage(
    viewModel: MainViewModel,
    isEn: Boolean,
    hapticEnabled: Boolean,
    bouncyEnabled: Boolean,
    onBack: () -> Unit
) {
    val view = LocalView.current
    val config by viewModel.configState.collectAsState()
    val settings = config.settings
    val smart = settings.smartDetect

    val defaultAction = ActionType.fromKey(settings.defaultAction)
    val resumeOptions = listOf(1000L, 1500L, 2200L, 3500L, 5000L)
    val trustOptions = listOf(200L, 300L, 500L, 800L)
    val decoyCacheOptions = listOf(0L, 1500L, 5000L, 15000L)
    var showResetRulesConfirm by remember { mutableStateOf(false) }

    SubSettingsScaffold(
        title = tr("防护与检测", "Protection & Detection"),
        hapticEnabled = hapticEnabled,
        onBack = onBack
    ) {
        item {
            SettingsGroupContainer(title = tr("全局策略", "Global Policy")) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = tr("未单独配置应用的默认模式", "Default action for unconfigured apps"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ActionType.entries.forEachIndexed { idx, act ->
                            SegmentedButton(
                                selected = defaultAction == act,
                                onClick = {
                                    view.tickHaptic(hapticEnabled, segment = true)
                                    viewModel.setDefaultAction(act)
                                },
                                shape = SegmentedButtonDefaults.itemShape(idx, ActionType.entries.size),
                                label = { Text(act.label(isEn), maxLines = 1, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )
                SettingSwitchRow(
                    title = tr("临时暂停全部防护", "Pause All Protection"),
                    subtitle = tr("临时放行所有应用，保留全部规则", "Temporarily allow all apps while keeping rules"),
                    checked = settings.protectionPaused,
                    hapticEnabled = hapticEnabled,
                    bouncyEnabled = bouncyEnabled,
                    onCheckedChange = { viewModel.setProtectionPaused(it) }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )
                SettingSwitchRow(
                    title = tr("放行系统跨设备剪贴板同步", "Bypass Cross-Device Sync"),
                    subtitle = tr("放行小米妙享、欢太协同、华为流转等系统服务", "Allow HyperConnect, OPlus Synergy, Samsung MDX, etc."),
                    checked = settings.bypassCrossDeviceSync,
                    hapticEnabled = hapticEnabled,
                    bouncyEnabled = bouncyEnabled,
                    onCheckedChange = { viewModel.setBypassCrossDeviceSync(it) }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )
                SettingSwitchRow(
                    title = tr("放行主流密码管理器", "Bypass Password Managers"),
                    subtitle = tr("自动放行 Bitwarden、KeePassDX、1Password、Proton Pass", "Allow Bitwarden, KeePassDX, 1Password, Proton Pass"),
                    checked = settings.bypassPasswordManagers,
                    hapticEnabled = hapticEnabled,
                    bouncyEnabled = bouncyEnabled,
                    onCheckedChange = { viewModel.setBypassPasswordManagers(it) }
                )
            }
        }

        item {
            SettingsGroupContainer(title = tr("智能模式参数", "Smart Mode Tuning")) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = tr("智能拦截后的处理方式", "When Smart Mode catches a sneak read"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    val fallbacks = listOf("block" to tr("阻断（返回空）", "Block (Empty)"), "spoof" to tr("伪装（塞假词）", "Spoof (Decoy)"))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        fallbacks.forEachIndexed { idx, (key, label) ->
                            SegmentedButton(
                                selected = smart.fallbackAction == key,
                                onClick = {
                                    view.tickHaptic(hapticEnabled, segment = true)
                                    viewModel.setSmartFallbackAction(key)
                                },
                                shape = SegmentedButtonDefaults.itemShape(idx, fallbacks.size),
                                label = { Text(label, maxLines = 1, style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                    Text(
                        text = tr("切前台检测窗口（当前 ${smart.resumeWindowMs}ms）", "Foreground resume window (${smart.resumeWindowMs}ms)"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        resumeOptions.forEachIndexed { idx, ms ->
                            SegmentedButton(
                                selected = smart.resumeWindowMs == ms,
                                onClick = {
                                    view.tickHaptic(hapticEnabled, segment = true)
                                    viewModel.setResumeWindowMs(ms)
                                },
                                shape = SegmentedButtonDefaults.itemShape(idx, resumeOptions.size),
                                label = { Text("${ms / 1000f}s".removeSuffix(".0s").let { if (it.endsWith("s")) it else "${it}s" }, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                    Text(
                        text = tr("粘贴信任窗口（当前 ${smart.trustWindowMs}ms）", "Paste trust window (${smart.trustWindowMs}ms)"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        trustOptions.forEachIndexed { idx, ms ->
                            SegmentedButton(
                                selected = smart.trustWindowMs == ms,
                                onClick = {
                                    view.tickHaptic(hapticEnabled, segment = true)
                                    viewModel.setTrustWindowMs(ms)
                                },
                                shape = SegmentedButtonDefaults.itemShape(idx, trustOptions.size),
                                label = { Text("${ms}ms", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                    Text(
                        text = tr("假词连续读取缓存时长", "Decoy cache duration for burst reads"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        decoyCacheOptions.forEachIndexed { idx, ms ->
                            val label = if (ms == 0L) tr("关闭", "Off") else "${ms / 1000f}s".replace(".0s", "s")
                            SegmentedButton(
                                selected = smart.decoyCacheMs == ms,
                                onClick = {
                                    view.tickHaptic(hapticEnabled, segment = true)
                                    viewModel.setDecoyCacheMs(ms)
                                },
                                shape = SegmentedButtonDefaults.itemShape(idx, decoyCacheOptions.size),
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                    val dedupeOptions = listOf(300L, 600L, 1500L, 3000L)
                    Text(
                        text = tr("连续读取去重窗口（当前 ${smart.dedupeWindowMs}ms）", "Burst dedupe window (${smart.dedupeWindowMs}ms)"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        dedupeOptions.forEachIndexed { idx, ms ->
                            val label = if (ms < 1000L) "${ms}ms" else "${ms / 1000f}s".replace(".0s", "s")
                            SegmentedButton(
                                selected = smart.dedupeWindowMs == ms,
                                onClick = {
                                    view.tickHaptic(hapticEnabled, segment = true)
                                    viewModel.setDedupeWindowMs(ms)
                                },
                                shape = SegmentedButtonDefaults.itemShape(idx, dedupeOptions.size),
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tr("已单独配置 ${config.rules.sumOf { it.packageNames.size }} 个应用", "${config.rules.sumOf { it.packageNames.size }} custom app rules"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = {
                                view.tickHaptic(hapticEnabled)
                                showResetRulesConfirm = true
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text(tr("重置全部规则", "Reset Rules"))
                        }
                    }
                }
            }
        }
    }

    if (showResetRulesConfirm) {
        AlertDialog(
            onDismissRequest = { showResetRulesConfirm = false },
            title = { Text(tr("清空全部自定义应用规则？", "Reset all custom app rules?")) },
            text = {
                Text(
                    tr(
                        "所有应用将恢复跟随当前全局默认模式。",
                        "Every app will fall back to the global default action."
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        view.tickHaptic(hapticEnabled, reject = true)
                        viewModel.resetAllCustomRules()
                        showResetRulesConfirm = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(tr("重置", "Reset"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetRulesConfirm = false }) {
                    Text(tr("取消", "Cancel"))
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlertsAndHallSubPage(
    viewModel: MainViewModel,
    hasUsagePermission: Boolean,
    isEn: Boolean,
    hapticEnabled: Boolean,
    bouncyEnabled: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onPosterGenerated: (PosterGenerationResult) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val config by viewModel.configState.collectAsState()
    val audit = config.settings.auditLog
    val currentAlertMode = audit.effectiveAlertMode()

    SubSettingsScaffold(
        title = tr("提醒与光荣榜", "Alerts & Hall of Fame"),
        hapticEnabled = hapticEnabled,
        onBack = onBack
    ) {
        item {
            SettingsGroupContainer(title = tr("实时拦截提醒", "Intercept Alerts")) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val modes = listOf(
                        "off" to tr("关闭", "Off"),
                        "toast" to "Toast",
                        "notification" to tr("通知", "Notif"),
                        "dialog" to tr("弹窗", "Dialog")
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        modes.forEachIndexed { idx, (key, label) ->
                            SegmentedButton(
                                selected = currentAlertMode == key,
                                onClick = {
                                    view.tickHaptic(hapticEnabled, segment = true)
                                    if (key == "notification" && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.POST_NOTIFICATIONS
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            viewModel.setInterceptAlertMode("notification")
                                        } else {
                                            onRequestNotificationPermission()
                                        }
                                    } else {
                                        viewModel.setInterceptAlertMode(key)
                                    }
                                },
                                shape = SegmentedButtonDefaults.itemShape(idx, modes.size),
                                label = { Text(label, maxLines = 1, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = currentAlertMode != "off",
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = tr("提醒冷却防刷屏", "Alert Cooldown"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            val cooldowns = listOf(1000L to "1s", 2500L to "2.5s", 5000L to "5s", 10000L to "10s")
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                cooldowns.forEachIndexed { idx, (ms, label) ->
                                    SegmentedButton(
                                        selected = audit.alertCooldownMs == ms,
                                        onClick = {
                                            view.tickHaptic(hapticEnabled, segment = true)
                                            viewModel.setAlertCooldownMs(ms)
                                        },
                                        shape = SegmentedButtonDefaults.itemShape(idx, cooldowns.size),
                                        label = { Text(label, maxLines = 1, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tr(
                                        "通知支持点击直达该次拦截详情",
                                        "Tap a notification to jump straight to that record"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                FilledTonalButton(
                                    onClick = {
                                        view.tickHaptic(hapticEnabled)
                                        viewModel.previewInterceptAlert(currentAlertMode)
                                    }
                                ) {
                                    Text(tr("试一下", "Test"))
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            SettingsGroupContainer(title = tr("光荣榜与统计", "Hall of Fame")) {
                SettingSwitchRow(
                    title = tr("深度进程分析面板", "Deep Probe Analysis"),
                    subtitle = tr("展示触发场景、连续读取高峰与时段分布", "Show probe triggers, burst reads, and time slots"),
                    checked = audit.deepAnalysis,
                    hapticEnabled = hapticEnabled,
                    bouncyEnabled = bouncyEnabled,
                    onCheckedChange = { viewModel.setDeepAnalysisEnabled(it) }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )
                SettingSwitchRow(
                    title = tr("启用「最爱读取」积分榜", "Enable Most Obsessed Board"),
                    subtitle = if (hasUsagePermission) {
                        tr("结合前台使用时长计算读取密度积分", "Score apps by read density relative to screen time")
                    } else {
                        tr("需要授予使用情况访问权限以读取前台时长", "Requires Usage Access permission for screen time")
                    },
                    checked = audit.favoriteLeaderboardEnabled,
                    hapticEnabled = hapticEnabled,
                    bouncyEnabled = bouncyEnabled,
                    onCheckedChange = { enabled ->
                        viewModel.setFavoriteLeaderboardEnabled(enabled)
                        if (enabled && !hasUsagePermission) {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                            }
                        }
                    }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )
                SettingSwitchRow(
                    title = tr("礼花彩带庆祝动效", "Confetti Celebration"),
                    subtitle = tr("点击前三名或添加测试记录时触发彩带动效", "Celebrate podium entries with confetti"),
                    checked = audit.confettiEnabled,
                    hapticEnabled = hapticEnabled,
                    bouncyEnabled = bouncyEnabled,
                    onCheckedChange = { viewModel.setConfettiEnabled(it) }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )
                SettingSwitchRow(
                    title = tr("定期自动生成积分榜海报", "Periodic Standings Poster"),
                    subtitle = tr("按周期保存榜单图片至 Pictures/ClipBait", "Periodically save standings poster to Pictures/ClipBait"),
                    checked = audit.periodicPosterEnabled,
                    hapticEnabled = hapticEnabled,
                    bouncyEnabled = bouncyEnabled,
                    onCheckedChange = { viewModel.setPeriodicPosterEnabled(it) }
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = tr("海报排版风格（4 种）", "Poster Layout (4 Styles)"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    val layouts = listOf(
                        "classic" to tr("经典纵排", "Classic"),
                        "split_dual" to tr("左右双栏", "Dual Split"),
                        "vendor_grid" to tr("厂商矩阵", "Vendor Grid"),
                        "minimal_card" to tr("极简战报", "Minimal")
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        layouts.forEachIndexed { idx, (key, label) ->
                            SegmentedButton(
                                selected = audit.posterLayout == key,
                                onClick = {
                                    view.tickHaptic(hapticEnabled, segment = true)
                                    viewModel.setPosterLayout(key)
                                },
                                shape = SegmentedButtonDefaults.itemShape(idx, layouts.size),
                                label = { Text(label, maxLines = 1, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    Text(
                        text = tr("海报配色主题", "Poster Theme"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    val posterThemes = listOf(
                        "emerald" to tr("翡翠夜幕", "Emerald"),
                        "editorial_light" to tr("浅色报刊", "Paper"),
                        "crimson_gold" to tr("红金盛典", "Crimson"),
                        "obsidian" to tr("纯黑极客", "Obsidian")
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        posterThemes.forEachIndexed { idx, (key, label) ->
                            SegmentedButton(
                                selected = audit.posterTheme == key,
                                onClick = {
                                    view.tickHaptic(hapticEnabled, segment = true)
                                    viewModel.setPosterTheme(key)
                                },
                                shape = SegmentedButtonDefaults.itemShape(idx, posterThemes.size),
                                label = { Text(label, maxLines = 1, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    Text(
                        text = tr("上榜展示数量", "Items Shown on Poster"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    val topCounts = listOf(5, 6, 8, 10)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        topCounts.forEachIndexed { idx, n ->
                            SegmentedButton(
                                selected = audit.posterTopCount == n,
                                onClick = {
                                    view.tickHaptic(hapticEnabled, segment = true)
                                    viewModel.setPosterTopCount(n)
                                },
                                shape = SegmentedButtonDefaults.itemShape(idx, topCounts.size),
                                label = { Text("Top $n", maxLines = 1, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    Text(
                        text = tr("海报榜单周期", "Poster Period"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    val styles = listOf(
                        "month" to tr("月度战报", "Monthly"),
                        "year" to tr("年度盛典", "Annual")
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        styles.forEachIndexed { idx, (key, label) ->
                            SegmentedButton(
                                selected = audit.posterPeriodStyle == key,
                                onClick = {
                                    view.tickHaptic(hapticEnabled, segment = true)
                                    viewModel.setPosterPeriodStyle(key)
                                },
                                shape = SegmentedButtonDefaults.itemShape(idx, styles.size),
                                label = { Text(label, maxLines = 1) }
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = audit.periodicPosterEnabled,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = tr("自动生成周期", "Auto-generation Interval"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            val intervals = listOf(7 to "7d", 15 to "15d", 30 to "30d", 90 to "90d")
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                intervals.forEachIndexed { idx, (days, label) ->
                                    SegmentedButton(
                                        selected = audit.posterIntervalDays == days,
                                        onClick = {
                                            view.tickHaptic(hapticEnabled, segment = true)
                                            viewModel.setPosterIntervalDays(days)
                                        },
                                        shape = SegmentedButtonDefaults.itemShape(idx, intervals.size),
                                        label = { Text(label, maxLines = 1, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                    ) {
                        OutlinedButton(
                            onClick = {
                                view.tickHaptic(hapticEnabled, confirm = true)
                                viewModel.generatePosterNow(styleOverride = "year") { res -> onPosterGenerated(res) }
                            }
                        ) {
                            Text(tr("生成年度版", "Annual"))
                        }
                        FilledTonalButton(
                            onClick = {
                                view.tickHaptic(hapticEnabled, confirm = true)
                                viewModel.generatePosterNow(styleOverride = "month") { res -> onPosterGenerated(res) }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Image,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr("生成月度海报", "Monthly Poster"))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AppearanceSubPage(
    viewModel: MainViewModel,
    isEn: Boolean,
    hapticEnabled: Boolean,
    bouncyEnabled: Boolean,
    onBack: () -> Unit
) {
    val view = LocalView.current
    val config by viewModel.configState.collectAsState()
    val settings = config.settings
    val currentSeed = AppColorSeed.fromKey(settings.colorSeed)
    val currentShapeStyle = UiShapeStyle.fromKey(settings.uiShapeStyle)
    val currentIconStyle = SettingsIconStyle.fromKey(settings.settingsIconStyle)
    val currentIconShape = M3EShapePreset.fromKey(settings.settingsIconShape)

    SubSettingsScaffold(
        title = tr("外观与交互", "Appearance & Motion"),
        hapticEnabled = hapticEnabled,
        onBack = onBack
    ) {
        // 1. Theme & Color Engine
        item {
            SettingsGroupContainer(title = tr("主题与配色", "Theme & Palette")) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val themeModes = listOf(
                        "system" to tr("跟随系统", "System"),
                        "light" to tr("浅色", "Light"),
                        "dark" to tr("深色", "Dark")
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        themeModes.forEachIndexed { idx, (key, label) ->
                            SegmentedButton(
                                selected = settings.themeMode == key,
                                onClick = {
                                    view.tickHaptic(hapticEnabled, segment = true)
                                    viewModel.setThemeMode(key)
                                },
                                shape = SegmentedButtonDefaults.itemShape(idx, themeModes.size),
                                label = { Text(label, maxLines = 1) }
                            )
                        }
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )
                SettingSwitchRow(
                    title = tr("纯黑模式（AMOLED）", "AMOLED Pure Black"),
                    subtitle = tr("深色模式下背景使用纯黑 #000000", "Use pure #000000 background in dark mode"),
                    checked = settings.amoledBlack,
                    hapticEnabled = hapticEnabled,
                    bouncyEnabled = bouncyEnabled,
                    onCheckedChange = { viewModel.setAmoledBlack(it) }
                )

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                    )
                    SettingSwitchRow(
                        title = tr("动态取色（Monet）", "Dynamic Color (Monet)"),
                        subtitle = tr("跟随壁纸自动生成 Material 3 调色板", "Follow system wallpaper colors"),
                        checked = settings.dynamicColor,
                        hapticEnabled = hapticEnabled,
                        bouncyEnabled = bouncyEnabled,
                        onCheckedChange = { viewModel.setDynamicColor(it) }
                    )
                }

                AnimatedVisibility(
                    visible = !settings.dynamicColor || Build.VERSION.SDK_INT < Build.VERSION_CODES.S,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = tr("主题色板（${AppColorSeed.entries.size} 种）", "Color Seeds (${AppColorSeed.entries.size})"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AppColorSeed.entries.forEach { seed ->
                                val selected = seed == currentSeed
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .bouncyCombinedClickable(
                                            hapticEnabled = hapticEnabled,
                                            bouncyEnabled = bouncyEnabled,
                                            targetScale = 0.92f,
                                            onClick = { viewModel.setColorSeed(seed.key) }
                                        )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(seed.previewColor)
                                                .border(
                                                    width = if (selected) 2.dp else 0.dp,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    shape = CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Check,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = seed.label(isEn),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. MD3E Shapes & Icon Customization (crDroid / OnlyChat style)
        item {
            SettingsGroupContainer(title = tr("几何形态与图标样式", "Expressive Shapes & Icons")) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = tr("全局圆角风格", "Corner Roundness"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        UiShapeStyle.entries.forEachIndexed { idx, style ->
                            SegmentedButton(
                                selected = currentShapeStyle == style,
                                onClick = {
                                    view.tickHaptic(hapticEnabled, segment = true)
                                    viewModel.setUiShapeStyle(style.key)
                                },
                                shape = SegmentedButtonDefaults.itemShape(idx, UiShapeStyle.entries.size),
                                label = { Text(style.label(isEn), maxLines = 1) }
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                    Text(
                        text = tr("卡片视觉风格", "Card Surface Style"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    val cardStyles = listOf(
                        "tonal" to tr("色调填充", "Tonal"),
                        "outlined" to tr("细线描边", "Outlined"),
                        "elevated" to tr("立体浮雕", "Elevated")
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        cardStyles.forEachIndexed { idx, (key, label) ->
                            SegmentedButton(
                                selected = settings.cardStyle == key,
                                onClick = {
                                    view.tickHaptic(hapticEnabled, segment = true)
                                    viewModel.setCardStyle(key)
                                },
                                shape = SegmentedButtonDefaults.itemShape(idx, cardStyles.size),
                                label = { Text(label, maxLines = 1) }
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                    Text(
                        text = tr("列表排版密度", "List Density"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    val densities = listOf(
                        "compact" to tr("紧凑", "Compact"),
                        "comfortable" to tr("标准", "Normal"),
                        "spacious" to tr("宽松", "Spacious")
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        densities.forEachIndexed { idx, (key, label) ->
                            SegmentedButton(
                                selected = settings.listDensity == key,
                                onClick = {
                                    view.tickHaptic(hapticEnabled, segment = true)
                                    viewModel.setListDensity(key)
                                },
                                shape = SegmentedButtonDefaults.itemShape(idx, densities.size),
                                label = { Text(label, maxLines = 1) }
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                    Text(
                        text = tr("设置页图标底托风格", "Settings Icon Style"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SettingsIconStyle.entries.forEach { style ->
                            val selected = currentIconStyle == style
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .bouncyCombinedClickable(
                                        hapticEnabled = hapticEnabled,
                                        bouncyEnabled = bouncyEnabled,
                                        targetScale = 0.93f,
                                        onClick = { viewModel.setSettingsIconStyle(style.key) }
                                    )
                            ) {
                                Text(
                                    text = style.label(isEn),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = currentIconStyle != SettingsIconStyle.MINIMAL_PLAIN &&
                            currentIconStyle != SettingsIconStyle.EXPRESSIVE_VARIED,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                            Text(
                                text = tr("统一图标几何形状（MaterialShapes）", "Icon Medallion Shape"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                M3EShapePreset.entries.forEach { preset ->
                                    val selected = currentIconShape == preset
                                    val composeShape = preset.toComposeShape()
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        },
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .bouncyCombinedClickable(
                                                hapticEnabled = hapticEnabled,
                                                bouncyEnabled = bouncyEnabled,
                                                targetScale = 0.92f,
                                                onClick = { viewModel.setSettingsIconShape(preset.key) }
                                            )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clip(composeShape)
                                                    .background(
                                                        if (selected) MaterialTheme.colorScheme.primary
                                                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                                    )
                                            )
                                            Text(
                                                text = preset.label(isEn),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Motion, Haptics & Language
        item {
            SettingsGroupContainer(title = tr("动效、震动与语言", "Motion, Haptics & Language")) {
                SettingSwitchRow(
                    title = tr("Q 弹按压回弹动效", "Bouncy Spring Press Feedback"),
                    subtitle = tr("卡片、按钮与列表项按压及长按时产生弹性形变", "Spring squish feedback on cards, pills, and rows"),
                    checked = settings.bouncyMotionEnabled,
                    hapticEnabled = hapticEnabled,
                    bouncyEnabled = bouncyEnabled,
                    onCheckedChange = { viewModel.setBouncyMotionEnabled(it) }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )
                SettingSwitchRow(
                    title = tr("触觉震动反馈", "Haptic Feedback"),
                    subtitle = tr("切换开关、分段按钮与长按时触发细腻震动", "Tactile feedback on toggles, segments, and long-press"),
                    checked = settings.auditLog.hapticEnabled,
                    hapticEnabled = hapticEnabled,
                    bouncyEnabled = bouncyEnabled,
                    onCheckedChange = { viewModel.setHapticEnabled(it) }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )
                SettingSwitchRow(
                    title = tr("左右滑动切换页面", "Swipe Between Tabs"),
                    subtitle = tr("支持在底部四个主页面间横向滑动切换", "Swipe horizontally across main tabs"),
                    checked = settings.swipeNavigationEnabled,
                    hapticEnabled = hapticEnabled,
                    bouncyEnabled = bouncyEnabled,
                    onCheckedChange = { viewModel.setSwipeNavigationEnabled(it) }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = tr("翻页动画速度", "Tab Transition Speed"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    val styles = listOf(
                        "snappy" to tr("干脆", "Snappy"),
                        "smooth" to tr("柔顺", "Smooth"),
                        "none" to tr("无动画", "None")
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        styles.forEachIndexed { idx, (key, label) ->
                            SegmentedButton(
                                selected = settings.pageTransitionStyle == key,
                                onClick = {
                                    view.tickHaptic(hapticEnabled, segment = true)
                                    viewModel.setPageTransitionStyle(key)
                                },
                                shape = SegmentedButtonDefaults.itemShape(idx, styles.size),
                                label = { Text(label, maxLines = 1) }
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                    Text(
                        text = tr("界面语言", "Language"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    val langs = listOf("system" to tr("跟随系统", "System"), "zh" to "中文", "en" to "English")
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        langs.forEachIndexed { idx, (key, label) ->
                            SegmentedButton(
                                selected = settings.language == key,
                                onClick = {
                                    view.tickHaptic(hapticEnabled, segment = true)
                                    viewModel.setLanguage(key)
                                },
                                shape = SegmentedButtonDefaults.itemShape(idx, langs.size),
                                label = { Text(label, maxLines = 1) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DataAndUpdatesSubPage(
    viewModel: MainViewModel,
    updateInfo: me.pj.jqb.data.repo.ReleaseUpdateInfo?,
    isCheckingUpdate: Boolean,
    isEn: Boolean,
    hapticEnabled: Boolean,
    bouncyEnabled: Boolean,
    onRequestClearLogs: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val config by viewModel.configState.collectAsState()
    val settings = config.settings
    val audit = settings.auditLog

    SubSettingsScaffold(
        title = tr("日志与更新", "Logs & Updates"),
        hapticEnabled = hapticEnabled,
        onBack = onBack
    ) {
        item {
            SettingsGroupContainer(title = tr("审计日志存储", "Audit Log Storage")) {
                SettingSwitchRow(
                    title = tr("记录拦截日志", "Record Intercept Logs"),
                    subtitle = tr("关闭后仍正常拦截，但不再写入光荣榜", "Interception still works without writing records"),
                    checked = audit.enabled,
                    hapticEnabled = hapticEnabled,
                    bouncyEnabled = bouncyEnabled,
                    onCheckedChange = { viewModel.setAuditLogEnabled(it) }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = tr("日志保留时长", "Retention Period"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    val daysList = listOf(7 to "7d", 15 to "15d", 30 to "30d", 90 to "90d", 0 to tr("永久", "All"))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        daysList.forEachIndexed { idx, (days, label) ->
                            SegmentedButton(
                                selected = audit.retentionDays == days,
                                onClick = {
                                    view.tickHaptic(hapticEnabled, segment = true)
                                    viewModel.setRetentionDays(days)
                                },
                                shape = SegmentedButtonDefaults.itemShape(idx, daysList.size),
                                label = { Text(label, maxLines = 1, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                    Text(
                        text = tr("光荣榜默认首页签", "Default Hall of Fame Tab"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    val boardTabs = listOf(0 to tr("应用榜", "Apps"), 1 to tr("厂商榜", "Vendors"), 2 to tr("最爱榜", "Obsessed"))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        boardTabs.forEachIndexed { idx, (tabIdx, label) ->
                            SegmentedButton(
                                selected = audit.defaultBoardTab == tabIdx,
                                onClick = {
                                    view.tickHaptic(hapticEnabled, segment = true)
                                    viewModel.setDefaultBoardTab(tabIdx)
                                },
                                shape = SegmentedButtonDefaults.itemShape(idx, boardTabs.size),
                                label = { Text(label, maxLines = 1, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                    Text(
                        text = tr("光荣榜最大加载条数", "Max Records Loaded"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    val maxLimits = listOf(100, 200, 500)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        maxLimits.forEachIndexed { idx, lim ->
                            SegmentedButton(
                                selected = audit.maxDisplayRecords == lim,
                                onClick = {
                                    view.tickHaptic(hapticEnabled, segment = true)
                                    viewModel.setMaxDisplayRecords(lim)
                                },
                                shape = SegmentedButtonDefaults.itemShape(idx, maxLimits.size),
                                label = { Text("$lim", maxLines = 1, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        OutlinedButton(
                            onClick = {
                                view.tickHaptic(hapticEnabled)
                                onRequestClearLogs()
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr("清空全部记录", "Clear All Records"))
                        }
                    }
                }
            }
        }

        item {
            SettingsGroupContainer(title = tr("应用更新", "App Updates")) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val modes = listOf(
                        "auto" to tr("启动自动检查", "Auto on launch"),
                        "manual" to tr("仅手动检查", "Manual only")
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        modes.forEachIndexed { idx, (key, label) ->
                            SegmentedButton(
                                selected = settings.updateCheckMode == key,
                                onClick = {
                                    view.tickHaptic(hapticEnabled, segment = true)
                                    viewModel.setUpdateCheckMode(key)
                                },
                                shape = SegmentedButtonDefaults.itemShape(idx, modes.size),
                                label = { Text(label, maxLines = 1) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (updateInfo?.hasUpdate == true) {
                                tr("发现新版本 v${updateInfo.remoteVersionName}", "New version: v${updateInfo.remoteVersionName}")
                            } else {
                                tr("当前版本 v${AppInfo.VERSION_NAME}", "Current: v${AppInfo.VERSION_NAME}")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FilledTonalButton(
                            enabled = !isCheckingUpdate,
                            onClick = {
                                view.tickHaptic(hapticEnabled)
                                if (updateInfo?.hasUpdate == true) {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(updateInfo.htmlUrl)))
                                    }
                                } else {
                                    viewModel.checkForUpdatesNow { res ->
                                        res.onSuccess { info ->
                                            Toast.makeText(
                                                context,
                                                if (info.hasUpdate) {
                                                    if (isEn) "Update available: v${info.remoteVersionName}" else "发现新版本 v${info.remoteVersionName}"
                                                } else {
                                                    if (isEn) "Already up to date" else "已是最新版本"
                                                },
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }.onFailure {
                                            Toast.makeText(
                                                context,
                                                if (isEn) "Check failed" else "检查更新失败",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SystemUpdate,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                when {
                                    isCheckingUpdate -> tr("检查中...", "Checking...")
                                    updateInfo?.hasUpdate == true -> tr("前往下载", "Download")
                                    else -> tr("立即检查", "Check Now")
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubSettingsScaffold(
    title: String,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit
) {
    val view = LocalView.current
    Scaffold(
        topBar = {
            TopAppBar(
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
                title = { Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content
        )
    }
}

@Composable
private fun SettingsGroupContainer(
    title: String,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 6.dp)
        )
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(content = content)
        }
    }
}

@Composable
private fun SettingsHubRow(
    icon: ImageVector,
    variedShape: M3EShapePreset,
    unifiedShape: M3EShapePreset,
    iconStyle: SettingsIconStyle,
    variedContainerColor: Color,
    variedContentColor: Color,
    title: String,
    subtitle: String,
    hapticEnabled: Boolean,
    bouncyEnabled: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bouncyCombinedClickable(
                hapticEnabled = hapticEnabled,
                bouncyEnabled = bouncyEnabled,
                targetScale = 0.975f,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SettingsCategoryIcon(
            icon = icon,
            variedShape = variedShape,
            unifiedShape = unifiedShape,
            iconStyle = iconStyle,
            variedContainerColor = variedContainerColor,
            variedContentColor = variedContentColor
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    hapticEnabled: Boolean,
    bouncyEnabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val view = LocalView.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bouncyCombinedClickable(
                hapticEnabled = false,
                bouncyEnabled = bouncyEnabled,
                targetScale = 0.98f,
                onClick = {
                    view.toggleHaptic(hapticEnabled, checked = !checked)
                    onCheckedChange(!checked)
                }
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = { next ->
                view.toggleHaptic(hapticEnabled, checked = next)
                onCheckedChange(next)
            }
        )
    }
}
