package fr.thouv.hello

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.format.DateFormat
import android.view.KeyEvent
import android.view.View
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

/** Accueil : bouton pour lancer une partie, état du verrou, et suivi des progrès. */
class MainActivity : Activity() {
    private lateinit var store: ScoreStore
    private var typedCode = "" // derniers chiffres tapés, pour reconnaître le code parent

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)
        store = ScoreStore(this)

        val start = findViewById<Button>(R.id.start)
        start.setOnClickListener { startActivity(Intent(this, QuizActivity::class.java)) }
        start.zoomOnFocus()

        val watch = findViewById<Button>(R.id.watch)
        watch.setOnClickListener { openTvHome() }
        watch.zoomOnFocus()
    }

    /** Code parent : taper les 4 chiffres sur la télécommande depuis l'accueil ouvre les réglages. Rien ne s'affiche. */
    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val digit = when (keyCode) {
            in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 -> keyCode - KeyEvent.KEYCODE_0
            in KeyEvent.KEYCODE_NUMPAD_0..KeyEvent.KEYCODE_NUMPAD_9 -> keyCode - KeyEvent.KEYCODE_NUMPAD_0
            else -> return super.onKeyDown(keyCode, event)
        }
        val code = Settings.parentCode(this) ?: return true
        typedCode = (typedCode + digit).takeLast(code.length)
        if (typedCode == code) {
            typedCode = ""
            startActivity(Intent(this, ConfigActivity::class.java))
        }
        return true
    }

    override fun onResume() {
        super.onResume()
        // Premier lancement : les parents doivent d'abord choisir leur code
        if (!Settings.hasParentCode(this)) {
            startActivity(Intent(this, ConfigActivity::class.java))
            return
        }
        refresh()
        findViewById<Button>(R.id.start).requestFocus()
    }

    private fun refresh() {
        val module = Settings.module(this)
        val sessions = store.sessions().filter { it.module == module }
        findViewById<TextView>(R.id.title).text = module.title
        findViewById<TextView>(R.id.grid_title).text = module.gridTitle

        val unlocked = Lock.isUnlocked(this)
        findViewById<TextView>(R.id.lock_status).text =
            if (unlocked) "🔓 Télé débloquée jusqu'à " + DateFormat.format("HH:mm", Lock.unlockedUntil(this))
            else "🔒 Fais ${Settings.minScore(this, module)}/${Settings.QUESTIONS} pour débloquer la télé !"
        findViewById<Button>(R.id.watch).visibility = if (unlocked) View.VISIBLE else View.GONE

        findViewById<TextView>(R.id.summary).text =
            if (sessions.isEmpty()) "Première partie ? Allez, on y va !"
            else "Parties jouées : ${sessions.size}   •   Meilleur score : ${sessions.maxOf { it.score }}/${sessions.first().total}"

        // Une case par double (1+1 … 10+10) ou par table (× 0 … × 10)
        val problems = module.problems()
        val grid = findViewById<LinearLayout>(R.id.grid)
        grid.removeAllViews()
        val groups = module.groups(this)
        for (g in groups) {
            val cell = TextView(this).apply {
                text = module.groupLabel(g)
                textSize = 18f
                gravity = Gravity.CENTER
                setTextColor(Color.parseColor("#333333"))
                background = GradientDrawable().apply {
                    cornerRadius = 10f * resources.displayMetrics.density
                    setColor(masteryColor(problems.filter { g in it.groups }))
                }
            }
            val size = ((if (groups.size > 10) 66 else 74) * resources.displayMetrics.density).toInt()
            grid.addView(cell, LinearLayout.LayoutParams(size, (size * 0.7).toInt()).apply {
                marginStart = (5 * resources.displayMetrics.density).toInt()
                marginEnd = marginStart
            })
        }

        // 3 dernières parties
        findViewById<TextView>(R.id.history).text =
            if (sessions.isEmpty()) ""
            else "Dernières parties\n" + sessions.takeLast(3).reversed().joinToString("\n") {
                val date = DateFormat.format("dd/MM 'à' HH:mm", it.time)
                "$date  —  ${it.score}/${it.total}" +
                    (it.durationMs?.let { d -> "  —  ⏱ ${formatDuration(d)}" } ?: "") +
                    "  ${stars(it.score, it.total)}"
            }
    }

    /** Vert si bien su, orange si moyen, rouge si à revoir, blanc si jamais posé. */
    private fun masteryColor(problems: List<Problem>): Int {
        val ok = problems.sumOf { store.successes(it) }
        val ko = problems.sumOf { store.failures(it) }
        if (ok + ko == 0) return Color.parseColor("#F0F0F0")
        val rate = ok.toFloat() / (ok + ko)
        return when {
            rate >= 0.8f -> Color.parseColor("#7BE495")
            rate >= 0.5f -> Color.parseColor("#FFC26B")
            else -> Color.parseColor("#FF8A80")
        }
    }
}
