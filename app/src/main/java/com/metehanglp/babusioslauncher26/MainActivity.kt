package com.metehanglp.babusioslauncher26

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class LaunchApp(
    val label: String,
    val packageName: String,
    val icon: android.graphics.drawable.Drawable
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility =
            android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
            android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION

        val pm = packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(launcherIntent, 0)
            .mapNotNull { info ->
                val label = info.loadLabel(pm)?.toString() ?: return@mapNotNull null
                LaunchApp(label, info.activityInfo.packageName, info.loadIcon(pm))
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }

        setContent { LauncherHome(apps) { packageName ->
            packageManager.getLaunchIntentForPackage(packageName)?.let(::startActivity)
        } }
    }
}

@Composable
private fun LauncherHome(apps: List<LaunchApp>, onLaunch: (String) -> Unit) {
    var search by remember { mutableStateOf("") }
    var showLibrary by remember { mutableStateOf(false) }

    val wallpaper = Brush.verticalGradient(
        listOf(Color(0xFF76B8E8), Color(0xFF9DAFE5), Color(0xFFE8C5D6))
    )

    Box(
        Modifier.fillMaxSize()
            .background(wallpaper)
            .padding(top = 42.dp, bottom = 24.dp)
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("9:41", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text("●  ▮▮  ▰", color = Color.White, fontSize = 13.sp)
            }

            Spacer(Modifier.height(26.dp))
            Text("18 Aralık Perşembe", color = Color.White.copy(alpha = .9f), fontSize = 15.sp)
            Text("İyi günler", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Light)

            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassPanel(Modifier.weight(1f).height(112.dp)) {
                    Text("HAVA DURUMU", color = Color.White.copy(alpha = .8f), fontSize = 10.sp)
                    Text("☀  22°", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Light)
                    Text("Güneşli", color = Color.White.copy(alpha = .9f), fontSize = 12.sp)
                }
                GlassPanel(Modifier.weight(1f).height(112.dp)) {
                    Text("TAKVİM", color = Color.White.copy(alpha = .8f), fontSize = 10.sp)
                    Text("18", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Light)
                    Text("Aralık", color = Color.White.copy(alpha = .9f), fontSize = 12.sp)
                }
            }

            Spacer(Modifier.height(22.dp))
            Text("Favori Uygulamalar", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(12.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(apps.take(16)) { app ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { onLaunch(app.packageName) }.padding(vertical = 3.dp)
                    ) {
                        AppIcon(app)
                        Text(app.label, color = Color.White, fontSize = 10.sp, maxLines = 1)
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color.White.copy(alpha = .25f))
                    .padding(horizontal = 10.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                apps.take(4).forEach { app ->
                    Box(Modifier.clickable { onLaunch(app.packageName) }) { AppIcon(app) }
                }
            }

            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    "⌕   Uygulama Arşivi",
                    color = Color.White,
                    modifier = Modifier.clickable { showLibrary = true }
                )
            }
        }
    }

    if (showLibrary) {
        AlertDialog(
            onDismissRequest = { showLibrary = false },
            title = { Text("Uygulama Arşivi") },
            text = {
                Column {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        label = { Text("Uygulama ara") },
                        singleLine = true
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier.heightIn(max = 360.dp)
                    ) {
                        items(apps.filter { it.label.contains(search, ignoreCase = true) }.take(60)) { app ->
                            Column(
                                Modifier.clickable {
                                    onLaunch(app.packageName)
                                    showLibrary = false
                                }.padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                AppIcon(app)
                                Text(app.label, fontSize = 11.sp, maxLines = 1)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLibrary = false }) { Text("Kapat") }
            }
        )
    }
}

@Composable
private fun GlassPanel(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier.clip(RoundedCornerShape(25.dp))
            .background(Color.White.copy(alpha = .22f))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
        content = content
    )
}

@Composable
private fun AppIcon(app: LaunchApp) {
    val bitmap = remember(app.icon) {
        val image = android.graphics.Bitmap.createBitmap(
            144, 144, android.graphics.Bitmap.Config.ARGB_8888
        )
        val canvas = android.graphics.Canvas(image)
        app.icon.setBounds(0, 0, 144, 144)
        app.icon.draw(canvas)
        image.asImageBitmap()
    }
    Image(
        bitmap = bitmap,
        contentDescription = app.label,
        modifier = Modifier.size(54.dp).clip(RoundedCornerShape(14.dp))
    )
}
