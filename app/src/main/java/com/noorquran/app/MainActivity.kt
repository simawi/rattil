package com.noorquran.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.viewmodel.compose.viewModel
import com.noorquran.app.ui.AdhkarChapterScreen
import com.noorquran.app.ui.AdhkarScreen
import com.noorquran.app.ui.AppViewModel
import com.noorquran.app.ui.AudioScreen
import com.noorquran.app.ui.AyahDetailScreen
import com.noorquran.app.ui.BookmarksScreen
import com.noorquran.app.ui.HijriScreen
import com.noorquran.app.ui.HomeScreen
import com.noorquran.app.ui.IndexScreen
import com.noorquran.app.ui.KhatmahScreen
import com.noorquran.app.ui.LicensesScreen
import com.noorquran.app.ui.MemorizationScreen
import com.noorquran.app.ui.MushafScreen
import com.noorquran.app.ui.NoorQuranTheme
import com.noorquran.app.ui.Screen
import com.noorquran.app.ui.SearchScreen
import com.noorquran.app.ui.SettingsScreen
import com.noorquran.app.ui.SurahReaderScreen
import com.noorquran.app.ui.TasbihScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val vm: AppViewModel = viewModel()
            val settings by vm.settings.collectAsState()
            val dark = when (settings["theme"]) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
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

@Composable
fun AppRoot(vm: AppViewModel) {
    val stack by vm.stack.collectAsState()
    val screen = stack.last()
    LaunchedEffect(Unit) { vm.connectPlayer() }
    BackHandler(enabled = stack.size > 1) { vm.back() }
    Scaffold { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (val s = screen) {
                Screen.Home -> HomeScreen(vm)
                Screen.Index -> IndexScreen(vm)
                is Screen.Mushaf -> MushafScreen(vm, s.page)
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
                Screen.Settings -> SettingsScreen(vm)
                Screen.Licenses -> LicensesScreen(vm)
            }
        }
    }
}
