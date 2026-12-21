package fr.thouv.hello

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView

/** Fin de partie : score, étoiles, et choix Rejouer / Accueil. */
class ResultActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_result)

        val score = intent.getIntExtra("score", 0)
        val total = intent.getIntExtra("total", 10)
        val unlocked = intent.getBooleanExtra("unlocked", false)
        val minScore = intent.getIntExtra("min_score", total)

        findViewById<TextView>(R.id.stars).text = stars(score, total).ifEmpty { "💪" }
        findViewById<TextView>(R.id.result).text = "$score / $total"
        findViewById<TextView>(R.id.message).text = when {
            score == total -> Settings.module(this).doneMessage
            score >= total * 0.8 -> "Très bien joué ! 🎉"
            score >= total * 0.5 -> "Pas mal du tout ! On continue ? 🙂"
            else -> "Ce n'est pas grave, on recommence ! 💪"
        } + "\n⏱ Temps total : " + formatDuration(intent.getLongExtra("duration", 0)) +
            if (unlocked) "\n🔓 Télé débloquée pendant 1 h !" else "\n🔒 Il faut $minScore/$total pour débloquer la télé"

        val again = findViewById<Button>(R.id.again)
        val home = findViewById<Button>(R.id.home)
        again.zoomOnFocus()
        home.zoomOnFocus()
        again.setOnClickListener {
            startActivity(Intent(this, QuizActivity::class.java))
            finish()
        }
        if (unlocked) {
            // Réussi : le deuxième bouton mène directement aux dessins animés
            home.text = "Regarder la télé 📺"
            home.setOnClickListener { openTvHome(); finish() }
            home.requestFocus()
        } else {
            home.setOnClickListener { finish() }
        }
        if (!unlocked) again.requestFocus()
    }
}
