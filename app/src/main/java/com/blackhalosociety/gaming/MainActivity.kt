package com.blackhalosociety.gaming

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.PowerManager
import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val background = Color(0xFF101012)
private val surface = Color(0xFF1C1C1F)
private val white = Color(0xFFF5F5F5)
private val silver = Color(0xFFBDBDC2)
private val muted = Color(0xFF85858C)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { App(this) }
    }
}

private enum class Page(val title: String, val symbol: String) {
    HOME("Home", "⌂"), GAMES("Games", "▦"), DEVICE("Device", "◉"), PROFILES("Profiles", "◈"), TOOLS("Tools", "⚙"), SETTINGS("Settings", "☷")
}

private data class Game(val name: String, val pkg: String, val isSystem: Boolean)

private data class SessionRecord(val startedAtMillis: Long, val durationSeconds: Long)

private enum class LibraryFilter(val label: String) {
    ALL("All apps"), DOWNLOADED("Downloaded"), SYSTEM("System"), FAVOURITES("Favourites")
}

private enum class LibrarySort(val label: String) {
    NAME_ASC("Name A–Z"), NAME_DESC("Name Z–A"), RECENT("Recently launched")
}

private enum class GamingProfile(
    val title: String,
    val description: String,
    val detail: String
) {
    BALANCED(
        "Balanced",
        "A general-purpose preference for everyday play.",
        "Keeps the experience balanced. It does not change CPU or GPU behaviour."
    ),
    BATTERY(
        "Battery-conscious",
        "A preference for being mindful of battery use.",
        "Use this as a reminder to consider battery use during longer sessions. It does not apply system power limits."
    ),
    IMMERSIVE(
        "Immersive",
        "A preference focused on an uninterrupted, immersive session.",
        "A descriptive preference only. It does not change display, audio, network or performance settings."
    )
}

private const val PREFS_NAME = "black_halo_gaming"
private const val KEY_PROFILE = "selected_profile"
private const val KEY_FAVOURITES = "favourite_packages"
private const val KEY_RECENTS = "recent_packages"
private const val KEY_SESSION_START = "session_started_at"
private const val KEY_LAST_SESSION = "last_session_seconds"
private const val KEY_SESSION_HISTORY = "session_history"
private const val KEY_SESSION_RECORDS = "session_records"
private const val MAX_SESSION_RECORDS = 20
private const val KEY_SHOW_DEVICE_SNAPSHOT = "show_device_snapshot"
private const val KEY_COMPACT_DASHBOARD = "compact_dashboard"
private const val KEY_GAME_PROFILES = "game_profiles"
private const val KEY_LIBRARY_SORT = "library_sort"
private const val MAX_RECENTS = 8

@Composable
private fun App(context: ComponentActivity) {
    val preferences = remember(context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    var page by remember { mutableStateOf(Page.HOME) }
    var librarySort by remember {
        mutableStateOf(
            runCatching {
                LibrarySort.valueOf(preferences.getString(KEY_LIBRARY_SORT, LibrarySort.NAME_ASC.name) ?: LibrarySort.NAME_ASC.name)
            }.getOrDefault(LibrarySort.NAME_ASC)
        )
    }
    var installedApps by remember { mutableStateOf<List<Game>?>(null) }
    var appLoadError by remember { mutableStateOf<String?>(null) }
    var appLoadAttempt by remember { mutableIntStateOf(0) }
    var selectedProfile by remember {
        mutableStateOf(
            runCatching {
                GamingProfile.valueOf(
                    preferences.getString(KEY_PROFILE, GamingProfile.BALANCED.name)
                        ?: GamingProfile.BALANCED.name
                )
            }.getOrDefault(GamingProfile.BALANCED)
        )
    }
    var favourites by remember {
        mutableStateOf(preferences.getStringSet(KEY_FAVOURITES, emptySet())?.toSet() ?: emptySet())
    }
    var recentPackages by remember {
        mutableStateOf(
            preferences.getString(KEY_RECENTS, "")
                .orEmpty()
                .split("|")
                .filter { it.isNotBlank() }
                .take(MAX_RECENTS)
        )
    }
    var sessionStartedAt by remember { mutableLongStateOf(preferences.getLong(KEY_SESSION_START, 0L)) }
    var lastSessionSeconds by remember { mutableLongStateOf(preferences.getLong(KEY_LAST_SESSION, 0L)) }
    var sessionHistory by remember {
        mutableStateOf(
            preferences.getString(KEY_SESSION_RECORDS, null)?.split(",")?.mapNotNull { entry ->
                val parts = entry.split(":", limit = 2)
                if (parts.size != 2) null else {
                    val startedAt = parts[0].toLongOrNull()
                    val duration = parts[1].toLongOrNull()
                    if (startedAt == null || duration == null || duration < 0L) null
                    else SessionRecord(startedAt, duration)
                }
            }?.take(MAX_SESSION_RECORDS) ?: preferences.getString(KEY_SESSION_HISTORY, "").orEmpty()
                .split(",").mapNotNull { it.toLongOrNull()?.takeIf { duration -> duration >= 0L } }
                .take(5).map { SessionRecord(0L, it) }
        )
    }
    var sessionNow by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showDeviceSnapshot by remember { mutableStateOf(preferences.getBoolean(KEY_SHOW_DEVICE_SNAPSHOT, true)) }
    var compactDashboard by remember { mutableStateOf(preferences.getBoolean(KEY_COMPACT_DASHBOARD, false)) }
    var gameProfiles by remember {
        mutableStateOf(
            preferences.getStringSet(KEY_GAME_PROFILES, emptySet()).orEmpty().mapNotNull { entry ->
                val parts = entry.split("=", limit = 2)
                if (parts.size != 2) null else runCatching { parts[0] to GamingProfile.valueOf(parts[1]) }.getOrNull()
            }.toMap()
        )
    }

    LaunchedEffect(librarySort) {
        preferences.edit().putString(KEY_LIBRARY_SORT, librarySort.name).apply()
    }
    LaunchedEffect(showDeviceSnapshot) {
        preferences.edit().putBoolean(KEY_SHOW_DEVICE_SNAPSHOT, showDeviceSnapshot).apply()
    }
    LaunchedEffect(compactDashboard) {
        preferences.edit().putBoolean(KEY_COMPACT_DASHBOARD, compactDashboard).apply()
    }
    LaunchedEffect(gameProfiles) {
        preferences.edit().putStringSet(KEY_GAME_PROFILES, gameProfiles.map { (pkg, profile) -> "$pkg=${profile.name}" }.toSet()).apply()
    }

    LaunchedEffect(sessionStartedAt) {
        while (sessionStartedAt > 0L) {
            sessionNow = System.currentTimeMillis()
            delay(1000L)
        }
    }

    LaunchedEffect(context, appLoadAttempt) {
        appLoadError = null
        try {
            installedApps = withContext(Dispatchers.IO) {
                val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                context.packageManager
                    .queryIntentActivities(launcher, PackageManager.MATCH_ALL)
                    .map {
                        Game(
                            it.loadLabel(context.packageManager).toString(),
                            it.activityInfo.packageName,
                            (it.activityInfo.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0
                        )
                    }
                    .distinctBy { it.pkg }
                    .filter { it.pkg != context.packageName }
                    .sortedBy { it.name.lowercase() }
            }
        } catch (_: Exception) {
            installedApps = emptyList()
            appLoadError = "The app library could not be loaded. Check Android app visibility and try again."
        }
    }

    LaunchedEffect(selectedProfile) {
        preferences.edit().putString(KEY_PROFILE, selectedProfile.name).apply()
    }
    LaunchedEffect(favourites) {
        preferences.edit().putStringSet(KEY_FAVOURITES, favourites.toSet()).apply()
    }
    LaunchedEffect(recentPackages) {
        preferences.edit().putString(KEY_RECENTS, recentPackages.joinToString("|")).apply()
    }
    LaunchedEffect(sessionStartedAt) {
        preferences.edit().putLong(KEY_SESSION_START, sessionStartedAt).apply()
    }
    LaunchedEffect(lastSessionSeconds) {
        preferences.edit().putLong(KEY_LAST_SESSION, lastSessionSeconds).apply()
    }

    LaunchedEffect(sessionHistory) {
        preferences.edit().putString(
            KEY_SESSION_RECORDS,
            sessionHistory.joinToString(",") { "${it.startedAtMillis}:${it.durationSeconds}" }
        ).apply()
    }

    val launchApp: (Game) -> Unit = { game ->
        val launchIntent = runCatching { context.packageManager.getLaunchIntentForPackage(game.pkg) }.getOrNull()
        if (launchIntent != null) {
            runCatching { context.startActivity(launchIntent) }
                .onSuccess {
                    recentPackages = (listOf(game.pkg) + recentPackages.filterNot { it == game.pkg })
                        .take(MAX_RECENTS)
                }
        }
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = white,
            secondary = silver,
            background = background,
            surface = surface,
            onPrimary = background,
            onBackground = white,
            onSurface = white,
            surfaceVariant = Color(0xFF29292D),
            onSurfaceVariant = silver
        )
    ) {
        Scaffold(
            containerColor = background,
            bottomBar = {
                NavigationBar(containerColor = surface, contentColor = white) {
                    Page.values().forEach { destination ->
                        NavigationBarItem(
                            selected = page == destination,
                            onClick = { page = destination },
                            icon = { Text(destination.symbol, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                            label = { Text(destination.title, fontSize = 10.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = background,
                                selectedTextColor = white,
                                indicatorColor = silver,
                                unselectedIconColor = muted,
                                unselectedTextColor = muted
                            )
                        )
                    }
                }
            }
        ) { padding ->
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.eclipse_mark),
                        contentDescription = "Black Halo Society eclipse emblem",
                        modifier = Modifier.size(48.dp)
                    )
                    Column {
                        Text(
                            "BLACK HALO SOCIETY",
                            color = silver,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.5.sp
                        )
                        Text(
                            "GAMING",
                            color = white,
                            fontSize = 27.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 2.sp
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))

                when (page) {
                    Page.HOME -> Home(
                        context = context,
                        apps = installedApps.orEmpty(),
                        recentPackages = recentPackages,
                        sessionStartedAt = sessionStartedAt,
                        sessionNow = sessionNow,
                        lastSessionSeconds = lastSessionSeconds,
                        sessionHistory = sessionHistory,
                        onStartSession = { sessionStartedAt = System.currentTimeMillis() },
                        onStopSession = {
                            lastSessionSeconds = ((System.currentTimeMillis() - sessionStartedAt).coerceAtLeast(0L) / 1000L)
                            sessionHistory = (
                                listOf(SessionRecord(sessionStartedAt, lastSessionSeconds)) + sessionHistory
                            ).take(MAX_SESSION_RECORDS)
                            sessionStartedAt = 0L
                        },
                        onOpenLibrary = { page = Page.GAMES },
                        onLaunch = launchApp,
                        showDeviceSnapshot = showDeviceSnapshot,
                        compactDashboard = compactDashboard
                    )
                    Page.GAMES -> Games(
                        apps = installedApps,
                        loadError = appLoadError,
                        onRetryLoad = { appLoadAttempt++ },
                        favourites = favourites,
                        gameProfiles = gameProfiles,
                        onProfileChange = { pkg, profile -> gameProfiles = gameProfiles + (pkg to profile) },
                        recentPackages = recentPackages,
                        librarySort = librarySort,
                        onSortChange = { librarySort = it },
                        onToggleFavourite = { pkg ->
                            favourites = if (pkg in favourites) favourites - pkg else favourites + pkg
                        },
                        onLaunch = launchApp,
                        onAppInfo = { pkg ->
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        android.net.Uri.parse("package:$pkg")
                                    )
                                )
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    Page.DEVICE -> Device(context)
                    Page.PROFILES -> Profiles(selectedProfile) { selectedProfile = it }
                    Page.TOOLS -> Tools(context)
                    Page.SETTINGS -> AppSettings(
                        showDeviceSnapshot = showDeviceSnapshot,
                        compactDashboard = compactDashboard,
                        onShowDeviceSnapshotChange = { showDeviceSnapshot = it },
                        onCompactDashboardChange = { compactDashboard = it }
                    )
                }
            }
        }
    }
}

@Composable
private fun Block(content: @Composable ColumnScope.() -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = surface)
    ) {
        Column(Modifier.padding(16.dp), content = content)
    }
}

@Composable
private fun Home(
    context: Context,
    apps: List<Game>,
    recentPackages: List<String>,
    sessionStartedAt: Long,
    sessionNow: Long,
    lastSessionSeconds: Long,
    sessionHistory: List<SessionRecord>,
    onStartSession: () -> Unit,
    onStopSession: () -> Unit,
    onOpenLibrary: () -> Unit,
    onLaunch: (Game) -> Unit,
    showDeviceSnapshot: Boolean,
    compactDashboard: Boolean
) {
    val appByPackage = remember(apps) { apps.associateBy { it.pkg } }
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(if (compactDashboard) 7.dp else 12.dp)
    ) {
        Block {
            Text(
                "YOUR ARENA. YOUR RULES.",
                color = white,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold
            )
            Text("Different Minds. One Vision.", color = silver)
        }
        if (showDeviceSnapshot) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Card(Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = surface)) {
                    Column(Modifier.padding(14.dp)) {
                        Text("BATTERY", color = muted, fontSize = 11.sp)
                        Text(battery(context), color = white, fontSize = 22.sp)
                    }
                }
                Card(Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = surface)) {
                    Column(Modifier.padding(14.dp)) {
                        Text("TOTAL MEMORY", color = muted, fontSize = 11.sp)
                        Text(memory(context), color = white, fontSize = 18.sp)
                    }
                }
            }
        }
        Block {
            Text("LIBRARY SNAPSHOT", color = white, fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("LAUNCHABLE APPS", color = muted, fontSize = 9.sp)
                    Text(apps.size.toString(), color = white, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                }
                Column {
                    Text("FAVOURITES", color = muted, fontSize = 9.sp)
                    Text("Open Games to manage", color = silver, fontSize = 12.sp)
                }
            }
        }
        Block {
            Text("SESSION CENTER", color = white, fontWeight = FontWeight.Bold)
            val elapsed = if (sessionStartedAt > 0L) ((sessionNow - sessionStartedAt).coerceAtLeast(0L) / 1000L) else 0L
            Text(if (sessionStartedAt > 0L) "SESSION ACTIVE" else "READY WHEN YOU ARE", color = silver, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text(if (sessionStartedAt > 0L) formatDuration(elapsed) else "Last session: ${formatDuration(lastSessionSeconds)}", color = white, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(if (sessionStartedAt > 0L) "Timer continues if you leave this screen or close the app." else "Track your play time locally on this device.", color = muted, fontSize = 11.sp)
            if (sessionHistory.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text("RECENT SESSIONS", color = muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                sessionHistory.take(5).forEachIndexed { index, record ->
                    val dateLabel = if (record.startedAtMillis > 0L) {
                        SimpleDateFormat("dd MMM yyyy • HH:mm", Locale.getDefault()).format(Date(record.startedAtMillis))
                    } else {
                        "Earlier session"
                    }
                    Text(
                        "${index + 1}. $dateLabel  —  ${formatDuration(record.durationSeconds)}",
                        color = silver,
                        fontSize = 12.sp
                    )
                }
                Spacer(Modifier.height(10.dp))
                val recordedTotal = sessionHistory.sumOf { it.durationSeconds }
                val recordedAverage = recordedTotal / sessionHistory.size
                val recordedLongest = sessionHistory.maxOfOrNull { it.durationSeconds } ?: 0L
                Text("SESSION INSIGHTS • LAST ${sessionHistory.size}", color = muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("TOTAL", color = muted, fontSize = 9.sp)
                        Text(formatDuration(recordedTotal), color = white, fontWeight = FontWeight.Bold)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("AVERAGE", color = muted, fontSize = 9.sp)
                        Text(formatDuration(recordedAverage), color = white, fontWeight = FontWeight.Bold)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("LONGEST", color = muted, fontSize = 9.sp)
                        Text(formatDuration(recordedLongest), color = white, fontWeight = FontWeight.Bold)
                    }
                }
                Text("Based on up to 20 recent completed manual sessions saved on this device. Older entries are retained during the upgrade; their original dates were not recorded.", color = muted, fontSize = 10.sp)
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = if (sessionStartedAt > 0L) onStopSession else onStartSession,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF303034), contentColor = white)
            ) {
                Text(if (sessionStartedAt > 0L) "END SESSION" else "START SESSION")
            }
        }
        Block {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("RECENTLY LAUNCHED", color = white, fontWeight = FontWeight.Bold)
                Text(
                    "VIEW ALL",
                    color = silver,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(onClick = onOpenLibrary)
                )
            }
            val recentApps = recentPackages.mapNotNull { appByPackage[it] }
            if (recentApps.isEmpty()) {
                Text("Your recently opened apps will appear here.", color = muted, fontSize = 12.sp)
            } else {
                recentApps.take(4).forEach { game ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onLaunch(game) }
                            .padding(vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(game.name, color = white, modifier = Modifier.weight(1f))
                        Text("OPEN", color = silver, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        Block {
            Text("BLACK HALO GAMING v1.4", color = white, fontWeight = FontWeight.Bold)
            Text("A Black Halo Society production.", color = silver)
            Text(
                "System-level performance controls remain managed by ColorOS. Black Halo Gaming does not modify privileged settings.",
                color = muted,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun Games(
    apps: List<Game>?,
    loadError: String?,
    onRetryLoad: () -> Unit,
    favourites: Set<String>,
    gameProfiles: Map<String, GamingProfile>,
    onProfileChange: (String, GamingProfile) -> Unit,
    recentPackages: List<String>,
    librarySort: LibrarySort,
    onSortChange: (LibrarySort) -> Unit,
    onToggleFavourite: (String) -> Unit,
    onLaunch: (Game) -> Unit,
    onAppInfo: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var search by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(LibraryFilter.ALL) }
    var recentFirst by remember { mutableStateOf(false) }

    val visibleApps = remember(apps, favourites, recentPackages, search, selectedFilter, recentFirst) {
        apps.orEmpty()
            .filter {
                when (selectedFilter) {
                    LibraryFilter.ALL -> true
                    LibraryFilter.DOWNLOADED -> !it.isSystem
                    LibraryFilter.SYSTEM -> it.isSystem
                    LibraryFilter.FAVOURITES -> it.pkg in favourites
                }
            }
            .filter {
                search.isBlank() ||
                    it.name.contains(search.trim(), ignoreCase = true) ||
                    it.pkg.contains(search.trim(), ignoreCase = true)
            }
            .let { filtered ->
                when (librarySort) {
                    LibrarySort.NAME_ASC -> filtered.sortedWith(
                        compareByDescending<Game> { it.pkg in favourites }.thenBy { it.name.lowercase() }
                    )
                    LibrarySort.NAME_DESC -> filtered.sortedWith(
                        compareByDescending<Game> { it.pkg in favourites }.thenByDescending { it.name.lowercase() }
                    )
                    LibrarySort.RECENT -> filtered.sortedWith(
                        compareByDescending<Game> { it.pkg in favourites }.thenBy { game ->
                            recentPackages.indexOf(game.pkg).let { if (it < 0) Int.MAX_VALUE else it }
                        }.thenBy { it.name.lowercase() }
                    )
                }
            }
    }

    Column(modifier.fillMaxWidth()) {
        Text("APP LIBRARY", color = white, fontWeight = FontWeight.Bold)
        Text(
            "Organise launchable apps on this device. Tap a profile label on any app to cycle its saved preference. Some entries may not be games.",
            color = muted,
            fontSize = 11.sp
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Search apps") },
            placeholder = { Text("App name or package") },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = white,
                unfocusedTextColor = white,
                focusedBorderColor = silver,
                unfocusedBorderColor = muted,
                focusedLabelColor = silver,
                unfocusedLabelColor = muted,
                cursorColor = white
            )
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LibraryFilter.values().forEach { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter },
                    label = { Text(filter.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF303034),
                        selectedLabelColor = white,
                        labelColor = silver
                    )
                )
            }
            LibrarySort.values().forEach { sort ->
                FilterChip(
                    selected = librarySort == sort,
                    onClick = { onSortChange(sort) },
                    label = { Text(sort.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF303034),
                        selectedLabelColor = white,
                        labelColor = silver
                    )
                )
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                if (apps == null) "Loading…" else "${visibleApps.size} shown • ${apps.size} total",
                color = muted,
                fontSize = 11.sp
            )
        }
        when {
            apps == null -> {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = silver)
                }
            }
            loadError != null -> {
                Column(
                    Modifier.fillMaxWidth().weight(1f).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("LIBRARY UNAVAILABLE", color = white, fontWeight = FontWeight.Bold)
                    Text(loadError, color = muted, fontSize = 12.sp)
                    OutlinedButton(onClick = onRetryLoad) {
                        Text("RETRY", color = silver)
                    }
                }
            }
            visibleApps.isEmpty() -> {
                Box(
                    Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        when {
                            selectedFilter == LibraryFilter.FAVOURITES ->
                                "No favourites yet. Tap the star beside an app to pin it."
                            selectedFilter == LibraryFilter.DOWNLOADED ->
                                "No downloaded apps match this search."
                            selectedFilter == LibraryFilter.SYSTEM ->
                                "No system apps match this search."
                            else -> "No apps match this search."
                        },
                        color = muted
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    items(visibleApps, key = { it.pkg }) { app ->
                        Card(
                            Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = surface)
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    Modifier
                                        .weight(1f)
                                        .clickable { onLaunch(app) }
                                        .padding(vertical = 4.dp)
                                ) {
                                    Text(app.name, color = white, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        if (app.isSystem) "SYSTEM APP • ${app.pkg}" else app.pkg,
                                        color = muted,
                                        fontSize = 10.sp
                                    )
                                }
                                TextButton(onClick = { onToggleFavourite(app.pkg) }) {
                                    Text(
                                        if (app.pkg in favourites) "★" else "☆",
                                        color = silver,
                                        fontSize = 22.sp
                                    )
                                }
                                TextButton(onClick = {
                                    val current = gameProfiles[app.pkg] ?: GamingProfile.BALANCED
                                    val next = GamingProfile.values()[(GamingProfile.values().indexOf(current) + 1) % GamingProfile.values().size]
                                    onProfileChange(app.pkg, next)
                                }) {
                                    Text((gameProfiles[app.pkg] ?: GamingProfile.BALANCED).title.uppercase(), color = silver, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }
                                TextButton(onClick = { onAppInfo(app.pkg) }) {
                                    Text("INFO", color = muted, fontWeight = FontWeight.Bold)
                                }
                                TextButton(onClick = { onLaunch(app) }) {
                                    Text("OPEN", color = silver, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
@Composable
private fun Device(context: Context) {
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("DEVICE PROFILE", color = white, fontWeight = FontWeight.Bold)
        Block {
            Info("Model", android.os.Build.MODEL ?: "Unavailable")
            Info("Processor", "Snapdragon 680 (device profile)")
            Info("Graphics", "Adreno 610 (device profile)")
            Info("Android", android.os.Build.VERSION.RELEASE ?: "Unavailable")
            Info("Available processors", Runtime.getRuntime().availableProcessors().toString())
            Info("Battery", battery(context))
            Info("Battery temperature", batteryTemperature(context))
            Info("Thermal status", thermalStatus(context))
            Info("Total memory", memory(context))
            Info("Available memory", availableMemory(context))
        }
        Text(
            "Processor count is the number available to this app process, not CPU usage or clock speed. Thermal status is Android's public device status when supported. FPS and GPU load are not exposed to this ordinary app.",
            color = muted,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun Info(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = muted)
        Text(value, color = white)
    }
}

@Composable
private fun Profiles(selected: GamingProfile, onSelect: (GamingProfile) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("GAMING PREFERENCES", color = white, fontWeight = FontWeight.Bold)
        Text(
            "Choose the preference that describes your session. These are in-app presets only.",
            color = muted,
            fontSize = 11.sp
        )
        GamingProfile.values().forEach { profile ->
            Card(
                Modifier.fillMaxWidth().clickable { onSelect(profile) },
                colors = CardDefaults.cardColors(
                    containerColor = if (selected == profile) Color(0xFF303034) else surface
                ),
                border = if (selected == profile) BorderStroke(1.dp, silver) else null
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(profile.title, color = white, fontWeight = FontWeight.Bold)
                        Text(
                            if (selected == profile) "SELECTED" else "SELECT",
                            color = silver,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(5.dp))
                    Text(profile.description, color = silver, fontSize = 12.sp)
                    if (selected == profile) {
                        Spacer(Modifier.height(8.dp))
                        Text(profile.detail, color = muted, fontSize = 11.sp)
                    }
                }
            }
        }
        Text(
            "Per-game profile labels are saved preferences only. They do not automatically change Android settings, tune CPU/GPU clocks, or control ColorOS Trinity Engine.",
            color = muted,
            fontSize = 11.sp
        )
    }
}

private fun battery(context: Context): String {
    val manager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
    val level = manager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    return if (level in 0..100) "$level%" else "Unavailable"
}

private fun availableMemory(context: Context): String {
    val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val info = ActivityManager.MemoryInfo()
    manager.getMemoryInfo(info)
    return String.format("%.1f GB", info.availMem / (1024.0 * 1024.0 * 1024.0))
}

private fun batteryTemperature(context: Context): String {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val tenthsC = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
    return if (tenthsC >= 0) String.format("%.1f °C", tenthsC / 10.0) else "Unavailable"
}

private fun thermalStatus(context: Context): String {
    if (android.os.Build.VERSION.SDK_INT < 29) return "Not supported by Android version"
    val manager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    return when (manager.currentThermalStatus) {
        PowerManager.THERMAL_STATUS_NONE -> "Normal"
        PowerManager.THERMAL_STATUS_LIGHT -> "Light"
        PowerManager.THERMAL_STATUS_MODERATE -> "Moderate"
        PowerManager.THERMAL_STATUS_SEVERE -> "Severe"
        PowerManager.THERMAL_STATUS_CRITICAL -> "Critical"
        PowerManager.THERMAL_STATUS_EMERGENCY -> "Emergency"
        PowerManager.THERMAL_STATUS_SHUTDOWN -> "Shutdown"
        else -> "Unknown"
    }
}

private fun formatDuration(seconds: Long): String {
    val hours = seconds / 3600L
    val minutes = (seconds % 3600L) / 60L
    val remaining = seconds % 60L
    return if (hours > 0L) String.format("%02d:%02d:%02d", hours, minutes, remaining)
    else String.format("%02d:%02d", minutes, remaining)
}

private fun memory(context: Context): String {
    val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val info = ActivityManager.MemoryInfo()
    manager.getMemoryInfo(info)
    return String.format("%.1f GB", info.totalMem / (1024.0 * 1024.0 * 1024.0))
}


@Composable
private fun Tools(context: Context) {
    val activity = context as? ComponentActivity
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("GAMING TOOLKIT", color = white, fontWeight = FontWeight.Bold)
        Text(
            "Shortcuts open Android settings. Review each setting before changing it.",
            color = muted,
            fontSize = 12.sp
        )
        Block {
            Text("SYSTEM SHORTCUTS", color = white, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            ToolShortcut("Battery & power settings", Intent(android.provider.Settings.ACTION_BATTERY_SAVER_SETTINGS))
            ToolShortcut("Display settings", Intent(android.provider.Settings.ACTION_DISPLAY_SETTINGS))
            ToolShortcut("Sound settings", Intent(android.provider.Settings.ACTION_SOUND_SETTINGS))
            ToolShortcut(
                "Black Halo Gaming app settings",
                Intent(
                    android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    android.net.Uri.parse("package:${context.packageName}")
                )
            )
        }
        Block {
            Text("SESSION CHECKLIST", color = white, fontWeight = FontWeight.Bold)
            Text("• Close downloads or streams you do not need.", color = silver)
            Text("• Keep the phone cool and avoid covering its vents or back.", color = silver)
            Text("• Check battery and storage before a long session.", color = silver)
            Text("• Use the phone's built-in Game Space / Game Assistant where available.", color = silver)
        }
        Block {
            Text("HARDWARE ACCESS", color = white, fontWeight = FontWeight.Bold)
            Text(
                "Android does not grant ordinary apps permission to control CPU/GPU clocks, voltage, another game's private resource usage, or OPPO Trinity Engine internals. This toolkit uses public Android settings only; it does not claim to overclock or force performance modes.",
                color = muted,
                fontSize = 12.sp
            )
        }
    }
}


@Composable
private fun AppSettings(
    showDeviceSnapshot: Boolean,
    compactDashboard: Boolean,
    onShowDeviceSnapshotChange: (Boolean) -> Unit,
    onCompactDashboardChange: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("APP PREFERENCES", color = white, fontWeight = FontWeight.Bold)
        Text("Personalise the Black Halo Gaming dashboard. Your choices are saved locally on this device.", color = muted, fontSize = 12.sp)
        Block {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text("Device snapshot", color = white, fontWeight = FontWeight.SemiBold)
                    Text("Show battery and total memory on Home.", color = muted, fontSize = 11.sp)
                }
                Switch(checked = showDeviceSnapshot, onCheckedChange = onShowDeviceSnapshotChange)
            }
            HorizontalDivider(color = Color(0xFF39393D))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text("Compact dashboard", color = white, fontWeight = FontWeight.SemiBold)
                    Text("Reduce spacing between Home sections.", color = muted, fontSize = 11.sp)
                }
                Switch(checked = compactDashboard, onCheckedChange = onCompactDashboardChange)
            }
        }
        Block {
            Text("ABOUT", color = white, fontWeight = FontWeight.Bold)
            Info("Application", "Black Halo Gaming")
            Info("Version", "1.4.0")
            Info("Publisher", "Black Halo Society")
            Text("Different Minds. One Vision.", color = silver, fontSize = 12.sp)
        }
        Text("These preferences change the app interface only. They do not alter Android, ColorOS, or device performance settings.", color = muted, fontSize = 11.sp)
    }
}

@Composable
private fun ToolShortcut(label: String, intent: Intent) {
    val context = androidx.compose.ui.platform.LocalContext.current
    TextButton(
        onClick = {
            runCatching { context.startActivity(intent) }
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(label, color = silver)
    }
}
