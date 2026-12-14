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

        findViewById<TextView>(R.id.stars).text = stars(score, total).ifEmpty { "💪" }
        findViewById<TextView>(R.id.result).text = "$score / $total"
        findViewById<TextView>(R.id.message).text = when {
            score == total -> "Parfait ! Tu connais tous tes doubles ! 🏆"
            score >= total * 0.8 -> "Très bien joué ! 🎉"
            score >= total * 0.5 -> "Pas mal du tout ! On continue ? 🙂"
            else -> "Ce n'est pas grave, on recommence ! 💪"
        } + "\n⏱ Temps total : " + formatDuration(intent.getLongExtra("duration", 0)) +
            if (score == total) "\n🔓 Télé débloquée pendant 1 h !" else "\n🔒 Il faut 10/10 pour débloquer la télé"

        val again = findViewById<Button>(R.id.again)
        val home = findViewById<Button>(R.id.home)
        again.zoomOnFocus()
        home.zoomOnFocus()
        again.setOnClickListener {
            startActivity(Intent(this, QuizActivity::class.java))
            finish()
        }
        if (score == total) {
            // Réussi : le deuxième bouton mène directement aux dessins animés
            home.text = "Regarder la télé 📺"
            home.setOnClickListener { openTvHome(); finish() }
            home.requestFocus()
        } else {
            home.setOnClickListener { finish() }
        }
        if (score != total) again.requestFocus()
    }
}
