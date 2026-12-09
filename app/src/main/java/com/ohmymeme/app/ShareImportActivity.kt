package com.ohmymeme.app

import android.app.Application
import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.IntentCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModelProvider
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

class ShareImportActivity : AppCompatActivity() {
    private var progress: AlertDialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uris = sharedContent(intent)
        if (uris.isEmpty()) {
            Toast.makeText(this, R.string.share_import_empty, Toast.LENGTH_LONG).show()
            finish()
            return
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = Unit
        })
        progress = AlertDialog.Builder(this)
            .setMessage(R.string.share_import_saving)
            .setCancelable(false)
            .show()
        val model = ViewModelProvider(this)[ImportModel::class.java]
        model.result.observe(this) { result ->
            Toast.makeText(this, result.summary(this), Toast.LENGTH_LONG).show()
            finish()
        }
        model.start(uris)
    }

    override fun onDestroy() {
        progress?.dismiss()
        super.onDestroy()
    }

    private fun sharedContent(intent: Intent): List<Uri> {
        if (intent.type?.startsWith("image/") != true) return emptyList()
        val streams = try {
            when (intent.action) {
                Intent.ACTION_SEND -> listOfNotNull(
                    IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                )
                Intent.ACTION_SEND_MULTIPLE -> IntentCompat.getParcelableArrayListExtra(
                    intent, Intent.EXTRA_STREAM, Uri::class.java
                ).orEmpty().filterIsInstance<Uri>()
                else -> return emptyList()
            }
        } catch (e: RuntimeException) {
            android.util.Log.w("MemeBridge/Share", "Invalid share extras: ${e.javaClass.simpleName}")
            emptyList()
        }
        val clip = intent.clipData
        val clipUris = if (clip == null) emptyList() else
            (0 until clip.itemCount).mapNotNull { clip.getItemAt(it).uri }
        return (streams + clipUris).distinct().filter {
            it.scheme == ContentResolver.SCHEME_CONTENT && it.authority != "$packageName.fileprovider"
        }
    }

    class ImportModel(application: Application) : AndroidViewModel(application) {
        val result = MutableLiveData<MemeImporter.ImportResult>()
        private var started = false

        fun start(uris: List<Uri>) {
            if (started) return
            started = true
            executor.execute {
                val imported = MemeImporter.importUris(getApplication<Application>(), uris)
                if (imported.imported > 0) {
                    Thumbnailer.clearMissing()
                    revision.incrementAndGet()
                }
                result.postValue(imported)
            }
        }
    }

    companion object {
        private val executor = Executors.newSingleThreadExecutor()
        val revision = AtomicInteger()
    }
}
