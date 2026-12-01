package com.todoenuno.max

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import com.google.android.gms.location.LocationServices
import org.json.JSONObject
import java.net.URL
import java.util.concurrent.TimeUnit

private val Bg = Color(0xFF151827)
private val Panel = Color(0xFF202334)
private val Blue = Color(0xFF60A5FA)
private val Purple = Color(0xFFA78BFA)
private val Green = Color(0xFF34D399)

class MainActivity : ComponentActivity() {
 private val locationAsk = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
  if (result.values.any { it }) loadWeather()
 }
 private val voiceAsk = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
  val words = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
  if (!words.isNullOrBlank()) setContent { TodoScreen(this, intent.getStringExtra("tool").orEmpty(), words) }
 }
 override fun onCreate(savedInstanceState: Bundle?) {
  super.onCreate(savedInstanceState)
  createChannel()
  val request = PeriodicWorkRequestBuilder<BackupWorker>(24, TimeUnit.HOURS).build()
  WorkManager.getInstance(this).enqueueUniquePeriodicWork("todoenuno-backup", ExistingPeriodicWorkPolicy.KEEP, request)
  setContent { TodoScreen(this, intent.getStringExtra("tool").orEmpty()) }
 }
 fun activateBubble() {
  if (!Settings.canDrawOverlays(this)) {
   startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
  } else startService(Intent(this, FloatingBubbleService::class.java))
 }
 fun askWeather() {
  if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
      ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) loadWeather()
  else locationAsk.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
 }
 private fun loadWeather() {
  try {
   val client = LocationServices.getFusedLocationProviderClient(this)
   client.lastLocation.addOnSuccessListener { loc ->
    if (loc == null) return@addOnSuccessListener
    Thread {
     try {
      val url = "https://api.open-meteo.com/v1/forecast?latitude=${loc.latitude}&longitude=${loc.longitude}&current=temperature_2m,relative_humidity_2m,apparent_temperature,wind_speed_10m"
      val c = JSONObject(URL(url).readText()).getJSONObject("current")
      val message = "Ahora ${c.getDouble("temperature_2m")} °C · Sensación ${c.getDouble("apparent_temperature")} °C · Humedad ${c.getInt("relative_humidity_2m")}% · Viento ${c.getDouble("wind_speed_10m")} km/h"
      runOnUiThread { getSharedPreferences("todoenuno", MODE_PRIVATE).edit().putString("weather",message).apply(); recreate() }
     } catch (_: Exception) {}
    }.start()
   }
  } catch (_: SecurityException) {}
 }
 fun voiceSearch() {
  val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
   putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
   putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-AR")
   putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
  }
  try { voiceAsk.launch(i) } catch (_: Exception) {}
 }
 fun notifyQuick() {
  val n = NotificationCompat.Builder(this,"todoenuno")
   .setSmallIcon(android.R.drawable.ic_menu_compass).setContentTitle("TodoEnUno MAX")
   .setContentText("Tus herramientas están listas").setAutoCancel(true).build()
  (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).notify(7,n)
 }
 private fun createChannel() {
  if (Build.VERSION.SDK_INT >= 26) (getSystemService(NotificationManager::class.java)).createNotificationChannel(
   NotificationChannel("todoenuno","TodoEnUno MAX",NotificationManager.IMPORTANCE_DEFAULT))
 }
}

@Composable
private fun TodoScreen(activity: MainActivity, initialTool: String, voiceQuery: String = "") {
 val prefs = remember { activity.getSharedPreferences("todoenuno", Context.MODE_PRIVATE) }
 var search by remember { mutableStateOf(voiceQuery) }
 var selected by remember { mutableStateOf(initialTool) }
 var note by remember { mutableStateOf(prefs.getString("note","") ?: "") }
 var favorite by remember { mutableStateOf(prefs.getStringSet("favorites", emptySet()) ?: emptySet()) }
 var a by remember { mutableStateOf("") }; var b by remember { mutableStateOf("") }
 var output by remember { mutableStateOf("") }
 val tools = listOf("Clima","Calculadora","Porcentajes","Notas","Conversor de unidades","Temporizador","Cronómetro","Generador de contraseñas","Regla de tres","Ingresos y gastos","Inventario","Brújula","Lupa","Grabadora de voz","Código QR","Escáner PDF","Archivos","Copias de seguridad")
 val visible = tools.filter { it.contains(search,true) }
 MaterialTheme(colorScheme = darkColorScheme(primary=Blue,secondary=Purple,tertiary=Green,background=Bg,surface=Panel)) {
  Column(Modifier.fillMaxSize().background(Bg).padding(16.dp)) {
   Text("TodoEnUno MAX", color=Color.White, fontSize=27.sp)
   Text("Tu caja de herramientas", color=Blue)
   Spacer(Modifier.height(12.dp))
   OutlinedTextField(search,{search=it},Modifier.fillMaxWidth(),singleLine=true,label={Text("Buscar cualquier herramienta")})
   Spacer(Modifier.height(8.dp))
   Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
    Button(onClick={activity.activateBubble()}) { Text("Burbuja flotante") }
    OutlinedButton(onClick={ activity.voiceSearch() }) { Text("Buscar por voz") }
    OutlinedButton(onClick={ activity.notifyQuick() }) { Text("Aviso") }
   }
   if (selected.isNotBlank()) {
    Card(Modifier.fillMaxWidth().padding(vertical=8.dp), colors=CardDefaults.cardColors(containerColor=Panel)) {
     Column(Modifier.padding(12.dp)) {
      Row(verticalAlignment=Alignment.CenterVertically) {
       Text(selected,color=Color.White,fontSize=19.sp,modifier=Modifier.weight(1f))
       TextButton(onClick={selected=""}) { Text("Volver") }
      }
      when(selected) {
       "Clima" -> {
        Text(prefs.getString("weather","Consulta el clima de tu ubicación con internet.") ?: "",color=Color.LightGray)
        Button(onClick=activity::askWeather) { Text("Consultar clima") }
       }
       "Notas" -> OutlinedTextField(note,{note=it;prefs.edit().putString("note",it).apply()},Modifier.fillMaxWidth(),label={Text("Nota guardada en el teléfono")},minLines=4)
       "Calculadora","Porcentajes","Regla de tres" -> {
        OutlinedTextField(a,{a=it},label={Text("Primer valor")})
        OutlinedTextField(b,{b=it},label={Text("Segundo valor")})
        Button(onClick={
         val x=a.toDoubleOrNull() ?: 0.0; val y=b.toDoubleOrNull() ?: 0.0
         output=when(selected) { "Porcentajes" -> "${x*y/100}"; "Regla de tres" -> if(y==0.0) "No se puede dividir por cero" else "${x/y}"; else -> "${x+y}" }
        }) { Text("Calcular") }
        Text(output,color=Green)
       }
       "Conversor de unidades" -> {
        OutlinedTextField(a,{a=it},label={Text("Metros")})
        Button(onClick={output="${(a.toDoubleOrNull() ?: 0.0)*100} centímetros"}) { Text("Convertir a centímetros") }
        Text(output,color=Green)
       }
       "Generador de contraseñas" -> {
        Button(onClick={output=(1..16).map { "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@" .random() }.joinToString("")}) { Text("Generar contraseña") }
        Text(output,color=Green)
       }
       else -> Text("Esta herramienta está en el catálogo y se incorporará en una actualización. Las funciones disponibles se abren desde aquí.",color=Color.LightGray)
      }
      TextButton(onClick={
       favorite = favorite.toMutableSet().apply { if(contains(selected)) remove(selected) else add(selected) }
       prefs.edit().putStringSet("favorites",favorite).apply()
      }) { Text(if(favorite.contains(selected)) "★ Quitar de favoritos" else "☆ Agregar a favoritos") }
     }
    }
   }
   Text("Herramientas",color=Purple,fontSize=18.sp)
   LazyVerticalGrid(columns=GridCells.Fixed(2),modifier=Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
    items(visible) { tool ->
     Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(15.dp),modifier=Modifier.fillMaxWidth().clickable { selected=tool }) {
      Column(Modifier.padding(14.dp)) {
       Text(tool,color=Color.White)
       Text(if(favorite.contains(tool)) "★ Favorito" else "Abrir herramienta",color=Blue,fontSize=12.sp)
      }
     }
    }
   }
   Text("Favoritos: ${favorite.joinToString().ifBlank { "Todavía no agregaste" }}",color=Color.LightGray,fontSize=11.sp)
  }
 }
}
