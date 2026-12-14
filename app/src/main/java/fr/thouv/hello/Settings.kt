package fr.thouv.hello

import android.content.Context

/** Les réglages des parents : le code parent et l'exercice proposé. */
object Settings {
    const val DEFAULT_PARENT_CODE = "0203"
    const val CODE_LENGTH = 4

    private fun prefs(context: Context) = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun parentCode(context: Context): String =
        prefs(context).getString("parent_code", DEFAULT_PARENT_CODE) ?: DEFAULT_PARENT_CODE

    fun setParentCode(context: Context, code: String) =
        prefs(context).edit().putString("parent_code", code).apply()

    fun module(context: Context) = Module.byId(prefs(context).getString("module", null))

    fun setModule(context: Context, module: Module) =
        prefs(context).edit().putString("module", module.id).apply()
}
