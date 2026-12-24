package com.example.kinohub

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.util.Locale

class DetailsActivity : AppCompatActivity() {

    private lateinit var store: AppStore
    private lateinit var item: MediaItem
    private lateinit var btnPlay: Button
    private lateinit var btnFavorite: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_details)

        store = AppStore(this)
        val loaded = readItem()
        if (loaded == null) {
            finish()
            return
        }
        item = loaded

        val rootBackdrop: View = findViewById(R.id.detailsRoot)
        val posterBox: View = findViewById(R.id.detailsPosterBox)
        val ivPoster: ImageView = findViewById(R.id.ivDetailsPoster)
        val tvFallback: TextView = findViewById(R.id.tvDetailsFallback)
        val tvBadge: TextView = findViewById(R.id.tvDetailsBadge)
        val tvTitle: TextView = findViewById(R.id.tvDetailsTitle)
        val tvMeta: TextView = findViewById(R.id.tvDetailsMeta)
        val tvDesc: TextView = findViewById(R.id.tvDetailsDesc)
        btnPlay = findViewById(R.id.btnPlay)
        btnFavorite = findViewById(R.id.btnFavorite)
        val btnExternal: Button = findViewById(R.id.btnExternal)
        val tvEpisodesTitle: TextView = findViewById(R.id.tvEpisodesTitle)
        val rvEpisodes: RecyclerView = findViewById(R.id.rvEpisodes)

        val accent = runCatching { Color.parseColor(item.accentHex) }.getOrDefault(Color.parseColor("#1D4ED8"))
        rootBackdrop.background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(accent, Color.parseColor("#0F172A"), Color.parseColor("#090D16"))
        )

        posterBox.outlineProvider = ViewOutlineProvider.BACKGROUND
        posterBox.clipToOutline = true
        tvFallback.text = item.title
        ImageLoader.load(lifecycleScope, item.posterUrl, ivPoster) { ok ->
            tvFallback.visibility = if (ok) View.GONE else View.VISIBLE
        }

        tvBadge.text = when (item.type) {
            MediaType.MOVIE -> "ФИЛЬМ • ${item.quality}"
            MediaType.SERIES -> "СЕРИАЛ • ${item.quality}"
            MediaType.CHANNEL -> "ПРЯМОЙ ЭФИР • ${item.quality}"
        }
        tvTitle.text = item.title

        val meta = mutableListOf<String>()
        if (item.rating > 0.0) meta.add("★ ${String.format(Locale.US, "%.1f", item.rating)}")
        if (item.type != MediaType.CHANNEL) meta.add(item.year.toString())
        if (item.country.isNotBlank()) meta.add(item.country)
        if (item.duration.isNotBlank()) meta.add(item.duration)
        if (item.genre.isNotBlank()) meta.add(item.genre)
        tvMeta.text = meta.joinToString("  •  ")
        tvDesc.text = item.description

        updateButtons()

        btnPlay.setOnClickListener {
            val ep = currentTargetEpisode()
            val url = ep?.streamUrl ?: item.primaryStreamUrl()
            val entry = store.getWatchEntry(item.id)
            val resumePos = if (entry != null && (ep == null || entry.episodeNumber == ep.number)) entry.positionMs else 0L
            startPlayback(url, ep, resumePos, forceExternal = store.getUseExternalPlayer())
        }

        btnExternal.setOnClickListener {
            val ep = currentTargetEpisode()
            val url = ep?.streamUrl ?: item.primaryStreamUrl()
            startPlayback(url, ep, 0L, forceExternal = true)
        }

        btnFavorite.setOnClickListener {
            val added = store.toggleFavorite(item.id)
            updateButtons()
            Toast.makeText(this, if (added) "Добавлено в избранное" else "Убрано из избранного", Toast.LENGTH_SHORT).show()
        }

        if (item.episodes.isNotEmpty()) {
            tvEpisodesTitle.visibility = View.VISIBLE
            rvEpisodes.visibility = View.VISIBLE
            rvEpisodes.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
            rvEpisodes.adapter = EpisodeAdapter(item.episodes) { ep ->
                val entry = store.getWatchEntry(item.id)
                val pos = if (entry != null && entry.episodeNumber == ep.number) entry.positionMs else 0L
                startPlayback(ep.streamUrl, ep, pos, forceExternal = store.getUseExternalPlayer())
            }
        }

        btnPlay.post { btnPlay.requestFocus() }
    }

    override fun onResume() {
        super.onResume()
        if (::item.isInitialized) updateButtons()
    }

    private fun currentTargetEpisode(): Episode? {
        if (item.episodes.isEmpty()) return null
        val savedEp = store.getWatchEntry(item.id)?.episodeNumber ?: 0
        return item.episodes.firstOrNull { it.number == savedEp } ?: item.episodes.first()
    }

    private fun updateButtons() {
        val entry = store.getWatchEntry(item.id)
        btnPlay.text = if (entry != null && entry.positionMs > 5000L && item.type != MediaType.CHANNEL) {
            val mins = (entry.positionMs / 1000L) / 60L
            val secs = (entry.positionMs / 1000L) % 60L
            "Продолжить (${String.format(Locale.US, "%02d:%02d", mins, secs)})"
        } else if (item.episodes.isNotEmpty()) {
            "Смотреть серию ${currentTargetEpisode()?.number ?: 1}"
        } else {
            "Смотреть"
        }
        btnFavorite.text = if (store.isFavorite(item.id)) "★ В избранном" else "☆ В избранное"
    }

    private fun startPlayback(url: String, ep: Episode?, startPosMs: Long, forceExternal: Boolean) {
        if (url.isBlank()) {
            Toast.makeText(this, "Ссылка на поток пуста", Toast.LENGTH_SHORT).show()
            return
        }
        val title = if (ep != null) "${item.title} — ${ep.number}. ${ep.title}" else item.title
        PlayerLauncher.play(this, store, item.id, title, url, ep?.number ?: 0, startPosMs, forceExternal)
    }

    @Suppress("DEPRECATION")
    private fun readItem(): MediaItem? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getSerializableExtra(EXTRA_ITEM, MediaItem::class.java)
        } else {
            intent.getSerializableExtra(EXTRA_ITEM) as? MediaItem
        }
    }

    private class EpisodeAdapter(
        private val episodes: List<Episode>,
        private val onSelect: (Episode) -> Unit
    ) : RecyclerView.Adapter<EpisodeAdapter.VH>() {

        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val num: TextView = v.findViewById(R.id.tvEpNumber)
            val title: TextView = v.findViewById(R.id.tvEpTitle)
        }

        override fun getItemCount(): Int = episodes.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_episode, parent, false)
            return VH(v)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val ep = episodes[position]
            holder.num.text = "Серия ${ep.number}"
            holder.title.text = ep.title
            holder.itemView.setOnClickListener { onSelect(ep) }
            holder.itemView.setOnFocusChangeListener { v, hasFocus ->
                val s = if (hasFocus) 1.06f else 1.0f
                v.animate().scaleX(s).scaleY(s).setDuration(120).start()
            }
        }
    }

    companion object {
        const val EXTRA_ITEM = "extra_media_item"
    }
}
