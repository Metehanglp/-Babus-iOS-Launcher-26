package com.metehanglp.babusioslauncher26

import android.content.Intent
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class LauncherFolder(val name: String, val packages: List<String>)
private data class LaunchApp(val label: String, val packageName: String, val icon: android.graphics.drawable.Drawable)
private val ink = Color(0xFFF8F8FC)
private val muted = Color(0xFFBFC7D8)
private val glassStroke = Color.White.copy(alpha = .25f)
private const val PREFS = "babus_launcher"
private const val KEY_HOME = "home_packages"
private const val KEY_DOCK = "dock_packages"
private const val KEY_WIDGETS = "hosted_widgets"

class MainActivity : ComponentActivity() {
    private lateinit var widgetHost: AppWidgetHost
    private lateinit var widgetManager: AppWidgetManager
    private val hostedWidgetIds = mutableStateListOf<Int>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        widgetHost = AppWidgetHost(this, 1026)
        widgetManager = AppWidgetManager.getInstance(this)
        getSharedPreferences(PREFS, 0).getString(KEY_WIDGETS, null)
            ?.split("|")?.mapNotNull { it.toIntOrNull() }?.let { hostedWidgetIds.addAll(it) }
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility =
            android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
            android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        val apps = loadApps()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                BabusHome(
                    apps = apps,
                    widgetIds = hostedWidgetIds.toList(),
                    widgetHost = widgetHost,
                    widgetManager = widgetManager,
                    addWidget = {
                        val id = widgetHost.allocateAppWidgetId()
                        val pick = Intent(AppWidgetManager.ACTION_APPWIDGET_PICK)
                            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                        startActivityForResult(pick, 1026)
                    },
                    launch = { packageName ->
                        packageManager.getLaunchIntentForPackage(packageName)?.let(::startActivity)
                    }
                )
            }
        }
    }

    @Deprecated("Deprecated in Android API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 1026) {
            val id = data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1) ?: -1
            if (resultCode == RESULT_OK && id >= 0) {
                hostedWidgetIds.add(id)
                getSharedPreferences(PREFS, 0).edit()
                    .putString(KEY_WIDGETS, hostedWidgetIds.joinToString("|")).apply()
            } else if (id >= 0) {
                widgetHost.deleteAppWidgetId(id)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (::widgetHost.isInitialized) widgetHost.startListening()
    }

    override fun onStop() {
        if (::widgetHost.isInitialized) widgetHost.stopListening()
        super.onStop()
    }

    private fun loadApps(): List<LaunchApp> {
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(query, 0)
            .mapNotNull { info ->
                val label = info.loadLabel(packageManager)?.toString() ?: return@mapNotNull null
                LaunchApp(label, info.activityInfo.packageName, info.loadIcon(packageManager))
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase(Locale.getDefault()) }
    }
}

@Composable
private fun BabusHome(
    apps: List<LaunchApp>,
    widgetIds: List<Int>,
    widgetHost: AppWidgetHost,
    widgetManager: AppWidgetManager,
    addWidget: () -> Unit,
    launch: (String) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS, 0) }
    val allPackages = remember(apps) { apps.map { it.packageName }.toSet() }
    var homePackages by remember {
        mutableStateOf(
            prefs.getString(KEY_HOME, null)?.split("|")?.filter { it in allPackages }
                ?.takeIf { it.isNotEmpty() } ?: apps.take(20).map { it.packageName }
        )
    }
    var dockPackages by remember {
        mutableStateOf(
            prefs.getString(KEY_DOCK, null)?.split("|")?.filter { it in allPackages }
                ?.takeIf { it.isNotEmpty() } ?: apps.filter {
                    it.label.contains("phone", true) || it.label.contains("telefon", true) ||
                    it.label.contains("message", true) || it.label.contains("mesaj", true)
                }.take(4).map { it.packageName }.ifEmpty { apps.take(4).map { a -> a.packageName } }
        )
    }
    var page by remember { mutableIntStateOf(0) }
    var library by remember { mutableStateOf(false) }
    var control by remember { mutableStateOf(false) }
    var editApp by remember { mutableStateOf<LaunchApp?>(null) }
    var query by remember { mutableStateOf("") }
    var showSettings by remember { mutableStateOf(false) }
    var widgetHeight by remember { mutableFloatStateOf(prefs.getInt("widget_height", 150).toFloat()) }
    var iconSize by remember { mutableFloatStateOf(prefs.getInt("icon_size", 57).toFloat()) }
    var folders by remember { mutableStateOf(prefs.getString("launcher_folders", "").orEmpty().split(";").filter { it.contains(":") }.mapNotNull { raw ->
        val parts = raw.split(":", limit = 2)
        val members = parts.getOrNull(1)?.split(",").orEmpty().filter { it in allPackages }
        if (members.size >= 2) LauncherFolder(parts[0], members) else null
    }) }
    var folderSource by remember { mutableStateOf<LaunchApp?>(null) }
    var showFolderPicker by remember { mutableStateOf(false) }
    var openedFolder by remember { mutableStateOf<LauncherFolder?>(null) }
    var clock by remember { mutableStateOf(clockText()) }
    var date by remember { mutableStateOf(dateText()) }

    fun saveHome(value: List<String>) {
        homePackages = value.distinct().filter { it in allPackages }
        prefs.edit().putString(KEY_HOME, homePackages.joinToString("|")).apply()
        page = 0
    }
    fun saveDock(value: List<String>) {
        dockPackages = value.distinct().filter { it in allPackages }.take(4)
        prefs.edit().putString(KEY_DOCK, dockPackages.joinToString("|")).apply()
    }
    fun saveFolders(value: List<LauncherFolder>) {
        folders = value
        prefs.edit().putString("launcher_folders", value.joinToString(";") { it.name.replace(":", " ").replace(";", " ") + ":" + it.packages.joinToString(",") }).apply()
    }

    LaunchedEffect(Unit) {
        while (true) {
            clock = clockText()
            date = dateText()
            delay(1000)
        }
    }

    val appByPackage = remember(apps) { apps.associateBy { it.packageName } }
    val homeApps = homePackages.mapNotNull { appByPackage[it] }
    val dockApps = dockPackages.mapNotNull { appByPackage[it] }
    val pages = homeApps.chunked(20).ifEmpty { listOf(emptyList()) }
    val visiblePage = pages[page.coerceIn(0, pages.lastIndex)]

    Box(Modifier.fillMaxSize()) {
        LiquidWallpaper()
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().height(26.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                androidx.compose.material3.Text("●●●   ◉   ▰", color = ink, fontSize = 12.sp)
            }

            Spacer(Modifier.height(7.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    androidx.compose.material3.Text(date, color = ink.copy(alpha = .88f), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    androidx.compose.material3.Text(clock, color = ink, fontSize = 52.sp, fontWeight = FontWeight.Light, letterSpacing = (-2).sp)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassCircle("☼") { control = true }
                        GlassCircle("⚙") { showSettings = true }
                    }
                    androidx.compose.material3.Text("Kontrol       Ayarlar", color = ink, fontSize = 9.sp)
                }
            }

            Spacer(Modifier.height(14.dp))
            if (widgetIds.isEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                    GlassWidget(Modifier.weight(1f).height(88.dp)) {
                        androidx.compose.material3.Text("HAVA DURUMU", color = muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        androidx.compose.material3.Text("☀   --°", color = ink, fontSize = 25.sp)
                        androidx.compose.material3.Text("Örnek görünüm • canlı veri değil", color = muted, fontSize = 8.sp)
                    }
                    GlassWidget(Modifier.weight(1f).height(88.dp)) {
                        androidx.compose.material3.Text("TAKVİM", color = muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        androidx.compose.material3.Text(SimpleDateFormat("d", Locale.getDefault()).format(Date()), color = ink, fontSize = 34.sp, fontWeight = FontWeight.Light)
                        androidx.compose.material3.Text(date.substringBefore(","), color = muted, fontSize = 10.sp)
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    widgetIds.take(2).forEach { widgetId ->
                        val provider = widgetManager.getAppWidgetInfo(widgetId)
                        if (provider != null) {
                            AndroidView(
                                factory = { ctx -> widgetHost.createView(ctx, widgetId, provider).apply { setAppWidget(widgetId, provider) } },
                                modifier = Modifier.fillMaxWidth().height(widgetHeight.dp)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                androidx.compose.material3.Text(
                    "＋ Widget ekle",
                    color = Color.White,
                    fontSize = 12.sp,
                    modifier = Modifier.clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = .18f))
                        .clickable(onClick = addWidget)
                        .padding(horizontal = 13.dp, vertical = 7.dp)
                )
            }

            Spacer(Modifier.height(16.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.weight(1f).pointerInput(page, pages.size) {
                    var drag = 0f
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, amount -> drag += amount; change.consume() },
                        onDragEnd = {
                            if (drag < -55) page = (page + 1).coerceAtMost(pages.lastIndex)
                            if (drag > 55) page = (page - 1).coerceAtLeast(0)
                            drag = 0f
                        }
                    )
                },
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(17.dp),
                contentPadding = PaddingValues(bottom = 8.dp)
            ) {
                items(visiblePage, key = { it.packageName }) { app ->
                    AppTile(
                        app = app,
                        size = iconSize.toInt(),
                        onClick = { launch(app.packageName) },
                        onLongClick = { editApp = app }
                    )
                }
                items(folders, key = { "folder_" + it.name + it.packages.joinToString() }) { folder ->
                    FolderTile(folder, onClick = { openedFolder = folder })
                }
            }

            Row(Modifier.fillMaxWidth().padding(bottom = 9.dp), horizontalArrangement = Arrangement.Center) {
                pages.forEachIndexed { index, _ ->
                    Box(
                        Modifier.padding(horizontal = 3.dp).size(if (index == page) 6.dp else 5.dp)
                            .clip(CircleShape)
                            .background(if (index == page) ink else ink.copy(alpha = .38f))
                            .clickable { page = index }
                    )
                }
            }

            Row(
                Modifier.fillMaxWidth().height(43.dp).clip(CircleShape)
                    .background(Color.White.copy(alpha = .19f))
                    .border(1.dp, glassStroke, CircleShape)
                    .clickable { library = true },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                androidx.compose.material3.Text("⌕   Uygulama Arşivi", color = ink, fontSize = 14.sp)
            }

            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth().height(78.dp).shadow(12.dp, RoundedCornerShape(27.dp))
                    .clip(RoundedCornerShape(27.dp))
                    .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = .31f), Color.White.copy(alpha = .13f))))
                    .border(1.dp, glassStroke, RoundedCornerShape(27.dp))
                    .padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                dockApps.forEach { app ->
                    AppTile(app, 52, onClick = { launch(app.packageName) }, onLongClick = { editApp = app }, showLabel = false)
                }
                if (dockApps.isEmpty()) {
                    androidx.compose.material3.Text("Uygulamaları dock'a eklemek için basılı tut", color = ink, fontSize = 10.sp)
                }
            }
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().height(5.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.width(44.dp).height(4.dp).clip(CircleShape).background(ink.copy(alpha = .9f)))
            }
        }

        Box(
            Modifier.align(Alignment.TopCenter).fillMaxWidth().height(20.dp)
                .pointerInput(Unit) {
                    var distance = 0f
                    detectVerticalDragGestures(
                        onVerticalDrag = { change, amount -> distance += amount; change.consume() },
                        onDragEnd = { if (distance > 30) control = true; distance = 0f }
                    )
                }
        )
    }

    if (showSettings) {
        Dialog(onDismissRequest = { showSettings = false }) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Color(0xF21B2941)).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    androidx.compose.material3.Text("Ana Ekran Ayarları", color = ink, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    androidx.compose.material3.Text("Bitti", color = Color(0xFFBBD9FF), modifier = Modifier.clickable { showSettings = false })
                }
                androidx.compose.material3.Text("Widget yüksekliği: ${widgetHeight.toInt()} dp", color = ink)
                androidx.compose.material3.Slider(value = widgetHeight, onValueChange = { widgetHeight = it }, valueRange = 100f..260f, onValueChangeFinished = { prefs.edit().putInt("widget_height", widgetHeight.toInt()).apply() })
                androidx.compose.material3.Text("Simge boyutu: ${iconSize.toInt()} dp", color = ink)
                androidx.compose.material3.Slider(value = iconSize, onValueChange = { iconSize = it }, valueRange = 44f..68f, onValueChangeFinished = { prefs.edit().putInt("icon_size", iconSize.toInt()).apply() })
                androidx.compose.material3.Text("Bu ayarlar kaydedilir. Duvar kâğıdı seçimi ve sürükle-bırak klasör düzeni sonraki aşamada eklenecek.", color = muted, fontSize = 12.sp)
            }
        }
    }

    if (showFolderPicker) {
        Dialog(onDismissRequest = { showFolderPicker = false; folderSource = null }) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color(0xFF202C42)).padding(18.dp)) {
                androidx.compose.material3.Text("Klasöre eklenecek uygulamayı seç", color = ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                LazyVerticalGrid(columns = GridCells.Fixed(3), modifier = Modifier.heightIn(max = 360.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(apps.filter { it.packageName != folderSource?.packageName && it.packageName in homePackages }, key = { it.packageName }) { second ->
                        AppTile(second, 48, onClick = {
                            val first = folderSource
                            if (first != null) {
                                saveFolders(folders + LauncherFolder("Yeni Klasör", listOf(first.packageName, second.packageName)))
                                saveHome(homePackages - first.packageName - second.packageName)
                            }
                            showFolderPicker = false
                            folderSource = null
                        }, onLongClick = {})
                    }
                }
            }
        }
    }

    openedFolder?.let { folder ->
        var folderName by remember(folder) { mutableStateOf(folder.name) }
        Dialog(onDismissRequest = { openedFolder = null }) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color(0xF21B2941)).padding(18.dp)) {
                BasicTextField(folderName, { folderName = it }, singleLine = true, textStyle = TextStyle(color = ink, fontSize = 19.sp, fontWeight = FontWeight.Bold))
                Spacer(Modifier.height(14.dp))
                LazyVerticalGrid(columns = GridCells.Fixed(3), modifier = Modifier.heightIn(max = 320.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(folder.packages.mapNotNull { appByPackage[it] }, key = { it.packageName }) { app ->
                        AppTile(app, 50, onClick = { launch(app.packageName); openedFolder = null }, onLongClick = {})
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    androidx.compose.material3.Text("Sil", color = Color(0xFFFFB4AB), modifier = Modifier.clickable {
                        saveFolders(folders - folder)
                        saveHome(homePackages + folder.packages)
                        openedFolder = null
                    }.padding(8.dp))
                    androidx.compose.material3.Text("Kaydet", color = Color(0xFFBBD9FF), modifier = Modifier.clickable {
                        saveFolders(folders.map { if (it == folder) it.copy(name = folderName.ifBlank { "Klasör" }) else it })
                        openedFolder = null
                    }.padding(8.dp))
                }
            }
        }
    }

    if (library) {
        Dialog(onDismissRequest = { library = false; query = "" }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Column(Modifier.fillMaxSize().background(Color(0xF20D172B)).statusBarsPadding().navigationBarsPadding().padding(20.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Text("Uygulama Arşivi", color = ink, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                    androidx.compose.material3.Text("Bitti", color = Color(0xFFBBD9FF), modifier = Modifier.clickable { library = false; query = "" })
                }
                Spacer(Modifier.height(17.dp))
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = .13f)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Text("⌕  ", color = ink, fontSize = 20.sp)
                    Box(Modifier.weight(1f)) {
                        if (query.isEmpty()) androidx.compose.material3.Text("Uygulamalarda Ara", color = muted)
                        BasicTextField(query, { query = it }, singleLine = true, textStyle = TextStyle(color = ink, fontSize = 15.sp))
                    }
                }
                Spacer(Modifier.height(16.dp))
                LazyVerticalGrid(columns = GridCells.Fixed(4), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    items(apps.filter { it.label.contains(query, true) }, key = { it.packageName }) { app ->
                        AppTile(app, 55, onClick = { launch(app.packageName); library = false; query = "" }, onLongClick = { editApp = app })
                    }
                }
            }
        }
    }

    if (control) {
        Dialog(onDismissRequest = { control = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Column(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF536C91), Color(0xF51B2941), Color(0xF00C1425)))).statusBarsPadding().navigationBarsPadding().padding(20.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Text("Kontrol Merkezi", color = ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    androidx.compose.material3.Text("Bitti", color = Color(0xFFBBD9FF), modifier = Modifier.clickable { control = false })
                }
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f).height(190.dp).clip(RoundedCornerShape(25.dp)).background(Color.White.copy(alpha = .15f)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        androidx.compose.material3.Text("Bağlantılar", color = ink, fontWeight = FontWeight.SemiBold)
                        ControlAction("Wi-Fi", "◉") { context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)) }
                        ControlAction("Bluetooth", "ᛒ") { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }
                        ControlAction("Uçak modu", "✈") { context.startActivity(Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)) }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ControlCard("Odak", "◐") { context.startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS)) }
                        ControlCard("Ekran", "☼") { context.startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS)) }
                        ControlCard("Ses", "♫") { context.startActivity(Intent(Settings.ACTION_SOUND_SETTINGS)) }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color.White.copy(alpha = .15f)).padding(14.dp)) {
                    androidx.compose.material3.Text("Sistem ayarları", color = ink, fontWeight = FontWeight.SemiBold)
                    androidx.compose.material3.Text("Android'in koruduğu anahtarlar cihazın kendi ayarlarında açılır.", color = muted, fontSize = 12.sp)
                    ControlAction("Tüm ayarları aç", "⚙") { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
                }
                Spacer(Modifier.weight(1f))
                androidx.compose.material3.Text("Kontrol Merkezi • Babus iOS Launcher", color = muted, fontSize = 11.sp)
            }
        }
    }

    editApp?.let { app ->
        Dialog(onDismissRequest = { editApp = null }) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Color(0xFF202C42)).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                androidx.compose.material3.Text(app.label, color = ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                androidx.compose.material3.Text("Ana ekran ve dock düzenini buradan yönet.", color = muted, fontSize = 12.sp)
                androidx.compose.material3.Text(
                    if (app.packageName in homePackages) "Ana ekrandan kaldır" else "Ana ekrana ekle",
                    color = ink, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = .10f)).clickable {
                        saveHome(if (app.packageName in homePackages) homePackages - app.packageName else homePackages + app.packageName)
                        editApp = null
                    }.padding(14.dp)
                )
                androidx.compose.material3.Text("Klasör oluştur", color = Color(0xFFBBD9FF), modifier = Modifier.fillMaxWidth().clickable {
                    folderSource = app
                    showFolderPicker = true
                    editApp = null
                }.padding(14.dp))
                androidx.compose.material3.Text(
                    if (app.packageName in dockPackages) "Dock'tan kaldır" else "Dock'a ekle",
                    color = ink, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = .10f)).clickable {
                        saveDock(if (app.packageName in dockPackages) dockPackages - app.packageName else dockPackages + app.packageName)
                        editApp = null
                    }.padding(14.dp)
                )
                androidx.compose.material3.Text("Varsayılan ana ekranı seç", color = Color(0xFFBBD9FF), modifier = Modifier.fillMaxWidth().clickable {
                    editApp = null
                    runCatching { context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) }
                }.padding(14.dp))
                androidx.compose.material3.Text("Kapat", color = muted, modifier = Modifier.align(Alignment.End).clickable { editApp = null }.padding(8.dp))
            }
        }
    }
}

private fun clockText() = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
private fun dateText() = SimpleDateFormat("EEEE, d MMMM", Locale("tr", "TR")).format(Date()).replaceFirstChar { it.uppercase(Locale("tr", "TR")) }

@Composable
private fun LiquidWallpaper() {
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF17233E), Color(0xFF536F98), Color(0xFFB8AFC9), Color(0xFFE5C8D7)))))
    Box(Modifier.offset(x = (-100).dp, y = 130.dp).size(300.dp).background(Color(0xFF91DDF1).copy(alpha = .48f), CircleShape))
    Box(Modifier.offset(x = 190.dp, y = 340.dp).size(280.dp).background(Color(0xFFFFB9D1).copy(alpha = .44f), CircleShape))
    Box(Modifier.offset(x = 10.dp, y = 610.dp).size(300.dp).background(Color(0xFF6579B6).copy(alpha = .42f), CircleShape))
}

@Composable
private fun FolderTile(folder: LauncherFolder, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(57.dp).clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = .20f)).border(1.dp, glassStroke, RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) {
            androidx.compose.material3.Text("▦", color = ink, fontSize = 34.sp)
        }
        Spacer(Modifier.height(5.dp))
        androidx.compose.material3.Text(folder.name, color = ink, fontSize = 10.sp, maxLines = 1, textAlign = TextAlign.Center)
    }
}

@Composable
private fun GlassWidget(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.clip(RoundedCornerShape(23.dp)).background(Brush.linearGradient(listOf(Color.White.copy(alpha = .29f), Color.White.copy(alpha = .10f)))).border(1.dp, glassStroke, RoundedCornerShape(23.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp), content = content)
}

@Composable
private fun GlassCircle(symbol: String, onClick: () -> Unit) {
    Box(Modifier.size(44.dp).clip(CircleShape).background(Color.White.copy(alpha = .18f)).border(1.dp, glassStroke, CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        androidx.compose.material3.Text(symbol, color = ink, fontSize = 24.sp)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppTile(app: LaunchApp, size: Int, onClick: () -> Unit, onLongClick: () -> Unit, showLabel: Boolean = true) {
    val bitmap = remember(app.icon) {
        val image = android.graphics.Bitmap.createBitmap(192, 192, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(image)
        app.icon.setBounds(0, 0, 192, 192)
        app.icon.draw(canvas)
        image.asImageBitmap()
    }
    val shape = RoundedCornerShape(22.5.dp)
    Column(
        Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(size.dp).shadow(8.dp, shape).clip(shape)
                .background(Color.White.copy(alpha = .10f))
                .border(1.dp, Color.White.copy(alpha = .30f), shape)
        ) {
            Image(bitmap, contentDescription = app.label, modifier = Modifier.fillMaxSize())
            Box(
                Modifier.fillMaxWidth().height((size / 2).dp).align(Alignment.TopCenter)
                    .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = .19f), Color.Transparent)))
            )
        }
        if (showLabel) {
            Spacer(Modifier.height(5.dp))
            androidx.compose.material3.Text(
                app.label, color = ink, fontSize = 10.sp, maxLines = 1,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ControlAction(label: String, symbol: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = .10f)).clickable(onClick = onClick).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.material3.Text(symbol, color = ink, fontSize = 16.sp)
        Spacer(Modifier.width(8.dp))
        androidx.compose.material3.Text(label, color = ink, fontSize = 11.sp)
    }
}

@Composable
private fun ControlCard(label: String, symbol: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(78.dp).clip(RoundedCornerShape(20.dp)).background(Color.White.copy(alpha = .15f)).border(1.dp, glassStroke, RoundedCornerShape(20.dp)).clickable(onClick = onClick).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.material3.Text(symbol, color = ink, fontSize = 21.sp)
        Spacer(Modifier.width(8.dp))
        androidx.compose.material3.Text(label, color = ink, fontWeight = FontWeight.Medium)
    }
}
