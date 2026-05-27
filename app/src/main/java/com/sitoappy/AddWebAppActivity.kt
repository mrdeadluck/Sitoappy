package com.sitoappy

import android.graphics.Bitmap
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.sitoappy.databinding.ActivityAddWebAppBinding
import com.sitoappy.manager.IconFetcher
import com.sitoappy.manager.WebAppManager
import com.sitoappy.model.WebApp
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class AddWebAppActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddWebAppBinding
    private lateinit var manager: WebAppManager

    private var fetchedBitmap: Bitmap? = null
    private var fetchedTitle: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddWebAppBinding.inflate(layoutInflater)
        setContentView(binding.root)

        manager = WebAppManager(this)

        // Handle Share intent
        val sharedText = intent.getStringExtra(android.content.Intent.EXTRA_TEXT)
            ?: intent.getStringExtra(android.content.Intent.EXTRA_SUBJECT)
        if (sharedText != null) {
            val url = extractUrl(sharedText)
            if (url != null) {
                binding.etUrl.setText(url)
                fetchSiteInfo(url)
            }
        }

        binding.btnFetch.setOnClickListener {
            val url = normalizeUrl(binding.etUrl.text.toString().trim())
            if (url.isNotEmpty()) {
                binding.etUrl.setText(url)
                fetchSiteInfo(url)
            } else {
                binding.etUrl.error = getString(R.string.enter_url)
            }
        }

        binding.etUrl.setOnEditorActionListener { _, actionId, event ->
            if (actionId == EditorInfo.IME_ACTION_GO ||
                event?.keyCode == KeyEvent.KEYCODE_ENTER
            ) {
                binding.btnFetch.performClick()
                true
            } else false
        }

        binding.btnAdd.setOnClickListener { saveWebApp() }
        binding.btnCancel.setOnClickListener { finish() }
    }

    private fun fetchSiteInfo(url: String) {
        showLoading(true)
        showPreview(false)

        lifecycleScope.launch {
            val meta = IconFetcher.fetch(url)
            fetchedTitle = meta.title
            fetchedBitmap = meta.iconBitmap ?: IconFetcher.generateLetterIcon(meta.title)

            binding.etName.setText(fetchedTitle)
            binding.imgPreviewIcon.setImageBitmap(fetchedBitmap)
            binding.tvPreviewDomain.text = IconFetcher.domainFromUrl(url)

            showLoading(false)
            showPreview(true)
        }
    }

    private fun saveWebApp() {
        val name = binding.etName.text.toString().trim()
        val url = normalizeUrl(binding.etUrl.text.toString().trim())

        if (name.isEmpty()) {
            binding.etName.error = getString(R.string.enter_name)
            return
        }
        if (url.isEmpty()) {
            binding.etUrl.error = getString(R.string.enter_url)
            return
        }

        val id = UUID.randomUUID().toString()
        val iconFileName = saveIcon(id)

        val app = WebApp(id = id, name = name, url = url, iconFile = iconFileName)
        manager.save(app)

        Toast.makeText(this, getString(R.string.app_added, name), Toast.LENGTH_SHORT).show()

        // Offer to pin shortcut
        ShortcutHelper.pin(this, app)

        finish()
    }

    private fun saveIcon(id: String): String {
        val bitmap = fetchedBitmap ?: IconFetcher.generateLetterIcon(
            binding.etName.text.toString().trim().ifEmpty { "?" }
        )
        val dir = File(filesDir, "icons").also { it.mkdirs() }
        val fileName = "$id.png"
        val file = File(dir, fileName)
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 95, it) }
        return fileName
    }

    private fun showLoading(loading: Boolean) {
        binding.progressFetch.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnFetch.isEnabled = !loading
        binding.btnAdd.isEnabled = !loading
    }

    private fun showPreview(show: Boolean) {
        binding.cardPreview.visibility = if (show) View.VISIBLE else View.GONE
        binding.btnAdd.isEnabled = show
    }

    private fun normalizeUrl(input: String): String = when {
        input.startsWith("http://") || input.startsWith("https://") -> input
        input.contains(".") && !input.contains(" ") -> "https://$input"
        else -> input
    }

    private fun extractUrl(text: String): String? {
        // Try to find a URL in the shared text
        val urlRegex = Regex("""https?://[^\s]+""")
        return urlRegex.find(text)?.value
            ?: if (text.contains(".") && !text.contains(" ")) text else null
    }
}
