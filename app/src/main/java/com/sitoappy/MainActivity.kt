package com.sitoappy

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import com.sitoappy.databinding.ActivityMainBinding
import com.sitoappy.manager.WebAppManager
import com.sitoappy.model.WebApp
import java.io.File

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var manager: WebAppManager
    private lateinit var adapter: WebAppAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        manager = WebAppManager(this)
        adapter = WebAppAdapter(this, ::openWebApp, ::showAppOptions)

        val columns = if (resources.configuration.screenWidthDp >= 600) 5 else 4
        binding.recyclerView.layoutManager = GridLayoutManager(this, columns)
        binding.recyclerView.adapter = adapter

        binding.fabAdd.setOnClickListener {
            startActivity(Intent(this, AddWebAppActivity::class.java))
        }

        binding.tvEmptyHint.setOnClickListener {
            startActivity(Intent(this, AddWebAppActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        val apps = manager.getAll()
        adapter.setItems(apps)
        binding.tvEmptyHint.visibility = if (apps.isEmpty()) View.VISIBLE else View.GONE
        binding.recyclerView.visibility = if (apps.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun openWebApp(app: WebApp) {
        startActivity(
            Intent(this, WebAppActivity::class.java).apply {
                putExtra(WebAppActivity.EXTRA_APP_ID, app.id)
                putExtra(WebAppActivity.EXTRA_URL, app.url)
                putExtra(WebAppActivity.EXTRA_NAME, app.name)
            }
        )
    }

    private fun showAppOptions(app: WebApp) {
        val options = arrayOf(
            getString(R.string.open),
            getString(R.string.add_to_home_screen),
            getString(R.string.delete)
        )
        AlertDialog.Builder(this)
            .setTitle(app.name)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> openWebApp(app)
                    1 -> requestPinShortcut(app)
                    2 -> confirmDelete(app)
                }
            }
            .show()
    }

    private fun requestPinShortcut(app: WebApp) {
        ShortcutHelper.pin(this, app)
    }

    private fun confirmDelete(app: WebApp) {
        AlertDialog.Builder(this)
            .setTitle(R.string.delete)
            .setMessage(getString(R.string.confirm_delete, app.name))
            .setPositiveButton(R.string.delete) { _, _ ->
                manager.delete(app.id)
                File(filesDir, "icons/${app.iconFile}").delete()
                refresh()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }
}
