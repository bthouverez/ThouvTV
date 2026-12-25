package fr.thouv.hello

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.accessibility.AccessibilityEvent

/**
 * Le gardien : un service d'accessibilité qui voit quelle appli est à l'écran.
 * Tant que la télé est verrouillée (pas de partie réussie depuis 1 h), toute autre appli
 * est remplacée par le jeu. Il démarre tout seul avec la TV.
 *
 * Activation (depuis le PC) :
 *   adb shell settings put secure enabled_accessibility_services fr.thouv.hello/fr.thouv.hello.GuardianService
 *   adb shell settings put secure accessibility_enabled 1
 * Désactivation : même commande avec une valeur vide, ou désinstaller l'appli.
 */
class GuardianService : AccessibilityService() {
    companion object {
        var instance: GuardianService? = null
            private set

        /** Fenêtres système qui passent par-dessus les applis sans les remplacer : toujours permises. */
        private val ALWAYS_ALLOWED = setOf(
            "android",                          // boîtes de dialogue du système
            "com.android.systemui",             // volume, notifications
            "com.tcl.systemui.plugin",
            "com.tcl.globalkeyoverlay",         // affichages liés aux touches de la télécommande
            "com.tcl.suspension",               // menu d'extinction / veille
            "com.tcl.systemserver",
            "com.google.android.backdrop",      // économiseur d'écran
            "com.google.android.apps.tv.dreamx",
            "com.android.dreams.basic",
        )
    }

    private val handler = Handler(Looper.getMainLooper())
    private var lastApp: String? = null // dernière vraie appli affichée (hors fenêtres système)

    private val relock = Runnable {
        signalState()
        enforce(lastApp)
    }

    private val screenOn = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            signalState()
            enforce(lastApp)
        }
    }

    override fun onServiceConnected() {
        instance = this
        registerReceiver(screenOn, IntentFilter(Intent.ACTION_SCREEN_ON))
        scheduleRelock()
        signalState()
        enforce(null) // au démarrage de la TV : on ouvre le jeu si c'est verrouillé
    }

    /** La lampe témoin de la maison suit l'état du verrou. */
    private fun signalState() = Maison.signal(if (Lock.isUnlocked(this)) "debloquee" else "bloquee")

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        Log.d("Guardian", "fenêtre : $pkg")
        if (!isAllowedOverlay(pkg)) lastApp = pkg
        enforce(pkg)
    }

    private fun isAllowedOverlay(pkg: String) =
        pkg in ALWAYS_ALLOWED || pkg == currentKeyboard()

    private fun currentKeyboard() =
        Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)?.substringBefore('/')

    /** Si la télé est verrouillée et que l'appli à l'écran n'est pas permise, on ramène le jeu. */
    private fun enforce(pkg: String?) {
        if (Lock.isUnlocked(this)) return
        if (pkg == packageName) return
        if (pkg != null && isAllowedOverlay(pkg)) return
        Log.d("Guardian", "verrouillé : on ramène le jeu (à la place de $pkg)")
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** Programme le reverrouillage à la fin de l'heure de déblocage. */
    fun scheduleRelock() {
        handler.removeCallbacks(relock)
        val left = Lock.unlockedUntil(this) - System.currentTimeMillis()
        if (left > 0) handler.postDelayed(relock, left + 1000)
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        instance = null
        handler.removeCallbacksAndMessages(null)
        runCatching { unregisterReceiver(screenOn) }
        super.onDestroy()
    }
}
