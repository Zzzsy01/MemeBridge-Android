package com.ohmymeme.app

import android.content.ClipData
import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.MediaStore
import android.util.Base64
import androidx.annotation.RequiresApi
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.ByteArrayOutputStream
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ShareImportTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    @Test
    fun shareSingleAndBatchKeepOriginalBytesAndDeduplicate() {
        assumeTrue(Build.VERSION.SDK_INT >= 29)
        if (Build.VERSION.SDK_INT >= 29) exerciseShareEntry()
    }

    @RequiresApi(29)
    private fun exerciseShareEntry() {
        val gif = Base64.decode(
            "R0lGODlhCQAHAIEAAP8AAAAAAAAAAAAAACH/C05FVFNDQVBFMi4wAwEAAAAh+QQACgAAACwAAAAACQAHAAAIDwABCBxIsKDBgwgTKkQYEAAh+QQBCgABACwAAAAACQAHAIEAAP8AAAAAAAAAAAAIDwABCBxIsKDBgwgTKkQYEAA7",
            Base64.DEFAULT
        )
        val png = ByteArrayOutputStream().use { output ->
            val bitmap = Bitmap.createBitmap(11, 9, Bitmap.Config.ARGB_8888)
            try {
                bitmap.eraseColor(0xFF3D9F22.toInt())
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output))
                output.toByteArray()
            } finally {
                bitmap.recycle()
            }
        }
        val hashes = listOf(gif, png).map { FileUtils.sha256(it.inputStream()) }
        val db = MemeDb.get(context)
        val previous = hashes.filter { db.getByHash(it) != null }
        val uris = mutableListOf<Uri>()
        try {
            uris.add(addMedia("share-fixture.gif", "image/gif", gif))
            uris.add(addMedia("share-fixture.png", "image/png", png))
            launchShare(listOf(uris[0]), "image/gif")
            assertStored(gif, hashes[0])
            launchShare(uris, "image/*")
            assertStored(png, hashes[1])
            val retry = MemeImporter.importUris(context, uris)
            assertEquals(0, retry.imported)
            assertEquals(2, retry.duplicates)
        } finally {
            uris.forEach { context.contentResolver.delete(it, null, null) }
            (hashes - previous.toSet()).mapNotNull(db::getByHash).forEach { row ->
                db.deleteMeme(row.id)
                StoragePaths.cacheDir(context).child(row.filename).delete()
            }
        }
    }

    @RequiresApi(29)
    private fun addMedia(name: String, mime: String, bytes: ByteArray): Uri {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/MemeBridgeTests")
        }
        val uri = checkNotNull(resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values))
        try {
            checkNotNull(resolver.openOutputStream(uri)).use { it.write(bytes) }
            return uri
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }
    }

    private fun launchShare(uris: List<Uri>, mime: String) {
        val intent = Intent(context, ShareImportActivity::class.java).apply {
            action = if (uris.size == 1) Intent.ACTION_SEND else Intent.ACTION_SEND_MULTIPLE
            type = mime
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            clipData = ClipData("Images", arrayOf(mime), ClipData.Item(uris.first())).apply {
                uris.drop(1).forEach { addItem(ClipData.Item(it)) }
            }
            if (uris.size == 1) putExtra(Intent.EXTRA_STREAM, uris.first())
            else putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
        }
        instrumentation.startActivitySync(intent)
    }

    private fun assertStored(expected: ByteArray, hash: String) {
        val db = MemeDb.get(context)
        val deadline = SystemClock.elapsedRealtime() + 10_000
        var row = db.getByHash(hash)
        while (row == null && SystemClock.elapsedRealtime() < deadline) {
            SystemClock.sleep(50)
            row = db.getByHash(hash)
        }
        assertNotNull("Shared image was not indexed", row)
        val saved = StoragePaths.cacheDir(context).child(row!!.filename)
        assertArrayEquals(expected, saved.openInputStream().use { it.readBytes() })
    }
}
