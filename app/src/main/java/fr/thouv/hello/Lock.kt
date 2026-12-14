package fr.thouv.hello

import android.content.Context
import android.content.Intent

/**
 * Le verrou de la télé : bloquée tant qu'il n'y a pas eu de 10/10,
 * puis débloquée pendant 1 h. Le code parent débloque aussi pendant 1 h.
 */
object Lock {
    const val UNLOCK_DURATION_MS = 60 * 60 * 1000L
    const val PARENT_CODE = "0203"

    private fun prefs(context: Context) = context.getSharedPreferences("lock", Context.MODE_PRIVATE)

    /** Instant (horloge murale) jusqu'auquel la télé est débloquée ; 0 si jamais débloquée. */
    fun unlockedUntil(context: Context) = prefs(context).getLong("until", 0L)

    fun isUnlocked(context: Context) = System.currentTimeMillis() < unlockedUntil(context)

    fun unlock(context: Context) {
        prefs(context).edit().putLong("until", System.currentTimeMillis() + UNLOCK_DURATION_MS).apply()
        GuardianService.instance?.scheduleRelock()
    }
}

/** Ouvre l'écran d'accueil de la TV (pour aller regarder les dessins animés). */
fun Context.openTvHome() {
    startActivity(
        Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_HOME)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}
