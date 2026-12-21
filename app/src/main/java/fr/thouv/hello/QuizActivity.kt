package fr.thouv.hello

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.util.Log
import android.view.KeyEvent
import android.widget.TextView

/**
 * Une partie : 10 calculs différents, tirés au hasard dans l'exercice choisi par les parents
 * (les doubles, ou les tables de multiplication de 0 à 10).
 * La réponse se tape avec les touches chiffres de la télécommande, puis OK pour valider.
 * Flèche gauche (ou touche Suppr) pour effacer un chiffre.
 * Un chrono limite le temps de réponse : s'il arrive à zéro, la réponse compte comme fausse.
 */
class QuizActivity : Activity() {
    private val module by lazy { Settings.module(this) }
    private val questions by lazy { module.pick(this, Settings.QUESTIONS) }
    private val timeLimitMs by lazy { Settings.seconds(this, module) * 1000L } // réglé par les parents
    private val minScore by lazy { Settings.minScore(this, module) }
    private var index = 0
    private var score = 0
    private var typed = ""      // chiffres tapés pour la question en cours
    private var waiting = false // vrai pendant l'affichage de « Bravo » / « Oups »

    private lateinit var store: ScoreStore
    private lateinit var answer: TextView
    private lateinit var timerBar: View
    private lateinit var timerText: TextView
    private var deadline = 0L // instant (horloge système) où le temps est écoulé
    private var questionStart = 0L // instant où la question en cours s'est affichée
    private var totalMs = 0L // temps total passé à répondre (hors pauses « Bravo » / « Oups »)
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_quiz)
        store = ScoreStore(this)
        answer = findViewById(R.id.answer)
        timerBar = findViewById(R.id.timer_bar)
        timerText = findViewById(R.id.timer_text)
        timerBar.background = timerBar.background.mutate() // couleur modifiable sans toucher aux autres écrans
        timerBar.post { timerBar.pivotX = 0f } // la barre se vide vers la gauche
        showQuestion()
    }

    private fun showQuestion() {
        val problem = questions[index]
        waiting = false
        typed = ""
        findViewById<TextView>(R.id.progress).text = "Question ${index + 1} / ${questions.size}"
        findViewById<TextView>(R.id.score).text = "⭐ $score"
        findViewById<TextView>(R.id.question).apply {
            text = problem.before
            visibility = if (problem.before.isEmpty()) View.GONE else View.VISIBLE
        }
        findViewById<TextView>(R.id.question_after).apply {
            text = problem.after
            visibility = if (problem.after.isEmpty()) View.GONE else View.VISIBLE
        }
        // lu par les tests automatiques (adb logcat)
        Log.d("Quiz", "question ${problem.before} ? ${problem.after} => ${problem.answer}")
        findViewById<TextView>(R.id.feedback).text = ""
        answer.setBackgroundResource(R.drawable.answer_box)
        refreshAnswer()
        startTimer()
    }

    // ---------- Chrono ----------

    private val tick = object : Runnable {
        override fun run() {
            val left = deadline - SystemClock.uptimeMillis()
            if (left <= 0) {
                drawTimer(0)
                validate(timedOut = true)
            } else {
                drawTimer(left)
                handler.postDelayed(this, 50)
            }
        }
    }

    private fun startTimer() {
        questionStart = SystemClock.uptimeMillis()
        deadline = questionStart + timeLimitMs
        handler.removeCallbacks(tick)
        handler.post(tick)
    }

    private fun stopTimer() = handler.removeCallbacks(tick)

    /** Barre verte, puis orange sous 5 s, puis rouge sous 3 s. */
    private fun drawTimer(leftMs: Long) {
        val ratio = leftMs.toFloat() / timeLimitMs
        timerBar.scaleX = ratio
        val color = when {
            leftMs <= 3_000 -> "#E74C3C"
            leftMs <= 5_000 -> "#FFA62B"
            else -> "#2ECC71"
        }
        (timerBar.background as GradientDrawable).setColor(Color.parseColor(color))
        timerText.text = "⏱ ${(leftMs + 999) / 1000}"
    }

    private fun refreshAnswer() {
        answer.text = typed.ifEmpty { "?" }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (waiting) return super.onKeyDown(keyCode, event)

        val digit = when (keyCode) {
            in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 -> keyCode - KeyEvent.KEYCODE_0
            in KeyEvent.KEYCODE_NUMPAD_0..KeyEvent.KEYCODE_NUMPAD_9 -> keyCode - KeyEvent.KEYCODE_NUMPAD_0
            else -> null
        }
        when {
            digit != null -> {
                // 0 est une vraie réponse (3 × 0), mais « 05 » devient « 5 »
                if (typed == "0") typed = ""
                if (typed.length < module.maxDigits) {
                    typed += digit
                    refreshAnswer()
                }
                return true
            }
            keyCode == KeyEvent.KEYCODE_DPAD_LEFT || keyCode == KeyEvent.KEYCODE_DEL -> {
                typed = typed.dropLast(1)
                refreshAnswer()
                return true
            }
            keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER ||
                keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                if (typed.isNotEmpty()) validate(timedOut = false)
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun validate(timedOut: Boolean) {
        if (waiting) return
        waiting = true
        stopTimer()
        totalMs += (SystemClock.uptimeMillis() - questionStart).coerceAtMost(timeLimitMs)
        val problem = questions[index]
        val good = problem.answer
        val correct = !timedOut && typed.toInt() == good
        store.recordAnswer(problem, correct)

        val feedback = findViewById<TextView>(R.id.feedback)
        if (correct) {
            score++
            answer.setBackgroundResource(R.drawable.btn_good)
            feedback.text = listOf("Bravo ! 🎉", "Super ! 🌟", "Génial ! 🥳", "Trop forte ! 💪").random()
            findViewById<TextView>(R.id.score).text = "⭐ $score"
        } else {
            answer.setBackgroundResource(R.drawable.btn_bad)
            feedback.text = if (timedOut) "⏰ Temps écoulé ! ${problem.solution}" else "Oups ! ${problem.solution}"
        }

        // On laisse le temps de lire (plus longtemps en cas d'erreur), puis question suivante
        handler.postDelayed({ next() }, if (correct) 1300L else 3000L)
    }

    private fun next() {
        index++
        if (index < questions.size) {
            showQuestion()
        } else {
            store.addSession(Session(System.currentTimeMillis(), score, questions.size, totalMs, module))
            val unlocked = score >= minScore
            if (unlocked) Lock.unlock(this) // score atteint : la télé est débloquée pendant 1 h
            startActivity(
                Intent(this, ResultActivity::class.java)
                    .putExtra("score", score)
                    .putExtra("total", questions.size)
                    .putExtra("duration", totalMs)
                    .putExtra("unlocked", unlocked)
                    .putExtra("min_score", minScore)
            )
            finish()
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
