package com.portfolio.spotlight.service

import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.service.quicksettings.TileService
import android.service.voice.VoiceInteractionService
import android.service.voice.VoiceInteractionSession
import android.service.voice.VoiceInteractionSessionService
import android.speech.RecognitionService
import com.portfolio.spotlight.SpotlightOverlayActivity

class SpotLightAssistService : VoiceInteractionService()

class SpotLightAssistSessionService : VoiceInteractionSessionService() {
    override fun onNewSession(args: Bundle?): VoiceInteractionSession =
        SpotLightAssistSession(this)
}

class SpotLightRecognitionService : RecognitionService() {
    override fun onStartListening(recognizerIntent: Intent?, listener: Callback?) = Unit
    override fun onCancel(listener: Callback?) = Unit
    override fun onStopListening(listener: Callback?) = Unit
}

private class SpotLightAssistSession(
    private val serviceContext: android.content.Context,
) : VoiceInteractionSession(serviceContext) {
    override fun onShow(args: Bundle?, showFlags: Int) {
        super.onShow(args, showFlags)
        val launch = SpotlightOverlayActivity.createLaunchIntent(serviceContext)
        try {
            startAssistantActivity(launch)
        } catch (_: Throwable) {
            val options = ActivityOptions.makeCustomAnimation(serviceContext, 0, 0).toBundle()
            serviceContext.startActivity(launch, options)
        }
        hide()
    }
}

class SpotLightTileService : TileService() {
    override fun onClick() {
        super.onClick()
        val intent = SpotlightOverlayActivity.createLaunchIntent(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val options = ActivityOptions.makeCustomAnimation(this, 0, 0).toBundle()
            val pi = PendingIntent.getActivity(
                this,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                options,
            )
            startActivityAndCollapse(pi)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
