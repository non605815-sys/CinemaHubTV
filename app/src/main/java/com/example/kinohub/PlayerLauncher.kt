package com.example.kinohub

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

object PlayerLauncher {
    fun play(
        context: Context,
        store: AppStore,
        itemId: String,
        title: String,
        streamUrl: String,
        episodeNumber: Int,
        startPositionMs: Long,
        forceExternal: Boolean
    ) {
        if (forceExternal) {
            store.saveWatchProgress(itemId, episodeNumber, startPositionMs, 0L)
            val ext = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(Uri.parse(streamUrl), "video/*")
                putExtra("title", title)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(Intent.createChooser(ext, "Открыть в плеере"))
                return
            } catch (_: Exception) {
                Toast.makeText(context, "Внешний плеер не найден — запуск встроенного", Toast.LENGTH_SHORT).show()
            }
        }

        val intent = Intent(context, PlayerActivity::class.java).apply {
            putExtra(PlayerActivity.EXTRA_ID, itemId)
            putExtra(PlayerActivity.EXTRA_TITLE, title)
            putExtra(PlayerActivity.EXTRA_URL, streamUrl)
            putExtra(PlayerActivity.EXTRA_EPISODE, episodeNumber)
            putExtra(PlayerActivity.EXTRA_START_POS, startPositionMs)
        }
        context.startActivity(intent)
    }
}
