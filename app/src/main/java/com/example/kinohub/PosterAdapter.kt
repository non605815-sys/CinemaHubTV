package com.example.kinohub

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.CoroutineScope
import java.util.Locale

class PosterAdapter(
    private val scope: CoroutineScope,
    private val isHorizontal: Boolean,
    private val onClick: (MediaItem) -> Unit,
    private val onFocus: (MediaItem) -> Unit = {}
) : RecyclerView.Adapter<PosterAdapter.VH>() {

    private var items: List<MediaItem> = emptyList()

    fun submitList(list: List<MediaItem>) {
        items = list
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_poster, parent, false)
        if (isHorizontal) {
            val d = parent.resources.displayMetrics.density
            view.layoutParams = RecyclerView.LayoutParams((166 * d).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(items[position])
    }

    inner class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val posterCard: View = itemView.findViewById(R.id.posterCard)
        private val artBg: View = itemView.findViewById(R.id.artBg)
        private val ivPoster: ImageView = itemView.findViewById(R.id.ivPoster)
        private val tvFallbackTitle: TextView = itemView.findViewById(R.id.tvFallbackTitle)
        private val tvBadgeTop: TextView = itemView.findViewById(R.id.tvBadgeTop)
        private val tvRating: TextView = itemView.findViewById(R.id.tvRating)
        private val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
        private val tvSubtitle: TextView = itemView.findViewById(R.id.tvSubtitle)

        init {
            posterCard.outlineProvider = ViewOutlineProvider.BACKGROUND
            posterCard.clipToOutline = true
        }

        fun bind(item: MediaItem) {
            tvTitle.text = item.title
            tvSubtitle.text = if (item.type == MediaType.CHANNEL) item.genre else "${item.year} • ${item.genre.substringBefore(",")}"
            tvFallbackTitle.text = item.title

            tvBadgeTop.text = when (item.type) {
                MediaType.MOVIE -> item.quality
                MediaType.SERIES -> "СЕРИАЛ"
                MediaType.CHANNEL -> "LIVE"
            }

            if (item.rating > 0.0) {
                tvRating.visibility = View.VISIBLE
                tvRating.text = "★ ${String.format(Locale.US, "%.1f", item.rating)}"
            } else {
                tvRating.visibility = View.GONE
            }

            val baseColor = runCatching { Color.parseColor(item.accentHex) }.getOrDefault(Color.parseColor("#2563EB"))
            artBg.background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(baseColor, Color.parseColor("#0F172A"))
            )

            tvFallbackTitle.visibility = View.VISIBLE
            ImageLoader.load(scope, item.posterUrl, ivPoster) { ok ->
                tvFallbackTitle.visibility = if (ok) View.GONE else View.VISIBLE
            }

            itemView.setOnClickListener { onClick(item) }
            itemView.setOnFocusChangeListener { v, hasFocus ->
                val scale = if (hasFocus) 1.07f else 1.0f
                v.animate().scaleX(scale).scaleY(scale).setDuration(140).start()
                posterCard.elevation = if (hasFocus) 20f else 4f
                val color = if (hasFocus) R.color.text_primary else R.color.text_secondary
                tvTitle.setTextColor(ContextCompat.getColor(v.context, color))
                if (hasFocus) onFocus(item)
            }
        }
    }
}
