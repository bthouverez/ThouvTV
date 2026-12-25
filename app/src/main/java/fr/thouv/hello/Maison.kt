package fr.thouv.hello

import android.util.Log
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

/**
 * Prévient Home Assistant de l'état de la télé, pour la lampe témoin :
 * « bloquee » (rouge), « debloquee » (verte) ou « gagne » (animation puis verte).
 * Si la maison ne répond pas, l'appli continue comme si de rien n'était.
 */
object Maison {
    /** Lue dans local.properties (maison.webhook) à la compilation ; vide = pas de lampe, aucun appel réseau. */
    private const val WEBHOOK = BuildConfig.MAISON_WEBHOOK

    private val queue = Executors.newSingleThreadExecutor() // les messages partent dans l'ordre
    private val latest = AtomicInteger()

    fun signal(etat: String) {
        if (WEBHOOK.isEmpty()) return
        val number = latest.incrementAndGet()
        queue.execute {
            // Au démarrage de la TV, le réseau n'est pas toujours prêt : quelques essais,
            // abandonnés dès qu'un état plus récent attend son tour.
            var tries = 0
            while (tries++ < 3 && number == latest.get() && !send(etat)) Thread.sleep(5000)
        }
    }

    private fun send(etat: String): Boolean = runCatching {
        val connection = URL("$WEBHOOK?etat=$etat").openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 3000
            connection.readTimeout = 3000
            val code = connection.responseCode
            Log.d("Maison", "$etat : réponse $code")
            code == 200
        } finally {
            connection.disconnect()
        }
    }.onFailure { Log.d("Maison", "Home Assistant injoignable : $it") }.getOrDefault(false)
}
