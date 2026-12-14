package fr.thouv.hello

import android.content.Context

/** Les réglages des parents : le code parent, l'exercice proposé et les tables travaillées. */
object Settings {
    const val CODE_LENGTH = 4
    val ALL_TABLES = (0..10).toSet()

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
}
