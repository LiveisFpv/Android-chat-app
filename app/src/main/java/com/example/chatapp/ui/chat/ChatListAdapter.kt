package com.example.chatapp.ui.chat

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.chatapp.R
import com.example.chatapp.databinding.ItemChatSessionBinding
import com.example.chatapp.domain.model.ChatSession
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ChatListAdapter(
    private val onChatClick: (ChatSession) -> Unit,
    private val onChatLongClick: (ChatSession, View) -> Unit
) : ListAdapter<ChatSession, ChatListAdapter.ChatSessionViewHolder>(DiffCallback) {

    var activeChatId: String? = null
        set(value) {
            field = value
            notifyDataSetChanged()
        }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChatSessionViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        val binding = ItemChatSessionBinding.inflate(inflater, parent, false)
        return ChatSessionViewHolder(binding, onChatClick, onChatLongClick)
    }

    override fun onBindViewHolder(holder: ChatSessionViewHolder, position: Int) {
        holder.bind(getItem(position), getItem(position).id == activeChatId)
    }

    class ChatSessionViewHolder(
        private val binding: ItemChatSessionBinding,
        private val onChatClick: (ChatSession) -> Unit,
        private val onChatLongClick: (ChatSession, View) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(session: ChatSession, isActive: Boolean) {
            binding.chatTitle.text = session.title.ifBlank { binding.root.context.getString(R.string.placeholder_chat_name) }
            binding.chatSubtitle.text = binding.root.context.getString(
                R.string.chat_session_subtitle,
                session.messageCount,
                formatTimestamp(session.updatedAt)
            )
            val resources = binding.root.resources
            binding.root.strokeWidth = if (isActive) resources.getDimensionPixelSize(R.dimen.chat_card_stroke) else 0
            binding.root.strokeColor = ContextCompat.getColor(
                binding.root.context,
                if (isActive) R.color.chat_accent_green else android.R.color.transparent
            )

            binding.root.setOnClickListener { onChatClick(session) }
            binding.root.setOnLongClickListener {
                onChatLongClick(session, binding.root)
                true
            }
        }

        private fun formatTimestamp(timestamp: Long): String {
            if (timestamp == 0L) return "--:--"
            val formatter = SimpleDateFormat("HH:mm", Locale.getDefault())
            return formatter.format(Date(timestamp))
        }
    }

    companion object {
        private val DiffCallback = object : DiffUtil.ItemCallback<ChatSession>() {
            override fun areItemsTheSame(oldItem: ChatSession, newItem: ChatSession): Boolean = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: ChatSession, newItem: ChatSession): Boolean = oldItem == newItem
        }
    }
}
