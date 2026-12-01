package com.todoenuno.max
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import android.view.WindowManager.LayoutParams
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
class FloatingBubbleService : Service() {
 private lateinit var wm: WindowManager
 private var bubble: android.view.View? = null
 private var panel: android.view.View? = null
 override fun onCreate() {
  super.onCreate()
  wm = getSystemService(WINDOW_SERVICE) as WindowManager
  val type = if (Build.VERSION.SDK_INT >= 26) LayoutParams.TYPE_APPLICATION_OVERLAY else LayoutParams.TYPE_PHONE
  val params = LayoutParams(58, 58, type, LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT).apply { gravity = Gravity.END or Gravity.CENTER_VERTICAL }
  bubble = Button(this).apply { text = "✦"; textSize = 22f; setOnClickListener { toggle(type) } }
  wm.addView(bubble, params)
 }
 private fun toggle(type: Int) {
  panel?.let { wm.removeView(it); panel = null; return }
  val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(16,16,16,16); setBackgroundColor(0xFF202334.toInt()) }
  val title = TextView(this).apply { text = "TodoEnUno MAX"; textSize = 18f; setTextColor(0xFFFFFFFF.toInt()) }
  val search = EditText(this).apply { hint = "Buscar herramienta"; setSingleLine(true) }
  root.addView(title); root.addView(search)
  val names = listOf("Clima","Calculadora","Porcentajes","Notas","Conversor","Temporizador","Favoritos")
  val buttons = mutableListOf<Button>()
  names.forEach { name ->
   val b = Button(this).apply { text = name; setOnClickListener { open(name); wm.removeView(root); panel = null } }
   buttons.add(b); root.addView(b)
  }
  search.addTextChangedListener(SimpleTextWatcher { q -> buttons.forEachIndexed { i,b -> b.visibility = if(names[i].contains(q,true)) android.view.View.VISIBLE else android.view.View.GONE } })
  root.addView(Button(this).apply { text = "Cerrar"; setOnClickListener { wm.removeView(root); panel = null } })
  val pp = LayoutParams(300, LayoutParams.WRAP_CONTENT, type, LayoutParams.FLAG_NOT_FOCUSABLE or LayoutParams.FLAG_ALT_FOCUSABLE_IM, PixelFormat.TRANSLUCENT).apply { gravity = Gravity.END or Gravity.CENTER_VERTICAL }
  wm.addView(root, pp); panel = root
 }
 private fun open(tool: String) {
  startActivity(Intent(this, MainActivity::class.java).putExtra("tool",tool).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
 }
 override fun onDestroy() { bubble?.let { wm.removeView(it) }; panel?.let { wm.removeView(it) }; super.onDestroy() }
 override fun onBind(intent: Intent?): IBinder? = null
}
