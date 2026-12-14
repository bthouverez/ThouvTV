package fr.thouv.hello

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Une partie terminée : quand, combien de bonnes réponses sur combien,
 * le temps total passé à répondre (null pour les anciennes parties, avant le chrono)
 * et l'exercice joué (les anciennes parties, avant les modules, étaient des doubles).
 */
data class Session(
    val time: Long, val score: Int, val total: Int, val durationMs: Long? = null,
    val module: Module = Module.DOUBLES,
)

/**
 * Garde en mémoire (sur la TV) les résultats :
 *  - pour chaque calcul, le nombre de bonnes et de mauvaises réponses ;
 *  - l'historique des parties.
 */
class ScoreStore(context: Context) {
    private val prefs = context.getSharedPreferences("scores", Context.MODE_PRIVATE)

    fun recordAnswer(problem: Problem, correct: Boolean) {
        val key = if (correct) "ok_${problem.key}" else "ko_${problem.key}"
        prefs.edit().putInt(key, prefs.getInt(key, 0) + 1).apply()
    }

    fun successes(problem: Problem) = prefs.getInt("ok_${problem.key}", 0)
    fun failures(problem: Problem) = prefs.getInt("ko_${problem.key}", 0)

    fun addSession(session: Session) {
        val list = JSONArray(prefs.getString("sessions", "[]"))
        list.put(
            JSONObject()
                .put("time", session.time)
                .put("score", session.score)
                .put("total", session.total)
                .put("duration", session.durationMs)
                .put("module", session.module.id)
        )
        prefs.edit().putString("sessions", list.toString()).apply()
    }

    fun sessions(): List<Session> {
        val list = JSONArray(prefs.getString("sessions", "[]"))
        return (0 until list.length()).map {
            val o = list.getJSONObject(it)
            Session(
                o.getLong("time"), o.getInt("score"), o.getInt("total"),
                if (o.has("duration")) o.getLong("duration") else null,
                Module.byId(o.optString("module", Module.DOUBLES.id)),
            )
        }
    }
}
