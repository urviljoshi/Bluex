package com.bluex

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.bluex.ui.BluexApp
import com.bluex.ui.theme.BluexTheme
import dagger.hilt.android.AndroidEntryPoint

const val EXTRA_OPEN_NOW_PLAYING = "com.bluex.extra.OPEN_NOW_PLAYING"

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private var openNowPlayingRequest by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        openNowPlayingRequest = intent.shouldOpenNowPlaying()
        setContent {
            BluexTheme {
                BluexApp(
                    openNowPlayingRequest = openNowPlayingRequest,
                    onOpenNowPlayingRequestHandled = { openNowPlayingRequest = false },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.shouldOpenNowPlaying()) {
            openNowPlayingRequest = true
        }
    }

    private fun Intent?.shouldOpenNowPlaying(): Boolean {
        return this?.getBooleanExtra(EXTRA_OPEN_NOW_PLAYING, false) == true
    }
}
