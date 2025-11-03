package com.example.chatapp.ui.chat

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.chatapp.R
import com.example.chatapp.domain.model.Message
import com.example.chatapp.domain.model.MessageAuthor

class ChatAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private val items = mutableListOf<Message>()
    companion object {
        private const val TYPE_OUT = 1
        private const val TYPE_IN  = 2
    }
    fun submit(list: List<Message>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun getItemViewType(position: Int): Int =
        if (items[position].author == MessageAuthor.USER) TYPE_OUT else TYPE_IN

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inf = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_OUT) {
            OutVH(inf.inflate(R.layout.item_message_out, parent, false))
        } else {
            InVH(inf.inflate(R.layout.item_message_in, parent, false))
        }
    }

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val msg = items[position]
        when (holder) {
            is OutVH -> holder.bind(msg)
            is InVH  -> holder.bind(msg)
        }
    }

    private class OutVH(view: View) : RecyclerView.ViewHolder(view) {
        private val text: TextView = view.findViewById(R.id.messageText)
        private val attachList: RecyclerView = view.findViewById(R.id.attachmentsList)
        private val attachmentAdapter = AttachmentAdapter(view.context.contentResolver)

        init {
            attachList.layoutManager =
                LinearLayoutManager(view.context, LinearLayoutManager.HORIZONTAL, false)
            attachList.adapter = attachmentAdapter
        }
        fun bind(m: Message) {
            text.text = m.text
            if (m.attachments.isEmpty()) {
                attachList.visibility = View.GONE
            } else {
                attachList.visibility = View.VISIBLE
                attachmentAdapter.submit(m.attachments)
            }
        }
    }
    private class InVH(view: View) : RecyclerView.ViewHolder(view) {
        private val text: TextView = view.findViewById(R.id.messageText)
        private val attachList: RecyclerView = view.findViewById(R.id.attachmentsList)
        private val attachmentAdapter = AttachmentAdapter(view.context.contentResolver)

        init {
            attachList.layoutManager =
                LinearLayoutManager(view.context, LinearLayoutManager.HORIZONTAL, false)
            attachList.adapter = attachmentAdapter
        }
        fun bind(m: Message) {
            text.text = m.text
            if (m.attachments.isEmpty()) {
                attachList.visibility = View.GONE
            } else {
                attachList.visibility = View.VISIBLE
                attachmentAdapter.submit(m.attachments)
            }
        }
    }
}
