package com.sitoappy

import android.content.Context
import android.graphics.BitmapFactory
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.sitoappy.manager.IconFetcher
import com.sitoappy.model.WebApp
import java.io.File

class WebAppAdapter(
    private val context: Context,
    private val onItemClick: (WebApp) -> Unit,
    private val onItemLongClick: (WebApp) -> Unit
) : RecyclerView.Adapter<WebAppAdapter.ViewHolder>() {

    private val items = mutableListOf<WebApp>()

    fun setItems(newItems: List<WebApp>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_web_app, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount() = items.size

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val icon: ImageView = itemView.findViewById(R.id.appIcon)
        private val name: TextView = itemView.findViewById(R.id.appName)

        fun bind(app: WebApp) {
            name.text = app.name

            val iconFile = File(context.filesDir, "icons/${app.iconFile}")
            if (iconFile.exists()) {
                val bmp = BitmapFactory.decodeFile(iconFile.absolutePath)
                if (bmp != null) {
                    icon.setImageBitmap(bmp)
                } else {
                    icon.setImageBitmap(IconFetcher.generateLetterIcon(app.name))
                }
            } else {
                icon.setImageBitmap(IconFetcher.generateLetterIcon(app.name))
            }

            itemView.setOnClickListener { onItemClick(app) }
            itemView.setOnLongClickListener {
                onItemLongClick(app)
                true
            }
        }
    }
}
