package fr.thouv.hello

import android.view.View

/** Grossit légèrement l'élément sélectionné par la télécommande, pour qu'on le repère bien. */
fun View.zoomOnFocus() {
    setOnFocusChangeListener { v, hasFocus ->
        val s = if (hasFocus) 1.08f else 1f
        v.animate().scaleX(s).scaleY(s).setDuration(150).start()
    }
}

/** « 47 s » ou « 1 min 05 s ». */
fun formatDuration(ms: Long): String {
    val s = (ms + 500) / 1000
    return if (s < 60) "$s s" else "${s / 60} min %02d s".format(s % 60)
}

/** ⭐⭐⭐ à partir de 9/10, ⭐⭐ à partir de 7/10, ⭐ à partir de 5/10. */
fun stars(score: Int, total: Int): String {
    val ratio = score.toFloat() / total
    return when {
        ratio >= 0.9f -> "⭐⭐⭐"
        ratio >= 0.7f -> "⭐⭐"
        ratio >= 0.5f -> "⭐"
        else -> ""
    }
}
