package com.blackhalosociety.gaming
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val dark=Color(0xFF090A0D); private val panel=Color(0xFF17191F); private val silver=Color(0xFFD9DCE2); private val red=Color(0xFFB32636); private val muted=Color(0xFF9298A3)
class MainActivity:ComponentActivity(){override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent{App(this)}}}
private enum class Page(val title:String){HOME("Home"),GAMES("Games"),DEVICE("Device"),PROFILES("Profiles")}
@Composable private fun App(c:ComponentActivity){
 var page by remember{mutableStateOf(Page.HOME)}
 MaterialTheme(colorScheme=darkColorScheme(primary=red,background=dark,surface=panel,onSurface=silver)){
  Scaffold(containerColor=dark,bottomBar={NavigationBar(containerColor=panel){Page.values().forEach{p->NavigationBarItem(selected=page==p,onClick={page=p},icon={Text(p.title.take(1))},label={Text(p.title,fontSize=10.sp)})}}}){
   Column(Modifier.fillMaxSize().padding(it).padding(18.dp)){
    Text("BLACK HALO",color=silver,fontSize=12.sp,fontWeight=FontWeight.Bold,letterSpacing=3.sp)
    Text("GAMING",color=red,fontSize=27.sp,fontWeight=FontWeight.Black,letterSpacing=2.sp)
    Spacer(Modifier.height(20.dp))
    when(page){Page.HOME->Home(c);Page.GAMES->Games(c);Page.DEVICE->Device(c);Page.PROFILES->Profiles()}
   }
  }
 }
}
@Composable private fun Block(content:@Composable ColumnScope.()->Unit){Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=panel)){Column(Modifier.padding(16.dp),content=content)}}
@Composable private fun Home(c:Context){Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
 Block{Text("YOUR ARENA. YOUR RULES.",color=silver,fontSize=25.sp,fontWeight=FontWeight.Bold);Text("Different Minds. One Vision.",color=red)}
 Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){Card(Modifier.weight(1f),colors=CardDefaults.cardColors(containerColor=panel)){Column(Modifier.padding(14.dp)){Text("BATTERY",color=muted);Text(battery(c),color=silver,fontSize=22.sp)}};Card(Modifier.weight(1f),colors=CardDefaults.cardColors(containerColor=panel)){Column(Modifier.padding(14.dp)){Text("MEMORY",color=muted);Text(memory(c),color=silver,fontSize=18.sp)}}}
 Block{Text("BLACK HALO GAMING v0.1",color=silver,fontWeight=FontWeight.Bold);Text("A Black Halo Society production.",color=muted);Text("Trinity Engine remains managed by ColorOS. This app does not modify privileged system controls.",color=muted,fontSize=11.sp)}
}}
private data class Game(val name:String,val pkg:String)
@Composable private fun Games(c:Context){
 val apps=remember{val i=Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);c.packageManager.queryIntentActivities(i,PackageManager.MATCH_ALL).map{Game(it.loadLabel(c.packageManager).toString(),it.activityInfo.packageName)}.distinctBy{it.pkg}.filter{it.pkg!=c.packageName}.sortedBy{it.name.lowercase()}}
 Column{Text("GAME LIBRARY • "+apps.size+" launchable apps",color=silver);LazyColumn{items(apps){g->Block{Text(g.name,color=silver,fontWeight=FontWeight.Bold);Text(g.pkg,color=muted,fontSize=10.sp);Text("LAUNCH",color=red,modifier=Modifier.clickable{c.packageManager.getLaunchIntentForPackage(g.pkg)?.let(c::startActivity)})}}}}
}
@Composable private fun Device(c:Context){Column{Text("DEVICE PROFILE",color=silver,fontWeight=FontWeight.Bold);Block{Info("Model","CPH2565");Info("Processor","Snapdragon 680");Info("Graphics","Adreno 610");Info("RAM","8 GB specified");Info("Android",android.os.Build.VERSION.RELEASE);Info("Battery",battery(c));Info("Memory",memory(c))};Text("FPS, GPU load and thermal readings are not assumed available.",color=muted,fontSize=11.sp)}}
@Composable private fun Info(k:String,v:String){Row(Modifier.fillMaxWidth().padding(vertical=6.dp),horizontalArrangement=Arrangement.SpaceBetween){Text(k,color=muted);Text(v,color=silver)}}
@Composable private fun Profiles(){Column(verticalArrangement=Arrangement.spacedBy(10.dp)){Text("GAMING PROFILES",color=silver,fontWeight=FontWeight.Bold);listOf("Balanced","Battery conscious","Immersive").forEach{Block{Text(it,color=silver,fontWeight=FontWeight.Bold);Text("Preference preset only; no hardware tuning.",color=muted,fontSize=11.sp)}}}}
private fun battery(c:Context):String{val b=c.getSystemService(Context.BATTERY_SERVICE) as BatteryManager;val n=b.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);return if(n in 0..100)n.toString()+"%" else "Unavailable"}
private fun memory(c:Context):String{val a=c.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager;val m=ActivityManager.MemoryInfo();a.getMemoryInfo(m);return String.format("%.1f GB",m.totalMem/(1024.0*1024.0*1024.0))}
