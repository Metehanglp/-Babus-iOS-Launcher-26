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

private data class LaunchApp(val label:String,val packageName:String,val icon:android.graphics.drawable.Drawable)
private val ink=Color(0xFFF9FAFF)
private val stroke=Color.White.copy(alpha=.30f)

class MainActivity:ComponentActivity(){
 override fun onCreate(savedInstanceState:Bundle?){
  super.onCreate(savedInstanceState)
  window.statusBarColor=android.graphics.Color.TRANSPARENT
  window.navigationBarColor=android.graphics.Color.TRANSPARENT
  @Suppress("DEPRECATION")
  window.decorView.systemUiVisibility=android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE or android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR.inv()
  val pm=packageManager
  val intent=Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
  val apps=pm.queryIntentActivities(intent,0).mapNotNull{ i-> val label=i.loadLabel(pm)?.toString()?:return@mapNotNull null; LaunchApp(label,i.activityInfo.packageName,i.loadIcon(pm)) }.distinctBy{it.packageName}.sortedBy{it.label.lowercase()}
  setContent { MaterialTheme(colorScheme=darkColorScheme()){ Home(apps){ p->packageManager.getLaunchIntentForPackage(p)?.let(::startActivity) } } }
 }
}

@Composable private fun Home(apps:List<LaunchApp>,launch:(String)->Unit){
 val context=LocalContext.current
 var page by remember{mutableIntStateOf(0)}
 var library by remember{mutableStateOf(false)}
 var control by remember{mutableStateOf(false)}
 var query by remember{mutableStateOf("")}
 var clock by remember{mutableStateOf(time("HH:mm"))}
 var date by remember{mutableStateOf(time("EEEE, d MMMM"))}
 LaunchedEffect(Unit){while(true){clock=time("HH:mm");date=time("EEEE, d MMMM");delay(1000)}}
 val pages=apps.chunked(20).ifEmpty{listOf(emptyList())}
 val shown=pages[page.coerceIn(0,pages.lastIndex)]
 val dock=remember(apps){ val keys=listOf("telefon","phone","mesaj","message","chrome","camera","kamera"); (keys.mapNotNull{k->apps.firstOrNull{it.label.contains(k,true)}}.distinctBy{it.packageName}+apps).distinctBy{it.packageName}.take(4) }
 Box(Modifier.fillMaxSize()){
  Wallpaper()
  Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal=19.dp)){
   Row(Modifier.fillMaxWidth().height(30.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
    androidx.compose.material3.Text(clock,color=ink,fontWeight=FontWeight.Bold,fontSize=15.sp)
    androidx.compose.material3.Text("●●●   ⌁   ▰",color=ink,fontSize=12.sp)
   }
   Spacer(Modifier.height(10.dp))
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
    Column { androidx.compose.material3.Text(date.replaceFirstChar{it.uppercase(Locale("tr","TR"))},color=ink.copy(alpha=.88f),fontSize=14.sp); androidx.compose.material3.Text(clock,color=ink,fontSize=55.sp,fontWeight=FontWeight.Light,letterSpacing=(-2).sp) }
    Column(horizontalAlignment=Alignment.CenterHorizontally){ CircleAction("☼"){control=true}; androidx.compose.material3.Text("Kontrol",color=ink,fontSize=10.sp) }
   }
   Spacer(Modifier.height(12.dp))
   Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
    Widget(Modifier.weight(1f).height(88.dp)){ androidx.compose.material3.Text("HAVA DURUMU",color=ink.copy(alpha=.75f),fontSize=9.sp,fontWeight=FontWeight.Bold); androidx.compose.material3.Text("☀   --°",color=ink,fontSize=25.sp); androidx.compose.material3.Text("Konum bilgisi",color=ink.copy(alpha=.7f),fontSize=9.sp) }
    Widget(Modifier.weight(1f).height(88.dp)){ androidx.compose.material3.Text("TAKVİM",color=ink.copy(alpha=.75f),fontSize=9.sp,fontWeight=FontWeight.Bold); androidx.compose.material3.Text(SimpleDateFormat("d",Locale.getDefault()).format(Date()),color=ink,fontSize=35.sp,fontWeight=FontWeight.Light); androidx.compose.material3.Text(date.substringBefore(","),color=ink.copy(alpha=.8f),fontSize=10.sp) }
   }
   Spacer(Modifier.height(15.dp))
   LazyVerticalGrid(columns=GridCells.Fixed(4),modifier=Modifier.weight(1f).pointerInput(page,pages.size){var d=0f;detectHorizontalDragGestures(onHorizontalDrag={c,a->d+=a;c.consume()},onDragEnd={if(d < -55)page=(page+1).coerceAtMost(pages.lastIndex);if(d>55)page=(page-1).coerceAtLeast(0);d=0f})},horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(16.dp),contentPadding=PaddingValues(bottom=8.dp)){
    items(shown,key={it.packageName}){app->Column(Modifier.fillMaxWidth().clickable{launch(app.packageName)},horizontalAlignment=Alignment.CenterHorizontally){AppIcon(app,57);Spacer(Modifier.height(5.dp));androidx.compose.material3.Text(app.label,color=ink,fontSize=10.sp,maxLines=1,textAlign=TextAlign.Center)}}
   }
   Row(Modifier.fillMaxWidth().padding(bottom=8.dp),horizontalArrangement=Arrangement.Center){pages.forEachIndexed{i,_->Box(Modifier.padding(horizontal=3.dp).size(if(i==page)6.dp else 5.dp).clip(CircleShape).background(if(i==page)ink else ink.copy(alpha=.4f)).clickable{page=i})}}
   Row(Modifier.fillMaxWidth().height(40.dp).clip(CircleShape).background(Color.White.copy(alpha=.20f)).border(1.dp,stroke,CircleShape).clickable{library=true},horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically){androidx.compose.material3.Text("⌕   Ara",color=ink,fontSize=14.sp)}
   Spacer(Modifier.height(9.dp))
   Row(Modifier.fillMaxWidth().height(79.dp).shadow(10.dp,RoundedCornerShape(28.dp)).clip(RoundedCornerShape(28.dp)).background(Brush.verticalGradient(listOf(Color.White.copy(alpha=.32f),Color.White.copy(alpha=.14f)))).border(1.dp,stroke,RoundedCornerShape(28.dp)).padding(horizontal=10.dp),horizontalArrangement=Arrangement.SpaceEvenly,verticalAlignment=Alignment.CenterVertically){dock.forEach{a->Box(Modifier.clickable{launch(a.packageName)}){AppIcon(a,53)}}}
   Spacer(Modifier.height(8.dp));Box(Modifier.fillMaxWidth().height(5.dp),contentAlignment=Alignment.Center){Box(Modifier.width(45.dp).height(4.dp).clip(CircleShape).background(ink))}
  }
  Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(18.dp).pointerInput(Unit){var d=0f;detectVerticalDragGestures(onVerticalDrag={c,a->d+=a;c.consume()},onDragEnd={if(d>30)control=true;d=0f})})
 }
 if(library) Dialog(onDismissRequest={library=false;query=""},properties=DialogProperties(usePlatformDefaultWidth=false)){
  Column(Modifier.fillMaxSize().background(Color(0xF2162034)).statusBarsPadding().navigationBarsPadding().padding(20.dp)){
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){androidx.compose.material3.Text("Uygulama Arşivi",color=ink,fontSize=26.sp,fontWeight=FontWeight.Bold);androidx.compose.material3.Text("Kapat",color=Color(0xFFB9D9FF),modifier=Modifier.clickable{library=false;query=""})}
   Spacer(Modifier.height(16.dp))
   Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(Color.White.copy(alpha=.13f)).padding(13.dp)){androidx.compose.material3.Text("⌕  ",color=ink);Box{if(query.isEmpty())androidx.compose.material3.Text("Uygulamalarda Ara",color=ink.copy(alpha=.6f));BasicTextField(query,{query=it},singleLine=true,textStyle=TextStyle(color=ink,fontSize=15.sp))}}
   Spacer(Modifier.height(16.dp))
   LazyVerticalGrid(columns=GridCells.Fixed(4),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(18.dp)){items(apps.filter{it.label.contains(query,true)},key={it.packageName}){a->Column(Modifier.fillMaxWidth().clickable{launch(a.packageName);library=false;query=""},horizontalAlignment=Alignment.CenterHorizontally){AppIcon(a,55);Spacer(Modifier.height(5.dp));androidx.compose.material3.Text(a.label,color=ink,fontSize=10.sp,maxLines=1,textAlign=TextAlign.Center)}}}
  }
 }
 if(control) Dialog(onDismissRequest={control=false},properties=DialogProperties(usePlatformDefaultWidth=false)){
  Column(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF354D72),Color(0xF51B263D),Color(0xF011192A)))).statusBarsPadding().navigationBarsPadding().padding(20.dp)){
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){androidx.compose.material3.Text("Kontrol Merkezi",color=ink,fontSize=25.sp,fontWeight=FontWeight.Bold);androidx.compose.material3.Text("Bitti",color=Color(0xFFBBD9FF),modifier=Modifier.clickable{control=false})}
   Spacer(Modifier.height(20.dp))
   Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){
    Column(Modifier.weight(1f).height(190.dp).clip(RoundedCornerShape(24.dp)).background(Color.White.copy(alpha=.15f)).padding(12.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
     androidx.compose.material3.Text("Bağlantılar",color=ink,fontWeight=FontWeight.SemiBold)
     Action("Wi-Fi","◉"){context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS))}
     Action("Bluetooth","ᛒ"){context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))}
     Action("Uçak modu","✈"){context.startActivity(Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS))}
    }
    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(10.dp)){
     ActionCard("Odak","◐"){context.startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS))}
     ActionCard("Ekran","☼"){context.startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS))}
     ActionCard("Ses","♫"){context.startActivity(Intent(Settings.ACTION_SOUND_SETTINGS))}
    }
   }
   Spacer(Modifier.height(12.dp))
   Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color.White.copy(alpha=.15f)).padding(14.dp)){androidx.compose.material3.Text("Parlaklık ve medya",color=ink,fontWeight=FontWeight.SemiBold);androidx.compose.material3.Text("Android'in korumalı sistem kontrolleri için cihaz ayarları açılır.",color=ink.copy(alpha=.75f),fontSize=12.sp);Action("Ayarları aç","⚙"){context.startActivity(Intent(Settings.ACTION_SETTINGS))}}
   Spacer(Modifier.weight(1f));androidx.compose.material3.Text("Bazı sistem anahtarları Android tarafından korunur.",color=ink.copy(alpha=.65f),fontSize=11.sp)
  }
 }
}

private fun time(pattern:String)=SimpleDateFormat(pattern,Locale("tr","TR")).format(Date())

@Composable private fun Wallpaper(){
 Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF172B50),Color(0xFF557BA7),Color(0xFFB8A9C8),Color(0xFFE6C6D2)))))
 Box(Modifier.offset(x=(-85).dp,y=120.dp).size(290.dp).background(Color(0xFF80D5F2).copy(alpha=.55f),CircleShape))
 Box(Modifier.offset(x=185.dp,y=310.dp).size(280.dp).background(Color(0xFFFFB9D1).copy(alpha=.48f),CircleShape))
 Box(Modifier.offset(x=20.dp,y=590.dp).size(300.dp).background(Color(0xFF5C6EAA).copy(alpha=.45f),CircleShape))
}
@Composable private fun Widget(modifier:Modifier=Modifier,content:@Composable ColumnScope.()->Unit){Column(modifier.clip(RoundedCornerShape(23.dp)).background(Brush.linearGradient(listOf(Color.White.copy(alpha=.29f),Color.White.copy(alpha=.11f)))).border(1.dp,stroke,RoundedCornerShape(23.dp)).padding(12.dp),verticalArrangement=Arrangement.spacedBy(2.dp),content=content)}
@Composable private fun CircleAction(symbol:String,onClick:()->Unit){Box(Modifier.size(43.dp).clip(CircleShape).background(Color.White.copy(alpha=.18f)).border(1.dp,stroke,CircleShape).clickable(onClick=onClick),contentAlignment=Alignment.Center){androidx.compose.material3.Text(symbol,color=ink,fontSize=24.sp)}}
@Composable private fun AppIcon(app:LaunchApp,size:Int){
 val bitmap=remember(app.icon){val b=android.graphics.Bitmap.createBitmap(144,144,android.graphics.Bitmap.Config.ARGB_8888);val c=android.graphics.Canvas(b);app.icon.setBounds(0,0,144,144);app.icon.draw(c);b.asImageBitmap()}
 Box(Modifier.size(size.dp).shadow(5.dp,RoundedCornerShape(17.dp)).clip(RoundedCornerShape(17.dp)).background(Color.White.copy(alpha=.12f)).border(.6.dp,Color.White.copy(alpha=.24f),RoundedCornerShape(17.dp))){Image(bitmap,contentDescription=app.label,modifier=Modifier.fillMaxSize())}
}
@Composable private fun Action(label:String,symbol:String,onClick:()->Unit){Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha=.10f)).clickable(onClick=onClick).padding(8.dp),verticalAlignment=Alignment.CenterVertically){androidx.compose.material3.Text(symbol,color=ink,fontSize=16.sp);Spacer(Modifier.width(8.dp));androidx.compose.material3.Text(label,color=ink,fontSize=11.sp)}}
@Composable private fun ActionCard(label:String,symbol:String,onClick:()->Unit){Row(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(20.dp)).background(Color.White.copy(alpha=.15f)).border(1.dp,stroke,RoundedCornerShape(20.dp)).clickable(onClick=onClick).padding(12.dp),verticalAlignment=Alignment.CenterVertically){androidx.compose.material3.Text(symbol,color=ink,fontSize=21.sp);Spacer(Modifier.width(8.dp));androidx.compose.material3.Text(label,color=ink,fontWeight=FontWeight.Medium)}}
