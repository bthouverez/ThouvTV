package fr.thouv.hello

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.text.format.DateFormat
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

/**
 * Réglages des parents (ouverts en tapant le code parent sur l'accueil) :
 * choisir l'exercice et les tables, le temps par question et le score qui débloque la télé
 * (réglés pour chaque exercice), débloquer ou rebloquer la télé, changer le code parent.
 *
 * Sans activité pendant 5 min, on revient à l'accueil, pour que l'enfant ne tombe pas sur les réglages.
 *
 * Au premier lancement (pas encore de code parent), l'écran s'ouvre tout seul
 * et on ne peut pas en sortir avant d'avoir choisi un code.
 */
class ConfigActivity : Activity() {
    private companion object {
        const val IDLE_LIMIT_MS = 5 * 60 * 1000L
    }

    // Retour automatique à l'accueil. elapsedRealtime compte aussi le temps de veille de la télé.
    private val handler = Handler(Looper.getMainLooper())
    private var lastActivity = SystemClock.elapsedRealtime()
    private val idleCheck = Runnable { checkIdle() }

    private val moduleButtons by lazy {
        mapOf(
            Module.DOUBLES to findViewById<Button>(R.id.module_doubles),
            Module.MULTIPLICATIONS to findViewById<Button>(R.id.module_multiplications),
            Module.CALCULS to findViewById<Button>(R.id.module_calculs),
        )
    }
    private val tableButtons = mutableMapOf<Int, Button>()

    // Changement de code : null = pas en cours ; sinon les chiffres tapés,
    // et le premier code saisi quand on attend la confirmation.
    private var newCode: String? = null
    private var firstEntry: String? = null

    private val setup get() = !Settings.hasParentCode(this)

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
        buildTableButtons()
        stepper(R.id.seconds_less, R.id.seconds_more) { step ->
            val module = Settings.module(this)
            Settings.setSeconds(this, module, Settings.seconds(this, module) + step * Settings.SECONDS_STEP)
        }
        stepper(R.id.score_less, R.id.score_more) { step ->
            val module = Settings.module(this)
            Settings.setMinScore(this, module, Settings.minScore(this, module) + step)
        }
        findViewById<Button>(R.id.unlock).apply {
            zoomOnFocus()
            setOnClickListener { Lock.addHour(this@ConfigActivity); refresh() }
        }
        findViewById<Button>(R.id.lock).apply {
            zoomOnFocus()
            setOnClickListener { Lock.lock(this@ConfigActivity); refresh() }
        }
        findViewById<Button>(R.id.change_code).apply {
            zoomOnFocus()
            setOnClickListener { startCodeEntry() }
        }
        findViewById<Button>(R.id.back).apply {
            zoomOnFocus()
            setOnClickListener { leave() }
        }

        if (setup) startCodeEntry()
        refresh()
        if (setup) findViewById<Button>(R.id.change_code).requestFocus()
        else moduleButtons.getValue(Settings.module(this)).requestFocus()
    }

    override fun onResume() {
        super.onResume()
        checkIdle()
    }

    override fun onPause() {
        handler.removeCallbacks(idleCheck)
        super.onPause()
    }

    /** Appelé par Android à chaque touche de la télécommande. */
    override fun onUserInteraction() {
        super.onUserInteraction()
        lastActivity = SystemClock.elapsedRealtime()
    }

    /** Ferme les réglages après 5 min sans activité (sauf au premier lancement, où il faut un code). */
    private fun checkIdle() {
        handler.removeCallbacks(idleCheck)
        val left = lastActivity + IDLE_LIMIT_MS - SystemClock.elapsedRealtime()
        when {
            left > 0 -> handler.postDelayed(idleCheck, left)
            setup -> handler.postDelayed(idleCheck, IDLE_LIMIT_MS)
            else -> finish()
        }
    }

    /** Une case par table (× 0 … × 10) : OK coche ou décoche. Il en reste toujours au moins une. */
    private fun buildTableButtons() {
        val row = findViewById<LinearLayout>(R.id.tables)
        val density = resources.displayMetrics.density
        for (t in 0..10) {
            val button = Button(this).apply {
                text = "× $t"
                textSize = 18f
                isAllCaps = false
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, 0)
                setTextColor(0xFF4A2A7A.toInt())
                setBackgroundResource(R.drawable.btn_toggle)
                zoomOnFocus()
                setOnClickListener {
                    val tables = Settings.tables(this@ConfigActivity).toMutableSet()
                    if (t in tables) tables -= t else tables += t
                    if (tables.isEmpty()) {
                        toast("Il faut garder au moins une table")
                    } else {
                        Settings.setTables(this@ConfigActivity, tables)
                    }
                    refresh()
                }
            }
            tableButtons[t] = button
            row.addView(button, LinearLayout.LayoutParams((66 * density).toInt(), (46 * density).toInt()).apply {
                marginStart = (5 * density).toInt()
                marginEnd = marginStart
            })
        }
    }

    /** Boutons − et + : [change] reçoit -1 ou +1. */
    private fun stepper(less: Int, more: Int, change: (Int) -> Unit) {
        mapOf(less to -1, more to 1).forEach { (id, step) ->
            findViewById<Button>(id).apply {
                zoomOnFocus()
                setOnClickListener { change(step); refresh() }
            }
        }
    }

    private fun refresh() {
        val current = Settings.module(this)
        moduleButtons.forEach { (module, button) ->
            button.text = if (module == current) "✅ ${module.shortName}" else module.shortName
        }

        // Le choix des tables n'a de sens que pour le module des tables
        val tablesVisibility = if (current == Module.MULTIPLICATIONS) View.VISIBLE else View.GONE
        findViewById<View>(R.id.tables_label).visibility = tablesVisibility
        findViewById<View>(R.id.tables).visibility = tablesVisibility
        val tables = Settings.tables(this)
        tableButtons.forEach { (t, button) -> button.isSelected = t in tables }

        findViewById<TextView>(R.id.seconds).text = "${Settings.seconds(this, current)} s"
        val minScore = Settings.minScore(this, current)
        findViewById<TextView>(R.id.min_score).text = "$minScore/${Settings.QUESTIONS}"

        findViewById<TextView>(R.id.title).text =
            if (setup) "👋 Bienvenue ! Choisis d'abord un code parent" else "⚙️ Réglages des parents"

        findViewById<TextView>(R.id.lock_status).text =
            if (Lock.isUnlocked(this)) "Télé : 🔓 débloquée jusqu'à " + DateFormat.format("HH:mm", Lock.unlockedUntil(this))
            else "Télé : 🔒 bloquée (il faut $minScore/${Settings.QUESTIONS})"

        val typing = newCode
        findViewById<TextView>(R.id.code_status).text = when {
            typing == null -> "Code parent : ${Settings.parentCode(this)}"
            firstEntry == null -> "Tape le nouveau code (4 chiffres) : ${slots(typing)}"
            else -> "Tape-le encore pour confirmer : ${slots(typing)}"
        }
    }

    private fun startCodeEntry() {
        newCode = ""
        firstEntry = null
        refresh()
    }

    /** Retour à l'accueil, sauf s'il n'y a pas encore de code parent. */
    private fun leave() {
        if (setup) {
            toast("🔑 Choisis d'abord un code parent avec les chiffres de la télécommande")
            startCodeEntry()
        } else {
            finish()
        }
    }

    /** « 02 _ _ » pendant la saisie. */
    private fun slots(typed: String) =
        (typed.map { it.toString() } + List(Settings.CODE_LENGTH - typed.length) { "_" }).joinToString(" ")

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val typing = newCode
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            if (typing != null && !setup) {
                newCode = null // annule le changement de code
                refresh()
            } else {
                leave()
            }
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
                newCode = null
                firstEntry = null
            } else {
                toast("❌ Les deux codes ne sont pas pareils, recommence")
                startCodeEntry()
                if (!setup) newCode = null
            }
        }
        refresh()
        return true
    }

    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_LONG).show()
}
