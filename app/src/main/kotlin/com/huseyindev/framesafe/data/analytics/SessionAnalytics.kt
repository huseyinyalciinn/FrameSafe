package com.huseyindev.framesafe.data.analytics

import com.huseyindev.framesafe.data.custom.CustomDockGame
import com.huseyindev.framesafe.data.model.ComfortMode
import com.huseyindev.framesafe.data.session.SessionThermalSummary
import com.posthog.PostHog

/** PostHog events shared by the UI and the status-bar notification receiver. */
object SessionAnalytics {

    /** Custom game ids embed the installed package name, which is not sent. */
    fun gameId(gameId: String): String =
        if (CustomDockGame.isCustomGameId(gameId)) "custom" else gameId

    fun sessionEnded(summary: SessionThermalSummary, source: String) {
        PostHog.capture(
            event = "game_session_ended",
            properties = buildMap<String, Any> {
                put("game_id", gameId(summary.gameId))
                put("comfort_mode", summary.mode.name)
                put("duration_minutes", summary.durationMinutes)
                summary.deltaTempCelsius?.let { put("temp_delta_celsius", it) }
                summary.targetFps?.let { put("target_fps", it) }
                put("source", source)
            }
        )
    }

    fun comfortModeSelected(gameId: String, mode: ComfortMode, source: String) {
        PostHog.capture(
            event = "comfort_mode_selected",
            properties = mapOf(
                "game_id" to gameId(gameId),
                "comfort_mode" to mode.name,
                "source" to source
            )
        )
    }
}
