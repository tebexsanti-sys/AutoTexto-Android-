package com.autotexto.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.delay as coroutineDelay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AutoTextoScreen() }
    }
}

private data class Contact(val name: String, val phone: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AutoTextoScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("autotexto", 0) }
    var message by remember { mutableStateOf(prefs.getString("message", "Hola {nombre}, ") ?: "") }
    var contactsText by remember { mutableStateOf(prefs.getString("contacts", "") ?: "") }
    var newContactName by remember { mutableStateOf("") }
    var newContactPhone by remember { mutableStateOf("") }
    var prefix by remember { mutableStateOf(prefs.getString("prefix", "") ?: "") }
    var delay by remember { mutableFloatStateOf(prefs.getInt("delay", 20).toFloat()) }
    var index by remember { mutableIntStateOf(prefs.getInt("index", 0)) }
    var status by remember { mutableStateOf("Listo para preparar mensajes") }
    var queue by remember { mutableStateOf(parseContacts(contactsText, prefix)) }
    var bubbleEnabled by remember { mutableStateOf(false) }
    var lastOpenedAt by remember { mutableLongStateOf(prefs.getLong("lastOpenedAt", 0L)) }
    var secondsLeft by remember { mutableIntStateOf(0) }

    LaunchedEffect(lastOpenedAt, delay) {
        while (lastOpenedAt > 0L) {
            val remaining = ((lastOpenedAt + delay.toInt() * 1000L - System.currentTimeMillis() + 999L) / 1000L).toInt().coerceAtLeast(0)
            secondsLeft = remaining
            if (remaining == 0) break
            coroutineDelay(1000L)
        }
    }

    fun save() {
        prefs.edit().putString("message", message).putString("contacts", contactsText)
            .putString("prefix", prefix).putInt("delay", delay.toInt()).putInt("index", index).apply()
        queue = parseContacts(contactsText, prefix)
    }

    fun openCurrent() {
        save()
        queue = parseContacts(contactsText, prefix)
        if (message.isBlank() || queue.isEmpty()) {
            status = "Completá el mensaje y al menos un contacto válido."
            return
        }
        if (index !in queue.indices) index = 0
        val contact = queue[index]
        val text = message.replace(Regex("\\{nombre}", RegexOption.IGNORE_CASE), contact.name.ifBlank { contact.phone })
            .replace(Regex("\\{hoy}", RegexOption.IGNORE_CASE), java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale("es", "AR")).format(java.util.Date()))
        val uri = Uri.parse("https://wa.me/${contact.phone}").buildUpon().appendQueryParameter("text", text).build()
        try {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, uri).setPackage("com.whatsapp").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: Exception) {
                context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            lastOpenedAt = System.currentTimeMillis()
            prefs.edit().putLong("lastOpenedAt", lastOpenedAt).apply()
            status = "Mensaje preparado para ${contact.name.ifBlank { contact.phone }}. Revisalo y envialo desde WhatsApp."
        } catch (_: Exception) {
            status = "No se pudo abrir WhatsApp. Verificá que esté instalado."
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = androidx.compose.ui.graphics.Color(0xFF25A56A), background = androidx.compose.ui.graphics.Color(0xFF101713), surface = androidx.compose.ui.graphics.Color(0xFF19231D))) {
        Scaffold(topBar = { TopAppBar(title = { Text("AutoTexto", fontWeight = FontWeight.Bold) }, colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)) }) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Prepará mensajes personalizados para WhatsApp", style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(value = message, onValueChange = { message = it; save() }, label = { Text("Mensaje") }, supportingText = { Text("Podés usar {nombre} y {hoy}") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                OutlinedTextField(value = contactsText, onValueChange = { contactsText = it; save() }, label = { Text("Contactos: nombre, número") }, placeholder = { Text("Laura, 5491155550000\nPedro, 5491166660000") }, supportingText = { Text("Un contacto por línea. Se aceptan coma, punto y coma o tabulación.") }, modifier = Modifier.fillMaxWidth(), minLines = 5)
                Text("Agregar contacto individual", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = newContactName, onValueChange = { newContactName = it }, label = { Text("Nombre") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = newContactPhone, onValueChange = { newContactPhone = it.filter { ch -> ch.isDigit() || ch == '+' } }, label = { Text("Teléfono") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.weight(1f), singleLine = true)
                }
                Button(onClick = {
                    val phone = newContactPhone.filter(Char::isDigit)
                    if (phone.length < 7) {
                        status = "Ingresá un teléfono válido con código de país."
                    } else {
                        val entry = "${newContactName.trim().ifBlank { phone }}, $phone"
                        contactsText = if (contactsText.isBlank()) entry else contactsText.trimEnd() + "\n" + entry
                        newContactName = ""
                        newContactPhone = ""
                        save()
                        status = "Contacto agregado. Total: ${queue.size}"
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text("＋ Agregar contacto") }
                Text("Contactos válidos cargados: ${queue.size}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(value = prefix, onValueChange = { prefix = it.filter(Char::isDigit); save() }, label = { Text("Prefijo internacional opcional") }, placeholder = { Text("Ejemplo: 549") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Pausa configurada: ${delay.toInt()} segundos", fontWeight = FontWeight.SemiBold)
                        Slider(value = delay, onValueChange = { delay = it; save() }, valueRange = 5f..120f, steps = 22)
                        Text("La pausa es una referencia entre contactos. La app no envía mensajes automáticamente.", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = { index = 0; save(); openCurrent() }, modifier = Modifier.weight(1f)) { Icon(Icons.Default.PlayArrow, null); Spacer(Modifier.width(6.dp)); Text("Preparar mensaje") }
                    OutlinedButton(onClick = { index = 0; save(); status = "Proceso reiniciado" }) { Icon(Icons.Default.Stop, null); Text("Reiniciar") }
                }
                OutlinedButton(onClick = {
                    save()
                    if (queue.isEmpty()) status = "No hay contactos válidos."
                    else if (secondsLeft > 0) status = "Esperá ${secondsLeft} s antes de preparar el siguiente contacto."
                    else if (index < queue.lastIndex) { index++; save(); openCurrent() }
                    else status = "Llegaste al último contacto. Reiniciá para comenzar otra vez."
                }, enabled = secondsLeft == 0, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.SkipNext, null); Spacer(Modifier.width(6.dp)); Text(if (secondsLeft > 0) "Esperá ${secondsLeft} s" else "Siguiente contacto") }
                Text("Progreso: ${if (queue.isEmpty()) 0 else (index + 1).coerceAtMost(queue.size)} / ${queue.size}", fontWeight = FontWeight.SemiBold)
                LinearProgressIndicator(progress = if (queue.isEmpty()) 0f else (index + 1).toFloat().coerceAtMost(queue.size.toFloat()) / queue.size, modifier = Modifier.fillMaxWidth())
                Card(Modifier.fillMaxWidth()) { Text(status, Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium) }
                HorizontalDivider()
                Text("Burbuja flotante", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Abre un panel flotante para editar el mensaje, cargar contactos y preparar el siguiente sin volver a esta pantalla.", style = MaterialTheme.typography.bodySmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = bubbleEnabled, onCheckedChange = { enabled ->
                        bubbleEnabled = enabled
                        if (enabled) {
                            if (!Settings.canDrawOverlays(context)) {
                                context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")))
                                status = "Activá ‘Permitir mostrar sobre otras apps’ y volvé a AutoTexto. Luego activá la burbuja."
                                bubbleEnabled = false
                            } else {
                                context.startService(Intent(context, FloatingBubbleService::class.java))
                                status = "Burbuja activada."
                            }
                        } else {
                            context.stopService(Intent(context, FloatingBubbleService::class.java))
                            status = "Burbuja desactivada."
                        }
                    })
                    Spacer(Modifier.width(8.dp)); Text("Activar burbuja")
                }
                Text("Los mensajes se abren en WhatsApp para que los revises y confirmes manualmente. AutoTexto no pulsa Enviar ni realiza envíos en segundo plano.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

private fun parseContacts(raw: String, prefixRaw: String): List<Contact> {
    val prefix = prefixRaw.filter(Char::isDigit)
    val seen = mutableSetOf<String>()
    return raw.lineSequence().mapNotNull { line ->
        val parts = line.split(',', ';', '\t', limit = 2)
        if (parts.size < 2) return@mapNotNull null
        val name = parts[0].trim()
        var phone = parts[1].filter(Char::isDigit)
        if (phone.startsWith("00")) phone = phone.drop(2)
        if (phone.length in 7..10 && prefix.isNotEmpty()) phone = prefix + phone
        if (phone.length < 7 || !seen.add(phone)) null else Contact(name, phone)
    }.toList()
}
