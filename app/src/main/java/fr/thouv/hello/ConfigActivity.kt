package fr.thouv.hello

import android.app.Activity
import android.os.Bundle
import android.text.format.DateFormat
import android.view.KeyEvent
import android.widget.Button
import android.widget.TextView
import android.widget.Toast

/**
 * Réglages des parents (ouverts en tapant le code parent sur l'accueil) :
 * choisir l'exercice, débloquer ou rebloquer la télé, changer le code parent.
 */
class ConfigActivity : Activity() {
    private val moduleButtons by lazy {
        mapOf(
            Module.DOUBLES to findViewById<Button>(R.id.module_doubles),
            Module.MULTIPLICATIONS to findViewById<Button>(R.id.module_multiplications),
        )
    }

    // Changement de code : null = pas en cours ; sinon les chiffres tapés,
    // et le premier code saisi quand on attend la confirmation.
    private var newCode: String? = null
    private var firstEntry: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_config)

        moduleButtons.forEach { (module, button) ->
            button.zoomOnFocus()
            button.setOnClickListener {
                Settings.setModule(this, module)
                refresh()
            }
        }
        findViewById<Button>(R.id.unlock).apply {
            zoomOnFocus()
            setOnClickListener { Lock.unlock(this@ConfigActivity); refresh() }
        }
        findViewById<Button>(R.id.lock).apply {
            zoomOnFocus()
            setOnClickListener { Lock.lock(this@ConfigActivity); refresh() }
        }
        findViewById<Button>(R.id.change_code).apply {
            zoomOnFocus()
            setOnClickListener {
                newCode = ""
                firstEntry = null
                refresh()
            }
        }
        findViewById<Button>(R.id.back).apply {
            zoomOnFocus()
            setOnClickListener { finish() }
        }

        refresh()
        moduleButtons.getValue(Settings.module(this)).requestFocus()
    }

    private fun refresh() {
        val current = Settings.module(this)
        moduleButtons.forEach { (module, button) ->
            val name = if (module == Module.DOUBLES) "Les doubles 🧮" else "Les tables ✖️"
            button.text = if (module == current) "✅ $name" else name
        }

        findViewById<TextView>(R.id.lock_status).text =
            if (Lock.isUnlocked(this)) "Télé : 🔓 débloquée jusqu'à " + DateFormat.format("HH:mm", Lock.unlockedUntil(this))
            else "Télé : 🔒 bloquée (il faut 10/10)"

        val typing = newCode
        findViewById<TextView>(R.id.code_status).text = when {
            typing == null -> "Code parent : ${Settings.parentCode(this)}"
            firstEntry == null -> "Tape le nouveau code (4 chiffres) : ${slots(typing)}"
            else -> "Tape-le encore pour confirmer : ${slots(typing)}"
        }
    }

    /** « 02 _ _ » pendant la saisie. */
    private fun slots(typed: String) =
        (typed.map { it.toString() } + List(Settings.CODE_LENGTH - typed.length) { "_" }).joinToString(" ")

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val typing = newCode
        if (typing != null && keyCode == KeyEvent.KEYCODE_BACK) {
            newCode = null // annule le changement de code
            refresh()
            return true
        }
        val digit = when (keyCode) {
            in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 -> keyCode - KeyEvent.KEYCODE_0
            in KeyEvent.KEYCODE_NUMPAD_0..KeyEvent.KEYCODE_NUMPAD_9 -> keyCode - KeyEvent.KEYCODE_NUMPAD_0
            else -> return super.onKeyDown(keyCode, event)
        }
        if (typing == null) return true

        val code = typing + digit
        if (code.length < Settings.CODE_LENGTH) {
            newCode = code
        } else if (firstEntry == null) {
            firstEntry = code
            newCode = ""
        } else {
            if (code == firstEntry) {
                Settings.setParentCode(this, code)
                toast("🔑 Nouveau code parent : $code")
            } else {
                toast("❌ Les deux codes ne sont pas pareils, le code n'a pas changé")
            }
            newCode = null
            firstEntry = null
        }
        refresh()
        return true
    }

    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_LONG).show()
}
