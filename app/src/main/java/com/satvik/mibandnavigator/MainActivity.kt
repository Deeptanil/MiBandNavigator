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
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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

// Core color theme
val SlateBackground = Color(0xFF0F172A)
val SlateCard = Color(0xFF1E293B)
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
                    MainAppController()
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
}

@Composable
fun MainAppController() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var isDownloading by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }
    var updateError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        AppUpdater.cleanupAppliedUpdates(context)
        val update = AppUpdater.checkForUpdate(context)
        if (update != null) {
            availableUpdate = update
            showUpdateDialog = true
            AppUpdater.notifyUpdateAvailable(context, update)
        }
    }

    if (showUpdateDialog && availableUpdate != null) {
        val update = availableUpdate!!
        AlertDialog(
            onDismissRequest = { if (!isDownloading) showUpdateDialog = false },
            title = { Text("Update Available: v${update.versionName}") },
            text = {
                Column {
                    Text("Build ${update.buildCode} is ready to install.")
                    if (isDownloading) {
                        Spacer(modifier = Modifier.height(12.dp))
                        LinearProgressIndicator(
                            progress = { downloadProgress },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (updateError != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(updateError!!, color = Color(0xFFF87171), fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isDownloading,
                    onClick = {
                        isDownloading = true
                        updateError = null
                        scope.launch {
                            val ok = AppUpdater.downloadAndInstall(context, update) { p ->
                                downloadProgress = p
                            }
                            isDownloading = false
                            if (!ok) {
                                updateError = "Download failed. Try again."
                            } else {
                                showUpdateDialog = false
                            }
                        }
                    }
                ) {
                    Text(if (isDownloading) "Downloading..." else "Update Now")
                }
            },
            dismissButton = {
                if (!isDownloading) {
                    TextButton(onClick = { showUpdateDialog = false }) {
                        Text("Later")
                    }
                }
            }
        )
    }

    Scaffold(
        bottomBar = { AppNavigationBar(selectedTab) { selectedTab = it } }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            when (selectedTab) {
                0 -> NavigateScreen()
                1 -> SetupScreen()
                2 -> SettingsScreen(
                    onUpdateFound = { update ->
                        availableUpdate = update
                        showUpdateDialog = true
                    }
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
fun NavigateScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasPermission by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val enabledListeners = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
                hasPermission = enabledListeners?.contains(context.packageName) == true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HeaderSection(isListening = hasPermission)
        Spacer(modifier = Modifier.height(24.dp))

        ReadyCard(
            hasPermission = hasPermission,
            onEnableClick = { context.startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")) }
        )

        Spacer(modifier = Modifier.height(16.dp))
        ZeppStrip()
        Spacer(modifier = Modifier.height(32.dp))
        TestNavigationSection()
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun ReadyCard(hasPermission: Boolean, onEnableClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = SlateCard)) {
        Column(modifier = Modifier.padding(vertical = 32.dp, horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {

            // DYNAMIC ICON INJECTION
            if (hasPermission) {
                MiBandIcon(modifier = Modifier.size(80.dp), tint = CyanAccent, showTick = true)
            } else {
                MiBandIcon(modifier = Modifier.size(80.dp), tint = Color.DarkGray, showTick = false)
            }

            Spacer(modifier = Modifier.height(24.dp))
            Text(if (hasPermission) "Service Running" else "Permission Required", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = TextActive)
            Spacer(modifier = Modifier.height(12.dp))
            Text(if (hasPermission) "Your phone is actively listening to Google Maps and forwarding alerts to your Mi Band." else "Please grant Notification Access so this app can read Maps data.", textAlign = TextAlign.Center, fontSize = 13.sp, color = TextGray)

            if (!hasPermission) {
                Spacer(modifier = Modifier.height(24.dp))
                Button(onClick = onEnableClick, colors = ButtonDefaults.buttonColors(containerColor = CyanAccent)) {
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
fun SetupScreen() {
    val context = LocalContext.current
    fun openUrl(url: String) {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    Column(
        modifier = Modifier.fillMaxSize().background(SlateBackground).padding(20.dp).verticalScroll(rememberScrollState())
    ) {
        Text("Setup Guide", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = TextActive, modifier = Modifier.padding(top = 24.dp, bottom = 8.dp))
        Text("Connect Google Maps to your Mi Smart Band 5 via Gadgetbridge or Zepp.", color = TextGray, fontSize = 14.sp, modifier = Modifier.padding(bottom = 20.dp))

        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = SlateCard)) {
            Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Map, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(30.dp))
                    Text("Maps", fontSize = 10.sp, color = TextGray, modifier = Modifier.padding(top = 4.dp))
                }
                Icon(Icons.Default.ArrowForward, contentDescription = null, tint = TextGray, modifier = Modifier.size(16.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(30.dp))
                    Text("MiBand Nav", fontSize = 10.sp, color = TextGray, modifier = Modifier.padding(top = 4.dp))
                }
                Icon(Icons.Default.ArrowForward, contentDescription = null, tint = TextGray, modifier = Modifier.size(16.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    MiBandIcon(modifier = Modifier.size(30.dp), tint = CyanAccent, showTick = false)
                    Text("Mi Band 5", fontSize = 10.sp, color = TextGray, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text("4-STEP SETUP", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextGray, letterSpacing = 1.sp, modifier = Modifier.padding(bottom = 12.dp))

        SetupStepCard(step = "1", icon = Icons.Default.Settings, title = "Grant Permissions", desc = "Allow Notification Access, Nearby Devices, and Post Notifications.")
        SetupStepCard(step = "2", icon = Icons.Default.NotificationsActive, title = "Allowlist in Gadgetbridge / Zepp", desc = "Enable app alerts for MiBand Navigator (com.deeptanil.mibandnavigator).")
        SetupStepCard(step = "3", icon = Icons.Default.Tune, title = "Pick Arrow & Alert Style", desc = "Use 4-Line ASCII on stock firmware, or Bold Block after flashing Mili_cinco_zh.ft.")
        SetupStepCard(step = "4", icon = Icons.Default.Navigation, title = "Test & Ride", desc = "Verify wrapping in the Preview Bench, then start Google Maps.")

        Spacer(modifier = Modifier.height(24.dp))
        Text("GUIDES & RESOURCES", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextGray, letterSpacing = 1.sp, modifier = Modifier.padding(bottom = 12.dp))

        GuideLinkCard(
            title = "Full Setup & Vibration Guide",
            subtitle = "Gadgetbridge setup, silencing vibration, and Play Protect tips",
            icon = Icons.Default.MenuBook,
            onClick = { openUrl("https://github.com/Deeptanil/MiBandNavigator/blob/master/docs/GUIDE.md") }
        )
        GuideLinkCard(
            title = "Custom Font (Mili_cinco_zh.ft)",
            subtitle = "Download & flash for Bold Block Arrows on Mi Band 5",
            icon = Icons.Default.FontDownload,
            onClick = { openUrl("https://github.com/Deeptanil/MiBandNavigator/blob/master/docs/GUIDE.md#3-bold-block-arrows-custom-ft-font--mi-band-5-only") }
        )
        GuideLinkCard(
            title = "GitHub Releases",
            subtitle = "View changelogs and download signed APKs",
            icon = Icons.Default.SystemUpdate,
            onClick = { openUrl("https://github.com/Deeptanil/MiBandNavigator/releases") }
        )

        Spacer(modifier = Modifier.height(24.dp))
        Text("COMPATIBLE DEVICES", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextGray, letterSpacing = 1.sp, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(12.dp))
        CompatibleDevicesSection()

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
            Icon(Icons.Default.OpenInNew, contentDescription = null, tint = TextGray, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
fun CompatibleDevicesSection() {
    val bands = BandConnectionMonitor.supportedDeviceDisplayNames

    LazyRow(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(bands.size) { index ->
            val bandName = bands[index]
            Card(modifier = Modifier.width(130.dp), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = SlateCard)) {
                Column(modifier = Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    // PURE ICON
                    MiBandIcon(modifier = Modifier.size(48.dp), tint = TextGray, showTick = false)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(bandName, fontWeight = FontWeight.Bold, color = TextActive, textAlign = TextAlign.Center)
                    Text("Zepp Life", fontSize = 11.sp, color = CyanAccent, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}

// ==========================================
// SCREEN 3: SETTINGS
// ==========================================
@Composable
fun SettingsScreen(onUpdateFound: (AppUpdateInfo) -> Unit = {}) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sharedPrefs = context.getSharedPreferences("NavSettings", Context.MODE_PRIVATE)
    var checkingUpdate by remember { mutableStateOf(false) }
    var updateStatus by remember { mutableStateOf<String?>(null) }

    var vibrationEnabled by remember { mutableStateOf(sharedPrefs.getBoolean("vibrate_turn", true)) }
    var compactEnabled by remember { mutableStateOf(sharedPrefs.getBoolean("compact_mode", false)) }
    var boldBlockEnabled by remember { mutableStateOf(sharedPrefs.getBoolean("bold_block_arrows", false)) }
    var showRoadNameEnabled by remember { mutableStateOf(sharedPrefs.getBoolean("show_road_name", true)) }
    var liveDistanceEnabled by remember { mutableStateOf(sharedPrefs.getBoolean("live_distance_updates", false)) }
    var keepDisplayAwakeEnabled by remember { mutableStateOf(sharedPrefs.getBoolean("keep_display_awake_5s", false)) }
    var autoMuteGadgetbridge by remember { mutableStateOf(sharedPrefs.getBoolean("auto_mute_gadgetbridge", false)) }
    var rightHandTrafficEnabled by remember { mutableStateOf(sharedPrefs.getBoolean("right_hand_traffic", false)) }
    var debugEnabled by remember { mutableStateOf(sharedPrefs.getBoolean("debug_mode", false)) }

    fun saveBool(key: String, value: Boolean) {
        sharedPrefs.edit().putBoolean(key, value).apply()
    }

    Column(modifier = Modifier.fillMaxSize().padding(20.dp).verticalScroll(rememberScrollState())) {
        Text("Settings", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = TextActive, modifier = Modifier.padding(top = 24.dp, bottom = 24.dp))

        Text("NAVIGATION", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextGray, letterSpacing = 1.sp, modifier = Modifier.padding(bottom = 8.dp))
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = SlateCard)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Vibration on turn change", fontWeight = FontWeight.Bold, color = TextActive)
                        Text("Force vibration when arrow changes", fontSize = 12.sp, color = TextGray)
                    }
                    Switch(checked = vibrationEnabled, onCheckedChange = { vibrationEnabled = it; saveBool("vibrate_turn", it) })
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.White.copy(alpha = 0.05f))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Compact 1-Line Mode", fontWeight = FontWeight.Bold, color = TextActive)
                        Text("1-line ASCII arrow instead of 4-line block", fontSize = 12.sp, color = TextGray)
                    }
                    Switch(checked = compactEnabled, onCheckedChange = { compactEnabled = it; saveBool("compact_mode", it) })
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.White.copy(alpha = 0.05f))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Bold Block Arrows (Custom Font)", fontWeight = FontWeight.Bold, color = TextActive)
                        Text("Uses solid block glyphs from custom .ft fonts", fontSize = 12.sp, color = TextGray)
                    }
                    Switch(checked = boldBlockEnabled, onCheckedChange = { boldBlockEnabled = it; saveBool("bold_block_arrows", it) })
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.White.copy(alpha = 0.05f))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Show Road Name", fontWeight = FontWeight.Bold, color = TextActive)
                        Text("Off replaces road line with a blank line", fontSize = 12.sp, color = TextGray)
                    }
                    Switch(checked = showRoadNameEnabled, onCheckedChange = { showRoadNameEnabled = it; saveBool("show_road_name", it) })
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.White.copy(alpha = 0.05f))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Live Distance Updates", fontWeight = FontWeight.Bold, color = TextActive)
                        Text("Silent 50m/5s distance refreshes between turns", fontSize = 12.sp, color = TextGray)
                    }
                    Switch(checked = liveDistanceEnabled, onCheckedChange = { liveDistanceEnabled = it; saveBool("live_distance_updates", it) })
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.White.copy(alpha = 0.05f))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Right-Hand Traffic Roundabouts", fontWeight = FontWeight.Bold, color = TextActive)
                        Text("Off: Exit 1 = Left (IN/UK) • On: Exit 1 = Right (US/EU)", fontSize = 12.sp, color = TextGray)
                    }
                    Switch(checked = rightHandTrafficEnabled, onCheckedChange = { rightHandTrafficEnabled = it; saveBool("right_hand_traffic", it) })
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.White.copy(alpha = 0.05f))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Keep Display Awake (6s)", fontWeight = FontWeight.Bold, color = TextActive)
                        Text("Re-sends nav every 6s so screen stays on", fontSize = 12.sp, color = TextGray)
                    }
                    Switch(checked = keepDisplayAwakeEnabled, onCheckedChange = { keepDisplayAwakeEnabled = it; saveBool("keep_display_awake_5s", it) })
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.White.copy(alpha = 0.05f))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-Mute Band Vibration (Gadgetbridge)", fontWeight = FontWeight.Bold, color = TextActive)
                        Text("Sets app alert repeats to 0 while navigating; restores on end", fontSize = 12.sp, color = TextGray)
                    }
                    Switch(checked = autoMuteGadgetbridge, onCheckedChange = { autoMuteGadgetbridge = it; saveBool("auto_mute_gadgetbridge", it) })
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text("DEVELOPER", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextGray, letterSpacing = 1.sp, modifier = Modifier.padding(bottom = 8.dp))
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = SlateCard)) {
            Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.BugReport, contentDescription = null, tint = TextGray, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Debug mode", fontWeight = FontWeight.Bold, color = TextActive)
                        Text("Print full payload to Logcat", fontSize = 12.sp, color = TextGray)
                    }
                }
                Switch(checked = debugEnabled, onCheckedChange = { debugEnabled = it; saveBool("debug_mode", it) })
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        Text("NOTIFICATION PREVIEW", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextGray, letterSpacing = 1.sp, modifier = Modifier.padding(bottom = 12.dp))
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = SlateCard)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("MI BAND 5 DISPLAY (12-14 CHARS)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CyanAccent.copy(alpha = 0.6f), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(16.dp))
                WatchDisplaySimulator(
                    navData = NavData("150 m", "MG Rd", NavDirection.TURN_LEFT, "22:18", "3.4 km", 150),
                    style = when {
                        compactEnabled -> ArrowStyle.COMPACT_1_LINE
                        boldBlockEnabled -> ArrowStyle.BOLD_BLOCK
                        else -> ArrowStyle.ASCII_4_LINE
                    },
                    showRoadName = showRoadNameEnabled
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text("Forwarded via Gadgetbridge / Zepp -> Mi Band 5", fontSize = 11.sp, color = TextGray, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text("APP UPDATES", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextGray, letterSpacing = 1.sp, modifier = Modifier.padding(bottom = 8.dp))
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = SlateCard)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Check for Updates", fontWeight = FontWeight.Bold, color = TextActive)
                        Text(
                            updateStatus ?: "Current: v${AppUpdater.getCurrentVersionName(context)} (build ${AppUpdater.getCurrentVersionCode(context)})",
                            fontSize = 12.sp,
                            color = TextGray
                        )
                    }
                    Button(
                        enabled = !checkingUpdate,
                        onClick = {
                            checkingUpdate = true
                            updateStatus = "Checking GitHub Releases..."
                            scope.launch {
                                val update = AppUpdater.checkForUpdate(context)
                                checkingUpdate = false
                                if (update != null) {
                                    updateStatus = "Update v${update.versionName} available"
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
        }

        Spacer(modifier = Modifier.height(32.dp))
        AboutNavigatorSection()
        Spacer(modifier = Modifier.height(80.dp))
    }
}

@Composable
fun WatchDisplaySimulator(navData: NavData, style: ArrowStyle, showRoadName: Boolean = true) {
    val message = remember(navData, style, showRoadName) {
        ArrowArt.formatNotification(navData, style = style, showRoadName = showRoadName)
    }

    // Real Mi Smart Band 5 1.1" AMOLED proportions: 126x294 px pill (~11-12 chars/line)
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .width(126.dp)
                .height(294.dp)
                .border(3.dp, Color(0xFF334155), RoundedCornerShape(42.dp)),
            shape = RoundedCornerShape(42.dp),
            color = Color.Black
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 13.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.Start
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Surface(
                            color = Color(0xFF0EA5E9),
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
                    Text(
                        text = message.fullText,
                        color = Color.White,
                        fontSize = 13.sp,
                        lineHeight = 16.sp,
                        fontFamily = FontFamily.Default
                    )
                }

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
            }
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
        Text("MiBand Navigator", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = TextActive)
        Text("Version 1.6.1", fontSize = 12.sp, color = TextGray, modifier = Modifier.padding(top = 2.dp))

        Spacer(modifier = Modifier.height(24.dp))
        Text("A systems-integration project built to bridge Google Maps navigation directly to legacy Xiaomi and Amazfit hardware through standard notification protocols.", textAlign = TextAlign.Center, fontSize = 12.sp, color = TextGray, lineHeight = 18.sp)

        // --- DEVELOPER CREDITS ---
        Spacer(modifier = Modifier.height(32.dp))
        Text(
            "Originally by Satvik (7week)\nMi Band 5 & Gadgetbridge Fork by Deeptanil",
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
    parsedPreset("U-TURN LEFT", "Now", "Make a left U-turn onto Outer Ring Rd", "19 min • 4.0 km"),
    parsedPreset("U-TURN RIGHT", "100 m", "Make a right U-turn onto Ring Rd", "21 min • 4.4 km"),
    parsedPreset("DOUBLE TURN", "100 m", "Turn right onto MG Rd", "5 min • 1.2 km", arrayOf("100 m", "Turn right onto MG Rd", "Then turn right")),
    parsedPreset("ARRIVE LEFT", "Now", "Arrive at Home on the left", "0 min • 0.0 km"),
    parsedPreset("ARRIVE RIGHT", "Now", "Your destination is on the right", "0 min • 0.0 km")
)

@Composable
fun TestNavigationSection() {
    val context = LocalContext.current
    val sharedPrefs = remember { context.getSharedPreferences("NavSettings", Context.MODE_PRIVATE) }
    var presetIndex by remember { mutableIntStateOf(0) }
    val showRoadName = sharedPrefs.getBoolean("show_road_name", true)
    var arrowStyle by remember {
        mutableStateOf(
            when {
                sharedPrefs.getBoolean("compact_mode", false) -> ArrowStyle.COMPACT_1_LINE
                sharedPrefs.getBoolean("bold_block_arrows", false) -> ArrowStyle.BOLD_BLOCK
                else -> ArrowStyle.ASCII_4_LINE
            }
        )
    }
    val currentPreset = previewPresets[presetIndex]

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "MI BAND 5 PREVIEW & TEST BENCH",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = TextGray,
                letterSpacing = 1.sp
            )
            TextButton(onClick = {
                arrowStyle = when (arrowStyle) {
                    ArrowStyle.ASCII_4_LINE -> ArrowStyle.BOLD_BLOCK
                    ArrowStyle.BOLD_BLOCK -> ArrowStyle.COMPACT_1_LINE
                    ArrowStyle.COMPACT_1_LINE -> ArrowStyle.ASCII_4_LINE
                }
                sharedPrefs.edit()
                    .putBoolean("compact_mode", arrowStyle == ArrowStyle.COMPACT_1_LINE)
                    .putBoolean("bold_block_arrows", arrowStyle == ArrowStyle.BOLD_BLOCK)
                    .apply()
            }) {
                Text(
                    when (arrowStyle) {
                        ArrowStyle.ASCII_4_LINE -> "4-Line ASCII"
                        ArrowStyle.BOLD_BLOCK -> "Bold Block"
                        ArrowStyle.COMPACT_1_LINE -> "1-Line"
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
                WatchDisplaySimulator(navData = currentPreset.data, style = arrowStyle, showRoadName = showRoadName)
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
                        NotificationHelper(context).sendToBand(currentPreset.data, alert = true)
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
fun HeaderSection(isListening: Boolean) {
    Row(modifier = Modifier.fillMaxWidth().padding(top = 24.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column {
            Text("MiBand", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = TextActive)
            Text("NAVIGATOR", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CyanAccent, letterSpacing = 2.sp)
        }
        Surface(color = if(isListening) Color(0xFF10B981).copy(alpha = 0.2f) else Color.Black.copy(alpha = 0.2f), shape = CircleShape) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                Surface(modifier = Modifier.size(8.dp), shape = CircleShape, color = if(isListening) Color(0xFF10B981) else Color.Gray){}
                Spacer(modifier = Modifier.width(8.dp))
                Text(if(isListening) "Active" else "Idle", fontSize = 12.sp, color = if(isListening) Color(0xFF10B981) else Color.Gray, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
fun AppNavigationBar(selectedTab: Int, onTabSelected: (Int) -> Unit) {
    NavigationBar(containerColor = SlateBackground, tonalElevation = 0.dp) {
        NavigationBarItem(
            selected = selectedTab == 0, onClick = { onTabSelected(0) },
            label = { Text("Navigate", fontSize = 10.sp, fontWeight = if (selectedTab == 0) FontWeight.SemiBold else FontWeight.Normal) },
            icon = { Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(18.dp)) },
            colors = NavigationBarItemDefaults.colors(selectedIconColor = CyanAccent, selectedTextColor = CyanAccent, indicatorColor = Color.Transparent, unselectedIconColor = TextGray, unselectedTextColor = TextGray)
        )
        NavigationBarItem(
            selected = selectedTab == 1, onClick = { onTabSelected(1) },
            label = { Text("Setup", fontSize = 10.sp, fontWeight = if (selectedTab == 1) FontWeight.SemiBold else FontWeight.Normal) },
            icon = { Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(18.dp)) },
            colors = NavigationBarItemDefaults.colors(selectedIconColor = CyanAccent, selectedTextColor = CyanAccent, indicatorColor = Color.Transparent, unselectedIconColor = TextGray, unselectedTextColor = TextGray)
        )
        NavigationBarItem(
            selected = selectedTab == 2, onClick = { onTabSelected(2) },
            label = { Text("Settings", fontSize = 10.sp, fontWeight = if (selectedTab == 2) FontWeight.SemiBold else FontWeight.Normal) },
            icon = { Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp)) },
            colors = NavigationBarItemDefaults.colors(selectedIconColor = CyanAccent, selectedTextColor = CyanAccent, indicatorColor = Color.Transparent, unselectedIconColor = TextGray, unselectedTextColor = TextGray)
        )
    }
}
