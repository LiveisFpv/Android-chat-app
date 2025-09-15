package com.example.chatapp.ui.chat

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.chatapp.R

class AttachmentAdapter(
    private val resolver: ContentResolver,
    private val onClick: (Uri) -> Unit = {}
): RecyclerView.Adapter<AttachmentAdapter.VH>(){
    private val items = mutableListOf<Uri>()
    fun submit(uris: List<Uri>) {
        items.clear(); items.addAll(uris); notifyDataSetChanged()
    }
    override fun onCreateViewHolder(p: ViewGroup, v: Int): VH {
        val view = LayoutInflater.from(p.context).inflate(R.layout.item_attachment, p, false)
        return VH(view)
    }

    override fun getItemCount() = items.size

    override fun onBindViewHolder(h: VH, pos: Int) = h.bind(items[pos], resolver, onClick)

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        private val img: ImageView = view.findViewById(R.id.preview)
        private val label: TextView = view.findViewById(R.id.label)

        fun bind(uri: Uri, resolver: ContentResolver, onClick: (Uri) -> Unit) {
            val type = resolver.getType(uri) ?: "application/octet-stream"
            if (type.startsWith("image/")) {
                img.setImageURI(uri)
                label.visibility = View.GONE
            } else {
                img.setImageResource(android.R.drawable.ic_menu_save)
                label.text = getDisplayName(resolver, uri)
                label.visibility = View.VISIBLE
            }
            itemView.setOnClickListener { onClick(uri) }
        }

        private fun getDisplayName(resolver: ContentResolver, uri: Uri): String {
            resolver.query(uri, null, null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx != -1 && c.moveToFirst()) return c.getString(idx) ?: "file"
            }
            return "file"
        }
    }
}