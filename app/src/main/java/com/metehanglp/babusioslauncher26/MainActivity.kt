package com.metehanglp.babusioslauncher26

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.delay
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class LaunchApp(
    val label: String,
    val packageName: String,
    val icon: android.graphics.drawable.Drawable
)

private val glassWhite = Color.White.copy(alpha = .20f)
private val softWhite = Color.White.copy(alpha = .88f)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility =
            android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
            android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
            android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR.inv()

        val pm = packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(launcherIntent, 0)
            .mapNotNull { info ->
                val label = info.loadLabel(pm)?.toString() ?: return@mapNotNull null
                LaunchApp(label, info.activityInfo.packageName, info.loadIcon(pm))
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                LauncherHome(apps) { packageName ->
                    packageManager.getLaunchIntentForPackage(packageName)?.let(::startActivity)
                }
            }
        }
    }
}

@Composable
private fun LauncherHome(apps: List<LaunchApp>, onLaunch: (String) -> Unit) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var showLibrary by remember { mutableStateOf(false) }
    var showControlCenter by remember { mutableStateOf(false) }
    var showCustomize by remember { mutableStateOf(false) }
    var iconStyle by remember { mutableStateOf("Clear") }
    var page by remember { mutableIntStateOf(0) }
    var liveTime by remember { mutableStateOf(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())) }
    LaunchedEffect(Unit) {
        while (true) {
            liveTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            delay(1000)
        }
    }

    val date = remember {
        SimpleDateFormat("EEEE, d MMMM", Locale("tr", "TR")).format(Date())
            .replaceFirstChar { it.uppercase(Locale("tr", "TR")) }
    }
    val pages = apps.chunked(16).ifEmpty { listOf(emptyList()) }
    val visibleApps = pages[page.coerceIn(0, pages.lastIndex)]

    Box(Modifier.fillMaxSize()) {
        // Layered wallpaper: soft aurora colours and blurred light blooms.
        Box(
            Modifier.fillMaxSize().background(
                Brush.linearGradient(
                    listOf(Color(0xFF182B50), Color(0xFF526D9D), Color(0xFFB7A9C8), Color(0xFFE8C7C6))
                )
            )
        )
        Box(
            Modifier.align(Alignment.TopStart).offset(x = (-95).dp, y = 115.dp)
                .size(270.dp).blur(70.dp)
                .background(Color(0xFF79C8F2).copy(alpha = .75f), CircleShape)
        )
        Box(
            Modifier.align(Alignment.TopEnd).offset(x = 85.dp, y = 300.dp)
                .size(260.dp).blur(75.dp)
                .background(Color(0xFFFFC4D8).copy(alpha = .70f), CircleShape)
        )
        Box(
            Modifier.align(Alignment.BottomCenter).offset(y = 95.dp)
                .size(330.dp).blur(85.dp)
                .background(Color(0xFF6578B9).copy(alpha = .85f), CircleShape)
        )

        Column(
            Modifier.fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            // iOS-inspired status row
            Row(
                Modifier.fillMaxWidth().padding(top = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(liveTime, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("●●●", color = Color.White, fontSize = 8.sp)
                    Spacer(Modifier.width(7.dp))
                    Text("Wi-Fi", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(7.dp))
                    Box(
                        Modifier.width(23.dp).height(11.dp).border(1.dp, Color.White, RoundedCornerShape(3.dp)).padding(2.dp)
                    ) {
                        Box(Modifier.fillMaxHeight().fillMaxWidth(.82f).clip(RoundedCornerShape(1.dp)).background(Color.White))
                    }
                }
            }

            Spacer(Modifier.height(22.dp))
            Text(date, color = softWhite, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(
                liveTime,
                color = Color.White,
                fontSize = 62.sp,
                lineHeight = 66.sp,
                fontWeight = FontWeight.ExtraLight,
                letterSpacing = (-2).sp
            )

            Spacer(Modifier.height(17.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassWidget(Modifier.weight(1f).height(116.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("☀", fontSize = 25.sp)
                        Spacer(Modifier.width(5.dp))
                        Text("Hava", color = softWhite, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Text("--°", color = Color.White, fontSize = 31.sp, fontWeight = FontWeight.Light)
                    Text("Hava durumu", color = softWhite, fontSize = 11.sp)
                }
                GlassWidget(Modifier.weight(1f).height(116.dp)) {
                    Text("TAKVİM", color = softWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text(SimpleDateFormat("d", Locale.getDefault()).format(Date()), color = Color.White, fontSize = 37.sp, fontWeight = FontWeight.Light)
                    Text(date.substringBefore(","), color = softWhite, fontSize = 11.sp)
                }
            }

            Spacer(Modifier.height(19.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Uygulamalar", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text("Düzenle", color = softWhite, fontSize = 12.sp, modifier = Modifier.clickable { showCustomize = true }.padding(horizontal = 8.dp))
            }
            Spacer(Modifier.height(12.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.weight(1f).pointerInput(page, pages.size) {
                    var totalDrag = 0f
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, dragAmount -> totalDrag += dragAmount; change.consume() },
                        onDragEnd = {
                            if (totalDrag < -65f) page = (page + 1).coerceAtMost(pages.lastIndex)
                            else if (totalDrag > 65f) page = (page - 1).coerceAtLeast(0)
                            totalDrag = 0f
                        }
                    )
                },
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(15.dp),
                contentPadding = PaddingValues(bottom = 8.dp)
            ) {
                items(visibleApps) { app ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth().clickable { onLaunch(app.packageName) }
                    ) {
                        AppIcon(app, 57, iconStyle)
                        Spacer(Modifier.height(5.dp))
                        Text(app.label, color = Color.White, fontSize = 10.sp, maxLines = 1, textAlign = TextAlign.Center)
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(bottom = 7.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                pages.forEachIndexed { index, _ ->
                    Box(
                        Modifier.padding(horizontal = 3.dp).size(if (index == page) 7.dp else 5.dp)
                            .clip(CircleShape).background(if (index == page) Color.White else Color.White.copy(alpha = .42f))
                            .clickable { page = index }
                    )
                }
            }

            // Translucent search pill and glass dock.
            Row(
                Modifier.fillMaxWidth().padding(bottom = 10.dp)
                    .clip(CircleShape).background(Color.White.copy(alpha = .22f))
                    .border(1.dp, Color.White.copy(alpha = .24f), CircleShape)
                    .clickable { showLibrary = true }.padding(vertical = 9.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("⌕", color = Color.White, fontSize = 19.sp)
                Spacer(Modifier.width(7.dp))
                Text("Ara", color = softWhite, fontSize = 13.sp)
            }
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp))
                    .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = .29f), Color.White.copy(alpha = .15f))))
                    .border(1.dp, Color.White.copy(alpha = .32f), RoundedCornerShape(30.dp))
                    .padding(horizontal = 13.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                apps.take(4).forEach { app ->
                    Box(Modifier.clickable { onLaunch(app.packageName) }) { AppIcon(app, 53, iconStyle) }
                }
            }
            Spacer(Modifier.height(7.dp))
            Box(Modifier.fillMaxWidth().padding(bottom = 3.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier.width(48.dp).height(5.dp).clip(CircleShape)
                        .background(Color.White.copy(alpha = .85f))
                        .clickable { showControlCenter = true }
                )
            }
        }

        // Top-right quick panel access; Android opens real settings pages.
        Box(
            Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(top = 2.dp, end = 16.dp)
                .size(1.dp).clickable { showControlCenter = true }
        )
    }

    if (showCustomize) {
        AlertDialog(
            onDismissRequest = { showCustomize = false },
            containerColor = Color(0xE92B344A),
            title = { Text("Ana Ekranı Özelleştir", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Simge görünümü", color = softWhite)
                    listOf("Default", "Light", "Dark", "Clear", "Tinted").forEach { option ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp))
                                .background(if (iconStyle == option) Color.White.copy(alpha = .24f) else Color.White.copy(alpha = .08f))
                                .clickable { iconStyle = option }.padding(13.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(option, color = Color.White)
                            if (iconStyle == option) Text("✓", color = Color.White)
                        }
                    }
                    Text("Not: Görünüm, Android'deki yüklü uygulama simgelerine cam katmanı uygular. Apple'a ait özel simge çizimleri kullanılmaz.", color = softWhite, fontSize = 10.sp)
                }
            },
            confirmButton = { TextButton(onClick = { showCustomize = false }) { Text("Bitti") } }
        )
    }

    if (showLibrary) {
        AlertDialog(
            onDismissRequest = { showLibrary = false },
            containerColor = Color(0xFF242A3A),
            title = { Text("Uygulama Arşivi", color = Color.White) },
            text = {
                Column {
                    OutlinedTextField(
                        value = search, onValueChange = { search = it },
                        label = { Text("Uygulama ara") }, singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                            focusedLabelColor = Color.White, unfocusedLabelColor = softWhite
                        )
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyVerticalGrid(columns = GridCells.Fixed(3), modifier = Modifier.heightIn(max = 360.dp)) {
                        items(apps.filter { it.label.contains(search, ignoreCase = true) }.take(90)) { app ->
                            Column(
                                Modifier.clickable { onLaunch(app.packageName); showLibrary = false }.padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                AppIcon(app, 48, iconStyle)
                                Text(app.label, color = Color.White, fontSize = 11.sp, maxLines = 1)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showLibrary = false }) { Text("Kapat") } }
        )
    }

    if (showControlCenter) {
        AlertDialog(
            onDismissRequest = { showControlCenter = false },
            containerColor = Color(0xE92B344A),
            title = { Text("Kontrol Merkezi", color = Color.White, fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Hızlı ayarlar", color = softWhite)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QuickTile("Wi-Fi", Modifier.weight(1f)) { context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)) }
                        QuickTile("Bluetooth", Modifier.weight(1f)) { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QuickTile("Ekran", Modifier.weight(1f)) { context.startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS)) }
                        QuickTile("Ses", Modifier.weight(1f)) { context.startActivity(Intent(Settings.ACTION_SOUND_SETTINGS)) }
                    }
                    Text("Android güvenlik nedeniyle bazı sistem anahtarlarını doğrudan değiştirmeye izin vermez; ilgili ayarı burada açıyoruz.", color = softWhite, fontSize = 11.sp)
                }
            },
            confirmButton = { TextButton(onClick = { showControlCenter = false }) { Text("Bitti") } }
        )
    }
}

@Composable
private fun GlassWidget(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(25.dp))
            .background(Brush.linearGradient(listOf(Color.White.copy(alpha = .29f), Color.White.copy(alpha = .12f))))
            .border(1.dp, Color.White.copy(alpha = .32f), RoundedCornerShape(25.dp))
            .padding(13.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
        content = content
    )
}

@Composable
private fun QuickTile(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(58.dp).clip(RoundedCornerShape(17.dp))
            .background(Color.White.copy(alpha = .16f))
            .border(1.dp, Color.White.copy(alpha = .20f), RoundedCornerShape(17.dp))
            .clickable(onClick = onClick).padding(10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun AppIcon(app: LaunchApp, size: Int, style: String = "Clear") {
    val bitmap = remember(app.icon) {
        val image = android.graphics.Bitmap.createBitmap(144, 144, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(image)
        app.icon.setBounds(0, 0, 144, 144)
        app.icon.draw(canvas)
        image.asImageBitmap()
    }
    val glassBase = when (style) {
        "Dark" -> Color(0xFF111827).copy(alpha = .28f)
        "Tinted" -> Color(0xFF83B8F4).copy(alpha = .28f)
        "Clear" -> Color.White.copy(alpha = .16f)
        "Light" -> Color.White.copy(alpha = .32f)
        else -> Color.Transparent
    }
    Box(
        Modifier.size(size.dp)
            .clip(RoundedCornerShape(19.dp))
            .background(glassBase)
            .border(0.8.dp, Color.White.copy(alpha = if (style == "Clear") .48f else .34f), RoundedCornerShape(19.dp))
    ) {
        Image(bitmap = bitmap, contentDescription = app.label, modifier = Modifier.fillMaxSize())
        if (style != "Default") {
            val sheen = when (style) {
                "Dark" -> Brush.verticalGradient(listOf(Color.Black.copy(alpha = .22f), Color.Black.copy(alpha = .04f)))
                "Tinted" -> Brush.verticalGradient(listOf(Color(0xFF9BCBFF).copy(alpha = .30f), Color(0xFF4779B8).copy(alpha = .13f)))
                "Light" -> Brush.verticalGradient(listOf(Color.White.copy(alpha = .25f), Color.White.copy(alpha = .06f)))
                else -> Brush.verticalGradient(listOf(Color.White.copy(alpha = .22f), Color.White.copy(alpha = .02f)))
            }
            Box(Modifier.fillMaxSize().background(sheen))
        }
        Box(
            Modifier.fillMaxWidth().height((size * .34f).dp)
                .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = .30f), Color.White.copy(alpha = .015f))))
        )
    }
}
