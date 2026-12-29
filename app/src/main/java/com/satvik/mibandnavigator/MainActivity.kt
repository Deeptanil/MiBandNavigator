package com.satvik.mibandnavigator

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch

// Core color theme (UI/UX Pro Max OLED-friendly dark slate hierarchy)
val SlateBackground = Color(0xFF0B1120)
val SlateCard = Color(0xFF162033)
val CardBorder = Color.White.copy(alpha = 0.06f)
val CyanAccent = Color(0xFF22D3EE)
val TextActive = Color(0xFFF8FAFC)
val TextGray = Color(0xFF94A3B8)
val SuccessGreen = Color(0xFF10B981)

class MainActivity : ComponentActivity() {
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        UpdateCheckReceiver.scheduleDaily(this)
        handleUpdateInstallIntent(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        requestRuntimePermissions()
        setContent {
            val colorScheme = darkColorScheme(
                background = SlateBackground,
                surface = SlateBackground,
                primary = CyanAccent,
                onBackground = TextActive,
                surfaceVariant = SlateCard
            )

            MaterialTheme(colorScheme = colorScheme) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    MainAppController(onRequestRuntimePermissions = { requestRuntimePermissions() })
                }
            }
        }
    }

    private fun requestRuntimePermissions() {
        val permissions = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_CONNECT)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (permissions.isNotEmpty()) {
            permissionLauncher.launch(permissions.toTypedArray())
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleUpdateInstallIntent(intent)
    }

    private fun handleUpdateInstallIntent(intent: Intent?) {
        val buildCode = intent?.getLongExtra(AppUpdater.EXTRA_INSTALL_UPDATE_BUILD, -1L) ?: -1L
        if (buildCode > 0L) {
            intent?.removeExtra(AppUpdater.EXTRA_INSTALL_UPDATE_BUILD)
            AppUpdater.installCachedBuild(this, buildCode)
        }
    }
}

@Composable
fun MainAppController(onRequestRuntimePermissions: () -> Unit = {}) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sharedPrefs = remember { context.getSharedPreferences("NavSettings", Context.MODE_PRIVATE) }
    var showOnboarding by remember { mutableStateOf(!sharedPrefs.getBoolean("onboarding_completed", false)) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var isDownloading by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }
    var isCachedReady by remember { mutableStateOf(false) }
    var updateError by remember { mutableStateOf<String?>(null) }

    fun handleDetectedUpdate(update: AppUpdateInfo, fromManualCheck: Boolean = false) {
        if (!fromManualCheck && AppUpdater.isVersionSkipped(context, update.buildCode)) return
        AppUpdater.cleanupSupersededUpdates(context, update.buildCode)
        availableUpdate = update
        val alreadyCached = AppUpdater.isUpdateCached(context, update)
        isCachedReady = alreadyCached
        updateError = null
        if (alreadyCached) {
            if (fromManualCheck || AppUpdater.shouldNotifyReady(context, update.buildCode)) {
                AppUpdater.notifyUpdateReady(context, update)
            }
            return
        }
        if (fromManualCheck || AppUpdater.shouldNotifyAvailable(context, update.buildCode)) {
            AppUpdater.notifyUpdateAvailable(context, update)
        }
        if (!isDownloading) {
            isDownloading = true
            downloadProgress = 0f
            scope.launch {
                val ok = AppUpdater.downloadAndInstall(
                    context = context,
                    update = update,
                    autoLaunchInstaller = false
                ) { p ->
                    downloadProgress = p
                }
                isDownloading = false
                isCachedReady = AppUpdater.isUpdateCached(context, update)
                if (isCachedReady) {
                    AppUpdater.notifyUpdateReady(context, update)
                } else if (!ok) {
                    updateError = "Auto-download failed. Tap to retry."
                }
            }
        }
    }

    fun skipDetectedUpdate(update: AppUpdateInfo) {
        AppUpdater.skipUpdate(context, update.buildCode)
        availableUpdate = null
        isDownloading = false
        downloadProgress = 0f
        isCachedReady = false
        updateError = null
    }

    LaunchedEffect(Unit) {
        AppUpdater.cleanupAppliedUpdates(context)
        val update = AppUpdater.checkForUpdate(context)
        if (update != null) {
            handleDetectedUpdate(update)
        }
    }

    fun startDownloadOrInstall(update: AppUpdateInfo) {
        if (AppUpdater.isUpdateCached(context, update)) {
            isCachedReady = true
            AppUpdater.installCachedUpdate(context, update)
            return
        }
        if (isDownloading) return
        isDownloading = true
        updateError = null
        scope.launch {
            val ok = AppUpdater.downloadAndInstall(
                context = context,
                update = update,
                autoLaunchInstaller = true
            ) { p ->
                downloadProgress = p
            }
            isDownloading = false
            isCachedReady = AppUpdater.isUpdateCached(context, update)
            if (!ok) {
                updateError = "Download failed. Tap to retry."
            }
        }
    }

    if (showOnboarding) {
        OnboardingWizard(
            onRequestRuntimePermissions = onRequestRuntimePermissions,
            onFinish = {
                sharedPrefs.edit().putBoolean("onboarding_completed", true).apply()
                showOnboarding = false
            }
        )
        return
    }

    Scaffold(
        containerColor = SlateBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = { AppNavigationBar(selectedTab) { selectedTab = it } }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            when (selectedTab) {
                0 -> NavigateScreen(
                    availableUpdate = availableUpdate,
                    isCachedReady = isCachedReady,
                    isDownloading = isDownloading,
                    downloadProgress = downloadProgress,
                    onUpdateBannerClick = {
                        availableUpdate?.let { update ->
                            if (isCachedReady) startDownloadOrInstall(update) else selectedTab = 2
                        }
                    },
                    onSkipUpdate = {
                        availableUpdate?.let(::skipDetectedUpdate)
                    }
                )
                1 -> SetupScreen(onRerunOnboarding = { showOnboarding = true })
                2 -> SettingsScreen(
                    availableUpdate = availableUpdate,
                    isCachedReady = isCachedReady,
                    isDownloading = isDownloading,
                    downloadProgress = downloadProgress,
                    updateError = updateError,
                    onUpdateFound = { update -> handleDetectedUpdate(update, fromManualCheck = true) },
                    onActionUpdate = { update -> startDownloadOrInstall(update) },
                    onSkipUpdate = { update -> skipDetectedUpdate(update) }
                )
            }
        }
    }
}

// ==========================================
// DYNAMIC MI BAND ICON (Canvas + Vector)
// ==========================================
@Composable
fun MiBandIcon(modifier: Modifier = Modifier, tint: Color = Color.White, showTick: Boolean = false) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // IMPORTANT FIX: Base all widths on 'h' (height) instead of 'w'.
            // This prevents the icon from stretching into a "square" when placed
            // inside a square modifier, keeping the sleek Mi Band shape.
            val sw = h * 0.015f // Dynamic stroke width

            val cx = w / 2f
            val cy = h / 2f

            // Sleek Body dimensions
            val bodyH = h * 0.65f
            val bodyW = bodyH * 0.45f
            val bodyL = cx - bodyW / 2f
            val bodyR = cx + bodyW / 2f
            val bodyT = cy - bodyH / 2f
            val bodyB = cy + bodyH / 2f

            // Strap dimensions (slightly narrower than the main body)
            val strapW = bodyW * 0.85f
            val strapL = cx - strapW / 2f
            val strapR = cx + strapW / 2f
            val topY = h * 0.05f
            val bottomY = h * 0.95f

            // ==========================================
            // 1. OUTER STRAP & SILHOUETTE
            // ==========================================
            val outerPath = androidx.compose.ui.graphics.Path().apply {
                // Top strap edge
                moveTo(strapL, topY + strapW * 0.1f)
                quadraticTo(cx, topY - strapW * 0.1f, strapR, topY + strapW * 0.1f)

                // Right strap smoothly curving down to the tracker body
                cubicTo(
                    strapR, bodyT - bodyW * 0.3f,
                    bodyR, bodyT - bodyW * 0.1f,
                    bodyR, bodyT + bodyW / 2f
                )

                // Right body edge
                lineTo(bodyR, bodyB - bodyW / 2f)

                // Right body smoothly curving down to the bottom strap
                cubicTo(
                    bodyR, bodyB + bodyW * 0.1f,
                    strapR, bodyB + bodyW * 0.3f,
                    strapR, bottomY - strapW * 0.1f
                )

                // Bottom strap edge
                quadraticTo(cx, bottomY + strapW * 0.1f, strapL, bottomY - strapW * 0.1f)

                // Left bottom strap curving up to the body
                cubicTo(
                    strapL, bodyB + bodyW * 0.3f,
                    bodyL, bodyB + bodyW * 0.1f,
                    bodyL, bodyB - bodyW / 2f
                )

                // Left body edge
                lineTo(bodyL, bodyT + bodyW / 2f)

                // Left body curving up to the top strap
                cubicTo(
                    bodyL, bodyT - bodyW * 0.1f,
                    strapL, bodyT - bodyW * 0.3f,
                    strapL, topY + strapW * 0.1f
                )
                close()
            }

            // Draw Outer Glow + Solid Line
            drawPath(path = outerPath, color = tint.copy(alpha = 0.3f), style = Stroke(width = sw * 2.5f))
            drawPath(path = outerPath, color = tint, style = Stroke(width = sw))

            // ==========================================
            // 2. INNER SCREEN PILL
            // ==========================================
            val innerH = bodyH * 0.82f
            val innerW = bodyW * 0.82f
            val innerOffset = Offset(cx - innerW / 2f, cy - innerH / 2f)
            val innerSize = Size(innerW, innerH)
            val innerRadius = CornerRadius(innerW / 2f, innerW / 2f)

            // Draw Inner Glow + Solid Line
            drawRoundRect(
                color = tint.copy(alpha = 0.3f),
                topLeft = innerOffset,
                size = innerSize,
                cornerRadius = innerRadius,
                style = Stroke(width = sw * 2.5f)
            )
            drawRoundRect(
                color = tint,
                topLeft = innerOffset,
                size = innerSize,
                cornerRadius = innerRadius,
                style = Stroke(width = sw)
            )

            // ==========================================
            // 3. SHARP GEOMETRIC CHECKMARK
            // ==========================================
            if (showTick) {
                val tickPath = androidx.compose.ui.graphics.Path().apply {
                    moveTo(cx - innerW * 0.25f, cy + innerH * 0.05f)
                    lineTo(cx - innerW * 0.05f, cy + innerH * 0.22f)
                    lineTo(cx + innerW * 0.32f, cy - innerH * 0.15f)
                }

                val tickColor = SuccessGreen

                // Draw Tick Glow + Solid Line
                drawPath(
                    path = tickPath,
                    color = tickColor.copy(alpha = 0.4f),
                    style = Stroke(width = sw * 3f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = tickPath,
                    color = tickColor,
                    style = Stroke(width = sw * 1.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
    }
}

// ==========================================
// SCREEN 1: NAVIGATE
// ==========================================
@Composable
fun NavigateScreen(
    availableUpdate: AppUpdateInfo? = null,
    isCachedReady: Boolean = false,
    isDownloading: Boolean = false,
    downloadProgress: Float = 0f,
    onUpdateBannerClick: () -> Unit = {},
    onSkipUpdate: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val sharedPrefs = remember { context.getSharedPreferences("NavSettings", Context.MODE_PRIVATE) }
    var hasPermission by remember { mutableStateOf(false) }
    var isBatteryUnrestricted by remember { mutableStateOf(true) }
    var isServicePaused by remember {
        mutableStateOf(sharedPrefs.getBoolean(NavigatorPauseTileService.PREF_NAV_PAUSED, false))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isServicePaused = sharedPrefs.getBoolean(NavigatorPauseTileService.PREF_NAV_PAUSED, false)
                val enabledListeners = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
                hasPermission = enabledListeners?.contains(context.packageName) == true
                if (hasPermission && !isServicePaused && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    try {
                        android.service.notification.NotificationListenerService.requestRebind(
                            android.content.ComponentName(context, NavigationService::class.java)
                        )
                    } catch (_: Exception) {
                    }
                }
                val pm = context.getSystemService(android.os.PowerManager::class.java)
                isBatteryUnrestricted = pm?.isIgnoringBatteryOptimizations(context.packageName) ?: true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HeaderSection(isListening = hasPermission, isPaused = isServicePaused)
        Spacer(modifier = Modifier.height(14.dp))
        if (!hasPermission) {
            ReadyCard(
                hasPermission = false,
                onEnableClick = { context.startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")) }
            )
            Spacer(modifier = Modifier.height(14.dp))
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isServicePaused) Color(0xFFF59E0B).copy(alpha = 0.12f) else SlateCard
                ),
                border = BorderStroke(
                    1.dp,
                    if (isServicePaused) Color(0xFFF59E0B).copy(alpha = 0.4f) else CardBorder
                )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = if (isServicePaused) "Service Disabled" else "Listening for Navigation",
                            color = TextActive,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isServicePaused) {
                                "Watch alerts & Bluetooth checks are paused."
                            } else {
                                "Relaying Maps, Waze, OsmAnd, Mappls & GPX turns to your watch."
                            },
                            color = if (isServicePaused) Color(0xFFFBBF24) else TextGray,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                    if (isServicePaused) {
                        Button(
                            onClick = {
                                isServicePaused = false
                                sharedPrefs.edit().putBoolean(NavigatorPauseTileService.PREF_NAV_PAUSED, false).apply()
                                context.sendBroadcast(
                                    Intent(NavigatorPauseTileService.ACTION_PAUSE_CHANGED).setPackage(context.packageName)
                                )
                                WristNavWidgetProvider.refreshAll(context)
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                                    runCatching {
                                        android.service.quicksettings.TileService.requestListeningState(
                                            context,
                                            android.content.ComponentName(context, NavigatorPauseTileService::class.java)
                                        )
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CyanAccent),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text("Enable", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                isServicePaused = true
                                sharedPrefs.edit().putBoolean(NavigatorPauseTileService.PREF_NAV_PAUSED, true).apply()
                                context.sendBroadcast(
                                    Intent(NavigatorPauseTileService.ACTION_PAUSE_CHANGED).setPackage(context.packageName)
                                )
                                WristNavWidgetProvider.refreshAll(context)
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                                    runCatching {
                                        android.service.quicksettings.TileService.requestListeningState(
                                            context,
                                            android.content.ComponentName(context, NavigatorPauseTileService::class.java)
                                        )
                                    }
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text("Disable", color = TextActive, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
        if (hasPermission && !isBatteryUnrestricted) {
            Spacer(modifier = Modifier.height(12.dp))
            Card(
                modifier = Modifier.fillMaxWidth().clickable {
                    try {
                        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                            data = Uri.parse("package:${context.packageName}")
                        }
                        context.startActivity(intent)
                    } catch (_: Exception) {
                        context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF59E0B).copy(alpha = 0.14f)),
                border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.BatteryAlert, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Background Battery Restricted", color = TextActive, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("Tap to allow unrestricted battery so Android doesn't kill navigation detection", color = Color(0xFFFBBF24), fontSize = 11.sp, lineHeight = 15.sp)
                    }
                }
            }
        }
        if (availableUpdate != null) {
            Spacer(modifier = Modifier.height(14.dp))
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onUpdateBannerClick() },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CyanAccent.copy(alpha = 0.14f)),
                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = when {
                                        isCachedReady -> "Update v${availableUpdate.versionName} Ready"
                                        isDownloading -> "Downloading Update v${availableUpdate.versionName}"
                                        else -> "Update v${availableUpdate.versionName} Available"
                                    },
                                    color = TextActive,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = when {
                                        isCachedReady -> "Tap here to install now"
                                        isDownloading -> "${(downloadProgress * 100).toInt()}% downloaded in background"
                                        else -> "Tap to view in Settings"
                                    },
                                    color = CyanAccent,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TextButton(
                                onClick = onSkipUpdate,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text("Skip", color = TextGray, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                            if (isCachedReady) {
                                Surface(color = CyanAccent, shape = RoundedCornerShape(8.dp)) {
                                    Text(
                                        "Install",
                                        color = Color.Black,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (isDownloading) {
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { downloadProgress },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        var rideStats by remember { mutableStateOf(RideStatsStore.read(sharedPrefs)) }
        LaunchedEffect(hasPermission, isServicePaused) {
            rideStats = RideStatsStore.read(sharedPrefs)
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SlateCard),
            border = BorderStroke(1.dp, CardBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "RIDE SUMMARY",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = CyanAccent,
                        letterSpacing = 1.sp
                    )
                    if (rideStats.totalTurns > 0 || rideStats.totalRides > 0) {
                        Text(
                            "Reset",
                            fontSize = 11.sp,
                            color = TextGray,
                            modifier = Modifier.clickable {
                                RideStatsStore.reset(sharedPrefs)
                                rideStats = RideStatsStore.read(sharedPrefs)
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Text("${rideStats.totalRides}", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = TextActive)
                        Text("Rides", fontSize = 11.sp, color = TextGray)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Text("${rideStats.totalTurns}", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = CyanAccent)
                        Text("Turns", fontSize = 11.sp, color = TextGray)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        val kmText = "${"%.1f".format(rideStats.totalDistanceMeters / 1000.0)} km"
                        Text(kmText, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = TextActive)
                        Text("Distance", fontSize = 11.sp, color = TextGray)
                    }
                }
                if (rideStats.lastWatchName.isNotBlank() || GpxNavigationTracker.isRunning) {
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.05f))
                    Spacer(modifier = Modifier.height(8.dp))
                    val summaryFooter = if (GpxNavigationTracker.isRunning) {
                        "Live GPX active: ${GpxNavigationTracker.activeRouteName}"
                    } else if (rideStats.lastRideDurationMinutes > 0) {
                        "Last ride: ${rideStats.lastRideDurationMinutes} min • ${rideStats.lastWatchName}"
                    } else {
                        "Last watch: ${rideStats.lastWatchName}"
                    }
                    Text(summaryFooter, fontSize = 11.sp, color = TextGray)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        TestNavigationSection()
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun ReadyCard(hasPermission: Boolean, onEnableClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = SlateCard)) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MiBandIcon(
                    modifier = Modifier.size(54.dp),
                    tint = if (hasPermission) CyanAccent else TextGray,
                    showTick = hasPermission
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (hasPermission) "Listening for Navigation" else "Notification Access Needed",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextActive
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (hasPermission) {
                            "Relaying Maps, Waze, OsmAnd & Mappls turns to your watch."
                        } else {
                            "Grant Notification Access so Wrist Navigator can read active turns."
                        },
                        fontSize = 12.sp,
                        color = TextGray,
                        lineHeight = 16.sp
                    )
                }
            }
            if (!hasPermission) {
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onEnableClick,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = CyanAccent)
                ) {
                    Text("Grant Notification Access", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ==========================================
// SCREEN 2: SETUP
// ==========================================
@Composable
fun SetupScreen(onRerunOnboarding: () -> Unit = {}) {
    val context = LocalContext.current
    fun openUrl(url: String) {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    Column(
        modifier = Modifier.fillMaxSize().background(SlateBackground).padding(20.dp).verticalScroll(rememberScrollState())
    ) {
        Text("Setup Guide", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = TextActive, modifier = Modifier.padding(top = 8.dp, bottom = 6.dp))
        Text("Connect Maps, Waze, OsmAnd or Mappls to your watch.", color = TextGray, fontSize = 14.sp, modifier = Modifier.padding(bottom = 16.dp))

        FilledTonalButton(
            onClick = onRerunOnboarding,
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = CyanAccent.copy(alpha = 0.14f),
                contentColor = CyanAccent
            )
        ) {
            Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Re-run Setup Wizard", fontWeight = FontWeight.Bold)
        }

        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = SlateCard)) {
            Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Map, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(30.dp))
                    Text("Maps", fontSize = 10.sp, color = TextGray, modifier = Modifier.padding(top = 4.dp))
                }
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = TextGray, modifier = Modifier.size(16.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(30.dp))
                    Text("MiBand Nav", fontSize = 10.sp, color = TextGray, modifier = Modifier.padding(top = 4.dp))
                }
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = TextGray, modifier = Modifier.size(16.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    MiBandIcon(modifier = Modifier.size(30.dp), tint = CyanAccent, showTick = false)
                    Text("Mi Band", fontSize = 10.sp, color = TextGray, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text("SETUP STEPS", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextGray, letterSpacing = 1.sp, modifier = Modifier.padding(bottom = 12.dp))

        SetupStepCard(step = "1", icon = Icons.Default.Settings, title = "Grant Permissions", desc = "Allow Notification Access, Bluetooth, and Notifications so the app can read turns and send them to your watch.")
        SetupStepCard(step = "2", icon = Icons.Default.NotificationsActive, title = "Enable Alerts in Your Watch App", desc = "Turn on app notifications for Wrist Navigator inside Gadgetbridge, Zepp, Mi Fitness, or your watch's companion app.")
        SetupStepCard(step = "3", icon = Icons.Default.Vibration, title = "Smart Vibration Control (Optional)", desc = "In Gadgetbridge -> Developer options, allow 3rd-party apps to change settings and restart Gadgetbridge for gentle turn vibrations.")
        SetupStepCard(step = "4", icon = Icons.Default.Tune, title = "Pick Style & Driving Side", desc = "Choose 1-Line, Classic, Solid Arrow, or HD Icons (with MiBand5_Tiles_v7.ft), toggle Road Name / ETA, and pick Left or Right hand drive.")
        SetupStepCard(step = "5", icon = Icons.Default.Navigation, title = "Test & Ride", desc = "Send a quick test alert on the Navigate tab, then start Google Maps, Waze, OsmAnd, or Mappls.")

        Spacer(modifier = Modifier.height(24.dp))
        Text("GUIDES & RESOURCES", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextGray, letterSpacing = 1.sp, modifier = Modifier.padding(bottom = 12.dp))

        GuideLinkCard(
            title = "Full Setup & Watch Guide",
            subtitle = "Step-by-step pairing, smart vibrations, and install help",
            icon = Icons.AutoMirrored.Filled.MenuBook,
            onClick = { openUrl("https://github.com/Deeptanil/WristNavigator/blob/master/docs/GUIDE.md") }
        )
        GuideLinkCard(
            title = "Gadgetbridge Pairing Help",
            subtitle = "How to connect Mi Band / Amazfit watches to Gadgetbridge",
            icon = Icons.Default.BluetoothConnected,
            onClick = { openUrl("https://gadgetbridge.org/basics/pairing/huami-xiaomi-server/") }
        )
        GuideLinkCard(
            title = "Auth Key Finder",
            subtitle = "Get your band's pairing key for Gadgetbridge",
            icon = Icons.Default.VpnKey,
            onClick = { openUrl("https://xiaomikey.mmk.pw/") }
        )
        GuideLinkCard(
            title = "HD Icons Font for Mi Band 5",
            subtitle = "Install MiBand5_Tiles_v7.ft for crisp 4x4 HD arrow icons",
            icon = Icons.Default.FontDownload,
            onClick = { openUrl("https://github.com/Deeptanil/WristNavigator/blob/master/docs/GUIDE.md#4-custom-ft-fonts-bold-block--pixel-tiles--mi-band-5-only") }
        )
        GuideLinkCard(
            title = "Supported Watches List",
            subtitle = "Check which features work on your watch model",
            icon = Icons.Default.Watch,
            onClick = { openUrl("https://github.com/Deeptanil/WristNavigator/blob/master/docs/GUIDE.md#6-watch-compatibility-matrix") }
        )
        GuideLinkCard(
            title = "Download Updates",
            subtitle = "See what's new and download the latest app releases",
            icon = Icons.Default.SystemUpdate,
            onClick = { openUrl("https://github.com/Deeptanil/WristNavigator/releases") }
        )

        Spacer(modifier = Modifier.height(24.dp))
        Text("COMPATIBLE DEVICES", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextGray, letterSpacing = 1.sp, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(12.dp))
        CompatibleDevicesSection(onOpenDoc = { anchor ->
            openUrl("https://github.com/Deeptanil/WristNavigator/blob/master/docs/GUIDE.md#$anchor")
        })

        Spacer(modifier = Modifier.height(80.dp))
    }
}

@Composable
fun GuideLinkCard(title: String, subtitle: String, icon: ImageVector, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp).clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = SlateCard)
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, color = TextActive, fontSize = 14.sp)
                Text(subtitle, color = TextGray, fontSize = 12.sp, lineHeight = 16.sp)
            }
            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = TextGray, modifier = Modifier.size(16.dp))
        }
    }
}

private data class CompatibleDeviceItem(
    val name: String,
    val tier: String,
    val note: String,
    val docAnchor: String
)

@Composable
fun CompatibleDevicesSection(onOpenDoc: (String) -> Unit = {}) {
    val devices = listOf(
        CompatibleDeviceItem("Mi Band 5", "FULL", "Tiles (.ft) • Auto-Mute", "mi-band-5"),
        CompatibleDeviceItem("Amazfit Band 5", "HIGH", "Tiles (.ft) • Auto-Mute", "amazfit-band-5"),
        CompatibleDeviceItem("Mi Band 6", "HIGH", "5-Line • .ft (Untested)", "mi-band-6"),
        CompatibleDeviceItem("Mi Band 4", "HIGH", "4-Line • .ft (Untested)", "mi-band-4"),
        CompatibleDeviceItem("Mi Band 7", "GOOD", "6-Line • Zepp OS Mini-App", "mi-band-7"),
        CompatibleDeviceItem("Amazfit Band 7", "GOOD", "6-Line • Zepp OS Mini-App", "amazfit-band-7"),
        CompatibleDeviceItem("Amazfit Zepp OS", "GOOD", "Zepp OS Mini-App (Untested)", "amazfit-zepp-os-watches"),
        CompatibleDeviceItem("Mi Band 8–10+", "GOOD", "6-Line • Notifs Only", "mi-band-8--9--10"),
        CompatibleDeviceItem("Band 7/8/9 Pro", "GOOD", "Wide 6-Line • Notifs", "mi-band-7--8--9-pro"),
        CompatibleDeviceItem("Huawei Fit 2", "GOOD", "6-Line • Notifs Only", "huawei-watch-fit-2"),
        CompatibleDeviceItem("Huawei Band/GT", "GOOD", "5-Line • Notifs Only", "huawei-band--watch-gt"),
        CompatibleDeviceItem("Honor Band/Watch", "GOOD", "5-Line • Notifs Only", "honor-band--watch"),
        CompatibleDeviceItem("Redmi / Xiaomi", "GOOD", "6-Line • Notifs Only", "redmi--xiaomi-watch"),
        CompatibleDeviceItem("Pebble (Time/2)", "GOOD", "4-Line • Watch App (Untested)", "pebble-time--2"),
        CompatibleDeviceItem("Pebble Round/T2", "GOOD", "Round / 200×228 • Watch App", "pebble-time--2"),
        CompatibleDeviceItem("PineTime", "GOOD", "5-Line • Gadgetbridge", "pinetime-infinitime"),
        CompatibleDeviceItem("Bangle.js", "GOOD", "4-Line • Gadgetbridge", "banglejs"),
        CompatibleDeviceItem("Fossil Hybrid", "GOOD", "4-Line • Monochrome", "fossil-hybrid-hr"),
        CompatibleDeviceItem("CMF Watch Pro", "GOOD", "6-Line • Notifs", "cmf-watch-pro-nothing"),
        CompatibleDeviceItem("Garmin", "BASIC", "1-Line / Connect IQ", "garmin-forerunner--instinct--venu"),
        CompatibleDeviceItem("Wear OS", "GOOD", "Waze / OsmAnd / Mappls", "wear-os-waze--osmand--mappls"),
        CompatibleDeviceItem("Galaxy Watch Tizen", "GOOD", "GW3 / Active 2", "samsung-galaxy-watch-3--active-2-tizen"),
        CompatibleDeviceItem("Haylou / Mibro", "GOOD", "5-Line • Notifs", "haylou--mibro--zeblaze"),
        CompatibleDeviceItem("Noise / boAt", "BASIC", "4-Line • Notifs", "noise--boat--fire-boltt"),
        CompatibleDeviceItem("Polar / Suunto", "BASIC", "1-Line / 4-Line", "polar--suunto--coros"),
        CompatibleDeviceItem("Withings ScanWatch", "BASIC", "1-Line Subdial", "withings-scanwatch"),
        CompatibleDeviceItem("Fitbit Versa/Sense", "BASIC", "1-Line / ASCII • Fitbit App", "fitbit-versa--sense--charge--inspire--luxe"),
        CompatibleDeviceItem("Fitbit Charge/Inspire", "BASIC", "1-Line Only • Fitbit App", "fitbit-versa--sense--charge--inspire--luxe"),
        CompatibleDeviceItem("Mi Band 3", "BASIC", "1-Line Only", "mi-band-3"),
        CompatibleDeviceItem("Other Watches", "GOOD", "Universal • Skip BT Check", "other-watches-universal")
    )

    LazyRow(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(devices.size) { index ->
            val item = devices[index]
            val tierColor = when (item.tier) {
                "FULL" -> Color(0xFF10B981)
                "HIGH" -> CyanAccent
                "GOOD" -> Color(0xFF60A5FA)
                else -> TextGray
            }
            Card(
                modifier = Modifier
                    .width(148.dp)
                    .height(166.dp)
                    .clickable { onOpenDoc(item.docAnchor) },
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = SlateCard)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        color = tierColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = item.tier,
                            color = tierColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    MiBandIcon(modifier = Modifier.size(40.dp), tint = TextGray, showTick = false)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            item.name,
                            fontWeight = FontWeight.Bold,
                            color = TextActive,
                            textAlign = TextAlign.Center,
                            fontSize = 13.sp,
                            maxLines = 1
                        )
                        Text(
                            item.note,
                            fontSize = 10.sp,
                            color = CyanAccent,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 4.dp),
                            lineHeight = 13.sp,
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }
}

// ==========================================
// SCREEN 3: SETTINGS
// ==========================================
@Composable
fun SegmentedSelectorRow(
    options: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = SlateBackground
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                Surface(
                    modifier = Modifier.weight(1f).clickable { onSelected(index) },
                    shape = RoundedCornerShape(8.dp),
                    color = if (selected) CyanAccent else Color.Transparent
                ) {
                    Text(
                        text = label,
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                        textAlign = TextAlign.Center,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) Color.Black else TextGray,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun WatchSelectorSheetContent(
    selectedDeviceModel: WatchDeviceModel,
    detectedBandName: String?,
    onSelect: (WatchDeviceModel) -> Unit
) {
    val groupedModels = remember {
        WatchDeviceModel.entries
            .filter { it != WatchDeviceModel.AUTO }
            .groupBy { it.brand }
            .entries
            .sortedBy { (_, items) -> items.minOf { it.supportRank } }
            .map { (brand, items) -> brand to items.sortedBy { it.supportRank } }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "Select Band / Watch",
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            color = TextActive
        )
        Text(
            text = "Grouped by brand and ordered by support level",
            fontSize = 12.sp,
            color = TextGray,
            modifier = Modifier.padding(top = 2.dp, bottom = 14.dp)
        )

        val autoSelected = selectedDeviceModel == WatchDeviceModel.AUTO
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp)
                .clickable { onSelect(WatchDeviceModel.AUTO) },
            shape = RoundedCornerShape(12.dp),
            color = if (autoSelected) CyanAccent.copy(alpha = 0.14f) else SlateCard,
            border = BorderStroke(
                1.dp,
                if (autoSelected) CyanAccent.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.05f)
            )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.AutoMirrored.Filled.BluetoothSearching,
                        contentDescription = null,
                        tint = if (autoSelected) CyanAccent else TextGray,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Auto-Detect (Recommended)",
                            fontWeight = FontWeight.Bold,
                            color = if (autoSelected) CyanAccent else TextActive,
                            fontSize = 14.sp
                        )
                        Text(
                            text = if (detectedBandName != null) "Connected: $detectedBandName" else "Matches connected Bluetooth watch",
                            fontSize = 11.sp,
                            color = TextGray
                        )
                    }
                }
                if (autoSelected) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(20.dp))
                }
            }
        }

        groupedModels.forEach { (brand, models) ->
            Text(
                text = brand.uppercase(),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = CyanAccent.copy(alpha = 0.85f),
                letterSpacing = 1.sp,
                modifier = Modifier.padding(top = 6.dp, bottom = 8.dp)
            )
            models.forEach { model ->
                val isSelected = model == selectedDeviceModel
                val tierColor = when (model.supportTier) {
                    "FULL" -> SuccessGreen
                    "HIGH" -> CyanAccent
                    "GOOD" -> Color(0xFF60A5FA)
                    "BASIC" -> Color(0xFFFBBF24)
                    else -> TextGray
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .clickable { onSelect(model) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) CyanAccent.copy(alpha = 0.14f) else SlateCard,
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) CyanAccent.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.05f)
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Watch,
                                contentDescription = null,
                                tint = if (isSelected) CyanAccent else TextGray,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = model.displayName,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) CyanAccent else TextActive,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "${model.resolution} • ${model.profile.shortLabel}",
                                    fontSize = 11.sp,
                                    color = TextGray
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = tierColor.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = model.supportTier,
                                    color = tierColor,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                            if (isSelected) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, fontWeight = FontWeight.Bold, color = if (enabled) TextActive else TextGray, fontSize = 14.sp)
            Text(subtitle, fontSize = 12.sp, color = TextGray.copy(alpha = if (enabled) 1f else 0.6f), lineHeight = 16.sp)
        }
        Switch(checked = checked, enabled = enabled, onCheckedChange = onCheckedChange)
    }
}

private enum class SettingsSubPage(val title: String) {
    HUB("Settings"),
    WATCH("Watch & Connection"),
    DISPLAY("Display & Preview"),
    NAVIGATION("Navigation & Routes"),
    VIBRATION_POWER("Vibration & Power"),
    APP_WIDGET_BACKUP("Widget, Backup & Updates"),
    DEVELOPER("Developer Options")
}

@Composable
private fun SettingsCategoryRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color = CyanAccent,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SlateCard),
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = accent.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, color = TextActive, fontSize = 15.sp)
                Text(subtitle, fontSize = 12.sp, color = TextGray, maxLines = 1)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextGray, modifier = Modifier.size(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    availableUpdate: AppUpdateInfo? = null,
    isCachedReady: Boolean = false,
    isDownloading: Boolean = false,
    downloadProgress: Float = 0f,
    updateError: String? = null,
    onUpdateFound: (AppUpdateInfo) -> Unit = {},
    onActionUpdate: (AppUpdateInfo) -> Unit = {},
    onSkipUpdate: (AppUpdateInfo) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sharedPrefs = context.getSharedPreferences("NavSettings", Context.MODE_PRIVATE)
    var checkingUpdate by remember { mutableStateOf(false) }
    var updateStatus by remember { mutableStateOf<String?>(null) }

    val bandMonitor = remember { BandConnectionMonitor(context) }
    val lifecycleOwner = LocalLifecycleOwner.current
    var detectedBandInfo by remember { mutableStateOf(bandMonitor.getConnectedBandInfo()) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                detectedBandInfo = bandMonitor.getConnectedBandInfo()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var selectedDeviceModel by remember { mutableStateOf(BandConnectionMonitor.deviceModelPreferenceFromPrefs(sharedPrefs)) }
    var deviceMenuExpanded by remember { mutableStateOf(false) }
    val activeDeviceModel = if (selectedDeviceModel == WatchDeviceModel.AUTO) {
        detectedBandInfo?.let { BandConnectionMonitor.detectDeviceModelFromName(it.name) } ?: WatchDeviceModel.MI_BAND_5
    } else {
        selectedDeviceModel
    }
    val activeBandProfile = activeDeviceModel.profile
    var arrowStyle by remember { mutableStateOf(ArrowArt.styleFromPrefs(sharedPrefs)) }
    var showRoadNameEnabled by remember { mutableStateOf(sharedPrefs.getBoolean("show_road_name", false)) }
    var showEtaEnabled by remember { mutableStateOf(sharedPrefs.getBoolean("show_eta", false)) }
    var showTotalDistanceEnabled by remember { mutableStateOf(sharedPrefs.getBoolean("show_total_distance", false)) }
    var hazardAlertsEnabled by remember { mutableStateOf(sharedPrefs.getBoolean("hazard_alerts_enabled", false)) }
    var hazardSymbolMode by remember { mutableStateOf(sharedPrefs.getString("hazard_symbol_mode", "AUTO") ?: "AUTO") }
    var directBleEnabled by remember { mutableStateOf(sharedPrefs.getBoolean("direct_ble_enabled", false)) }
    var autoBtTriggerEnabled by remember { mutableStateOf(sharedPrefs.getBoolean("auto_bt_trigger_enabled", false)) }
    var autoBtTriggerDevice by remember { mutableStateOf(sharedPrefs.getString("auto_bt_trigger_device", "") ?: "") }
    var btPickerExpanded by remember { mutableStateOf(false) }
    var widgetShowWatch by remember { mutableStateOf(sharedPrefs.getBoolean("widget_show_watch", true)) }
    var widgetShowTestBtn by remember { mutableStateOf(sharedPrefs.getBoolean("widget_show_test_btn", true)) }
    var widgetCompact by remember { mutableStateOf(sharedPrefs.getBoolean("widget_compact", false)) }
    var gpxSummary by remember { mutableStateOf<GpxRouteSummary?>(null) }
    var gpxStepIndex by remember { mutableIntStateOf(0) }
    var gpxLiveStatus by remember { mutableStateOf<String?>(null) }
    var gpxLiveRunning by remember { mutableStateOf(GpxNavigationTracker.isRunning) }
    var rerouteAlertEnabled by remember { mutableStateOf(sharedPrefs.getBoolean("reroute_alert_enabled", false)) }
    var ttsVoiceEnabled by remember { mutableStateOf(sharedPrefs.getBoolean("tts_voice_enabled", false)) }
    var developerOptionsEnabled by remember { mutableStateOf(sharedPrefs.getBoolean("developer_options_enabled", false)) }
    var includePrereleasesEnabled by remember { mutableStateOf(sharedPrefs.getBoolean(AppUpdater.PREF_INCLUDE_PRERELEASES, false)) }
    var customTunerEnabled by remember { mutableStateOf(sharedPrefs.getBoolean("custom_tuner_enabled", false)) }
    var customLineWidth by remember { mutableIntStateOf(sharedPrefs.getInt("custom_line_width", activeBandProfile.lineWidthChars)) }
    var customMaxRoadLen by remember { mutableIntStateOf(sharedPrefs.getInt("custom_max_road_len", activeBandProfile.maxRoadLength)) }
    var customMaxLines by remember { mutableIntStateOf(sharedPrefs.getInt("custom_max_lines", activeBandProfile.maxTotalLines)) }
    var reroutePulses by remember { mutableIntStateOf(sharedPrefs.getInt("vibe_reroute_pulses", 2)) }
    var rightHandTrafficEnabled by remember { mutableStateOf(sharedPrefs.getBoolean("right_hand_traffic", false)) }
    var vibrationEnabled by remember { mutableStateOf(sharedPrefs.getBoolean("vibrate_turn", true)) }
    var autoMuteGadgetbridge by remember { mutableStateOf(sharedPrefs.getBoolean("auto_mute_gadgetbridge", true)) }
    var disableNightModeNav by remember { mutableStateOf(sharedPrefs.getBoolean("disable_night_mode_nav", true)) }
    var nightModeRestore by remember {
        mutableStateOf(sharedPrefs.getString("night_mode_restore", GadgetbridgeBridge.NIGHT_MODE_SUNSET) ?: GadgetbridgeBridge.NIGHT_MODE_SUNSET)
    }
    var liveDistanceEnabled by remember { mutableStateOf(sharedPrefs.getBoolean("live_distance_updates", true)) }
    var keepDisplayAwakeEnabled by remember { mutableStateOf(sharedPrefs.getBoolean("keep_display_awake_5s", false)) }
    var keepAwakeNearTurnOnly by remember { mutableStateOf(sharedPrefs.getBoolean("keep_awake_near_turn_only", false)) }
    var turnPulses by remember { mutableIntStateOf(sharedPrefs.getInt("vibe_turn_pulses", 1)) }
    var roundaboutPulses by remember { mutableIntStateOf(sharedPrefs.getInt("vibe_roundabout_pulses", 2)) }
    var closePulses by remember { mutableIntStateOf(sharedPrefs.getInt("vibe_close_pulses", 3)) }
    var arrivePulses by remember { mutableIntStateOf(sharedPrefs.getInt("vibe_arrive_pulses", 3)) }
    var hazardPulses by remember { mutableIntStateOf(sharedPrefs.getInt("vibe_hazard_pulses", 2)) }
    var backupStatus by remember { mutableStateOf<String?>(null) }
    var debugStatus by remember { mutableStateOf<String?>(null) }
    var zeppOsBridgeEnabled by remember { mutableStateOf(sharedPrefs.getBoolean(ZeppLocalNavServer.PREF_ZEPP_BRIDGE_ENABLED, false)) }
    var debugEnabled by remember { mutableStateOf(sharedPrefs.getBoolean("debug_mode", false)) }
    var currentSubPage by remember { mutableStateOf(SettingsSubPage.HUB) }
    val isZeppOsProfileSelected = activeDeviceModel.supportsZeppOs

    BackHandler(enabled = currentSubPage != SettingsSubPage.HUB) {
        currentSubPage = SettingsSubPage.HUB
    }
    val isBridgeActiveForDevice = isZeppOsProfileSelected && zeppOsBridgeEnabled
    val availableArrowStyles = remember(activeDeviceModel, isBridgeActiveForDevice) {
        ArrowArt.availableStylesForDevice(activeDeviceModel, isBridgeActiveForDevice)
    }

    LaunchedEffect(availableArrowStyles) {
        val resolved = ArrowArt.resolveCompatibleStyle(arrowStyle, activeDeviceModel, isBridgeActiveForDevice)
        if (resolved != arrowStyle) {
            arrowStyle = resolved
            ArrowArt.saveStyleToPrefs(sharedPrefs, resolved)
        }
    }

    fun saveBool(key: String, value: Boolean) {
        sharedPrefs.edit().putBoolean(key, value).apply()
    }

    fun saveInt(key: String, value: Int) {
        sharedPrefs.edit().putInt(key, value).apply()
    }

    val exportLogsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(DebugLogStore.buildDiagnosticReport(context, sharedPrefs).toByteArray(Charsets.UTF_8))
                }
            }.onSuccess { debugStatus = "Diagnostic log exported." }
                .onFailure { debugStatus = "Log export failed: ${it.localizedMessage}" }
        }
    }

    val importGpxLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            }.onSuccess { xml ->
                val parsed = GpxRouteManager.parseGpx(xml)
                gpxSummary = parsed
                gpxStepIndex = 0
                if (parsed == null) {
                    backupStatus = "That file doesn't look like a valid GPX route."
                }
            }
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(SettingsBackupManager.exportToJson(sharedPrefs).toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                backupStatus = "Settings exported cleanly."
            }.onFailure {
                backupStatus = "Export failed: ${it.localizedMessage}"
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            }.onSuccess { json ->
                SettingsBackupManager.importFromJson(sharedPrefs, json)
                    .onSuccess { count ->
                        selectedDeviceModel = BandConnectionMonitor.deviceModelPreferenceFromPrefs(sharedPrefs)
                        arrowStyle = ArrowArt.styleFromPrefs(sharedPrefs)
                        showRoadNameEnabled = sharedPrefs.getBoolean("show_road_name", false)
                        showEtaEnabled = sharedPrefs.getBoolean("show_eta", false)
                        showTotalDistanceEnabled = sharedPrefs.getBoolean("show_total_distance", false)
                        hazardAlertsEnabled = sharedPrefs.getBoolean("hazard_alerts_enabled", false)
                        hazardSymbolMode = sharedPrefs.getString("hazard_symbol_mode", "AUTO") ?: "AUTO"
                        directBleEnabled = sharedPrefs.getBoolean("direct_ble_enabled", false)
                        autoBtTriggerEnabled = sharedPrefs.getBoolean("auto_bt_trigger_enabled", false)
                        autoBtTriggerDevice = sharedPrefs.getString("auto_bt_trigger_device", "") ?: ""
                        widgetShowWatch = sharedPrefs.getBoolean("widget_show_watch", true)
                        widgetShowTestBtn = sharedPrefs.getBoolean("widget_show_test_btn", true)
                        widgetCompact = sharedPrefs.getBoolean("widget_compact", false)
                        rerouteAlertEnabled = sharedPrefs.getBoolean("reroute_alert_enabled", false)
                        ttsVoiceEnabled = sharedPrefs.getBoolean("tts_voice_enabled", false)
                        developerOptionsEnabled = sharedPrefs.getBoolean("developer_options_enabled", false)
                        customTunerEnabled = sharedPrefs.getBoolean("custom_tuner_enabled", false)
                        customLineWidth = sharedPrefs.getInt("custom_line_width", activeBandProfile.lineWidthChars)
                        customMaxRoadLen = sharedPrefs.getInt("custom_max_road_len", activeBandProfile.maxRoadLength)
                        customMaxLines = sharedPrefs.getInt("custom_max_lines", activeBandProfile.maxTotalLines)
                        reroutePulses = sharedPrefs.getInt("vibe_reroute_pulses", 2)
                        rightHandTrafficEnabled = sharedPrefs.getBoolean("right_hand_traffic", false)
                        vibrationEnabled = sharedPrefs.getBoolean("vibrate_turn", true)
                        autoMuteGadgetbridge = sharedPrefs.getBoolean("auto_mute_gadgetbridge", true)
                        disableNightModeNav = sharedPrefs.getBoolean("disable_night_mode_nav", true)
                        liveDistanceEnabled = sharedPrefs.getBoolean("live_distance_updates", true)
                        keepDisplayAwakeEnabled = sharedPrefs.getBoolean("keep_display_awake_5s", false)
                        keepAwakeNearTurnOnly = sharedPrefs.getBoolean("keep_awake_near_turn_only", false)
                        turnPulses = sharedPrefs.getInt("vibe_turn_pulses", 1)
                        roundaboutPulses = sharedPrefs.getInt("vibe_roundabout_pulses", 2)
                        closePulses = sharedPrefs.getInt("vibe_close_pulses", 3)
                        arrivePulses = sharedPrefs.getInt("vibe_arrive_pulses", 3)
                        hazardPulses = sharedPrefs.getInt("vibe_hazard_pulses", 2)
                        zeppOsBridgeEnabled = sharedPrefs.getBoolean(ZeppLocalNavServer.PREF_ZEPP_BRIDGE_ENABLED, false)
                        debugEnabled = sharedPrefs.getBoolean("debug_mode", false)
                        WristNavWidgetProvider.refreshAll(context)
                        backupStatus = "Restored $count settings."
                    }
                    .onFailure { backupStatus = "Invalid backup file." }
            }.onFailure {
                backupStatus = "Import failed: ${it.localizedMessage}"
            }
        }
    }

    AnimatedContent(
        targetState = currentSubPage,
        label = "settings_subpage"
    ) { page ->
        Column(modifier = Modifier.fillMaxSize().padding(20.dp).verticalScroll(rememberScrollState())) {
            if (page == SettingsSubPage.HUB) {
                Text("Settings", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = TextActive, modifier = Modifier.padding(top = 8.dp, bottom = 18.dp))

                val arrowLabel = when (arrowStyle) {
                    ArrowStyle.COMPACT_1_LINE -> "1-Line"
                    ArrowStyle.ASCII_4_LINE -> "Classic"
                    ArrowStyle.BOLD_BLOCK -> "Solid Arrow"
                    ArrowStyle.PIXEL_TILES -> "HD Icons"
                    ArrowStyle.ZEPP_MINI_APP -> "Watch App"
                    ArrowStyle.IMAGE_NOTIFICATION -> "Image"
                }

                SettingsCategoryRow(
                    icon = Icons.Default.Watch,
                    title = "Watch & Connection",
                    subtitle = "${activeDeviceModel.displayName} • ${activeDeviceModel.resolution}",
                    onClick = { currentSubPage = SettingsSubPage.WATCH }
                )
                SettingsCategoryRow(
                    icon = Icons.Default.Tune,
                    title = "Display & Preview",
                    subtitle = "$arrowLabel • Road ${if (showRoadNameEnabled) "On" else "Off"} • ETA ${if (showEtaEnabled) "On" else "Off"}",
                    onClick = { currentSubPage = SettingsSubPage.DISPLAY }
                )
                SettingsCategoryRow(
                    icon = Icons.Default.Navigation,
                    title = "Navigation & Routes",
                    subtitle = "${if (rightHandTrafficEnabled) "Right" else "Left"} hand drive • Alerts & GPX",
                    onClick = { currentSubPage = SettingsSubPage.NAVIGATION }
                )
                SettingsCategoryRow(
                    icon = Icons.Default.Vibration,
                    title = "Vibration & Power",
                    subtitle = "Vibration ${if (vibrationEnabled) "On" else "Off"} • Screen Awake ${if (keepDisplayAwakeEnabled) "On" else "Off"}",
                    onClick = { currentSubPage = SettingsSubPage.VIBRATION_POWER }
                )
                SettingsCategoryRow(
                    icon = Icons.Default.SystemUpdate,
                    title = "Widget, Backup & Updates",
                    subtitle = if (availableUpdate != null) "Update v${availableUpdate.versionName} available" else "v${AppUpdater.getCurrentVersionName(context)} • Widget & JSON Backup",
                    accent = if (availableUpdate != null) SuccessGreen else CyanAccent,
                    onClick = { currentSubPage = SettingsSubPage.APP_WIDGET_BACKUP }
                )
                SettingsCategoryRow(
                    icon = Icons.Default.BugReport,
                    title = "Developer Options",
                    subtitle = if (developerOptionsEnabled) "Enabled • Logs, Tuner & Tools" else "Off",
                    accent = if (developerOptionsEnabled) Color(0xFFFBBF24) else TextGray,
                    onClick = { currentSubPage = SettingsSubPage.DEVELOPER }
                )

                Spacer(modifier = Modifier.height(20.dp))
                AboutNavigatorSection()
                Spacer(modifier = Modifier.height(80.dp))
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { currentSubPage = SettingsSubPage.HUB }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = CyanAccent)
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(page.title, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = TextActive)
                }

                when (page) {
                    SettingsSubPage.WATCH -> {
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = SlateCard)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Band / Watch Model", fontWeight = FontWeight.Bold, color = TextActive, fontSize = 14.sp)
                Text(
                    if (selectedDeviceModel == WatchDeviceModel.AUTO) {
                        val detectedName = detectedBandInfo?.name
                        if (detectedName != null) {
                            "Auto-detected: $detectedName (${activeDeviceModel.resolution})"
                        } else {
                            "Auto-detect (defaults to Mi Band 5 • 126×294 when disconnected)"
                        }
                    } else {
                        "Manual: ${activeDeviceModel.displayName} (${activeDeviceModel.resolution})"
                    },
                    fontSize = 12.sp,
                    color = TextGray
                )
                Spacer(modifier = Modifier.height(10.dp))
                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { deviceMenuExpanded = true },
                        shape = RoundedCornerShape(10.dp),
                        color = SlateBackground,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Watch, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = if (selectedDeviceModel == WatchDeviceModel.AUTO) {
                                            "Auto-Detect (${activeDeviceModel.displayName})"
                                        } else {
                                            selectedDeviceModel.displayName
                                        },
                                        color = TextActive,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${activeDeviceModel.resolution} • ${activeDeviceModel.profile.shortLabel}",
                                        color = CyanAccent,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Surface(
                                color = CyanAccent.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "Change",
                                    color = CyanAccent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                    if (deviceMenuExpanded) {
                        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                        ModalBottomSheet(
                            onDismissRequest = { deviceMenuExpanded = false },
                            sheetState = sheetState,
                            modifier = Modifier.statusBarsPadding().displayCutoutPadding(),
                            containerColor = SlateBackground,
                            contentColor = TextActive
                        ) {
                            WatchSelectorSheetContent(
                                selectedDeviceModel = selectedDeviceModel,
                                detectedBandName = detectedBandInfo?.name,
                                onSelect = { model ->
                                    selectedDeviceModel = model
                                    BandConnectionMonitor.saveDeviceModelPreferenceToPrefs(sharedPrefs, model)
                                    val targetModel = if (model == WatchDeviceModel.AUTO) {
                                        detectedBandInfo?.let { BandConnectionMonitor.detectDeviceModelFromName(it.name) } ?: WatchDeviceModel.MI_BAND_5
                                    } else {
                                        model
                                    }
                                    if (!targetModel.supportsZeppOs && zeppOsBridgeEnabled) {
                                        zeppOsBridgeEnabled = false
                                        saveBool(ZeppLocalNavServer.PREF_ZEPP_BRIDGE_ENABLED, false)
                                    }
                                    val resolvedStyle = ArrowArt.resolveCompatibleStyle(
                                        arrowStyle,
                                        targetModel,
                                        targetModel.supportsZeppOs && zeppOsBridgeEnabled
                                    )
                                    if (resolvedStyle != arrowStyle) {
                                        arrowStyle = resolvedStyle
                                        ArrowArt.saveStyleToPrefs(sharedPrefs, resolvedStyle)
                                    }
                                    WristNavWidgetProvider.refreshAll(context)
                                    deviceMenuExpanded = false
                                }
                            )
                        }
                    }
                }
                if (isZeppOsProfileSelected) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.White.copy(alpha = 0.05f))
                    SettingsToggleRow(
                        title = "Watch App Bridge (Beta)",
                        subtitle = "Connects directly to the Wrist Navigator watch app while riding",
                        checked = zeppOsBridgeEnabled,
                        onCheckedChange = {
                            zeppOsBridgeEnabled = it
                            saveBool(ZeppLocalNavServer.PREF_ZEPP_BRIDGE_ENABLED, it)
                            if (!it && arrowStyle == ArrowStyle.ZEPP_MINI_APP) {
                                val fallback = ArrowArt.resolveCompatibleStyle(arrowStyle, activeDeviceModel, false)
                                arrowStyle = fallback
                                ArrowArt.saveStyleToPrefs(sharedPrefs, fallback)
                            }
                        }
                    )
                }
                if (activeDeviceModel == WatchDeviceModel.BANGLE_JS || activeDeviceModel == WatchDeviceModel.PINETIME_WATCH) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.White.copy(alpha = 0.05f))
                    SettingsToggleRow(
                        title = "Direct Watch Connection (Beta)",
                        subtitle = "Send turns straight to your watch over Bluetooth without Gadgetbridge",
                        checked = directBleEnabled,
                        onCheckedChange = {
                            directBleEnabled = it
                            saveBool("direct_ble_enabled", it)
                            if (!it) DirectBleClient.disconnect()
                        }
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.White.copy(alpha = 0.05f))
                SettingsToggleRow(
                    title = "Auto-Resume on Bluetooth Device",
                    subtitle = "Auto-enables service when your bike intercom / car BT connects, pauses on disconnect",
                    checked = autoBtTriggerEnabled,
                    onCheckedChange = {
                        autoBtTriggerEnabled = it
                        saveBool("auto_bt_trigger_enabled", it)
                    }
                )
                if (autoBtTriggerEnabled) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { btPickerExpanded = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = if (autoBtTriggerDevice.isBlank()) "Pick Trigger Bluetooth Device" else "Trigger: $autoBtTriggerDevice",
                                color = CyanAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        DropdownMenu(
                            expanded = btPickerExpanded,
                            onDismissRequest = { btPickerExpanded = false }
                        ) {
                            val bondedNames = bandMonitor.getBondedBluetoothDeviceNames()
                            if (bondedNames.isEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("No paired Bluetooth devices found") },
                                    onClick = { btPickerExpanded = false }
                                )
                            } else {
                                bondedNames.forEach { devName ->
                                    DropdownMenuItem(
                                        text = { Text(devName) },
                                        onClick = {
                                            autoBtTriggerDevice = devName
                                            sharedPrefs.edit().putString("auto_bt_trigger_device", devName).apply()
                                            btPickerExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
                    }

                    SettingsSubPage.DISPLAY -> {
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = SlateCard)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Arrow Mode", fontWeight = FontWeight.Bold, color = TextActive, fontSize = 14.sp)
                Text(
                    availableArrowStyles.joinToString(" • ") {
                        when (it) {
                            ArrowStyle.COMPACT_1_LINE -> "1-Line"
                            ArrowStyle.ASCII_4_LINE -> "Classic"
                            ArrowStyle.BOLD_BLOCK -> "Solid Arrow"
                            ArrowStyle.PIXEL_TILES -> "HD Icons (.ft)"
                            ArrowStyle.ZEPP_MINI_APP -> "Watch App"
                            ArrowStyle.IMAGE_NOTIFICATION -> "Image"
                        }
                    },
                    fontSize = 12.sp,
                    color = TextGray
                )
                Spacer(modifier = Modifier.height(10.dp))
                SegmentedSelectorRow(
                    options = availableArrowStyles.map {
                        when (it) {
                            ArrowStyle.COMPACT_1_LINE -> "1-Line"
                            ArrowStyle.ASCII_4_LINE -> "Classic"
                            ArrowStyle.BOLD_BLOCK -> "Solid"
                            ArrowStyle.PIXEL_TILES -> "HD Icons"
                            ArrowStyle.ZEPP_MINI_APP -> "Watch App"
                            ArrowStyle.IMAGE_NOTIFICATION -> "Image"
                        }
                    },
                    selectedIndex = availableArrowStyles.indexOf(arrowStyle).coerceAtLeast(0),
                    onSelected = { idx ->
                        val chosen = availableArrowStyles.getOrElse(idx) { ArrowStyle.BOLD_BLOCK }
                        arrowStyle = chosen
                        ArrowArt.saveStyleToPrefs(sharedPrefs, chosen)
                        if (chosen == ArrowStyle.ZEPP_MINI_APP) {
                            if (!zeppOsBridgeEnabled) {
                                zeppOsBridgeEnabled = true
                                saveBool(ZeppLocalNavServer.PREF_ZEPP_BRIDGE_ENABLED, true)
                            }
                            if (keepDisplayAwakeEnabled) {
                                keepDisplayAwakeEnabled = false
                                saveBool("keep_display_awake_5s", false)
                            }
                        }
                    }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.White.copy(alpha = 0.05f))
                SettingsToggleRow(
                    title = "Show Road Name",
                    subtitle = "Displays the street or highway name below the distance",
                    checked = showRoadNameEnabled,
                    onCheckedChange = { showRoadNameEnabled = it; saveBool("show_road_name", it) }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.White.copy(alpha = 0.05f))
                SettingsToggleRow(
                    title = "Show Time Left (ETA)",
                    subtitle = "Displays how many minutes are left to your destination",
                    checked = showEtaEnabled,
                    onCheckedChange = { showEtaEnabled = it; saveBool("show_eta", it) }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.White.copy(alpha = 0.05f))
                SettingsToggleRow(
                    title = "Show Total Distance",
                    subtitle = "Displays total remaining trip distance alongside your ETA",
                    checked = showTotalDistanceEnabled,
                    onCheckedChange = { showTotalDistanceEnabled = it; saveBool("show_total_distance", it) }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.White.copy(alpha = 0.05f))
                Text("PREVIEW", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CyanAccent.copy(alpha = 0.7f), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(12.dp))
                WatchDisplaySimulator(
                    navData = NavData("150 m", "MG Rd", NavDirection.TURN_LEFT, "15 mins", "3.4 km", 150),
                    style = arrowStyle,
                    showRoadName = showRoadNameEnabled,
                    showEta = showEtaEnabled,
                    showTotalDistance = showTotalDistanceEnabled,
                    customLineWidth = if (customTunerEnabled) customLineWidth else null,
                    customMaxRoadLength = if (customTunerEnabled) customMaxRoadLen else null,
                    customMaxTotalLines = if (customTunerEnabled) customMaxLines else null,
                    useHazardSymbol = when (hazardSymbolMode) { "ICON" -> true; "TEXT" -> false; else -> activeDeviceModel.supportsHazardSymbol },
                    deviceModel = activeDeviceModel,
                    zeppBridgeEnabled = isBridgeActiveForDevice
                )
            }
        }
                    }

                    SettingsSubPage.NAVIGATION -> {
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = SlateCard)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Driving Side", fontWeight = FontWeight.Bold, color = TextActive, fontSize = 14.sp)
                Text("Sets roundabout Exit 1 / Exit 3 direction when Maps omits left/right", fontSize = 12.sp, color = TextGray)
                Spacer(modifier = Modifier.height(10.dp))
                SegmentedSelectorRow(
                    options = listOf("Left hand drive", "Right hand drive"),
                    selectedIndex = if (rightHandTrafficEnabled) 1 else 0,
                    onSelected = { idx ->
                        rightHandTrafficEnabled = idx == 1
                        saveBool("right_hand_traffic", rightHandTrafficEnabled)
                    }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.White.copy(alpha = 0.05f))
                SettingsToggleRow(
                    title = "Live Distance Updates",
                    subtitle = "Silent 50m/5s distance refreshes between turns",
                    checked = liveDistanceEnabled,
                    onCheckedChange = { liveDistanceEnabled = it; saveBool("live_distance_updates", it) }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.White.copy(alpha = 0.05f))
                SettingsToggleRow(
                    title = "Speed Camera & Hazard Alerts",
                    subtitle = "Shows 1-line warnings for speed cameras, police, roadwork, and tolls",
                    checked = hazardAlertsEnabled,
                    onCheckedChange = { hazardAlertsEnabled = it; saveBool("hazard_alerts_enabled", it) }
                )
                if (hazardAlertsEnabled) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Hazard Symbol", fontWeight = FontWeight.Medium, color = TextGray, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    SegmentedSelectorRow(
                        options = listOf("Auto", "Icon (⚠)", "Text (!)"),
                        selectedIndex = when (hazardSymbolMode) {
                            "ICON" -> 1
                            "TEXT" -> 2
                            else -> 0
                        },
                        onSelected = { idx ->
                            val mode = when (idx) {
                                1 -> "ICON"
                                2 -> "TEXT"
                                else -> "AUTO"
                            }
                            hazardSymbolMode = mode
                            sharedPrefs.edit().putString("hazard_symbol_mode", mode).apply()
                        }
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.White.copy(alpha = 0.05f))
                SettingsToggleRow(
                    title = "Rerouting Alert",
                    subtitle = "Warns you on your wrist if Maps recalculates your route",
                    checked = rerouteAlertEnabled,
                    onCheckedChange = { rerouteAlertEnabled = it; saveBool("reroute_alert_enabled", it) }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.White.copy(alpha = 0.05f))
                SettingsToggleRow(
                    title = "Spoken Voice Prompts",
                    subtitle = "Reads turn directions aloud through your helmet headset or phone",
                    checked = ttsVoiceEnabled,
                    onCheckedChange = { ttsVoiceEnabled = it; saveBool("tts_voice_enabled", it) }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.White.copy(alpha = 0.05f))
                Text("Offline GPX Route (Beta)", fontWeight = FontWeight.Bold, color = TextActive, fontSize = 14.sp)
                Text(
                    text = gpxSummary?.let { "${it.routeName} • ${"%.1f".format(it.totalDistanceMeters / 1000.0)} km • ${it.steps.size} turns" }
                        ?: "Load a saved .gpx cycling or hiking route and navigate using phone GPS",
                    fontSize = 12.sp,
                    color = TextGray
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { importGpxLauncher.launch(arrayOf("application/gpx+xml", "application/xml", "text/xml", "*/*")) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Import .GPX", color = CyanAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    val loadedGpx = gpxSummary
                    if (loadedGpx != null && loadedGpx.steps.isNotEmpty()) {
                        Button(
                            onClick = {
                                if (gpxLiveRunning) {
                                    GpxNavigationTracker.stop(context)
                                    gpxLiveRunning = false
                                    gpxLiveStatus = "GPX live GPS stopped."
                                } else if (!GpxNavigationTracker.hasLocationPermission(context)) {
                                    gpxLiveStatus = "Grant Location permission in App Info to use live GPX GPS."
                                } else {
                                    val started = GpxNavigationTracker.start(context, loadedGpx) { st -> gpxLiveStatus = st }
                                    gpxLiveRunning = started
                                    if (!started) gpxLiveStatus = "Enable phone GPS / Location first."
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = if (gpxLiveRunning) Color(0xFFEF4444) else CyanAccent)
                        ) {
                            Text(if (gpxLiveRunning) "Stop GPS" else "Start Live GPS", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
                val loadedGpx2 = gpxSummary
                if (loadedGpx2 != null && loadedGpx2.steps.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            val step = loadedGpx2.steps[gpxStepIndex % loadedGpx2.steps.size]
                            gpxStepIndex++
                            val distLabel = if (step.distanceMeters >= 1000) {
                                "${"%.1f".format(step.distanceMeters / 1000.0)} km"
                            } else {
                                "${step.distanceMeters} m"
                            }
                            NotificationHelper(context).apply {
                                clear()
                                sendToBand(NavData(distLabel, step.label, step.direction, distanceMeters = step.distanceMeters), alert = true)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Step Next Turn (${gpxStepIndex % loadedGpx2.steps.size + 1}/${loadedGpx2.steps.size})", color = TextActive, fontSize = 12.sp)
                    }
                }
                if (gpxLiveStatus != null) {
                    Text(gpxLiveStatus.orEmpty(), fontSize = 11.sp, color = CyanAccent, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
                    }

                    SettingsSubPage.VIBRATION_POWER -> {
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = SlateCard)) {
            Column(modifier = Modifier.padding(16.dp)) {
                SettingsToggleRow(
                    title = "Turn Vibration",
                    subtitle = "Vibrate on turn change, 200m, 50m, and NOW",
                    checked = vibrationEnabled,
                    onCheckedChange = {
                        vibrationEnabled = it
                        saveBool("vibrate_turn", it)
                        if (it && turnPulses == 0 && roundaboutPulses == 0 && closePulses == 0 && arrivePulses == 0) {
                            turnPulses = 1
                            saveInt("vibe_turn_pulses", 1)
                        }
                    }
                )
                if (activeDeviceModel.supportsHuamiIntents && vibrationEnabled) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Custom Vibration Pulses", fontWeight = FontWeight.Medium, color = TextGray, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Turn Change", fontSize = 11.sp, color = TextGray)
                    SegmentedSelectorRow(
                        options = listOf("Off", "1x", "2x", "3x"),
                        selectedIndex = turnPulses.coerceIn(0, 3),
                        onSelected = { idx -> turnPulses = idx; saveInt("vibe_turn_pulses", idx) }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Roundabout", fontSize = 11.sp, color = TextGray)
                    SegmentedSelectorRow(
                        options = listOf("Off", "1x", "2x", "3x"),
                        selectedIndex = roundaboutPulses.coerceIn(0, 3),
                        onSelected = { idx -> roundaboutPulses = idx; saveInt("vibe_roundabout_pulses", idx) }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Close (<=50m / NOW)", fontSize = 11.sp, color = TextGray)
                    SegmentedSelectorRow(
                        options = listOf("Off", "1x", "2x", "3x"),
                        selectedIndex = closePulses.coerceIn(0, 3),
                        onSelected = { idx -> closePulses = idx; saveInt("vibe_close_pulses", idx) }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Arrival", fontSize = 11.sp, color = TextGray)
                    SegmentedSelectorRow(
                        options = listOf("Off", "1x", "2x", "3x"),
                        selectedIndex = arrivePulses.coerceIn(0, 3),
                        onSelected = { idx -> arrivePulses = idx; saveInt("vibe_arrive_pulses", idx) }
                    )
                    if (hazardAlertsEnabled) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Hazard / Camera", fontSize = 11.sp, color = TextGray)
                        SegmentedSelectorRow(
                            options = listOf("Off", "1x", "2x", "3x"),
                            selectedIndex = hazardPulses.coerceIn(0, 3),
                            onSelected = { idx -> hazardPulses = idx; saveInt("vibe_hazard_pulses", idx) }
                        )
                    }
                    if (rerouteAlertEnabled) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Reroute / Off-Route", fontSize = 11.sp, color = TextGray)
                        SegmentedSelectorRow(
                            options = listOf("Off", "1x", "2x", "3x"),
                            selectedIndex = reroutePulses.coerceIn(0, 3),
                            onSelected = { idx -> reroutePulses = idx; saveInt("vibe_reroute_pulses", idx) }
                        )
                    }
                }
                if (activeDeviceModel.supportsHuamiIntents) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.White.copy(alpha = 0.05f))
                    SettingsToggleRow(
                        title = "Smart Vibration (Gadgetbridge)",
                        subtitle = "Quiet on updates, gentle far away, strong near turns & normal for chats",
                        checked = autoMuteGadgetbridge,
                        onCheckedChange = { autoMuteGadgetbridge = it; saveBool("auto_mute_gadgetbridge", it) }
                    )
                }
            }
        }

        if (activeDeviceModel.supportsHuamiIntents || arrowStyle != ArrowStyle.ZEPP_MINI_APP) {
            Spacer(modifier = Modifier.height(14.dp))
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = SlateCard)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    if (arrowStyle != ArrowStyle.ZEPP_MINI_APP) {
                        Text("Keep Display Awake", fontWeight = FontWeight.Bold, color = TextActive, fontSize = 14.sp)
                        Text(
                            text = when {
                                !keepDisplayAwakeEnabled -> "Off — screen sleeps normally after each alert"
                                keepAwakeNearTurnOnly -> "Near Turns — re-sends every 6s only when <= 300m from a turn"
                                else -> "Always — re-sends every 6s for the entire trip"
                            },
                            fontSize = 12.sp,
                            color = TextGray
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        SegmentedSelectorRow(
                            options = listOf("Off", "Near Turns", "Always (6s)"),
                            selectedIndex = when {
                                !keepDisplayAwakeEnabled -> 0
                                keepAwakeNearTurnOnly -> 1
                                else -> 2
                            },
                            onSelected = { idx ->
                                when (idx) {
                                    0 -> {
                                        keepDisplayAwakeEnabled = false
                                        keepAwakeNearTurnOnly = false
                                        saveBool("keep_display_awake_5s", false)
                                        saveBool("keep_awake_near_turn_only", false)
                                    }
                                    1 -> {
                                        keepDisplayAwakeEnabled = true
                                        keepAwakeNearTurnOnly = true
                                        saveBool("keep_display_awake_5s", true)
                                        saveBool("keep_awake_near_turn_only", true)
                                    }
                                    else -> {
                                        keepDisplayAwakeEnabled = true
                                        keepAwakeNearTurnOnly = false
                                        saveBool("keep_display_awake_5s", true)
                                        saveBool("keep_awake_near_turn_only", false)
                                    }
                                }
                            }
                        )
                    }
                    if (activeDeviceModel.supportsHuamiIntents) {
                        if (arrowStyle != ArrowStyle.ZEPP_MINI_APP) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.White.copy(alpha = 0.05f))
                        }
                        SettingsToggleRow(
                            title = "Bright Screen on Ride",
                            subtitle = "Temporarily turns off watch Night Mode while navigating",
                            checked = disableNightModeNav,
                            onCheckedChange = { disableNightModeNav = it; saveBool("disable_night_mode_nav", it) }
                        )
                        if (disableNightModeNav) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Restore Night Mode After Trip", fontWeight = FontWeight.Medium, color = TextGray, fontSize = 12.sp)
                            Spacer(modifier = Modifier.height(6.dp))
                            SegmentedSelectorRow(
                                options = listOf("Scheduled", "Sunset"),
                                selectedIndex = if (nightModeRestore == GadgetbridgeBridge.NIGHT_MODE_SUNSET) 1 else 0,
                                onSelected = { idx ->
                                    val mode = if (idx == 1) GadgetbridgeBridge.NIGHT_MODE_SUNSET else GadgetbridgeBridge.NIGHT_MODE_SCHEDULED
                                    nightModeRestore = mode
                                    sharedPrefs.edit().putString("night_mode_restore", mode).apply()
                                }
                            )
                        }
                    }
                }
            }
        }
                    }

                    SettingsSubPage.APP_WIDGET_BACKUP -> {
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = SlateCard)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = if (availableUpdate != null) {
                                val preTag = if (availableUpdate.isPrerelease) " (Pre-release)" else ""
                                "Update v${availableUpdate.versionName}$preTag"
                            } else {
                                "App Version"
                            },
                            fontWeight = FontWeight.Bold,
                            color = TextActive,
                            fontSize = 14.sp
                        )
                        Text(
                            text = updateError
                                ?: updateStatus
                                ?: "Current: v${AppUpdater.getCurrentVersionName(context)}",
                            fontSize = 12.sp,
                            color = if (updateError != null) Color(0xFFF87171) else TextGray
                        )
                    }
                    if (availableUpdate != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onSkipUpdate(availableUpdate)
                                    updateStatus = "Skipped v${availableUpdate.versionName}"
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text("Skip", color = TextGray, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            Button(
                                enabled = !isDownloading,
                                onClick = { onActionUpdate(availableUpdate) },
                                colors = ButtonDefaults.buttonColors(containerColor = CyanAccent)
                            ) {
                                Text(
                                    text = when {
                                        isDownloading -> "${(downloadProgress * 100).toInt()}%"
                                        isCachedReady -> "Install Now"
                                        else -> "Download"
                                    },
                                    color = Color.Black,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        Button(
                            enabled = !checkingUpdate,
                            onClick = {
                                checkingUpdate = true
                                updateStatus = "Checking GitHub Releases..."
                                scope.launch {
                                    val update = AppUpdater.checkForUpdate(context)
                                    checkingUpdate = false
                                    if (update != null) {
                                        val preTag = if (update.isPrerelease) " (Pre-release)" else ""
                                        updateStatus = "v${update.versionName}$preTag available"
                                        AppUpdater.notifyUpdateAvailable(context, update)
                                        onUpdateFound(update)
                                    } else {
                                        updateStatus = "You're on the latest version"
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CyanAccent)
                        ) {
                            Text(if (checkingUpdate) "..." else "Check", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                if (isDownloading) {
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { downloadProgress },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.White.copy(alpha = 0.05f))
                Text("Settings Backup", fontWeight = FontWeight.Bold, color = TextActive, fontSize = 14.sp)
                Text("Export or restore your watch, display, and alert preferences.", fontSize = 12.sp, color = TextGray)
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { exportBackupLauncher.launch("wrist-navigator-settings.json") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Export JSON", color = CyanAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { importBackupLauncher.launch(arrayOf("application/json", "text/plain")) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Import JSON", color = TextActive, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
                if (backupStatus != null) {
                    Text(
                        text = backupStatus.orEmpty(),
                        fontSize = 11.sp,
                        color = CyanAccent,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = SlateCard)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Zero-battery widget — updates only when you tap or change watch settings.", fontSize = 12.sp, color = TextGray)
                Spacer(modifier = Modifier.height(10.dp))
                SettingsToggleRow(
                    title = "Show Watch Name",
                    subtitle = "Displays your active watch name on the widget",
                    checked = widgetShowWatch,
                    enabled = !widgetCompact,
                    onCheckedChange = {
                        widgetShowWatch = it
                        saveBool("widget_show_watch", it)
                        WristNavWidgetProvider.refreshAll(context)
                    }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = Color.White.copy(alpha = 0.05f))
                SettingsToggleRow(
                    title = "Compact Layout",
                    subtitle = "Hides watch name for an even simpler pill widget",
                    checked = widgetCompact,
                    onCheckedChange = {
                        widgetCompact = it
                        saveBool("widget_compact", it)
                        WristNavWidgetProvider.refreshAll(context)
                    }
                )
            }
        }
                    }

                    SettingsSubPage.DEVELOPER -> {
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = SlateCard)) {
            Column(modifier = Modifier.padding(16.dp)) {
                SettingsToggleRow(
                    title = "Enable Developer Options",
                    subtitle = "Unlocks Debug Logs, Issue Reporter, Custom Watch Screen Tuner, Automation API & Test Simulators",
                    checked = developerOptionsEnabled,
                    onCheckedChange = {
                        developerOptionsEnabled = it
                        saveBool("developer_options_enabled", it)
                    }
                )
                if (developerOptionsEnabled) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.White.copy(alpha = 0.05f))
                    SettingsToggleRow(
                        title = "Include Pre-release Updates",
                        subtitle = "Check beta/test pre-releases in the in-app updater. Turn off to wait for the next stable release.",
                        checked = includePrereleasesEnabled,
                        onCheckedChange = {
                            includePrereleasesEnabled = it
                            saveBool(AppUpdater.PREF_INCLUDE_PRERELEASES, it)
                        }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.White.copy(alpha = 0.05f))
                    SettingsToggleRow(
                        title = "Debug Mode",
                        subtitle = "Records navigation details so you can inspect or share logs if something looks wrong",
                        checked = debugEnabled,
                        onCheckedChange = { debugEnabled = it; saveBool("debug_mode", it) }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { exportLogsLauncher.launch("wrist-navigator-debug.txt") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Export Log", color = CyanAccent, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                cm.setPrimaryClip(android.content.ClipData.newPlainText("Wrist Navigator Diagnostics", DebugLogStore.buildDiagnosticReport(context, sharedPrefs)))
                                debugStatus = "Diagnostics copied to clipboard."
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Copy Info", color = TextActive, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                DebugLogStore.clear()
                                debugStatus = "Logs cleared."
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text("Clear", color = TextGray, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(DebugLogStore.buildGitHubIssueUrl(context, sharedPrefs))))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CyanAccent.copy(alpha = 0.18f))
                    ) {
                        Text("Report Layout / Bug Issue (Attach Logs)", color = CyanAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.White.copy(alpha = 0.05f))
                    SettingsToggleRow(
                        title = "Custom Watch Screen Tuner",
                        subtitle = "Override line width, road length, and max lines for unlisted watches",
                        checked = customTunerEnabled,
                        onCheckedChange = {
                            customTunerEnabled = it
                            saveBool("custom_tuner_enabled", it)
                        }
                    )
                    if (customTunerEnabled) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Line Width: $customLineWidth chars", fontSize = 11.sp, color = TextGray)
                        Slider(
                            value = customLineWidth.toFloat(),
                            onValueChange = {
                                customLineWidth = it.toInt()
                                saveInt("custom_line_width", customLineWidth)
                            },
                            valueRange = 8f..24f
                        )
                        Text("Max Road Length: $customMaxRoadLen chars", fontSize = 11.sp, color = TextGray)
                        Slider(
                            value = customMaxRoadLen.toFloat(),
                            onValueChange = {
                                customMaxRoadLen = it.toInt()
                                saveInt("custom_max_road_len", customMaxRoadLen)
                            },
                            valueRange = 6f..22f
                        )
                        Text("Max Total Lines: $customMaxLines lines", fontSize = 11.sp, color = TextGray)
                        Slider(
                            value = customMaxLines.toFloat(),
                            onValueChange = {
                                customMaxLines = it.toInt()
                                saveInt("custom_max_lines", customMaxLines)
                            },
                            valueRange = 4f..16f
                        )
                        TextButton(
                            onClick = {
                                customLineWidth = activeBandProfile.lineWidthChars
                                customMaxRoadLen = activeBandProfile.maxRoadLength
                                customMaxLines = activeBandProfile.maxTotalLines
                                saveInt("custom_line_width", customLineWidth)
                                saveInt("custom_max_road_len", customMaxRoadLen)
                                saveInt("custom_max_lines", customMaxLines)
                                debugStatus = "Tuner reset to ${activeDeviceModel.displayName} defaults."
                            },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Reset to Watch Defaults", color = CyanAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.White.copy(alpha = 0.05f))
                    Text("Test Simulators & Tools", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextActive)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                NotificationHelper(context).apply {
                                    clear()
                                    sendToBand(NavData("250 m", "MG Rd", NavDirection.STRAIGHT, distanceMeters = 250, hazardAlert = "! CAMERA"), alert = true, forceHazards = true)
                                }
                                debugStatus = "Sent test Hazard (! CAMERA) alert."
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Test Hazard", color = TextActive, fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                NotificationHelper(context).apply {
                                    clear()
                                    sendToBand(NavData("", "", NavDirection.STRAIGHT, isRerouting = true), alert = true)
                                }
                                debugStatus = "Sent test REROUTE alert."
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Test Reroute", color = TextActive, fontSize = 11.sp)
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tasker Actions: com.satvik.mibandnavigator.ACTION_ENABLE / ACTION_DISABLE / ACTION_TOGGLE / ACTION_TEST_ALERT",
                        fontSize = 10.sp,
                        color = TextGray,
                        fontFamily = FontFamily.Monospace
                    )
                    if (debugStatus != null) {
                        Text(debugStatus.orEmpty(), fontSize = 11.sp, color = CyanAccent, modifier = Modifier.padding(top = 6.dp))
                    }
                    if (debugEnabled) {
                        val recentLogs = DebugLogStore.getLines().takeLast(12)
                        if (recentLogs.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                color = SlateBackground
                            ) {
                                Text(
                                    text = recentLogs.joinToString("\n"),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    lineHeight = 13.sp,
                                    color = TextGray,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
                    }
                    SettingsSubPage.HUB -> Unit
                }
                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }
}

@Composable
fun WatchDisplaySimulator(
    navData: NavData,
    style: ArrowStyle,
    showRoadName: Boolean = true,
    showEta: Boolean = true,
    showTotalDistance: Boolean = false,
    customLineWidth: Int? = null,
    customMaxRoadLength: Int? = null,
    customMaxTotalLines: Int? = null,
    useHazardSymbol: Boolean = deviceModel.supportsHazardSymbol,
    deviceModel: WatchDeviceModel = WatchDeviceModel.MI_BAND_5,
    profile: BandDisplayProfile = deviceModel.profile,
    zeppBridgeEnabled: Boolean = false
) {
    val effectiveStyle = when {
        profile == BandDisplayProfile.TINY_3 -> ArrowStyle.COMPACT_1_LINE
        style == ArrowStyle.ZEPP_MINI_APP && deviceModel.supportsZeppOs && zeppBridgeEnabled -> ArrowStyle.ZEPP_MINI_APP
        style == ArrowStyle.ZEPP_MINI_APP -> ArrowStyle.BOLD_BLOCK
        style == ArrowStyle.PIXEL_TILES && !profile.supportsPixelTiles -> ArrowStyle.BOLD_BLOCK
        style == ArrowStyle.IMAGE_NOTIFICATION && !deviceModel.supportsImageNotifications -> ArrowStyle.ASCII_4_LINE
        else -> style
    }
    val message = remember(navData, style, showRoadName, showEta, showTotalDistance, customLineWidth, customMaxRoadLength, customMaxTotalLines, useHazardSymbol, deviceModel, profile) {
        ArrowArt.formatNotification(
            navData = navData,
            style = style,
            showRoadName = showRoadName,
            showEta = showEta,
            profile = profile,
            useIdeographicSpace = deviceModel.supportsIdeographicSpace,
            leadingNewline = deviceModel.supportsHuamiIntents,
            padHiddenLines = deviceModel.supportsHuamiIntents,
            maxPayloadBytes = deviceModel.maxPayloadBytes,
            showTotalDistance = showTotalDistance,
            showHazards = navData.hazardAlert.isNotEmpty(),
            customLineWidth = customLineWidth,
            customMaxRoadLength = customMaxRoadLength,
            customMaxTotalLines = customMaxTotalLines,
            useHazardSymbol = useHazardSymbol
        )
    }
    val isMonochrome = deviceModel == WatchDeviceModel.MI_BAND_3 ||
        deviceModel == WatchDeviceModel.FOSSIL_HYBRID ||
        deviceModel == WatchDeviceModel.WITHINGS_WATCH
    val isCircular = deviceModel.previewWidthDp == deviceModel.previewHeightDp &&
        deviceModel.cornerRadiusDp >= (deviceModel.previewWidthDp / 2 - 4)
    val bezelColor = when {
        deviceModel == WatchDeviceModel.FOSSIL_HYBRID || deviceModel == WatchDeviceModel.WITHINGS_WATCH -> Color(0xFF475569)
        deviceModel.brand == "Pebble" -> Color(0xFF64748B)
        else -> Color(0xFF334155)
    }
    val screenColor = if (deviceModel == WatchDeviceModel.FOSSIL_HYBRID) Color(0xFF0F172A) else Color.Black
    val cornerRadius = deviceModel.cornerRadiusDp.dp

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier
                .width(deviceModel.previewWidthDp.dp)
                .height(deviceModel.previewHeightDp.dp)
                .border(3.dp, bezelColor, RoundedCornerShape(cornerRadius)),
            shape = RoundedCornerShape(cornerRadius),
            color = screenColor
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        horizontal = when {
                            isCircular -> 20.dp
                            profile == BandDisplayProfile.WIDE_7_8_9 -> 14.dp
                            else -> 12.dp
                        },
                        vertical = when {
                            isCircular -> 20.dp
                            isMonochrome -> 14.dp
                            else -> 20.dp
                        }
                    ),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Spacer(modifier = Modifier.height(if (isMonochrome) 2.dp else 4.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.Start
                ) {
                    if (effectiveStyle == ArrowStyle.ZEPP_MINI_APP) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = message.title.ifBlank { "NAVIGATOR" },
                                color = CyanAccent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            PixelTilePreviewCanvas(
                                direction = navData.direction,
                                roundaboutDir = navData.roundaboutDirection,
                                exitNumber = navData.exitNumber,
                                modifier = Modifier.size(86.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            val distText = navData.distance.ifBlank {
                                navData.distanceMeters?.let { if (it >= 1000) "${"%.1f".format(it / 1000.0)}KM" else "${it}M" } ?: ""
                            }.uppercase().replace(" ", "")
                            if (distText.isNotEmpty()) {
                                Text(
                                    text = distText,
                                    color = Color.White,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center
                                )
                            }
                            if ((showEta && navData.eta.isNotBlank()) || (showTotalDistance && navData.totalDistance.isNotBlank())) {
                                Spacer(modifier = Modifier.height(4.dp))
                                val etaText = if (showEta && navData.eta.isNotBlank()) ArrowArt.formatTimeLeft(navData.eta) else ""
                                val totText = if (showTotalDistance && navData.totalDistance.isNotBlank()) navData.totalDistance.replace(" ", "") else ""
                                val combined = listOf(etaText, totText).filter { it.isNotEmpty() }.joinToString(" • ")
                                Text(
                                    text = combined,
                                    color = TextGray,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                            if (showRoadName && navData.roadName.isNotBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = ArrowArt.truncateRoadName(navData.roadName, 16),
                                    color = Color(0xFFCBD5E1),
                                    fontSize = 11.sp,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                            }
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Surface(
                                color = if (isMonochrome) Color(0xFF64748B) else Color(0xFF0EA5E9),
                                shape = RoundedCornerShape(3.dp)
                            ) {
                                Text(
                                    text = "APP",
                                    color = Color.White,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                                )
                            }
                            Text(
                                text = "MiBand",
                                color = TextGray,
                                fontSize = 10.sp,
                                maxLines = 1
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        if (effectiveStyle == ArrowStyle.PIXEL_TILES || effectiveStyle == ArrowStyle.IMAGE_NOTIFICATION) {
                            if (message.title.isNotBlank()) {
                                Text(
                                    text = "${message.title}:",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    lineHeight = 16.sp,
                                    fontFamily = FontFamily.Default
                                )
                            }
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                PixelTilePreviewCanvas(
                                    direction = navData.direction,
                                    roundaboutDir = navData.roundaboutDirection,
                                    exitNumber = navData.exitNumber,
                                    modifier = Modifier.size(width = 70.dp, height = 70.dp)
                                )
                            }
                            val footerLines = message.body.trimStart('\n').lines().drop(4)
                            footerLines.forEach { rawLine ->
                                val cleanLine = rawLine.trimStart('\u3000', ' ')
                                Text(
                                    text = cleanLine.ifEmpty { " " },
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    lineHeight = 16.sp,
                                    fontFamily = FontFamily.Default,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        } else {
                            if (message.title.isNotBlank()) {
                                Text(
                                    text = "${message.title}:",
                                    color = Color.White,
                                    fontSize = if (isMonochrome) 12.sp else 13.sp,
                                    lineHeight = 16.sp,
                                    fontFamily = FontFamily.Default
                                )
                            }
                            val bodyLines = message.body.trimStart('\n').lines()
                            bodyLines.forEach { rawLine ->
                                val cleanLine = rawLine.trimStart('\u3000', ' ')
                                Text(
                                    text = cleanLine.ifEmpty { " " },
                                    color = Color.White,
                                    fontSize = if (isMonochrome) 12.sp else 13.sp,
                                    lineHeight = 16.sp,
                                    fontFamily = if (effectiveStyle == ArrowStyle.ASCII_4_LINE) FontFamily.Monospace else FontFamily.Default,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                if (deviceModel.hasTouchButton) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            modifier = Modifier
                                .size(12.dp)
                                .border(1.dp, TextGray.copy(alpha = 0.5f), CircleShape),
                            shape = CircleShape,
                            color = Color.Transparent
                        ) {}
                    }
                } else {
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "${deviceModel.displayName} • ${deviceModel.resolution} • ${
                when (effectiveStyle) {
                    ArrowStyle.COMPACT_1_LINE -> "1-Line"
                    ArrowStyle.ASCII_4_LINE -> "Classic"
                    ArrowStyle.BOLD_BLOCK -> "Solid Arrow"
                    ArrowStyle.PIXEL_TILES -> "HD Icons"
                    ArrowStyle.ZEPP_MINI_APP -> "Watch App"
                    ArrowStyle.IMAGE_NOTIFICATION -> "Image"
                }
            }",
            fontSize = 11.sp,
            color = TextGray
        )
    }
}
@Composable
fun PixelTilePreviewCanvas(
    direction: NavDirection,
    roundaboutDir: NavDirection?,
    exitNumber: Int? = null,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val sx = size.width / 72f
            val sy = size.height / 66f
            val strokeW = 9.5f * sx

            fun pt(x: Float, y: Float) = Offset(x * sx, y * sy)

            fun seg(x1: Float, y1: Float, x2: Float, y2: Float, w: Float = strokeW) {
                drawLine(Color.White, pt(x1, y1), pt(x2, y2), strokeWidth = w, cap = StrokeCap.Round)
            }

            fun head(tipX: Float, tipY: Float, baseX: Float, baseY: Float, halfW: Float = 14f) {
                val dx = tipX - baseX
                val dy = tipY - baseY
                val len = kotlin.math.hypot(dx, dy)
                if (len == 0f) return
                val nx = -dy / len
                val ny = dx / len
                val path = Path().apply {
                    moveTo(tipX * sx, tipY * sy)
                    lineTo((baseX + nx * halfW) * sx, (baseY + ny * halfW) * sy)
                    lineTo((baseX - nx * halfW) * sx, (baseY - ny * halfW) * sy)
                    close()
                }
                drawPath(path, Color.White)
            }

            when (direction) {
                NavDirection.TURN_LEFT -> {
                    seg(42f, 62f, 42f, 24f); seg(42f, 24f, 22f, 24f); head(4f, 24f, 24f, 24f, 16f)
                }
                NavDirection.TURN_RIGHT -> {
                    seg(30f, 62f, 30f, 24f); seg(30f, 24f, 50f, 24f); head(68f, 24f, 48f, 24f, 16f)
                }
                NavDirection.SLIGHT_LEFT -> {
                    seg(46f, 62f, 46f, 38f); seg(46f, 38f, 22f, 16f); head(10f, 5f, 26f, 20f, 15f)
                }
                NavDirection.SLIGHT_RIGHT -> {
                    seg(26f, 62f, 26f, 38f); seg(26f, 38f, 50f, 16f); head(62f, 5f, 46f, 20f, 15f)
                }
                NavDirection.RAMP_LEFT -> {
                    seg(49f, 62f, 49f, 10f, 6f * sx); seg(49f, 46f, 20f, 18f); head(8f, 6f, 23f, 21f, 14f)
                }
                NavDirection.RAMP_RIGHT -> {
                    seg(23f, 62f, 23f, 10f, 6f * sx); seg(23f, 46f, 52f, 18f); head(64f, 6f, 49f, 21f, 14f)
                }
                NavDirection.SHARP_LEFT -> {
                    seg(48f, 62f, 48f, 14f); seg(48f, 14f, 20f, 42f); head(7f, 55f, 23f, 39f, 15f)
                }
                NavDirection.SHARP_RIGHT -> {
                    seg(24f, 62f, 24f, 14f); seg(24f, 14f, 52f, 42f); head(65f, 55f, 49f, 39f, 15f)
                }
                NavDirection.STRAIGHT, NavDirection.UNKNOWN -> {
                    seg(36f, 62f, 36f, 22f, 11f * sx); head(36f, 3f, 36f, 24f, 18f)
                }
                NavDirection.FLYOVER -> {
                    drawArc(
                        color = Color.White,
                        startAngle = 205f,
                        sweepAngle = 130f,
                        useCenter = false,
                        topLeft = pt(8f, 33f),
                        size = Size(56f * sx, 52f * sy),
                        style = Stroke(width = 6f * sx, cap = StrokeCap.Round)
                    )
                    seg(36f, 62f, 36f, 22f, 10f * sx); head(36f, 3f, 36f, 24f, 17f)
                }
                NavDirection.U_TURN, NavDirection.U_TURN_LEFT -> {
                    seg(52f, 62f, 52f, 26f)
                    drawArc(
                        color = Color.White,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = pt(18f, 9f),
                        size = Size(34f * sx, 34f * sy),
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                    seg(18f, 26f, 18f, 42f); head(18f, 60f, 18f, 40f, 15f)
                }
                NavDirection.U_TURN_RIGHT -> {
                    seg(20f, 62f, 20f, 26f)
                    drawArc(
                        color = Color.White,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = pt(20f, 9f),
                        size = Size(34f * sx, 34f * sy),
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                    seg(54f, 26f, 54f, 42f); head(54f, 60f, 54f, 40f, 15f)
                }
                NavDirection.ROUNDABOUT -> {
                    drawCircle(Color.White, radius = 17f * sx, center = pt(36f, 36f), style = Stroke(width = 7.5f * sx))
                    seg(36f, 63f, 36f, 53f, 8f * sx)
                    when (roundaboutDir) {
                        NavDirection.TURN_LEFT, NavDirection.KEEP_LEFT -> {
                            seg(19f, 36f, 14f, 36f, 8f * sx); head(2f, 36f, 16f, 36f, 12f)
                        }
                        NavDirection.SLIGHT_LEFT -> {
                            seg(24f, 24f, 17f, 17f, 8f * sx); head(6f, 6f, 20f, 20f, 11f)
                        }
                        NavDirection.SHARP_LEFT -> {
                            seg(24f, 48f, 17f, 55f, 8f * sx); head(6f, 62f, 20f, 52f, 11f)
                        }
                        NavDirection.TURN_RIGHT, NavDirection.KEEP_RIGHT -> {
                            seg(53f, 36f, 58f, 36f, 8f * sx); head(70f, 36f, 56f, 36f, 12f)
                        }
                        NavDirection.SLIGHT_RIGHT -> {
                            seg(48f, 24f, 55f, 17f, 8f * sx); head(66f, 6f, 52f, 20f, 11f)
                        }
                        NavDirection.SHARP_RIGHT -> {
                            seg(48f, 48f, 55f, 55f, 8f * sx); head(66f, 62f, 52f, 52f, 11f)
                        }
                        else -> {
                            seg(36f, 19f, 36f, 14f, 8f * sx); head(36f, 2f, 36f, 16f, 12f)
                        }
                    }
                }
                NavDirection.MERGE -> {
                    seg(16f, 62f, 36f, 36f, 8f * sx); seg(56f, 62f, 36f, 36f, 8f * sx)
                    seg(36f, 36f, 36f, 21f); head(36f, 3f, 36f, 23f, 16f)
                }
                NavDirection.KEEP_LEFT -> {
                    seg(36f, 62f, 36f, 40f); seg(36f, 40f, 56f, 18f, 5f * sx)
                    seg(36f, 40f, 18f, 18f); head(8f, 6f, 22f, 22f, 14f)
                }
                NavDirection.KEEP_RIGHT -> {
                    seg(36f, 62f, 36f, 40f); seg(36f, 40f, 16f, 18f, 5f * sx)
                    seg(36f, 40f, 54f, 18f); head(64f, 6f, 50f, 22f, 14f)
                }
                NavDirection.ARRIVE_LEFT, NavDirection.ARRIVE_RIGHT, NavDirection.ARRIVE -> {
                    val cx = when (direction) {
                        NavDirection.ARRIVE_LEFT -> 22f
                        NavDirection.ARRIVE_RIGHT -> 50f
                        else -> 36f
                    }
                    drawCircle(Color.White, radius = 16f * sx, center = pt(cx, 24f))
                    val pin = Path().apply {
                        moveTo(cx * sx, 62f * sy)
                        lineTo((cx - 14f) * sx, 32f * sy)
                        lineTo((cx + 14f) * sx, 32f * sy)
                        close()
                    }
                    drawPath(pin, Color.White)
                    drawCircle(Color.Black, radius = 7f * sx, center = pt(cx, 24f))
                }
            }
        }
        if (direction == NavDirection.ROUNDABOUT && exitNumber in 1..8) {
            Text(
                text = exitNumber.toString(),
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
fun AboutNavigatorSection() {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        // PURE ICON
        Surface(modifier = Modifier.size(64.dp), shape = CircleShape, color = SlateCard, border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))) {
            Box(contentAlignment = Alignment.Center) {
                MiBandIcon(modifier = Modifier.size(36.dp), tint = CyanAccent, showTick = false)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text("Wrist Navigator", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = TextActive)
        Text("Version 1.24.3", fontSize = 12.sp, color = TextGray, modifier = Modifier.padding(top = 2.dp))

        Spacer(modifier = Modifier.height(24.dp))
        Text("A lightweight systems-integration app bridging Google Maps, Waze, OsmAnd & Mappls turn-by-turn navigation to Mi Band, Amazfit, Huawei, Honor, Redmi, Pebble & Gadgetbridge wearables.", textAlign = TextAlign.Center, fontSize = 12.sp, color = TextGray, lineHeight = 18.sp)

        // --- DEVELOPER CREDITS ---
        Spacer(modifier = Modifier.height(32.dp))
        Text(
            "Originally by Satvik (7week)\nWrist Navigator Fork by Deeptanil",
            textAlign = TextAlign.Center,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = CyanAccent.copy(alpha = 0.75f),
            lineHeight = 18.sp
        )
    }
}

// ==========================================
// STATIC/REUSABLE UI COMPONENTS
// ==========================================
@Composable
fun SetupStepCard(step: String, icon: ImageVector, title: String, desc: String) {
    Card(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp), colors = CardDefaults.cardColors(containerColor = SlateCard)) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(modifier = Modifier.size(48.dp), shape = CircleShape, color = CyanAccent.copy(alpha = 0.1f)) {
                Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(24.dp)) }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, color = TextActive, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(2.dp))
                Text(desc, color = TextGray, fontSize = 13.sp, lineHeight = 18.sp)
            }
            Spacer(modifier = Modifier.width(16.dp))
            Surface(modifier = Modifier.size(32.dp), shape = CircleShape, color = CyanAccent) {
                Box(contentAlignment = Alignment.Center) { Text(step, color = Color.Black, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp) }
            }
        }
    }
}

@Composable
fun ZeppStrip() {
    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), color = Color.Black.copy(alpha = 0.15f)) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Link, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text("Zepp forwards notifications → Mi Band vibrates", fontSize = 12.sp, color = TextGray, fontWeight = FontWeight.Medium)
        }
    }
}

private data class PreviewPreset(
    val label: String,
    val data: NavData
)

private val previewParser = NavigationParser()

private fun parsedPreset(
    label: String,
    title: String,
    text: String,
    subText: String,
    textLines: Array<String>? = null
) = PreviewPreset(label, previewParser.parseMapsData(title, text, subText, textLines))

private val previewPresets = listOf(
    parsedPreset("LEFT", "150 m", "Turn left onto MG Rd", "12 min • 3.4 km"),
    parsedPreset("RIGHT", "200 m", "Turn right onto NH 44", "18 min • 5.2 km"),
    parsedPreset("SHARP LEFT", "50 m", "Sharp left onto 100 Feet Rd", "4 min • 0.8 km"),
    parsedPreset("SHARP RIGHT", "80 m", "Sharp right onto Brigade Rd", "6 min • 1.1 km"),
    parsedPreset("SLIGHT LEFT", "300 m", "Slight left onto Residency Rd", "9 min • 2.4 km"),
    parsedPreset("SLIGHT RIGHT", "500 m", "Bear right onto Indiranagar 12th Main", "36 min • 8.1 km"),
    parsedPreset("STRAIGHT", "600 m", "Continue onto Outer Ring Rd", "1 hr 20 min • 24 km"),
    parsedPreset("HEAD COMPASS", "Head north-east toward C Block Rd", "", "15 min • 4.2 km"),
    parsedPreset("FLYOVER", "400 m", "Take the flyover onto Hebbal Flyover", "22 min • 9.8 km"),
    parsedPreset("MERGE", "300 m", "Merge onto Bellary Rd", "14 min • 6.2 km"),
    parsedPreset("KEEP LEFT", "250 m", "Keep left at the fork", "11 min • 3.0 km"),
    parsedPreset("KEEP RIGHT", "250 m", "Keep right onto Express Hwy", "16 min • 7.5 km"),
    parsedPreset("RAMP LEFT", "250 m", "Take the ramp on the left onto ORR", "10 min • 4.9 km"),
    parsedPreset("RAMP RIGHT", "250 m", "Take exit right onto Airport Ramp", "8 min • 4.5 km"),
    parsedPreset("ROUNDABOUT EX 1", "200 m", "At the roundabout, take the 1st exit onto MG Rd", "7 min • 2.5 km"),
    parsedPreset("ROUNDABOUT EX 2", "200 m", "At the roundabout, take the 2nd exit onto Silk Board", "7 min • 2.5 km"),
    parsedPreset("ROUNDABOUT EX 3", "200 m", "At the roundabout, take the 3rd exit onto NH 44", "7 min • 2.5 km"),
    parsedPreset("RND SLIGHT L", "200 m", "At the roundabout, take a slight left at 1st exit onto MG Rd", "7 min • 2.5 km"),
    parsedPreset("RND SLIGHT R", "200 m", "At the roundabout, take a slight right at 3rd exit onto NH 44", "7 min • 2.5 km"),
    parsedPreset("RND SHARP L", "200 m", "At the roundabout, take a sharp left at 4th exit onto Ring Rd", "7 min • 2.5 km"),
    parsedPreset("RND SHARP R", "200 m", "At the roundabout, take a sharp right at 5th exit onto Bypass", "7 min • 2.5 km"),
    parsedPreset("U-TURN LEFT", "Now", "Make a left U-turn onto Outer Ring Rd", "19 min • 4.0 km"),
    parsedPreset("U-TURN RIGHT", "100 m", "Make a right U-turn onto Ring Rd", "21 min • 4.4 km"),
    parsedPreset("DOUBLE TURN", "100 m", "Turn right onto MG Rd", "5 min • 1.2 km", arrayOf("100 m", "Turn right onto MG Rd", "Then turn right")),
    parsedPreset("ARRIVE LEFT", "Now", "Arrive at Home on the left", "0 min • 0.0 km"),
    parsedPreset("ARRIVE RIGHT", "Now", "Your destination is on the right", "0 min • 0.0 km"),
    parsedPreset("LANE GUIDE 2L", "400 m", "Use the left 2 lanes to turn left onto I-95", "8 min • 3.1 km"),
    parsedPreset("HWY EXIT 14B", "500 m", "Take exit 14B toward Airport", "10 min • 4.8 km"),
    parsedPreset("SPEED CAMERA", "300 m", "Speed camera ahead on MG Rd", "6 min • 1.9 km"),
    parsedPreset("TOLL BOOTH", "450 m", "Toll booth ahead on Express Hwy", "9 min • 3.6 km"),
    PreviewPreset("REROUTE", previewParser.parseMapsData("Rerouting...", "Searching for GPS", "", null, includeRerouting = true))
)

@Composable
fun TestNavigationSection() {
    val context = LocalContext.current
    val sharedPrefs = remember { context.getSharedPreferences("NavSettings", Context.MODE_PRIVATE) }
    var presetIndex by remember { mutableIntStateOf(0) }
    val showRoadName = sharedPrefs.getBoolean("show_road_name", false)
    val showEta = sharedPrefs.getBoolean("show_eta", false)
    val showTotalDistance = sharedPrefs.getBoolean("show_total_distance", false)
    val customTunerEnabled = sharedPrefs.getBoolean("custom_tuner_enabled", false)
    val customLineWidth = if (customTunerEnabled) sharedPrefs.getInt("custom_line_width", 11) else null
    val customMaxRoadLen = if (customTunerEnabled) sharedPrefs.getInt("custom_max_road_len", 10) else null
    val customMaxLines = if (customTunerEnabled) sharedPrefs.getInt("custom_max_lines", 11) else null
    val hazardSymMode = sharedPrefs.getString("hazard_symbol_mode", "AUTO") ?: "AUTO"
    var arrowStyle by remember { mutableStateOf(ArrowArt.styleFromPrefs(sharedPrefs)) }
    val activeDeviceModel = remember { BandConnectionMonitor(context).resolveActiveDeviceModel(sharedPrefs) }
    val zeppBridgeEnabled = sharedPrefs.getBoolean(ZeppLocalNavServer.PREF_ZEPP_BRIDGE_ENABLED, false) && activeDeviceModel.supportsZeppOs
    val availableStyles = remember(activeDeviceModel, zeppBridgeEnabled) {
        ArrowArt.availableStylesForDevice(activeDeviceModel, zeppBridgeEnabled)
    }
    val effectiveArrowStyle = ArrowArt.resolveCompatibleStyle(arrowStyle, activeDeviceModel, zeppBridgeEnabled)
    val currentPreset = previewPresets[presetIndex]

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "WATCH PREVIEW & TEST BENCH",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = TextGray,
                letterSpacing = 1.sp
            )
            TextButton(onClick = {
                val curIdx = availableStyles.indexOf(effectiveArrowStyle).coerceAtLeast(0)
                val next = availableStyles[(curIdx + 1) % availableStyles.size]
                arrowStyle = next
                ArrowArt.saveStyleToPrefs(sharedPrefs, next)
            }) {
                Text(
                    when (effectiveArrowStyle) {
                        ArrowStyle.COMPACT_1_LINE -> "1-Line"
                        ArrowStyle.ASCII_4_LINE -> "Classic Text"
                        ArrowStyle.BOLD_BLOCK -> "Solid Arrow"
                        ArrowStyle.PIXEL_TILES -> "HD Icons"
                        ArrowStyle.ZEPP_MINI_APP -> "Watch App"
                        ArrowStyle.IMAGE_NOTIFICATION -> "Image Alert"
                    },
                    color = CyanAccent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SlateCard)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                WatchDisplaySimulator(
                    navData = currentPreset.data,
                    style = effectiveArrowStyle,
                    showRoadName = showRoadName,
                    showEta = showEta,
                    showTotalDistance = showTotalDistance,
                    customLineWidth = customLineWidth,
                    customMaxRoadLength = customMaxRoadLen,
                    customMaxTotalLines = customMaxLines,
                    useHazardSymbol = when (hazardSymMode) { "ICON" -> true; "TEXT" -> false; else -> activeDeviceModel.supportsHazardSymbol },
                    deviceModel = activeDeviceModel,
                    zeppBridgeEnabled = zeppBridgeEnabled
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            presetIndex = (presetIndex - 1 + previewPresets.size) % previewPresets.size
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Prev", color = TextActive)
                    }
                    OutlinedButton(
                        onClick = {
                            presetIndex = (presetIndex + 1) % previewPresets.size
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Next", color = TextActive)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        NotificationHelper(context).sendToBand(
                            currentPreset.data,
                            alert = true,
                            forceHazards = currentPreset.data.hazardAlert.isNotEmpty()
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = CyanAccent)
                ) {
                    Text(
                        "Send Test Alert (${presetIndex + 1}/${previewPresets.size}: ${currentPreset.label})",
                        color = Color.Black,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(previewPresets.size) { idx ->
                val preset = previewPresets[idx]
                FilterChip(
                    selected = idx == presetIndex,
                    onClick = { presetIndex = idx },
                    label = { Text(preset.label, fontSize = 11.sp) }
                )
            }
        }
    }
}

@Composable
fun HeaderSection(isListening: Boolean, isPaused: Boolean = false) {
    val badgeColor = when {
        isPaused -> Color(0xFFF59E0B)
        isListening -> Color(0xFF10B981)
        else -> Color.Gray
    }
    val badgeLabel = when {
        isPaused -> "Paused"
        isListening -> "Active"
        else -> "Idle"
    }
    Row(modifier = Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column {
            Text("Wrist", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = TextActive)
            Text("NAVIGATOR", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CyanAccent, letterSpacing = 2.sp)
        }
        Surface(color = if (isPaused || isListening) badgeColor.copy(alpha = 0.2f) else Color.Black.copy(alpha = 0.2f), shape = CircleShape) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                Surface(modifier = Modifier.size(8.dp), shape = CircleShape, color = badgeColor) {}
                Spacer(modifier = Modifier.width(8.dp))
                Text(badgeLabel, fontSize = 12.sp, color = badgeColor, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
fun AppNavigationBar(selectedTab: Int, onTabSelected: (Int) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().background(SlateBackground)) {
        HorizontalDivider(color = CardBorder)
        NavigationBar(
            containerColor = SlateBackground,
            tonalElevation = 0.dp,
            windowInsets = NavigationBarDefaults.windowInsets
        ) {
            NavigationBarItem(
                selected = selectedTab == 0, onClick = { onTabSelected(0) },
                label = { Text("Navigate", fontSize = 10.sp, fontWeight = if (selectedTab == 0) FontWeight.SemiBold else FontWeight.Normal) },
                icon = { Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(18.dp)) },
                colors = NavigationBarItemDefaults.colors(selectedIconColor = CyanAccent, selectedTextColor = CyanAccent, indicatorColor = CyanAccent.copy(alpha = 0.14f), unselectedIconColor = TextGray, unselectedTextColor = TextGray)
            )
            NavigationBarItem(
                selected = selectedTab == 1, onClick = { onTabSelected(1) },
                label = { Text("Setup", fontSize = 10.sp, fontWeight = if (selectedTab == 1) FontWeight.SemiBold else FontWeight.Normal) },
                icon = { Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(18.dp)) },
                colors = NavigationBarItemDefaults.colors(selectedIconColor = CyanAccent, selectedTextColor = CyanAccent, indicatorColor = CyanAccent.copy(alpha = 0.14f), unselectedIconColor = TextGray, unselectedTextColor = TextGray)
            )
            NavigationBarItem(
                selected = selectedTab == 2, onClick = { onTabSelected(2) },
                label = { Text("Settings", fontSize = 10.sp, fontWeight = if (selectedTab == 2) FontWeight.SemiBold else FontWeight.Normal) },
                icon = { Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp)) },
                colors = NavigationBarItemDefaults.colors(selectedIconColor = CyanAccent, selectedTextColor = CyanAccent, indicatorColor = CyanAccent.copy(alpha = 0.14f), unselectedIconColor = TextGray, unselectedTextColor = TextGray)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingWizard(
    onRequestRuntimePermissions: () -> Unit,
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val sharedPrefs = remember { context.getSharedPreferences("NavSettings", Context.MODE_PRIVATE) }
    val bandMonitor = remember { BandConnectionMonitor(context) }

    var step by remember { mutableIntStateOf(0) }
    var hasTriedRescan by remember { mutableStateOf(false) }
    var detectionResult by remember { mutableStateOf(bandMonitor.detectConnectedWearable()) }
    var selectedDeviceModel by remember { mutableStateOf(BandConnectionMonitor.deviceModelPreferenceFromPrefs(sharedPrefs)) }
    var showDeviceSheet by remember { mutableStateOf(false) }
    var arrowStyle by remember { mutableStateOf(ArrowArt.styleFromPrefs(sharedPrefs)) }
    var testSentMessage by remember { mutableStateOf<String?>(null) }

    var hasNotifAccess by remember { mutableStateOf(false) }
    var hasBluetoothPerm by remember { mutableStateOf(true) }
    var hasPostNotifPerm by remember { mutableStateOf(true) }
    var isBatteryUnrestricted by remember { mutableStateOf(true) }

    fun refreshState() {
        detectionResult = bandMonitor.detectConnectedWearable()
        val enabledListeners = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
        hasNotifAccess = enabledListeners?.contains(context.packageName) == true
        hasBluetoothPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        } else true
        hasPostNotifPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true
        val pm = context.getSystemService(android.os.PowerManager::class.java)
        isBatteryUnrestricted = pm?.isIgnoringBatteryOptimizations(context.packageName) ?: true
    }

    LaunchedEffect(Unit) { refreshState() }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun openUrl(url: String) {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    val activeDeviceModel = when {
        selectedDeviceModel != WatchDeviceModel.AUTO -> selectedDeviceModel
        detectionResult is WatchDetectionResult.Supported -> (detectionResult as WatchDetectionResult.Supported).model
        else -> WatchDeviceModel.MI_BAND_5
    }
    val zeppBridgeEnabled = sharedPrefs.getBoolean(ZeppLocalNavServer.PREF_ZEPP_BRIDGE_ENABLED, false) && activeDeviceModel.supportsZeppOs
    val availableStyles = remember(activeDeviceModel, zeppBridgeEnabled) {
        ArrowArt.availableStylesForDevice(activeDeviceModel, zeppBridgeEnabled)
    }

    Scaffold(
        containerColor = SlateBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(color = CyanAccent.copy(alpha = 0.14f), shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = "STEP ${step + 1} OF 3",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = CyanAccent,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    TextButton(onClick = onFinish) {
                        Text("Skip Onboarding", color = TextGray, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { (step + 1) / 3f },
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                    color = CyanAccent,
                    trackColor = SlateCard
                )
            }
        },
        bottomBar = {
            Surface(color = SlateBackground, tonalElevation = 4.dp) {
                Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
                    HorizontalDivider(color = CardBorder)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (step > 0) {
                            OutlinedButton(
                                onClick = { step -= 1 },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Back", color = TextActive)
                            }
                        } else {
                            Spacer(modifier = Modifier.width(1.dp))
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (step == 1) {
                                TextButton(onClick = { step = 2 }, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Text("Skip", color = TextGray)
                                }
                            }
                            Button(
                                onClick = {
                                    if (step < 2) step += 1 else onFinish()
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.heightIn(min = 48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CyanAccent)
                            ) {
                                Text(
                                    text = if (step < 2) "Next" else "Finish & Start",
                                    color = Color.Black,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        AnimatedContent(
            targetState = step,
            label = "onboarding_step"
        ) { currentStep ->
            Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
                    .padding(horizontal = 20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                when (currentStep) {
                0 -> {
                    Text("Find Your Watch", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = TextActive)
                    Text(
                        "We adjust arrow size, spacing, and settings automatically for your watch.",
                        fontSize = 13.sp,
                        color = TextGray,
                        modifier = Modifier.padding(top = 4.dp, bottom = 18.dp)
                    )

                    if (selectedDeviceModel != WatchDeviceModel.AUTO) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = SlateCard),
                            border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Text("MANUAL SELECTION", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = CyanAccent, letterSpacing = 1.sp)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(selectedDeviceModel.displayName, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = TextActive)
                                Text("${selectedDeviceModel.resolution} • ${selectedDeviceModel.profile.shortLabel}", fontSize = 12.sp, color = TextGray)
                                Spacer(modifier = Modifier.height(14.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    FilledTonalButton(onClick = { showDeviceSheet = true }, shape = RoundedCornerShape(12.dp)) {
                                        Text("Change Watch")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            selectedDeviceModel = WatchDeviceModel.AUTO
                                            BandConnectionMonitor.saveDeviceModelPreferenceToPrefs(sharedPrefs, WatchDeviceModel.AUTO)
                                            refreshState()
                                        },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("Use Auto-Detect", color = TextActive)
                                    }
                                }
                            }
                        }
                    } else {
                        when (val res = detectionResult) {
                            is WatchDetectionResult.Supported -> {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = SlateCard),
                                    border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.55f))
                                ) {
                                    Column(modifier = Modifier.padding(18.dp)) {
                                        Surface(color = SuccessGreen.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                                            Text(
                                                "AUTO-DETECTED",
                                                color = SuccessGreen,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(res.model.displayName, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = TextActive)
                                        Text("Bluetooth: ${res.info.name} • ${res.model.resolution}", fontSize = 12.sp, color = TextGray)
                                        Spacer(modifier = Modifier.height(14.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            FilledTonalButton(onClick = { showDeviceSheet = true }, shape = RoundedCornerShape(12.dp)) {
                                                Text("Not your watch? Change")
                                            }
                                            OutlinedButton(onClick = { refreshState() }, shape = RoundedCornerShape(12.dp)) {
                                                Text("Re-scan", color = TextActive)
                                            }
                                        }
                                    }
                                }
                            }

                            is WatchDetectionResult.KnownIncompatible -> {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFFEF4444).copy(alpha = 0.12f)),
                                    border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.45f))
                                ) {
                                    Column(modifier = Modifier.padding(18.dp)) {
                                        Text("LIKELY NOT COMPATIBLE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF87171), letterSpacing = 1.sp)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(res.name, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = TextActive)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(res.reason, fontSize = 12.sp, color = TextGray, lineHeight = 17.sp)
                                        Spacer(modifier = Modifier.height(14.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            FilledTonalButton(
                                                onClick = { openUrl("https://github.com/Deeptanil/WristNavigator/blob/master/docs/GUIDE.md#6-watch-compatibility-matrix") },
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Text("Compatibility Matrix")
                                            }
                                            OutlinedButton(onClick = { showDeviceSheet = true }, shape = RoundedCornerShape(12.dp)) {
                                                Text("Choose Manually", color = TextActive)
                                            }
                                        }
                                    }
                                }
                            }

                            is WatchDetectionResult.Unknown -> {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = SlateCard),
                                    border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.5f))
                                ) {
                                    Column(modifier = Modifier.padding(18.dp)) {
                                        Text("UNKNOWN WATCH DETECTED", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFBBF24), letterSpacing = 1.sp)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(res.name, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = TextActive)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            "This watch isn't in our compatibility or incompatibility list yet. You can try Universal Mode, check the matrix, or contact the developer to add support.",
                                            fontSize = 12.sp,
                                            color = TextGray,
                                            lineHeight = 17.sp
                                        )
                                        Spacer(modifier = Modifier.height(14.dp))
                                        Button(
                                            onClick = { openUrl("https://github.com/Deeptanil/WristNavigator/issues/new?template=device_request.yml") },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = CyanAccent)
                                        ) {
                                            Text("Request Support (GitHub Issue)", color = Color.Black, fontWeight = FontWeight.Bold)
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            FilledTonalButton(
                                                onClick = {
                                                    selectedDeviceModel = WatchDeviceModel.GENERIC_WATCH
                                                    BandConnectionMonitor.saveDeviceModelPreferenceToPrefs(sharedPrefs, WatchDeviceModel.GENERIC_WATCH)
                                                },
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Text("Try Universal Mode")
                                            }
                                            OutlinedButton(
                                                onClick = { openUrl("https://github.com/Deeptanil/WristNavigator/blob/master/docs/GUIDE.md#6-watch-compatibility-matrix") },
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Text("Matrix", color = TextActive)
                                            }
                                        }
                                    }
                                }
                            }

                            WatchDetectionResult.None -> {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = SlateCard)
                                ) {
                                    Column(modifier = Modifier.padding(18.dp)) {
                                        if (!hasTriedRescan) {
                                            Text("NO WATCH DETECTED YET", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFBBF24), letterSpacing = 1.sp)
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text("Before You Start", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = TextActive)
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text("1. Pair and connect your watch in Gadgetbridge or your watch's companion app (Zepp, Mi Fitness, Huawei Health, Fitbit, Garmin Connect, Galaxy Wearable).", fontSize = 12.sp, color = TextGray, lineHeight = 17.sp)
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text("2. Make sure Bluetooth is ON and Nearby Devices permission is granted.", fontSize = 12.sp, color = TextGray, lineHeight = 17.sp)
                                            if (!hasBluetoothPerm) {
                                                Spacer(modifier = Modifier.height(10.dp))
                                                FilledTonalButton(onClick = onRequestRuntimePermissions, shape = RoundedCornerShape(12.dp)) {
                                                    Text("Grant Nearby Devices Permission")
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(14.dp))
                                            Button(
                                                onClick = {
                                                    hasTriedRescan = true
                                                    refreshState()
                                                },
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = CyanAccent)
                                            ) {
                                                Text("I've already done this — Scan Again", color = Color.Black, fontWeight = FontWeight.Bold)
                                            }
                                        } else {
                                            Text("COULD NOT DETECT WATCH", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF87171), letterSpacing = 1.sp)
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text("Watch Not Found Over Bluetooth", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = TextActive)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                "Some companion apps (like Mi Fitness) hide the watch's Bluetooth name. You can read the setup guide or choose your watch manually below.",
                                                fontSize = 12.sp,
                                                color = TextGray,
                                                lineHeight = 17.sp
                                            )
                                            Spacer(modifier = Modifier.height(14.dp))
                                            Button(
                                                onClick = { showDeviceSheet = true },
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = CyanAccent)
                                            ) {
                                                Text("Select Watch Manually", color = Color.Black, fontWeight = FontWeight.Bold)
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                FilledTonalButton(
                                                    onClick = { openUrl("https://github.com/Deeptanil/WristNavigator/blob/master/docs/GUIDE.md") },
                                                    shape = RoundedCornerShape(12.dp)
                                                ) {
                                                    Text("Read Setup Guide")
                                                }
                                                OutlinedButton(onClick = { refreshState() }, shape = RoundedCornerShape(12.dp)) {
                                                    Text("Retry Scan", color = TextActive)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    Text("Grant Permissions", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = TextActive)
                    Text(
                        "Wrist Navigator reads turn notifications locally on your phone — zero data ever leaves your device.",
                        fontSize = 13.sp,
                        color = TextGray,
                        modifier = Modifier.padding(top = 4.dp, bottom = 18.dp)
                    )

                    OnboardingPermissionCard(
                        title = "Notification Access (Required)",
                        subtitle = "Reads active turns from Maps, Waze, OsmAnd & Mappls.",
                        granted = hasNotifAccess,
                        actionLabel = if (hasNotifAccess) "Granted" else "Grant Access",
                        onAction = { context.startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")) }
                    )
                    if (!hasNotifAccess && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFF59E0B).copy(alpha = 0.12f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("Android 13+ Restricted Setting Tip", fontWeight = FontWeight.Bold, color = Color(0xFFFBBF24), fontSize = 12.sp)
                                Text("If Notification Access is grayed out, open App Info -> tap ⋮ (top right) -> Allow restricted settings.", fontSize = 11.sp, color = TextGray, modifier = Modifier.padding(vertical = 4.dp))
                                TextButton(onClick = {
                                    context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    })
                                }) {
                                    Text("Open App Info", color = CyanAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        OnboardingPermissionCard(
                            title = "Nearby Devices (Bluetooth)",
                            subtitle = "Auto-detects your watch model and connection status.",
                            granted = hasBluetoothPerm,
                            actionLabel = if (hasBluetoothPerm) "Granted" else "Grant",
                            onAction = onRequestRuntimePermissions
                        )
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        OnboardingPermissionCard(
                            title = "Post Notifications",
                            subtitle = "Sends formatted turn alerts to your watch.",
                            granted = hasPostNotifPerm,
                            actionLabel = if (hasPostNotifPerm) "Granted" else "Grant",
                            onAction = onRequestRuntimePermissions
                        )
                    }
                    var hasLocationPerm by remember {
                        mutableStateOf(GpxNavigationTracker.hasLocationPermission(context))
                    }
                    val locationPermLauncher = rememberLauncherForActivityResult(
                        ActivityResultContracts.RequestPermission()
                    ) { granted ->
                        hasLocationPerm = granted
                    }
                    OnboardingPermissionCard(
                        title = "Location (Optional, for GPX Routes)",
                        subtitle = "Only used when you start an offline .gpx ride inside the app.",
                        granted = hasLocationPerm,
                        actionLabel = if (hasLocationPerm) "Granted" else "Allow",
                        onAction = { locationPermLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION) }
                    )
                    OnboardingPermissionCard(
                        title = "Background Battery (Optional)",
                        subtitle = "Helps prevent your phone from pausing navigation detection on long rides.",
                        granted = isBatteryUnrestricted,
                        actionLabel = if (isBatteryUnrestricted) "Unrestricted" else "Allow",
                        onAction = {
                            try {
                                context.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                })
                            } catch (_: Exception) {
                                context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                            }
                        }
                    )
                }

                2 -> {
                    Text("Final Checklist & Test", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = TextActive)
                    Text(
                        "Configured for ${activeDeviceModel.displayName} (${activeDeviceModel.resolution}).",
                        fontSize = 13.sp,
                        color = CyanAccent,
                        modifier = Modifier.padding(top = 4.dp, bottom = 18.dp)
                    )

                    Card(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = SlateCard)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("COMPANION APP REMINDERS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CyanAccent, letterSpacing = 1.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            val dynamicTips = remember(activeDeviceModel) {
                                buildList {
                                    add("Allow notifications for Wrist Navigator in Gadgetbridge or your watch's companion app.")
                                    if (activeDeviceModel.profile.supportsPixelTiles) {
                                        add("Supports 4×4 HD Icon arrows in Gadgetbridge (MiBand5_Tiles_v7.ft).")
                                    }
                                    if (activeDeviceModel.supportsImageNotifications) {
                                        add("Supports Image arrows — choose 'Image' below if your watch app shows notification pictures.")
                                    }
                                    if (activeDeviceModel.supportsGbNavigationIntent) {
                                        add("Works with Gadgetbridge's built-in watch navigation screen.")
                                    }
                                    if (activeDeviceModel.supportsHuamiIntents) {
                                        add("Supports Smart Vibration, Custom Pulses, and Bright Screen on Ride.")
                                    }
                                    if (activeDeviceModel.supportsZeppOs) {
                                        add("Supports the dedicated Watch App mode (see setup guide below).")
                                    }
                                    activeDeviceModel.maxPayloadBytes?.let { limit ->
                                        add("Text is automatically kept short so it fits cleanly on this watch's small screen.")
                                    }
                                }
                            }
                            dynamicTips.forEachIndexed { idx, tip ->
                                Text(
                                    text = "${idx + 1}. $tip",
                                    fontSize = 12.sp,
                                    color = if (idx == 0) TextActive else TextGray,
                                    lineHeight = 17.sp
                                )
                                if (idx < dynamicTips.lastIndex) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                }
                            }
                            val watchAppGuideUrl = when (activeDeviceModel) {
                                WatchDeviceModel.MI_BAND_7, WatchDeviceModel.AMAZFIT_BAND_7, WatchDeviceModel.AMAZFIT_WATCH ->
                                    "Open Zepp OS Setup" to "https://github.com/Deeptanil/WristNavigator/blob/master/zepp-os-app/README.md"
                                WatchDeviceModel.PEBBLE_WATCH, WatchDeviceModel.PEBBLE_ROUND, WatchDeviceModel.PEBBLE_TIME_2 ->
                                    "Open Pebble Setup" to "https://github.com/Deeptanil/WristNavigator/blob/master/pebble-app/README.md"
                                WatchDeviceModel.BANGLE_JS ->
                                    "Open Bangle.js Setup" to "https://github.com/Deeptanil/WristNavigator/blob/master/bangle-app/README.md"
                                WatchDeviceModel.GARMIN_WATCH ->
                                    "Open Garmin Setup" to "https://github.com/Deeptanil/WristNavigator/blob/master/garmin-app/README.md"
                                WatchDeviceModel.WEAR_OS_WATCH ->
                                    "Open Wear OS Setup" to "https://github.com/Deeptanil/WristNavigator/blob/master/wear-os-app/README.md"
                                else -> null
                            }
                            if (watchAppGuideUrl != null) {
                                Spacer(modifier = Modifier.height(6.dp))
                                TextButton(
                                    onClick = {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(watchAppGuideUrl.second)))
                                    },
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text(watchAppGuideUrl.first, color = CyanAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Tip: You can pause or resume Wrist Navigator anytime from the Navigate tab, Quick Settings tile, or Home-Screen Widget.",
                                fontSize = 11.sp,
                                color = TextGray,
                                lineHeight = 16.sp
                            )
                        }
                    }

                    var onboardRightHand by remember {
                        mutableStateOf(sharedPrefs.getBoolean("right_hand_traffic", false))
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = SlateCard)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("ARROW STYLE & DRIVING SIDE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextGray, letterSpacing = 1.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            SegmentedSelectorRow(
                                options = availableStyles.map {
                                    when (it) {
                                        ArrowStyle.COMPACT_1_LINE -> "1-Line"
                                        ArrowStyle.ASCII_4_LINE -> "Classic"
                                        ArrowStyle.BOLD_BLOCK -> "Solid"
                                        ArrowStyle.PIXEL_TILES -> "HD Icons"
                                        ArrowStyle.ZEPP_MINI_APP -> "Watch App"
                                        ArrowStyle.IMAGE_NOTIFICATION -> "Image"
                                    }
                                },
                                selectedIndex = availableStyles.indexOf(arrowStyle).coerceAtLeast(0),
                                onSelected = { idx ->
                                    val chosen = availableStyles.getOrElse(idx) { ArrowStyle.BOLD_BLOCK }
                                    arrowStyle = chosen
                                    ArrowArt.saveStyleToPrefs(sharedPrefs, chosen)
                                }
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            SegmentedSelectorRow(
                                options = listOf("Left hand drive", "Right hand drive"),
                                selectedIndex = if (onboardRightHand) 1 else 0,
                                onSelected = { idx ->
                                    onboardRightHand = idx == 1
                                    sharedPrefs.edit().putBoolean("right_hand_traffic", onboardRightHand).apply()
                                }
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            WatchDisplaySimulator(
                                navData = NavData("150 m", "MG Rd", NavDirection.TURN_LEFT, "22:18", "3.4 km", 150),
                                style = arrowStyle,
                                showRoadName = sharedPrefs.getBoolean("show_road_name", false),
                                showEta = sharedPrefs.getBoolean("show_eta", false),
                                showTotalDistance = sharedPrefs.getBoolean("show_total_distance", false),
                                deviceModel = activeDeviceModel,
                                zeppBridgeEnabled = activeDeviceModel.supportsZeppOs && sharedPrefs.getBoolean(ZeppLocalNavServer.PREF_ZEPP_BRIDGE_ENABLED, false)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val testNav = NavData("150 m", "MG Rd", NavDirection.TURN_LEFT, "12 mins", "3.4 km", 150)
                            NotificationHelper(context).apply {
                                clear()
                                sendToBand(testNav, alert = true)
                            }
                            testSentMessage = "Test turn sent! Check your watch."
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CyanAccent)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Send Test Alert to Watch", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                    if (testSentMessage != null) {
                        Text(
                            text = testSentMessage.orEmpty(),
                            color = SuccessGreen,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 8.dp).fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = { openUrl("https://github.com/Deeptanil/WristNavigator/blob/master/docs/HELP.md") },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Didn't show up? Open Help & FAQ", color = CyanAccent, fontSize = 12.sp)
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showDeviceSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showDeviceSheet = false },
            sheetState = sheetState,
            modifier = Modifier.statusBarsPadding().displayCutoutPadding(),
            containerColor = SlateBackground,
            contentColor = TextActive
        ) {
            WatchSelectorSheetContent(
                selectedDeviceModel = selectedDeviceModel,
                detectedBandName = (detectionResult as? WatchDetectionResult.Supported)?.info?.name,
                onSelect = { model ->
                    selectedDeviceModel = model
                    BandConnectionMonitor.saveDeviceModelPreferenceToPrefs(sharedPrefs, model)
                    showDeviceSheet = false
                }
            )
        }
    }
}

@Composable
private fun OnboardingPermissionCard(
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SlateCard),
        border = if (granted) BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.45f)) else null
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(title, fontWeight = FontWeight.Bold, color = TextActive, fontSize = 14.sp)
                Text(subtitle, fontSize = 11.sp, color = TextGray, lineHeight = 15.sp, modifier = Modifier.padding(top = 2.dp))
            }
            if (granted) {
                Surface(color = SuccessGreen.copy(alpha = 0.16f), shape = RoundedCornerShape(10.dp)) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(actionLabel, color = SuccessGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                FilledTonalButton(onClick = onAction, shape = RoundedCornerShape(10.dp)) {
                    Text(actionLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
