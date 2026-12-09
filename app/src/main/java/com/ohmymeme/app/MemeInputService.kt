package com.ohmymeme.app

import android.content.ClipData
import android.content.ClipDescription
import android.content.Intent
import android.graphics.drawable.AnimatedImageDrawable
import android.inputmethodservice.InputMethodService
import android.net.Uri
import android.text.InputType
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputContentInfo
import android.view.inputmethod.InputMethodManager
import android.widget.AbsListView
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.GridView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import androidx.core.content.FileProvider
import java.io.File
import java.util.concurrent.Executors

class MemeInputService : InputMethodService() {
    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var status: TextView
    private lateinit var picker: Spinner
    private lateinit var share: Button
    private lateinit var grid: GridView
    private var items = emptyList<Meme>()
    private var listMode = ListMode.ALL
    private var contentTarget = 0
    private var queryGeneration = 0
    private var fallback: Meme? = null
    private var preview: AnimatedImageDrawable? = null

    override fun onCreateInputView(): View {
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(getColor(R.color.bg))
        }
        val actions = LinearLayout(this)
        fun button(label: Int, action: () -> Unit) = Button(this).apply {
            setText(label)
            minWidth = 0
            setOnClickListener { action() }
        }
        val navigation = listOf(
            button(R.string.meme_ime_all) { selectList(ListMode.ALL) },
            button(R.string.meme_ime_recent) { selectList(ListMode.RECENT) },
            button(R.string.meme_ime_favorites) { selectList(ListMode.FAVORITES) },
            button(R.string.meme_ime_switch) {
                if (!switchToPreviousInputMethod()) {
                    getSystemService(InputMethodManager::class.java)?.showInputMethodPicker()
                }
            }
        )
        navigation.forEach { actions.addView(it, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)) }
        panel.addView(actions)
        picker = Spinner(this).also { panel.addView(it) }
        picker.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, pos: Int, id: Long) {
                showItems(if (pos == 0) null else parent.getItemAtPosition(pos) as String)
            }
            override fun onNothingSelected(parent: AdapterView<*>) = Unit
        }
        status = TextView(this).apply {
            setTextColor(getColor(R.color.fg))
            setPadding(dp(8), 0, dp(8), 0)
        }
        panel.addView(status)
        share = button(R.string.meme_ime_share) { fallback?.let { prepare(it, systemShare = true) } }
            .apply { visibility = View.GONE }
        panel.addView(share)
        grid = GridView(this).apply {
            numColumns = 5
            adapter = ThumbnailAdapter()
            setOnItemClickListener { _, _, pos, _ -> items.getOrNull(pos)?.let { prepare(it) } }
            setOnItemLongClickListener { _, view, pos, _ ->
                val meme = items.getOrNull(pos) ?: return@setOnItemLongClickListener false
                val image = view as ImageView
                ThumbLoader.loadAnimated(this@MemeInputService, meme, { image.tag != meme.id }) { drawable ->
                    preview?.stop()
                    preview = drawable as? AnimatedImageDrawable
                    preview?.let {
                        image.setImageDrawable(it)
                        it.start()
                    }
                }
                true
            }
        }
        panel.addView(grid, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(166)))
        return panel
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        contentTarget++
        selectList(listMode)
        val target = contentTarget
        worker.execute {
            val tags = runCatching { MemeDb.get(this).getAllTags() }.getOrElse {
                android.util.Log.w(TAG, "Could not load tags", it)
                emptyList()
            }
            picker.post {
                if (target == contentTarget) {
                    picker.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item,
                        listOf(getString(R.string.meme_ime_all_tags)) + tags)
                }
            }
        }
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        contentTarget++
        queryGeneration++
        preview?.stop()
        preview = null
        fallback = null
        super.onFinishInputView(finishingInput)
    }

    override fun onDestroy() {
        worker.shutdownNow()
        super.onDestroy()
    }

    private fun selectList(mode: ListMode) {
        listMode = mode
        picker.setSelection(0)
        showItems(null)
    }

    private fun showItems(tag: String?) {
        val generation = ++queryGeneration
        val mode = listMode
        worker.execute {
            val loaded = runCatching {
                val db = MemeDb.get(this)
                when {
                    tag != null -> db.search(tags = listOf(tag), limit = 80)
                    mode == ListMode.RECENT -> db.getRecent(80)
                    else -> db.search(favoriteOnly = mode == ListMode.FAVORITES, limit = 80)
                }
            }
            grid.post {
                if (generation != queryGeneration) return@post
                loaded.exceptionOrNull()?.let { android.util.Log.w(TAG, "Could not load images", it) }
                items = loaded.getOrDefault(emptyList())
                (grid.adapter as BaseAdapter).notifyDataSetChanged()
                fallback = null
                share.visibility = View.GONE
                status.setText(when {
                    loaded.isFailure -> R.string.share_failed
                    items.isEmpty() -> R.string.meme_ime_empty
                    else -> R.string.meme_ime_choose
                })
            }
        }
    }

    private fun prepare(meme: Meme, systemShare: Boolean = false) {
        val info = currentInputEditorInfo
        val mime = meme.mimeType.replace("image/jpg", "image/jpeg")
        val connection = currentInputConnection
        val target = contentTarget
        if (!systemShare && (info == null || sensitiveField(info.inputType) || connection == null ||
                info.contentMimeTypes.orEmpty().none { ClipDescription.compareMimeTypes(mime, it) })) {
            showFallback(meme, R.string.meme_ime_unsupported)
            return
        }
        worker.execute {
            val uri = runCatching {
                val source = checkNotNull(Thumbnailer.findMemeFile(this, meme.filename))
                cacheDir.listFiles { file -> file.name.startsWith("ime-") }?.forEach {
                    if (System.currentTimeMillis() - it.lastModified() > CACHE_LIFETIME) it.delete()
                }
                val extension = File(meme.filename).extension
                val file = File.createTempFile("ime-", ".$extension", cacheDir)
                try {
                    source.copyTo(file)
                    FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
                } catch (e: Exception) {
                    file.delete()
                    throw e
                }
            }.getOrElse {
                android.util.Log.w(TAG, "Could not prepare image", it)
                null
            }
            grid.post {
                if (target != contentTarget) return@post
                if (uri == null || !submit(meme, mime, uri, connection, systemShare)) {
                    showFallback(meme, R.string.meme_ime_failed)
                    return@post
                }
                fallback = null
                share.visibility = View.GONE
                status.setText(R.string.meme_ime_choose)
                worker.execute {
                    if (ConfigStore.get(this).optBoolean("record_recent_use", true)) {
                        MemeDb.get(this).recordUse(meme.id)
                    }
                }
            }
        }
    }

    private fun submit(meme: Meme, mime: String, uri: Uri, connection: InputConnection?, systemShare: Boolean): Boolean {
        val label = meme.originalName.ifEmpty { meme.filename }
        return try {
            if (systemShare) {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = mime
                    putExtra(Intent.EXTRA_STREAM, uri)
                    clipData = ClipData(label, arrayOf(mime), ClipData.Item(uri))
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                startActivity(Intent.createChooser(send, getString(R.string.share_title)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            } else {
                connection?.commitContent(InputContentInfo(uri, ClipDescription(label, arrayOf(mime)), null),
                    InputConnection.INPUT_CONTENT_GRANT_READ_URI_PERMISSION, null) == true
            }
        } catch (e: Exception) {
            android.util.Log.w(TAG, "Image submission failed", e)
            false
        }
    }

    private fun showFallback(meme: Meme, reason: Int) {
        status.setText(reason)
        fallback = meme
        share.visibility = View.VISIBLE
    }

    private fun sensitiveField(inputType: Int): Boolean {
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        return when (inputType and InputType.TYPE_MASK_CLASS) {
            InputType.TYPE_CLASS_TEXT -> variation in setOf(InputType.TYPE_TEXT_VARIATION_PASSWORD,
                InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD, InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD)
            InputType.TYPE_CLASS_NUMBER -> variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
            else -> false
        }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private inner class ThumbnailAdapter : BaseAdapter() {
        override fun getCount() = items.size
        override fun getItem(position: Int) = items[position]
        override fun getItemId(position: Int) = getItem(position).id
        override fun getView(position: Int, reused: View?, parent: ViewGroup): View {
            val meme = getItem(position)
            val image = (reused as? ImageView ?: ImageView(this@MemeInputService)).apply {
                layoutParams = AbsListView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(62))
                (drawable as? AnimatedImageDrawable)?.stop()
                setImageDrawable(null)
                setPadding(dp(4), dp(4), dp(4), dp(4))
                scaleType = ImageView.ScaleType.FIT_CENTER
                contentDescription = meme.originalName.ifEmpty { meme.filename }
                tag = meme.id
            }
            ThumbLoader.loadThumb(this@MemeInputService, meme, { image.tag != meme.id }) { bitmap, _ ->
                if (image.drawable !is AnimatedImageDrawable) image.setImageBitmap(bitmap)
            }
            return image
        }
    }

    private enum class ListMode { ALL, RECENT, FAVORITES }

    private companion object {
        const val TAG = "MemeBridge/IME"
        const val CACHE_LIFETIME = 24 * 60 * 60 * 1000L
    }
}
