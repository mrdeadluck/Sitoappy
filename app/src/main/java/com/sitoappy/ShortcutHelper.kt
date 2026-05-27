package com.sitoappy

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.sitoappy.manager.IconFetcher
import com.sitoappy.model.WebApp
import java.io.File

object ShortcutHelper {

    fun pin(context: Context, app: WebApp) {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
            Toast.makeText(context, context.getString(R.string.shortcut_not_supported), Toast.LENGTH_LONG).show()
            return
        }

        val iconFile = File(context.filesDir, "icons/${app.iconFile}")
        val bitmap = if (iconFile.exists()) {
            BitmapFactory.decodeFile(iconFile.absolutePath) ?: IconFetcher.generateLetterIcon(app.name)
        } else {
            IconFetcher.generateLetterIcon(app.name)
        }

        val intent = Intent(context, WebAppActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            putExtra(WebAppActivity.EXTRA_APP_ID, app.id)
            putExtra(WebAppActivity.EXTRA_URL, app.url)
            putExtra(WebAppActivity.EXTRA_NAME, app.name)
        }

        val shortcut = ShortcutInfoCompat.Builder(context, app.id)
            .setShortLabel(app.name)
            .setLongLabel(app.name)
            .setIcon(IconCompat.createWithBitmap(bitmap))
            .setIntent(intent)
            .build()

        ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
    }
}
