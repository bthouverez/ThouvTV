package fr.thouv.hello

import android.content.Context
import android.content.Intent

/**
 * Le verrou de la télé : bloquée tant que le score demandé par les parents (10/10 par défaut) n'est pas atteint,
 * puis débloquée pendant 1 h. Les parents peuvent aussi la débloquer ou la rebloquer dans les réglages.
 */
object Lock {
    const val UNLOCK_DURATION_MS = 60 * 60 * 1000L

    private fun prefs(context: Context) = context.getSharedPreferences("lock", Context.MODE_PRIVATE)

    /** Instant (horloge murale) jusqu'auquel la télé est débloquée ; 0 si jamais débloquée. */
    fun unlockedUntil(context: Context) = prefs(context).getLong("until", 0L)

    fun isUnlocked(context: Context) = System.currentTimeMillis() < unlockedUntil(context)

    /** Partie réussie : débloquée pendant 1 h, sans raccourcir un déblocage plus long donné par les parents. */
    fun unlock(context: Context) {
        setUntil(context, maxOf(unlockedUntil(context), System.currentTimeMillis() + UNLOCK_DURATION_MS))
        Maison.signal("gagne")
    }

    /** Bouton des parents : ajoute 1 h au temps restant (3 appuis = 3 h). */
    fun addHour(context: Context) {
        setUntil(context, maxOf(unlockedUntil(context), System.currentTimeMillis()) + UNLOCK_DURATION_MS)
        Maison.signal("debloquee")
    }

    private fun setUntil(context: Context, until: Long) {
        prefs(context).edit().putLong("until", until).apply()
        GuardianService.instance?.scheduleRelock()
    }

    /** Rebloque tout de suite (réglages parents). */
    fun lock(context: Context) {
        prefs(context).edit().putLong("until", 0L).apply()
        Maison.signal("bloquee")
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
