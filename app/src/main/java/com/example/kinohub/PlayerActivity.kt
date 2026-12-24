package com.example.kinohub

import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem as Media3Item
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

@OptIn(UnstableApi::class)
class PlayerActivity : AppCompatActivity() {

    private lateinit var store: AppStore
    private lateinit var playerView: PlayerView
    private lateinit var progressBar: ProgressBar
    private lateinit var tvTitle: TextView

    private var player: ExoPlayer? = null
    private var itemId: String = ""
    private var episodeNumber: Int = 0
    private var startPosMs: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContentView(R.layout.activity_player)

        store = AppStore(this)
        playerView = findViewById(R.id.playerView)
        progressBar = findViewById(R.id.playerLoading)
        tvTitle = findViewById(R.id.tvPlayerTitle)

        itemId = intent.getStringExtra(EXTRA_ID).orEmpty()
        episodeNumber = intent.getIntExtra(EXTRA_EPISODE, 0)
        startPosMs = intent.getLongExtra(EXTRA_START_POS, 0L)
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        val url = intent.getStringExtra(EXTRA_URL).orEmpty()

        tvTitle.text = title
        if (url.isBlank()) {
            Toast.makeText(this, "Некорректная ссылка на видео", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        playerView.setControllerVisibilityListener(
            PlayerView.ControllerVisibilityListener { visibility ->
                tvTitle.visibility = visibility
            }
        )

        val exo = ExoPlayer.Builder(this)
            .setSeekBackIncrementMs(15_000L)
            .setSeekForwardIncrementMs(15_000L)
            .build()

        exo.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                progressBar.visibility =
                    if (playbackState == Player.STATE_BUFFERING) View.VISIBLE else View.GONE
            }

            override fun onPlayerError(error: PlaybackException) {
                progressBar.visibility = View.GONE
                Toast.makeText(
                    this@PlayerActivity,
                    "Ошибка потока: ${error.localizedMessage ?: "неизвестно"}",
                    Toast.LENGTH_LONG
                ).show()
            }
        })

        player = exo
        playerView.player = exo
        exo.setMediaItem(Media3Item.fromUri(url))
        if (startPosMs > 0L) exo.seekTo(startPosMs)
        exo.prepare()
        exo.playWhenReady = true
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val exo = player
        if (exo != null && event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                    if (!playerView.isControllerFullyVisible) {
                        if (exo.isPlaying) exo.pause() else exo.play()
                        playerView.showController()
                        return true
                    }
                }
                KeyEvent.KEYCODE_DPAD_LEFT -> {
                    if (!playerView.isControllerFullyVisible) {
                        exo.seekBack()
                        playerView.showController()
                        return true
                    }
                }
                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    if (!playerView.isControllerFullyVisible) {
                        exo.seekForward()
                        playerView.showController()
                        return true
                    }
                }
                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                    if (exo.isPlaying) exo.pause() else exo.play()
                    playerView.showController()
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onPause() {
        saveProgress()
        player?.pause()
        super.onPause()
    }

    override fun onDestroy() {
        saveProgress()
        player?.release()
        player = null
        super.onDestroy()
    }

    private fun saveProgress() {
        val exo = player ?: return
        val pos = exo.currentPosition
        val dur = exo.duration.takeIf { it > 0L } ?: 0L
        store.saveWatchProgress(itemId, episodeNumber, pos, dur)
    }

    companion object {
        const val EXTRA_ID = "extra_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_URL = "extra_url"
        const val EXTRA_EPISODE = "extra_episode"
        const val EXTRA_START_POS = "extra_start_pos"
    }
}
