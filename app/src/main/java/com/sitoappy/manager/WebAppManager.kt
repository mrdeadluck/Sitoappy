package com.sitoappy.manager

import android.content.Context
import com.sitoappy.model.WebApp
import org.json.JSONArray
import org.json.JSONObject

class WebAppManager(context: Context) {

    private val prefs = context.getSharedPreferences("web_apps", Context.MODE_PRIVATE)

    fun getAll(): List<WebApp> {
        val json = prefs.getString("list", "[]") ?: "[]"
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { arr.getJSONObject(it).toWebApp() }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun save(app: WebApp) {
        val list = getAll().toMutableList()
        list.removeIf { it.id == app.id }
        list.add(0, app)
        persist(list)
    }

    fun delete(id: String) {
        val list = getAll().toMutableList()
        list.removeIf { it.id == id }
        persist(list)
    }

    fun find(id: String): WebApp? = getAll().find { it.id == id }

    private fun persist(list: List<WebApp>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        prefs.edit().putString("list", arr.toString()).apply()
    }

    private fun WebApp.toJson() = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("url", url)
        put("iconFile", iconFile)
        put("addedAt", addedAt)
    }

    private fun JSONObject.toWebApp() = WebApp(
        id = getString("id"),
        name = getString("name"),
        url = getString("url"),
        iconFile = getString("iconFile"),
        addedAt = optLong("addedAt", System.currentTimeMillis())
    )
}
