package fr.thouv.hello

import android.content.Context

/**
 * Les réglages des parents : le code parent, l'exercice proposé, les tables travaillées,
 * et pour chaque exercice le temps par question et le score à atteindre pour débloquer la télé.
 */
object Settings {
    const val CODE_LENGTH = 4
    val ALL_TABLES = (0..10).toSet()

    const val QUESTIONS = 10 // calculs par partie
    const val DEFAULT_SECONDS = 15
    val SECONDS_RANGE = 5..60 // réglable de 5 en 5
    const val SECONDS_STEP = 5
    val MIN_SCORE_RANGE = 1..QUESTIONS

    private fun prefs(context: Context) = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** null tant que les parents n'ont pas choisi de code (premier lancement). */
    fun parentCode(context: Context): String? = prefs(context).getString("parent_code", null)

    fun hasParentCode(context: Context) = parentCode(context) != null

    fun setParentCode(context: Context, code: String) =
        prefs(context).edit().putString("parent_code", code).apply()

    fun module(context: Context) = Module.byId(prefs(context).getString("module", null))

    fun setModule(context: Context, module: Module) =
        prefs(context).edit().putString("module", module.id).apply()

    /** Les tables de multiplication travaillées (toutes par défaut). */
    fun tables(context: Context): Set<Int> =
        prefs(context).getStringSet("tables", null)?.map { it.toInt() }?.toSet() ?: ALL_TABLES

    fun setTables(context: Context, tables: Set<Int>) =
        prefs(context).edit().putStringSet("tables", tables.map { it.toString() }.toSet()).apply()

    /** Secondes pour répondre à une question de cet exercice. */
    fun seconds(context: Context, module: Module = module(context)) =
        prefs(context).getInt("seconds_${module.id}", DEFAULT_SECONDS).coerceIn(SECONDS_RANGE)

    fun setSeconds(context: Context, module: Module, seconds: Int) =
        prefs(context).edit().putInt("seconds_${module.id}", seconds.coerceIn(SECONDS_RANGE)).apply()

    /** Score (sur 10) qu'il faut atteindre dans cet exercice pour débloquer la télé. */
    fun minScore(context: Context, module: Module = module(context)) =
        prefs(context).getInt("min_score_${module.id}", QUESTIONS).coerceIn(MIN_SCORE_RANGE)

    fun setMinScore(context: Context, module: Module, score: Int) =
        prefs(context).edit().putInt("min_score_${module.id}", score.coerceIn(MIN_SCORE_RANGE)).apply()
}
