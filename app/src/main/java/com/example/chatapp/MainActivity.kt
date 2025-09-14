package com.example.chatapp

import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.chatapp.R
import com.example.chatapp.data.repo_impl.ChatRepositoryImpl
import com.example.chatapp.databinding.ActivityMainBinding
import com.example.chatapp.domain.usecase.LoadMessagesUseCase
import com.example.chatapp.domain.usecase.SendMessageUseCase
import com.example.chatapp.ui.chat.ChatAdapter
import com.example.chatapp.ui.chat.ChatViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val adapter = ChatAdapter()

    private val vm: ChatViewModel by viewModels {
        ChatVmFactory() // простая фабрика ниже
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.messagesList.layoutManager = LinearLayoutManager(this).apply { stackFromEnd = true }
        binding.messagesList.adapter = adapter

        binding.buttonSend.setOnClickListener {
            val text = binding.sendTextPlain.text?.toString().orEmpty()
            vm.onSendClicked(text)
            binding.sendTextPlain.text = null
        }

        lifecycleScope.launch {
            vm.state.collectLatest { s ->
                if (s.messages.isNotEmpty()) {
                    adapter.submit(s.messages)
                    binding.messagesList.scrollToPosition(adapter.itemCount - 1)
                }
                // s.isLoading / s.error — можешь отобразить
            }
        }

        if (savedInstanceState == null) vm.init()
    }

    // Простая фабрика без DI
    inner class ChatVmFactory : androidx.lifecycle.ViewModelProvider.Factory {
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
            val repo = ChatRepositoryImpl()
            val vm = ChatViewModel(
                LoadMessagesUseCase(repo),
                SendMessageUseCase(repo)
            )
            @Suppress("UNCHECKED_CAST")
            return vm as T
        }
    }
}
