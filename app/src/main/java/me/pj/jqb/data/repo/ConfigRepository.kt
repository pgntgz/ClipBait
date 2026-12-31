package me.pj.jqb.data.repo

import android.content.Context
import android.net.Uri
import android.util.AtomicFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import me.pj.jqb.model.ActionType
import me.pj.jqb.model.ConfigModel
import me.pj.jqb.model.RuleConfig
import me.pj.jqb.model.defaultDecoys
import java.io.File

class ConfigRepository(private val context: Context) {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val configFile: File
        get() = File(context.filesDir, "config.json")

    private val _configState = MutableStateFlow(loadConfig())
    val configState: StateFlow<ConfigModel> = _configState.asStateFlow()

    private val decoyUndoStack = ArrayDeque<List<String>>()
    private val _canUndoDecoy = MutableStateFlow(false)
    val canUndoDecoyState: StateFlow<Boolean> = _canUndoDecoy.asStateFlow()

    private fun recordDecoyUndoSnapshot(current: ConfigModel, decoyId: String) {
        val currentPool = current.decoys.firstOrNull { it.id == decoyId }?.pool ?: return
        synchronized(decoyUndoStack) {
            if (decoyUndoStack.lastOrNull() != currentPool) {
                if (decoyUndoStack.size >= 30) {
                    decoyUndoStack.removeFirst()
                }
                decoyUndoStack.addLast(currentPool)
                _canUndoDecoy.value = decoyUndoStack.isNotEmpty()
            }
        }
    }

    fun getConfig(): ConfigModel = _configState.value

    fun getRawConfigJson(): String {
        return json.encodeToString(getConfig())
    }

    fun loadConfig(): ConfigModel {
        return try {
            if (configFile.exists()) {
                val content = configFile.readText()
                val loaded = json.decodeFromString<ConfigModel>(content)
                val prefixRegex = Regex("^([【\\[](百科|百科词条)[】\\]])\\s*")
                // Migrate legacy Special:Random literal URL, chouxiang.world title boilerplate, and strip [百科]/[百科词条] prefixes
                val migratedDecoys = loaded.decoys.map { decoy ->
                    val cleanedPool = decoy.pool
                        .filterNot { it.contains("Special:Random", ignoreCase = true) }
                        .filterNot { it.trim() == "没有抽象段子的无聊世界" || it.contains("没有抽象段子的无聊世界") }
                        .map { it.replace(prefixRegex, "").trim() }
                        .filter { it.isNotBlank() }

                    if (decoy.pool.any { it.contains("Special:Random", ignoreCase = true) }) {
                        val defaultPool = defaultDecoys().firstOrNull()?.pool ?: emptyList()
                        decoy.copy(
                            strategy = "wiki_lucky",
                            pool = (defaultPool + cleanedPool).distinct()
                        )
                    } else if (cleanedPool != decoy.pool) {
                        val fallbackPool = if (cleanedPool.isEmpty() && decoy.id == "e_commerce_noise") {
                            defaultDecoys().firstOrNull()?.pool ?: emptyList()
                        } else {
                            cleanedPool.distinct()
                        }
                        decoy.copy(pool = fallbackPool)
                    } else {
                        decoy
                    }
                }
                val normalizedSettings = if (loaded.settings.updateCheckMode == "off") {
                    loaded.settings.copy(updateCheckMode = "manual")
                } else {
                    loaded.settings
                }
                val finalConfig = if (migratedDecoys != loaded.decoys || normalizedSettings != loaded.settings) {
                    loaded.copy(decoys = migratedDecoys, settings = normalizedSettings).also { saveConfigInternal(it) }
                } else {
                    loaded
                }
                finalConfig
            } else {
                val default = ConfigModel()
                saveConfigInternal(default)
                default
            }
        } catch (e: Exception) {
            e.printStackTrace()
            ConfigModel()
        }
    }

    suspend fun saveRawJson(jsonString: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val parsed = json.decodeFromString<ConfigModel>(jsonString)
            saveConfigInternal(parsed)
            _configState.value = parsed
            notifyConfigChanged()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateConfig(transform: (ConfigModel) -> ConfigModel) = withContext(Dispatchers.IO) {
        val updated = transform(_configState.value)
        saveConfigInternal(updated)
        _configState.value = updated
        notifyConfigChanged()
    }

    suspend fun setAppAction(packageName: String, action: ActionType, decoyId: String? = null) = withContext(Dispatchers.IO) {
        updateConfig { current ->
            val rules = current.rules.toMutableList()
            val cleanedRules = rules.mapNotNull { rule ->
                val remainingPackages = rule.packageNames.filterNot { it == packageName }
                if (remainingPackages.isEmpty()) null else rule.copy(packageNames = remainingPackages)
            }.toMutableList()

            cleanedRules.add(
                RuleConfig(
                    packageNames = listOf(packageName),
                    action = action.key,
                    decoyId = if (action == ActionType.SPOOF) (decoyId ?: "e_commerce_noise") else null,
                    smartFallback = null,
                    description = "用户自定义规则"
                )
            )
            current.copy(rules = cleanedRules)
        }
    }

    suspend fun resetAppToGlobalDefault(packageName: String) = withContext(Dispatchers.IO) {
        updateConfig { current ->
            val cleanedRules = current.rules.mapNotNull { rule ->
                val remainingPackages = rule.packageNames.filterNot { it == packageName }
                if (remainingPackages.isEmpty()) null else rule.copy(packageNames = remainingPackages)
            }
            current.copy(rules = cleanedRules)
        }
    }

    suspend fun applyBatchAppActions(actions: Map<String, ActionType>, description: String = "智能识别规则") = withContext(Dispatchers.IO) {
        if (actions.isEmpty()) return@withContext
        updateConfig { current ->
            val targetPackages = actions.keys
            val cleanedRules = current.rules.mapNotNull { rule ->
                val remaining = rule.packageNames.filterNot { it in targetPackages }
                if (remaining.isEmpty()) null else rule.copy(packageNames = remaining)
            }.toMutableList()

            val groupedByAction = actions.entries
                .groupBy({ it.value }, { it.key })

            groupedByAction.forEach { (action, pkgs) ->
                if (pkgs.isNotEmpty()) {
                    cleanedRules.add(
                        RuleConfig(
                            packageNames = pkgs.sorted(),
                            action = action.key,
                            decoyId = if (action == ActionType.SPOOF) "e_commerce_noise" else null,
                            smartFallback = null,
                            description = description
                        )
                    )
                }
            }
            current.copy(rules = cleanedRules)
        }
    }

    suspend fun setDefaultAction(action: ActionType) = withContext(Dispatchers.IO) {
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(defaultAction = action.key)
            )
        }
    }

    suspend fun setBypassCrossDeviceSync(enabled: Boolean) = withContext(Dispatchers.IO) {
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(bypassCrossDeviceSync = enabled)
            )
        }
    }

    suspend fun setBypassPasswordManagers(enabled: Boolean) = withContext(Dispatchers.IO) {
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(bypassPasswordManagers = enabled)
            )
        }
    }

    suspend fun setProtectionPaused(paused: Boolean) = withContext(Dispatchers.IO) {
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(protectionPaused = paused)
            )
        }
    }

    suspend fun resetAllCustomRules() = withContext(Dispatchers.IO) {
        updateConfig { current ->
            current.copy(rules = emptyList())
        }
    }

    suspend fun setThemeMode(mode: String) = withContext(Dispatchers.IO) {
        val valid = if (mode in setOf("system", "light", "dark")) mode else "system"
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(themeMode = valid)
            )
        }
    }

    suspend fun setAmoledBlack(enabled: Boolean) = withContext(Dispatchers.IO) {
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(amoledBlack = enabled)
            )
        }
    }

    suspend fun setDynamicColor(enabled: Boolean) = withContext(Dispatchers.IO) {
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(dynamicColor = enabled)
            )
        }
    }

    suspend fun setColorSeed(seed: String) = withContext(Dispatchers.IO) {
        val valid = if (seed in setOf("teal", "blue", "violet", "amber", "rose", "forest", "indigo", "slate")) seed else "teal"
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(colorSeed = valid)
            )
        }
    }

    suspend fun setUiShapeStyle(style: String) = withContext(Dispatchers.IO) {
        val valid = if (style in setOf("expressive", "balanced", "crisp")) style else "expressive"
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(uiShapeStyle = valid)
            )
        }
    }

    suspend fun setSettingsIconStyle(style: String) = withContext(Dispatchers.IO) {
        val valid = if (style in setOf("unified_tonal", "colorful_unified", "minimal_plain", "outlined_frame", "expressive_varied")) style else "colorful_unified"
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(settingsIconStyle = valid)
            )
        }
    }

    suspend fun setSettingsIconShape(shape: String) = withContext(Dispatchers.IO) {
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(settingsIconShape = shape)
            )
        }
    }

    suspend fun setBouncyMotionEnabled(enabled: Boolean) = withContext(Dispatchers.IO) {
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(bouncyMotionEnabled = enabled)
            )
        }
    }

    suspend fun setCardStyle(style: String) = withContext(Dispatchers.IO) {
        val valid = if (style in setOf("tonal", "outlined", "elevated")) style else "tonal"
        updateConfig { current ->
            current.copy(settings = current.settings.copy(cardStyle = valid))
        }
    }

    suspend fun setListDensity(density: String) = withContext(Dispatchers.IO) {
        val valid = if (density in setOf("compact", "comfortable", "spacious")) density else "comfortable"
        updateConfig { current ->
            current.copy(settings = current.settings.copy(listDensity = valid))
        }
    }

    suspend fun setDedupeWindowMs(ms: Long) = withContext(Dispatchers.IO) {
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(
                    smartDetect = current.settings.smartDetect.copy(dedupeWindowMs = ms.coerceIn(100L, 10_000L))
                )
            )
        }
    }

    suspend fun setPosterLayout(layout: String) = withContext(Dispatchers.IO) {
        val valid = if (layout in setOf("classic", "split_dual", "vendor_grid", "minimal_card")) layout else "classic"
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(
                    auditLog = current.settings.auditLog.copy(posterLayout = valid)
                )
            )
        }
    }

    suspend fun setPosterTheme(theme: String) = withContext(Dispatchers.IO) {
        val valid = if (theme in setOf("emerald", "editorial_light", "crimson_gold", "obsidian")) theme else "emerald"
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(
                    auditLog = current.settings.auditLog.copy(posterTheme = valid)
                )
            )
        }
    }

    suspend fun setPosterTopCount(count: Int) = withContext(Dispatchers.IO) {
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(
                    auditLog = current.settings.auditLog.copy(posterTopCount = count.coerceIn(3, 12))
                )
            )
        }
    }

    suspend fun setAlertCooldownMs(ms: Long) = withContext(Dispatchers.IO) {
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(
                    auditLog = current.settings.auditLog.copy(alertCooldownMs = ms.coerceIn(500L, 30_000L))
                )
            )
        }
    }

    suspend fun setDefaultBoardTab(tab: Int) = withContext(Dispatchers.IO) {
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(
                    auditLog = current.settings.auditLog.copy(defaultBoardTab = tab.coerceIn(0, 2))
                )
            )
        }
    }

    suspend fun setMaxDisplayRecords(limit: Int) = withContext(Dispatchers.IO) {
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(
                    auditLog = current.settings.auditLog.copy(maxDisplayRecords = limit.coerceIn(50, 1000))
                )
            )
        }
    }

    suspend fun setSwipeNavigationEnabled(enabled: Boolean) = withContext(Dispatchers.IO) {
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(swipeNavigationEnabled = enabled)
            )
        }
    }

    suspend fun setPageTransitionStyle(style: String) = withContext(Dispatchers.IO) {
        val valid = if (style in setOf("snappy", "smooth", "none")) style else "snappy"
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(pageTransitionStyle = valid)
            )
        }
    }

    suspend fun setLanguage(language: String) = withContext(Dispatchers.IO) {
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(language = language)
            )
        }
    }

    suspend fun setUpdateCheckMode(mode: String) = withContext(Dispatchers.IO) {
        val valid = if (mode == "manual") "manual" else "auto"
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(updateCheckMode = valid)
            )
        }
    }

    suspend fun markUpdateCheckedNow(timestamp: Long = System.currentTimeMillis()) = withContext(Dispatchers.IO) {
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(lastUpdateCheckTime = timestamp)
            )
        }
    }

    suspend fun setSmartFallbackAction(fallbackKey: String) = withContext(Dispatchers.IO) {
        updateConfig { current ->
            // Also clear hardcoded smartFallback on existing smart rules so the global setting applies everywhere
            val updatedRules = current.rules.map { rule ->
                if (rule.action == "smart") rule.copy(smartFallback = null) else rule
            }
            current.copy(
                settings = current.settings.copy(
                    smartDetect = current.settings.smartDetect.copy(fallbackAction = fallbackKey)
                ),
                rules = updatedRules
            )
        }
    }

    suspend fun setDecoyCacheMs(cacheMs: Long) = withContext(Dispatchers.IO) {
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(
                    smartDetect = current.settings.smartDetect.copy(decoyCacheMs = cacheMs.coerceIn(0L, 60_000L))
                )
            )
        }
    }

    suspend fun setDeepAnalysisEnabled(enabled: Boolean) = withContext(Dispatchers.IO) {
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(
                    auditLog = current.settings.auditLog.copy(deepAnalysis = enabled)
                )
            )
        }
    }

    suspend fun setFavoriteLeaderboardEnabled(enabled: Boolean) = withContext(Dispatchers.IO) {
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(
                    auditLog = current.settings.auditLog.copy(favoriteLeaderboardEnabled = enabled)
                )
            )
        }
    }

    suspend fun setShowInterceptToast(enabled: Boolean) = withContext(Dispatchers.IO) {
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(
                    auditLog = current.settings.auditLog.copy(
                        showInterceptToast = enabled,
                        interceptAlertMode = if (enabled) "toast" else "off"
                    )
                )
            )
        }
    }

    suspend fun setInterceptAlertMode(mode: String) = withContext(Dispatchers.IO) {
        val validMode = if (mode in setOf("off", "toast", "notification", "dialog")) mode else "off"
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(
                    auditLog = current.settings.auditLog.copy(
                        interceptAlertMode = validMode,
                        showInterceptToast = validMode == "toast"
                    )
                )
            )
        }
    }

    suspend fun setConfettiEnabled(enabled: Boolean) = withContext(Dispatchers.IO) {
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(
                    auditLog = current.settings.auditLog.copy(confettiEnabled = enabled)
                )
            )
        }
    }

    suspend fun setHapticEnabled(enabled: Boolean) = withContext(Dispatchers.IO) {
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(
                    auditLog = current.settings.auditLog.copy(hapticEnabled = enabled)
                )
            )
        }
    }

    suspend fun setTrustWindowMs(windowMs: Long) = withContext(Dispatchers.IO) {
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(
                    smartDetect = current.settings.smartDetect.copy(trustWindowMs = windowMs.coerceIn(100L, 2000L))
                )
            )
        }
    }

    suspend fun setResumeWindowMs(windowMs: Long) = withContext(Dispatchers.IO) {
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(
                    smartDetect = current.settings.smartDetect.copy(resumeWindowMs = windowMs.coerceIn(500L, 6000L))
                )
            )
        }
    }

    suspend fun setRetentionDays(days: Int) = withContext(Dispatchers.IO) {
        val normalized = if (days <= 0) 0 else days.coerceIn(1, 365)
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(
                    auditLog = current.settings.auditLog.copy(retentionDays = normalized)
                )
            )
        }
    }

    suspend fun setPeriodicPosterEnabled(enabled: Boolean) = withContext(Dispatchers.IO) {
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(
                    auditLog = current.settings.auditLog.copy(periodicPosterEnabled = enabled)
                )
            )
        }
    }

    suspend fun setPosterIntervalDays(days: Int) = withContext(Dispatchers.IO) {
        val validDays = days.coerceIn(1, 365)
        val autoStyle = if (validDays >= 180) "year" else "month"
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(
                    auditLog = current.settings.auditLog.copy(
                        posterIntervalDays = validDays,
                        posterPeriodStyle = autoStyle
                    )
                )
            )
        }
    }

    suspend fun setPosterPeriodStyle(style: String) = withContext(Dispatchers.IO) {
        val validStyle = if (style == "year") "year" else "month"
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(
                    auditLog = current.settings.auditLog.copy(posterPeriodStyle = validStyle)
                )
            )
        }
    }

    suspend fun markPosterGeneratedNow(timestamp: Long = System.currentTimeMillis()) = withContext(Dispatchers.IO) {
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(
                    auditLog = current.settings.auditLog.copy(lastPosterGeneratedAt = timestamp)
                )
            )
        }
    }

    suspend fun setAuditLogEnabled(enabled: Boolean) = withContext(Dispatchers.IO) {
        updateConfig { current ->
            current.copy(
                settings = current.settings.copy(
                    auditLog = current.settings.auditLog.copy(enabled = enabled)
                )
            )
        }
    }

    suspend fun removeDecoyEntry(decoyId: String, entry: String) = withContext(Dispatchers.IO) {
        updateConfig { current ->
            recordDecoyUndoSnapshot(current, decoyId)
            current.copy(decoys = current.decoys.map { decoy ->
                if (decoy.id == decoyId) decoy.copy(pool = decoy.pool - entry) else decoy
            })
        }
    }

    suspend fun removeDecoyEntries(decoyId: String, entriesToRemove: Set<String>) = withContext(Dispatchers.IO) {
        if (entriesToRemove.isEmpty()) return@withContext
        updateConfig { current ->
            recordDecoyUndoSnapshot(current, decoyId)
            current.copy(decoys = current.decoys.map { decoy ->
                if (decoy.id == decoyId) decoy.copy(pool = decoy.pool.filterNot { it in entriesToRemove }) else decoy
            })
        }
    }

    suspend fun resetDecoyPoolToDefault(decoyId: String) = withContext(Dispatchers.IO) {
        val defaultPool = defaultDecoys().firstOrNull { it.id == decoyId }?.pool ?: emptyList()
        updateConfig { current ->
            recordDecoyUndoSnapshot(current, decoyId)
            current.copy(decoys = current.decoys.map { decoy ->
                if (decoy.id == decoyId) decoy.copy(pool = defaultPool) else decoy
            })
        }
    }

    suspend fun appendDecoyEntries(decoyId: String, newEntries: List<String>) = withContext(Dispatchers.IO) {
        if (newEntries.isEmpty()) return@withContext
        updateConfig { current ->
            recordDecoyUndoSnapshot(current, decoyId)
            val updatedDecoys = current.decoys.map { decoy ->
                if (decoy.id == decoyId) {
                    decoy.copy(pool = (newEntries + decoy.pool).distinct())
                } else {
                    decoy
                }
            }
            current.copy(decoys = updatedDecoys)
        }
    }

    suspend fun undoLastDecoyChange(decoyId: String = "e_commerce_noise"): Boolean = withContext(Dispatchers.IO) {
        val previousPool: List<String> = synchronized(decoyUndoStack) {
            if (decoyUndoStack.isEmpty()) return@withContext false
            val popped = decoyUndoStack.removeLast()
            _canUndoDecoy.value = decoyUndoStack.isNotEmpty()
            popped
        }
        updateConfig { current ->
            current.copy(decoys = current.decoys.map { decoy ->
                if (decoy.id == decoyId) decoy.copy(pool = previousPool) else decoy
            })
        }
        true
    }

    fun hasCustomRule(packageName: String): Boolean {
        return _configState.value.rules.any { it.packageNames.contains(packageName) }
    }

    fun getActionForPackage(packageName: String): ActionType {
        val config = _configState.value
        val matchedRule = config.rules.firstOrNull { it.packageNames.contains(packageName) }
        return if (matchedRule != null) {
            ActionType.fromKey(matchedRule.action)
        } else {
            ActionType.fromKey(config.settings.defaultAction)
        }
    }

    private fun saveConfigInternal(config: ConfigModel) {
        try {
            val serialized = json.encodeToString(config)
            val atomicFile = AtomicFile(configFile)
            val fos = atomicFile.startWrite()
            try {
                fos.write(serialized.toByteArray(Charsets.UTF_8))
                atomicFile.finishWrite(fos)
            } catch (t: Throwable) {
                atomicFile.failWrite(fos)
                throw t
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun broadcastConfigToSystemServer() {
        try {
            val intent = android.content.Intent(me.pj.jqb.data.receiver.AuditLogReceiver.ACTION_CONFIG_UPDATED).apply {
                setPackage("android")
                putExtra("config_json", getRawConfigJson())
            }
            context.sendBroadcast(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun notifyConfigChanged() {
        try {
            context.contentResolver.notifyChange(
                Uri.parse("content://io.github.pgntgz.clipbait.provider.config/rules"),
                null
            )
            broadcastConfigToSystemServer()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    companion object {
        @Volatile
        private var instance: ConfigRepository? = null

        fun getInstance(context: Context): ConfigRepository {
            return instance ?: synchronized(this) {
                instance ?: ConfigRepository(context.applicationContext).also { instance = it }
            }
        }
    }
}
