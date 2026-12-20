package com.flona.ai.automation

import android.content.Intent

sealed class Command {
    /** Opens an app or URL immediately. */
    data class Open(val intent: Intent, val label: String) : Command()

    /** Sensitive action: runs only after the user taps "Haan, karo". */
    data class Confirm(val summary: String, val action: () -> Unit) : Command()

    /** On-screen action via the Accessibility Service (only if the user enabled it). */
    data class Screen(val action: ScreenAction) : Command()

    /** Not a device command; send to Gemini instead. */
    object None : Command()
}

sealed class ScreenAction {
    object Back : ScreenAction()
    object Home : ScreenAction()
    object Recents : ScreenAction()
    object ScrollDown : ScreenAction()
    object ScrollUp : ScreenAction()
    data class Tap(val text: String) : ScreenAction()
}
