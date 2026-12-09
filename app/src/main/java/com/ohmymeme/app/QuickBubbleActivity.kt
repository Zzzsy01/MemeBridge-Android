package com.ohmymeme.app

import android.app.Activity
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Bundle
import android.util.Rational
import android.widget.ImageView
import android.widget.Toast

class QuickBubbleActivity : Activity() {
    private var opened = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val image = ImageView(this).apply {
            setImageResource(R.mipmap.ic_launcher)
            scaleType = ImageView.ScaleType.FIT_CENTER
            setBackgroundColor(getColor(R.color.bg))
            contentDescription = getString(R.string.quick_bubble_library)
            setOnClickListener { openLibrary() }
        }
        setContentView(image)
    }

    override fun onResume() {
        super.onResume()
        if (opened) return
        opened = true
        window.decorView.post {
            if (isFinishing || isDestroyed) return@post
            val target = PendingIntent.getActivity(this, 0, libraryIntent(), PendingIntent.FLAG_IMMUTABLE)
            val label = getString(R.string.quick_bubble_library)
            val action = RemoteAction(Icon.createWithResource(this, R.drawable.ic_qs_tile), label, label, target)
            val params = PictureInPictureParams.Builder().setAspectRatio(Rational(1, 1))
                .setActions(listOf(action)).build()
            val entered = runCatching { enterPictureInPictureMode(params) }.getOrElse {
                android.util.Log.w("MemeBridge/PiP", "Could not open picture-in-picture", it)
                false
            }
            if (!entered) {
                Toast.makeText(this, R.string.quick_bubble_unavailable, Toast.LENGTH_LONG).show()
                finish()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        opened = false
    }

    private fun libraryIntent() = Intent(this, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)

    private fun openLibrary() {
        startActivity(libraryIntent())
        finish()
    }
}
