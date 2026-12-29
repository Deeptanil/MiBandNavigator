package com.satvik.mibandnavigator

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

class VoicePrompter(context: Context) {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    @Volatile
    private var isReady = false
    private var pendingUtterance: String? = null

    fun speakTurn(navData: NavData) {
        val text = buildSpokenText(navData)
        if (text.isBlank()) return
        val engine = tts
        if (engine == null) {
            pendingUtterance = text
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.language = Locale.getDefault()
                    isReady = true
                    pendingUtterance?.let { queued ->
                        pendingUtterance = null
                        tts?.speak(queued, TextToSpeech.QUEUE_FLUSH, null, "wrist_nav_turn")
                    }
                }
            }
            return
        }
        if (isReady) {
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "wrist_nav_turn")
        } else {
            pendingUtterance = text
        }
    }

    fun shutdown() {
        pendingUtterance = null
        isReady = false
        tts?.stop()
        tts?.shutdown()
        tts = null
    }

    companion object {
        internal fun buildSpokenText(navData: NavData): String {
            if (navData.isRerouting) return "Rerouting"
            val action = when (navData.direction) {
                NavDirection.TURN_LEFT -> "Turn left"
                NavDirection.SHARP_LEFT -> "Sharp left"
                NavDirection.SLIGHT_LEFT -> "Slight left"
                NavDirection.KEEP_LEFT -> "Keep left"
                NavDirection.RAMP_LEFT -> "Take ramp left"
                NavDirection.TURN_RIGHT -> "Turn right"
                NavDirection.SHARP_RIGHT -> "Sharp right"
                NavDirection.SLIGHT_RIGHT -> "Slight right"
                NavDirection.KEEP_RIGHT -> "Keep right"
                NavDirection.RAMP_RIGHT -> "Take ramp right"
                NavDirection.U_TURN, NavDirection.U_TURN_LEFT, NavDirection.U_TURN_RIGHT -> "Make a U turn"
                NavDirection.ROUNDABOUT -> if (navData.exitNumber != null) "At roundabout, take exit ${navData.exitNumber}" else "Enter roundabout"
                NavDirection.STRAIGHT -> "Continue straight"
                NavDirection.MERGE -> "Merge"
                NavDirection.FLYOVER -> "Take flyover"
                NavDirection.ARRIVE -> "Arriving at destination"
                NavDirection.ARRIVE_LEFT -> "Destination on the left"
                NavDirection.ARRIVE_RIGHT -> "Destination on the right"
                NavDirection.UNKNOWN -> return ""
            }
            val dist = navData.distance.takeIf { it.isNotBlank() }?.let { " in $it" }.orEmpty()
            val road = navData.roadName.takeIf { it.isNotBlank() }?.let { " onto $it" }.orEmpty()
            return "$action$dist$road"
        }
    }
}
