package com.noorquran.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.noorquran.app.ui.AdhkarChapterScreen
import com.noorquran.app.ui.AdhkarScreen
import com.noorquran.app.ui.AmiriQuranFamily
import com.noorquran.app.ui.AppViewModel
import com.noorquran.app.ui.AudioScreen
import com.noorquran.app.ui.AyahDetailScreen
import com.noorquran.app.ui.BookmarksScreen
import com.noorquran.app.ui.DownloadsScreen
import com.noorquran.app.ui.Emerald
import com.noorquran.app.ui.EmeraldLight
import com.noorquran.app.ui.GoldSoft
import com.noorquran.app.ui.HijriScreen
import com.noorquran.app.ui.HomeScreen
import com.noorquran.app.ui.IndexScreen
import com.noorquran.app.ui.Ivory
import com.noorquran.app.ui.KhatmahScreen
import com.noorquran.app.ui.LibraryScreen
import com.noorquran.app.ui.LicensesScreen
import com.noorquran.app.ui.MemorizationScreen
import com.noorquran.app.ui.MoreScreen
import com.noorquran.app.ui.NoorQuranTheme
import com.noorquran.app.ui.PrayerScreen
import com.noorquran.app.ui.SupportScreen
import com.noorquran.app.ui.PlayerScreen
import com.noorquran.app.ui.ReciterScreen
import com.noorquran.app.ui.Screen
import com.noorquran.app.ui.SearchScreen
import com.noorquran.app.ui.SettingsScreen
import com.noorquran.app.ui.SurahReaderScreen
import com.noorquran.app.ui.TasbihScreen
import com.noorquran.app.ui.arabicDigits
import com.noorquran.app.ui.mushaf.MushafScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false
        setContent {
            val vm: AppViewModel = viewModel()
            val settings by vm.settings.collectAsState()
            val dark = when (settings["theme"]) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }
            LaunchedEffect(dark) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
            NoorQuranTheme(darkTheme = dark) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        AppRoot(vm)
                    }
                }
            }
        }
    }
}

private data class TabDef(val label: String, val icon: ImageVector, val screen: Screen)

// Keep the primary navigation to five destinations on narrow phones.
// Audio remains available from the home screen, reciter library and mini-player.
private val TABS = listOf(
    TabDef("ورد اليوم", Icons.Filled.MenuBook, Screen.Home),
    TabDef("الأذكار", Icons.Filled.WbSunny, Screen.Adhkar),
    TabDef("الصلاة", Icons.Filled.Mosque, Screen.Prayer),
    TabDef("الفهرس", Icons.Filled.List, Screen.Index),
    TabDef("المزيد", Icons.Filled.MoreHoriz, Screen.More)
)

@Composable
fun AppRoot(vm: AppViewModel) {
    val stack by vm.stack.collectAsState()
    val ready by vm.ready.collectAsState()
    val toast by vm.toast.collectAsState()
    val player by vm.player.collectAsState()
    val miniPlayerVisible by vm.miniPlayerVisible.collectAsState()
    val context = LocalContext.current
    val screen = stack.last()

    LaunchedEffect(Unit) { vm.connectPlayer() }
    LaunchedEffect(toast) {
        toast?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            vm.clearToast()
        }
    }
    BackHandler(enabled = stack.size > 1) { vm.back() }

    if (!ready) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Emerald, EmeraldLight))),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "رَتِّل", color = GoldSoft, fontFamily = AmiriQuranFamily,
                    fontWeight = FontWeight.Bold, fontSize = 52.sp
                )
                Text("RATTIL", color = Ivory.copy(alpha = 0.85f), fontSize = 14.sp)
                Spacer(Modifier.size(24.dp))
                CircularProgressIndicator(color = GoldSoft)
            }
        }
        return
    }

    val isTabRoot = TABS.any { it.screen == screen }
    val isMushaf = screen is Screen.Mushaf
    val showMiniPlayer = player.hasItem && miniPlayerVisible && !isMushaf && screen !is Screen.Player

    Scaffold(
        bottomBar = {
            Column {
                if (showMiniPlayer) MiniPlayerBar(vm)
                if (isTabRoot) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp,
                    ) {
                        for (tab in TABS) {
                            NavigationBarItem(
                                selected = screen == tab.screen,
                                onClick = { vm.selectTab(tab.screen) },
                                icon = {
                                    Icon(
                                        tab.icon, contentDescription = tab.label,
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        tab.label,
                                        fontSize = 11.sp,
                                        lineHeight = 13.sp,
                                        fontWeight = if (screen == tab.screen) FontWeight.SemiBold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Emerald,
                                    selectedTextColor = Emerald,
                                    indicatorColor = GoldSoft.copy(alpha = 0.55f),
                                    unselectedIconColor =
                                        MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor =
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(if (isMushaf) androidx.compose.foundation.layout.PaddingValues(0.dp) else padding)
        ) {
            when (val s = screen) {
                Screen.Home -> HomeScreen(vm)
                Screen.Index -> IndexScreen(vm)
                is Screen.Mushaf -> MushafScreen(vm, s.page, s.surah, s.ayah)
                is Screen.SurahReader -> SurahReaderScreen(vm, s.surah, s.ayah)
                is Screen.AyahDetail -> AyahDetailScreen(vm, s.surah, s.ayah)
                Screen.Search -> SearchScreen(vm)
                Screen.Bookmarks -> BookmarksScreen(vm)
                Screen.Memorization -> MemorizationScreen(vm)
                Screen.Khatmah -> KhatmahScreen(vm)
                Screen.Adhkar -> AdhkarScreen(vm)
                is Screen.AdhkarChapter -> AdhkarChapterScreen(vm, s.chapter)
                Screen.Tasbih -> TasbihScreen(vm)
                Screen.Hijri -> HijriScreen(vm)
                Screen.Audio -> AudioScreen(vm)
                is Screen.ReciterDetail -> ReciterScreen(vm, s.code)
                Screen.Player -> PlayerScreen(vm)
                Screen.Downloads -> DownloadsScreen(vm)
                Screen.Library -> LibraryScreen(vm)
                Screen.More -> MoreScreen(vm)
                Screen.Prayer -> PrayerScreen(vm)
                Screen.Support -> SupportScreen(vm)
                Screen.Settings -> SettingsScreen(vm)
                Screen.Licenses -> LicensesScreen(vm)
            }
        }
    }
}

@Composable
private fun MiniPlayerBar(vm: AppViewModel) {
    val player by vm.player.collectAsState()
    val surahName = vm.surahs.firstOrNull { it.number == player.surah }?.nameAr ?: ""
    Column(
        Modifier
            .fillMaxWidth()
            .background(Brush.horizontalGradient(listOf(Emerald, EmeraldLight)))
            .clickable { vm.navigate(Screen.Player) }
    ) {
        if (player.durationMs > 0) {
            LinearProgressIndicator(
                progress = {
                    (player.positionMs.toFloat() / player.durationMs).coerceIn(0f, 1f)
                },
                modifier = Modifier.fillMaxWidth(),
                color = GoldSoft,
                trackColor = Ivory.copy(alpha = 0.25f)
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.Headphones, contentDescription = null,
                tint = GoldSoft, modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    when {
                        player.ayah >= 1 ->
                            "سورة $surahName — الآية ${arabicDigits(player.ayah)}"
                        player.source == "imported" -> "سورة $surahName"
                        else -> "سورة $surahName — البسملة"
                    },
                    color = Ivory, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                    maxLines = 1
                )
                Text(
                    when {
                        player.buffering -> "جارٍ التحميل…"
                        player.source == "mp3q" -> player.reciterName
                        else -> player.packageName
                    },
                    color = Ivory.copy(alpha = 0.8f), fontSize = 12.sp, maxLines = 1
                )
            }
            IconButton(onClick = { vm.previousTrack() }) {
                Icon(
                    Icons.Filled.SkipPrevious, contentDescription = "السابق", tint = Ivory
                )
            }
            IconButton(onClick = { vm.togglePlayPause() }) {
                Icon(
                    if (player.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (player.isPlaying) "إيقاف مؤقت" else "تشغيل",
                    tint = GoldSoft
                )
            }
            IconButton(onClick = { vm.nextTrack() }) {
                Icon(Icons.Filled.SkipNext, contentDescription = "التالي", tint = Ivory)
            }
            IconButton(
                onClick = { vm.dismissMiniPlayer() },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(Icons.Filled.Close, contentDescription = "إخفاء شريط التشغيل", tint = Ivory)
            }
        }
    }
}
