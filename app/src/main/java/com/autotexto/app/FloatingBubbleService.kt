package com.autotexto.app

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class FloatingBubbleService : Service() {
    private lateinit var wm: WindowManager
    private var bubble: TextView? = null
    private var panel: View? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var panelParams: WindowManager.LayoutParams? = null

    private val prefs by lazy { getSharedPreferences("autotexto", MODE_PRIVATE) }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun overlayType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else WindowManager.LayoutParams.TYPE_PHONE

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        showBubble()
    }

    private fun showBubble() {
        val type = overlayType()
        bubbleParams = WindowManager.LayoutParams(
            dp(58), dp(58), type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(18)
            y = dp(220)
        }

        bubble = TextView(this).apply {
            text = "AT"
            textSize = 17f
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0xFF168653.toInt())
                setStroke(dp(2), 0xFFFFFFFF.toInt())
            }
            elevation = dp(8).toFloat()
            contentDescription = "Abrir panel AutoTexto"
            setOnClickListener { togglePanel() }
            setOnTouchListener(object : View.OnTouchListener {
                private var downX = 0f
                private var downY = 0f
                private var startX = 0
                private var startY = 0
                private var moved = false

                override fun onTouch(v: View, event: MotionEvent): Boolean {
                    val p = bubbleParams ?: return false
                    when (event.action) {
                        MotionEvent.ACTION_DOWN -> {
                            downX = event.rawX
                            downY = event.rawY
                            startX = p.x
                            startY = p.y
                            moved = false
                            return true
                        }
                        MotionEvent.ACTION_MOVE -> {
                            val dx = (event.rawX - downX).toInt()
                            val dy = (event.rawY - downY).toInt()
                            if (kotlin.math.abs(dx) + kotlin.math.abs(dy) > dp(7)) moved = true
                            p.x = startX + dx
                            p.y = startY + dy
                            wm.updateViewLayout(v, p)
                            return true
                        }
                        MotionEvent.ACTION_UP -> {
                            if (!moved) v.performClick()
                            return true
                        }
                    }
                    return false
                }
            })
        }
        wm.addView(bubble, bubbleParams)
    }

    private fun togglePanel() {
        if (panel == null) showPanel() else hidePanel()
    }

    private fun showPanel() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = GradientDrawable().apply {
                setColor(0xFF17231C.toInt())
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), 0xFF39845D.toInt())
            }
            elevation = dp(14).toFloat()
        }

        val title = TextView(this).apply {
            text = "AutoTexto · Panel flotante"
            textSize = 17f
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(0, 0, 0, dp(8))
        }
        root.addView(title)

        val messageInput = EditText(this).apply {
            setText(prefs.getString("message", "Hola {nombre}, ") ?: "")
            hint = "Mensaje. Usá {nombre} y {hoy}"
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFFB7C8BC.toInt())
            setBackgroundColor(0xFF26372D.toInt())
            minLines = 3
            maxLines = 5
            gravity = Gravity.TOP
            textSize = 14f
        }
        root.addView(messageInput, LinearLayout.LayoutParams(-1, dp(104)))

        val contactsInput = EditText(this).apply {
            setText(prefs.getString("contacts", "") ?: "")
            hint = "Un contacto por línea: Nombre, 54911..."
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFFB7C8BC.toInt())
            setBackgroundColor(0xFF26372D.toInt())
            minLines = 4
            maxLines = 7
            gravity = Gravity.TOP
            textSize = 14f
        }
        val contactsLp = LinearLayout.LayoutParams(-1, dp(130))
        contactsLp.topMargin = dp(8)
        root.addView(contactsInput, contactsLp)

        val prefixInput = EditText(this).apply {
            setText(prefs.getString("prefix", "") ?: "")
            hint = "Prefijo internacional opcional (ej. 549)"
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFFB7C8BC.toInt())
            setBackgroundColor(0xFF26372D.toInt())
            inputType = android.text.InputType.TYPE_CLASS_PHONE
            textSize = 14f
        }
        val prefixLp = LinearLayout.LayoutParams(-1, dp(48))
        prefixLp.topMargin = dp(7)
        root.addView(prefixInput, prefixLp)

        val info = TextView(this).apply {
            text = "Podés cargar todos los contactos, uno por línea. Se prepara un mensaje por vez y confirmás el envío en WhatsApp."
            textSize = 11f
            setTextColor(0xFFD1DED5.toInt())
            setPadding(0, dp(6), 0, dp(8))
        }
        root.addView(info)

        val row1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val saveButton = makeButton("Guardar")
        val prepareButton = makeButton("Preparar")
        row1.addView(saveButton, LinearLayout.LayoutParams(0, dp(44), 1f).apply { marginEnd = dp(6) })
        row1.addView(prepareButton, LinearLayout.LayoutParams(0, dp(44), 1f))
        root.addView(row1)

        val row2 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(7), 0, 0)
        }
        val nextButton = makeButton("Siguiente")
        val closeButton = makeButton("Cerrar")
        row2.addView(nextButton, LinearLayout.LayoutParams(0, dp(44), 1f).apply { marginEnd = dp(6) })
        row2.addView(closeButton, LinearLayout.LayoutParams(0, dp(44), 1f))
        root.addView(row2)

        saveButton.setOnClickListener {
            saveInputs(messageInput.text.toString(), contactsInput.text.toString(), prefixInput.text.toString())
            Toast.makeText(this, "Configuración guardada", Toast.LENGTH_SHORT).show()
        }
        prepareButton.setOnClickListener {
            saveInputs(messageInput.text.toString(), contactsInput.text.toString(), prefixInput.text.toString())
            prepareCurrent()
        }
        nextButton.setOnClickListener {
            saveInputs(messageInput.text.toString(), contactsInput.text.toString(), prefixInput.text.toString())
            val contacts = parseContacts(prefs.getString("contacts", "") ?: "")
            if (contacts.isEmpty()) {
                Toast.makeText(this, "Agregá al menos un contacto válido", Toast.LENGTH_SHORT).show()
            } else {
                val next = (prefs.getInt("index", 0) + 1).coerceAtMost(contacts.lastIndex)
                prefs.edit().putInt("index", next).apply()
                prepareCurrent()
            }
        }
        closeButton.setOnClickListener { hidePanel() }

        val scroll = ScrollView(this).apply { isFillViewport = true; addView(root) }
        panelParams = WindowManager.LayoutParams(
            dp(330), dp(500), overlayType(),
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        }
        panel = scroll
        try {
            wm.addView(panel, panelParams)
        } catch (_: Exception) {
            panel = null
            Toast.makeText(this, "Android no permitió mostrar el panel. Revisá el permiso de ventanas flotantes.", Toast.LENGTH_LONG).show()
        }
    }

    private fun makeButton(label: String): Button = Button(this).apply {
        text = label
        isAllCaps = false
        textSize = 12f
    }

    private fun saveInputs(message: String, contacts: String, prefix: String) {
        prefs.edit()
            .putString("message", message)
            .putString("contacts", contacts)
            .putString("prefix", prefix.filter(Char::isDigit))
            .apply()
    }

    private fun prepareCurrent() {
        val message = prefs.getString("message", "") ?: ""
        val contacts = parseContacts(prefs.getString("contacts", "") ?: "")
        if (message.isBlank() || contacts.isEmpty()) {
            Toast.makeText(this, "Completá el mensaje y cargá contactos como Nombre, número", Toast.LENGTH_LONG).show()
            return
        }
        val index = prefs.getInt("index", 0).coerceIn(0, contacts.lastIndex)
        prefs.edit().putInt("index", index).apply()
        val contact = contacts[index]
        val today = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale("es", "AR")).format(java.util.Date())
        val personalized = message
            .replace(Regex("\\{nombre}", RegexOption.IGNORE_CASE), contact.first.ifBlank { contact.second })
            .replace(Regex("\\{hoy}", RegexOption.IGNORE_CASE), today)
        val uri = Uri.parse("https://wa.me/${contact.second}")
            .buildUpon().appendQueryParameter("text", personalized).build()
        hidePanel()
        try {
            val whatsappIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                setPackage("com.whatsapp")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(whatsappIntent)
            prefs.edit().putLong("lastOpenedAt", System.currentTimeMillis()).apply()
        } catch (_: Exception) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                prefs.edit().putLong("lastOpenedAt", System.currentTimeMillis()).apply()
            } catch (_: Exception) {
                Toast.makeText(this, "No se pudo abrir WhatsApp. Verificá que esté instalado.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun parseContacts(raw: String): List<Pair<String, String>> {
        val seen = mutableSetOf<String>()
        return raw.lineSequence().mapNotNull { line ->
            val parts = line.split(',', ';', '\t', limit = 2)
            if (parts.size < 2) return@mapNotNull null
            val name = parts[0].trim()
            var phone = parts[1].filter(Char::isDigit).removePrefix("00")
            val prefix = (prefs.getString("prefix", "") ?: "").filter(Char::isDigit)
            if (phone.length in 7..10 && prefix.isNotEmpty()) phone = prefix + phone
            if (phone.length < 7 || !seen.add(phone)) null else name to phone
        }.toList()
    }

    private fun hidePanel() {
        panel?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        panel = null
        panelParams = null
    }

    override fun onDestroy() {
        hidePanel()
        bubble?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        bubble = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
