package com.example.kinohub

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private enum class Section { HOME, MOVIES, SERIES, CHANNELS, SEARCH, FAVORITES, HISTORY }

    private lateinit var store: AppStore
    private lateinit var repository: CatalogRepository

    private var catalog: List<MediaItem> = emptyList()
    private var currentSection: Section = Section.HOME
    private var featuredItem: MediaItem? = null

    private lateinit var homeScroll: View
    private lateinit var gridContainer: View
    private lateinit var heroBanner: View
    private lateinit var tvHeroBadge: TextView
    private lateinit var tvHeroTitle: TextView
    private lateinit var tvHeroMeta: TextView
    private lateinit var tvHeroDesc: TextView
    private lateinit var btnHeroPlay: Button
    private lateinit var btnHeroDetails: Button

    private lateinit var tvContinueTitle: TextView
    private lateinit var rvContinue: RecyclerView
    private lateinit var tvMoviesTitle: TextView
    private lateinit var rvMovies: RecyclerView
    private lateinit var tvSeriesTitle: TextView
    private lateinit var rvSeries: RecyclerView
    private lateinit var tvChannelsTitle: TextView
    private lateinit var rvChannels: RecyclerView

    private lateinit var tvGridTitle: TextView
    private lateinit var etSearch: EditText
    private lateinit var tvEmpty: TextView
    private lateinit var rvGrid: RecyclerView

    private lateinit var continueAdapter: PosterAdapter
    private lateinit var moviesAdapter: PosterAdapter
    private lateinit var seriesAdapter: PosterAdapter
    private lateinit var channelsAdapter: PosterAdapter
    private lateinit var gridAdapter: PosterAdapter

    private lateinit var navButtons: Map<Section, TextView>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        store = AppStore(this)
        repository = CatalogRepository(store)

        bindViews()
        setupAdapters()
        setupNavigation()
        navButtons[Section.HOME]?.isSelected = true
        loadCatalog(focusFirst = true)
    }

    override fun onResume() {
        super.onResume()
        if (catalog.isNotEmpty()) {
            renderCurrentSection()
        }
    }

    private fun bindViews() {
        homeScroll = findViewById(R.id.homeScroll)
        gridContainer = findViewById(R.id.gridContainer)
        heroBanner = findViewById(R.id.heroBanner)
        tvHeroBadge = findViewById(R.id.tvHeroBadge)
        tvHeroTitle = findViewById(R.id.tvHeroTitle)
        tvHeroMeta = findViewById(R.id.tvHeroMeta)
        tvHeroDesc = findViewById(R.id.tvHeroDesc)
        btnHeroPlay = findViewById(R.id.btnHeroPlay)
        btnHeroDetails = findViewById(R.id.btnHeroDetails)

        tvContinueTitle = findViewById(R.id.tvContinueTitle)
        rvContinue = findViewById(R.id.rvContinue)
        tvMoviesTitle = findViewById(R.id.tvMoviesTitle)
        rvMovies = findViewById(R.id.rvMovies)
        tvSeriesTitle = findViewById(R.id.tvSeriesTitle)
        rvSeries = findViewById(R.id.rvSeries)
        tvChannelsTitle = findViewById(R.id.tvChannelsTitle)
        rvChannels = findViewById(R.id.rvChannels)

        tvGridTitle = findViewById(R.id.tvGridTitle)
        etSearch = findViewById(R.id.etSearch)
        tvEmpty = findViewById(R.id.tvEmpty)
        rvGrid = findViewById(R.id.rvGrid)

        navButtons = mapOf(
            Section.HOME to findViewById(R.id.navHome),
            Section.MOVIES to findViewById(R.id.navMovies),
            Section.SERIES to findViewById(R.id.navSeries),
            Section.CHANNELS to findViewById(R.id.navChannels),
            Section.SEARCH to findViewById(R.id.navSearch),
            Section.FAVORITES to findViewById(R.id.navFavorites),
            Section.HISTORY to findViewById(R.id.navHistory)
        )

        btnHeroPlay.setOnClickListener { featuredItem?.let { playDirectly(it) } }
        btnHeroDetails.setOnClickListener { featuredItem?.let { openDetails(it) } }

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                if (currentSection == Section.SEARCH) renderGrid(Section.SEARCH)
            }
        })
    }

    private fun setupAdapters() {
        continueAdapter = PosterAdapter(lifecycleScope, true, ::openDetails, ::updateHero)
        moviesAdapter = PosterAdapter(lifecycleScope, true, ::openDetails, ::updateHero)
        seriesAdapter = PosterAdapter(lifecycleScope, true, ::openDetails, ::updateHero)
        channelsAdapter = PosterAdapter(lifecycleScope, true, ::openDetails, ::updateHero)
        gridAdapter = PosterAdapter(lifecycleScope, false, ::openDetails)

        rvContinue.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        rvContinue.adapter = continueAdapter

        rvMovies.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        rvMovies.adapter = moviesAdapter

        rvSeries.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        rvSeries.adapter = seriesAdapter

        rvChannels.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        rvChannels.adapter = channelsAdapter

        rvGrid.layoutManager = GridLayoutManager(this, 4)
        rvGrid.adapter = gridAdapter
    }

    private fun setupNavigation() {
        navButtons.forEach { (section, view) ->
            view.setOnClickListener { selectSection(section) }
        }
        findViewById<TextView>(R.id.navSettings).setOnClickListener { showSourcesDialog() }
    }

    private fun selectSection(section: Section) {
        currentSection = section
        navButtons.forEach { (sec, view) -> view.isSelected = (sec == section) }
        renderCurrentSection()
    }

    private fun loadCatalog(focusFirst: Boolean = false) {
        lifecycleScope.launch {
            catalog = withContext(Dispatchers.IO) { repository.loadAll() }
            renderCurrentSection()
            if (focusFirst) {
                btnHeroPlay.post { btnHeroPlay.requestFocus() }
            }
        }
    }

    private fun renderCurrentSection() {
        if (currentSection == Section.HOME) {
            homeScroll.visibility = View.VISIBLE
            gridContainer.visibility = View.GONE
            renderHome()
        } else {
            homeScroll.visibility = View.GONE
            gridContainer.visibility = View.VISIBLE
            renderGrid(currentSection)
        }
    }

    private fun renderHome() {
        val byId = catalog.associateBy { it.id }
        val historyItems = store.getHistoryOrdered().mapNotNull { byId[it.itemId] }
        val movies = catalog.filter { it.type == MediaType.MOVIE }
        val series = catalog.filter { it.type == MediaType.SERIES }
        val channels = catalog.filter { it.type == MediaType.CHANNEL }

        if (featuredItem == null || catalog.none { it.id == featuredItem?.id }) {
            (historyItems.firstOrNull() ?: movies.firstOrNull() ?: catalog.firstOrNull())?.let {
                updateHero(it)
            }
        }

        bindRail(historyItems, tvContinueTitle, rvContinue, continueAdapter)
        bindRail(movies, tvMoviesTitle, rvMovies, moviesAdapter)
        bindRail(series, tvSeriesTitle, rvSeries, seriesAdapter)
        bindRail(channels, tvChannelsTitle, rvChannels, channelsAdapter)
    }

    private fun bindRail(
        list: List<MediaItem>,
        titleView: TextView,
        recyclerView: RecyclerView,
        adapter: PosterAdapter
    ) {
        val visible = list.isNotEmpty()
        titleView.visibility = if (visible) View.VISIBLE else View.GONE
        recyclerView.visibility = if (visible) View.VISIBLE else View.GONE
        adapter.submitList(list)
    }

    private fun renderGrid(section: Section) {
        etSearch.visibility = if (section == Section.SEARCH) View.VISIBLE else View.GONE

        val list = when (section) {
            Section.MOVIES -> {
                tvGridTitle.text = getString(R.string.nav_movies)
                catalog.filter { it.type == MediaType.MOVIE }
            }
            Section.SERIES -> {
                tvGridTitle.text = getString(R.string.nav_series)
                catalog.filter { it.type == MediaType.SERIES }
            }
            Section.CHANNELS -> {
                tvGridTitle.text = getString(R.string.nav_channels)
                catalog.filter { it.type == MediaType.CHANNEL }
            }
            Section.FAVORITES -> {
                tvGridTitle.text = getString(R.string.nav_favorites)
                val favs = store.getFavorites()
                catalog.filter { favs.contains(it.id) }
            }
            Section.HISTORY -> {
                tvGridTitle.text = getString(R.string.nav_history)
                val byId = catalog.associateBy { it.id }
                store.getHistoryOrdered().mapNotNull { byId[it.itemId] }
            }
            Section.SEARCH -> {
                tvGridTitle.text = getString(R.string.nav_search)
                val q = etSearch.text.toString().trim().lowercase()
                if (q.isEmpty()) catalog
                else catalog.filter {
                    it.title.lowercase().contains(q) ||
                        it.genre.lowercase().contains(q) ||
                        it.year.toString().contains(q)
                }
            }
            Section.HOME -> emptyList()
        }

        gridAdapter.submitList(list)
        tvEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun updateHero(item: MediaItem) {
        featuredItem = item
        tvHeroBadge.text = when (item.type) {
            MediaType.MOVIE -> "ФИЛЬМ • ${item.quality}"
            MediaType.SERIES -> "СЕРИАЛ • ${item.quality}"
            MediaType.CHANNEL -> "ПРЯМОЙ ЭФИР • ${item.quality}"
        }
        tvHeroTitle.text = item.title
        val parts = mutableListOf<String>()
        if (item.rating > 0.0) parts.add("★ ${String.format(Locale.US, "%.1f", item.rating)}")
        if (item.type != MediaType.CHANNEL) parts.add(item.year.toString())
        if (item.genre.isNotBlank()) parts.add(item.genre)
        if (item.duration.isNotBlank()) parts.add(item.duration)
        tvHeroMeta.text = parts.joinToString("  •  ")
        tvHeroDesc.text = item.description

        val accent = runCatching { Color.parseColor(item.accentHex) }.getOrDefault(Color.parseColor("#1D4ED8"))
        heroBanner.background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(accent, Color.parseColor("#111827"), Color.parseColor("#0B0F17"))
        ).apply { cornerRadius = 28f }
    }

    private fun openDetails(item: MediaItem) {
        startActivity(Intent(this, DetailsActivity::class.java).putExtra(DetailsActivity.EXTRA_ITEM, item))
    }

    private fun playDirectly(item: MediaItem) {
        val url = item.primaryStreamUrl()
        if (url.isBlank()) {
            openDetails(item)
            return
        }
        val ep = item.episodes.firstOrNull()
        val entry = store.getWatchEntry(item.id)
        val resumePos = if (entry != null && (ep == null || entry.episodeNumber == ep.number)) entry.positionMs else 0L
        PlayerLauncher.play(
            context = this,
            store = store,
            itemId = item.id,
            title = if (ep != null) "${item.title} — ${ep.number}. ${ep.title}" else item.title,
            streamUrl = url,
            episodeNumber = ep?.number ?: 0,
            startPositionMs = resumePos,
            forceExternal = store.getUseExternalPlayer()
        )
    }

    private fun showSourcesDialog() {
        val externalLabel = if (store.getUseExternalPlayer()) {
            "Плеер по умолчанию: Внешний (VLC/Just)"
        } else {
            "Плеер по умолчанию: Встроенный (ExoPlayer)"
        }
        val options = arrayOf(
            "Подключить плейлист IPTV (M3U/M3U8)",
            "Подключить свой JSON-каталог",
            "Открыть прямую ссылку на видео",
            externalLabel,
            "Обновить каталог",
            "Очистить историю просмотра",
            "Очистить кэш обложек"
        )
        AlertDialog.Builder(this, R.style.Theme_KinoHub_Dialog)
            .setTitle(R.string.sources_title)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> promptUrlDialog(
                        title = "Ссылка на M3U / M3U8 плейлист",
                        hint = "https://example.com/playlist.m3u",
                        initial = store.getM3uUrl()
                    ) { url ->
                        store.setM3uUrl(url)
                        Toast.makeText(this, "Загрузка плейлиста…", Toast.LENGTH_SHORT).show()
                        loadCatalog()
                    }
                    1 -> promptUrlDialog(
                        title = "Ссылка на JSON-каталог",
                        hint = "https://example.com/catalog.json",
                        initial = store.getJsonCatalogUrl()
                    ) { url ->
                        store.setJsonCatalogUrl(url)
                        Toast.makeText(this, "Загрузка каталога…", Toast.LENGTH_SHORT).show()
                        loadCatalog()
                    }
                    2 -> promptUrlDialog(
                        title = "Прямая ссылка на видео / поток",
                        hint = "https://example.com/video.mp4",
                        initial = ""
                    ) { url ->
                        if (url.isNotBlank()) {
                            PlayerLauncher.play(
                                context = this,
                                store = store,
                                itemId = "direct_${url.hashCode()}",
                                title = "Прямой поток",
                                streamUrl = url,
                                episodeNumber = 0,
                                startPositionMs = 0L,
                                forceExternal = store.getUseExternalPlayer()
                            )
                        }
                    }
                    3 -> {
                        store.setUseExternalPlayer(!store.getUseExternalPlayer())
                        Toast.makeText(this, "Настройка плеера сохранена", Toast.LENGTH_SHORT).show()
                    }
                    4 -> {
                        Toast.makeText(this, "Обновление каталога…", Toast.LENGTH_SHORT).show()
                        loadCatalog()
                    }
                    5 -> {
                        store.clearHistory()
                        renderCurrentSection()
                        Toast.makeText(this, "История очищена", Toast.LENGTH_SHORT).show()
                    }
                    6 -> {
                        ImageLoader.clear()
                        Toast.makeText(this, "Кэш обложек очищен", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .show()
    }

    private fun promptUrlDialog(title: String, hint: String, initial: String, onSave: (String) -> Unit) {
        val input = EditText(this).apply {
            this.hint = hint
            setText(initial)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            setTextColor(ContextCompat.getColor(context, R.color.text_primary))
            setHintTextColor(ContextCompat.getColor(context, R.color.text_secondary))
        }
        val wrap = LinearLayout(this).apply {
            setPadding(48, 24, 48, 8)
            addView(input, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        }
        AlertDialog.Builder(this, R.style.Theme_KinoHub_Dialog)
            .setTitle(title)
            .setView(wrap)
            .setPositiveButton(android.R.string.ok) { _, _ -> onSave(input.text.toString().trim()) }
            .setNeutralButton("Очистить") { _, _ -> onSave("") }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }
}
