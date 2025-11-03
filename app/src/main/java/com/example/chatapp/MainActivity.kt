package com.example.chatapp

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.PopupMenu
import androidx.core.view.GravityCompat
import androidx.core.widget.addTextChangedListener
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.chatapp.core.AppDependencies
import com.example.chatapp.data.repo.ChatRepository
import com.example.chatapp.data.repo.UserRepository
import com.example.chatapp.databinding.ActivityMainBinding
import com.example.chatapp.domain.model.ChatSession
import com.example.chatapp.domain.usecase.CreateChatUseCase
import com.example.chatapp.domain.usecase.DeleteChatUseCase
import com.example.chatapp.domain.usecase.ObserveActiveChatUseCase
import com.example.chatapp.domain.usecase.ObserveChatMessagesUseCase
import com.example.chatapp.domain.usecase.ObserveChatSessionsUseCase
import com.example.chatapp.domain.usecase.ObserveUserUseCase
import com.example.chatapp.domain.usecase.RenameChatUseCase
import com.example.chatapp.domain.usecase.SelectChatUseCase
import com.example.chatapp.domain.usecase.SendMessageUseCase
import com.example.chatapp.domain.usecase.SignOutUseCase
import com.example.chatapp.ui.chat.ChatAdapter
import com.example.chatapp.ui.chat.ChatListAdapter
import com.example.chatapp.ui.chat.ChatUiEvent
import com.example.chatapp.ui.chat.ChatViewModel
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val chatAdapter = ChatAdapter()
    private lateinit var chatListAdapter: ChatListAdapter

    private var searchQuery: String = ""

    private val loginLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != RESULT_OK) {
            Snackbar.make(binding.root, getString(R.string.error_login_required), Snackbar.LENGTH_LONG).show()
        }
    }

    private val viewModel: ChatViewModel by viewModels {
        ChatVmFactory(
            AppDependencies.provideChatRepository(applicationContext),
            AppDependencies.provideUserRepository(applicationContext)
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        chatListAdapter = ChatListAdapter(
            onChatClick = {
                viewModel.onChatSelected(it.id)
                binding.drawerLayout.closeDrawer(GravityCompat.START)
            },
            onChatLongClick = { chat, anchor -> showChatOptions(chat, anchor) }
        )

        setupRecyclerViews()
        setupListeners()
        observeState()
        observeEvents()
    }

    private fun setupRecyclerViews() {
        binding.messagesList.apply {
            layoutManager = LinearLayoutManager(this@MainActivity).apply { stackFromEnd = true }
            adapter = chatAdapter
        }
        binding.chatList.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = chatListAdapter
        }
    }

    private fun setupListeners() = with(binding) {
        menuButton.setOnClickListener {
            if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                drawerLayout.closeDrawer(GravityCompat.START)
            } else {
                drawerLayout.openDrawer(GravityCompat.START)
            }
        }
        newChatButton.setOnClickListener {
            viewModel.onCreateChatRequested()
            drawerLayout.closeDrawer(GravityCompat.START)
        }
        drawerNewChatButton.setOnClickListener {
            viewModel.onCreateChatRequested()
            drawerLayout.closeDrawer(GravityCompat.START)
        }
        attachButton.setOnClickListener {
            Toast.makeText(this@MainActivity, R.string.action_new_chat, Toast.LENGTH_SHORT).show()
        }
        voiceButton.setOnClickListener {
            Toast.makeText(this@MainActivity, R.string.content_description_voice, Toast.LENGTH_SHORT).show()
        }
        sendButton.setOnClickListener {
            attemptSendMessage()
        }
        messageInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                attemptSendMessage()
                true
            } else {
                false
            }
        }
        suggestionCreateImage.setOnClickListener { setInputAndSend(getString(R.string.suggestion_create_image)) }
        suggestionAdvise.setOnClickListener { setInputAndSend(getString(R.string.suggestion_advise)) }
        suggestionAnalyzeImage.setOnClickListener { setInputAndSend(getString(R.string.suggestion_analyze)) }

        chatSearchInput.addTextChangedListener { text ->
            searchQuery = text?.toString().orEmpty()
            filterChats(viewModel.state.value.chats)
        }

        signOutButton.setOnClickListener { viewModel.onSignOut() }
    }

    private fun attemptSendMessage() {
        val text = binding.messageInput.text?.toString().orEmpty()
        viewModel.onSendMessage(text)
        if (text.isNotBlank()) {
            binding.messageInput.text = null
        }
    }

    private fun setInputAndSend(text: String) {
        binding.messageInput.setText(text)
        binding.messageInput.setSelection(text.length)
        attemptSendMessage()
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.state.collectLatest { state ->
                        val activeTitle = state.activeChat?.title?.ifBlank { getString(R.string.placeholder_chat_name) }
                            ?: getString(R.string.placeholder_chat_name)
                        binding.chatTitleChip.text = activeTitle

                        chatAdapter.submit(state.messages)
                        if (state.messages.isEmpty()) {
                            binding.emptyStateContainer.visibility = View.VISIBLE
                        } else {
                            binding.emptyStateContainer.visibility = View.GONE
                        }

                        binding.sendingProgress.visibility = if (state.isSending) View.VISIBLE else View.GONE
                        binding.sendButton.isEnabled = !state.isSending

                        chatListAdapter.activeChatId = state.activeChat?.id
                        filterChats(state.chats)

                        binding.userName.text = state.user?.displayName ?: getString(R.string.placeholder_user)
                        val email = state.user?.email.orEmpty()
                        binding.userEmail.text = email
                        binding.userEmail.visibility = if (email.isBlank()) View.GONE else View.VISIBLE
                    }
                }
            }
        }
    }

    private fun observeEvents() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.events.collectLatest { event ->
                    when (event) {
                        is ChatUiEvent.ShowError -> Snackbar.make(binding.root, event.message, Snackbar.LENGTH_LONG).show()
                        ChatUiEvent.ScrollToBottom -> scrollMessagesToBottom()
                        is ChatUiEvent.NavigateToLogin -> openLogin(event.reason)
                    }
                }
            }
        }
    }

    private fun filterChats(chats: List<ChatSession>) {
        val filtered = if (searchQuery.isBlank()) {
            chats
        } else {
            chats.filter { it.title.contains(searchQuery, ignoreCase = true) }
        }
        chatListAdapter.submitList(filtered)
        binding.drawerEmptyState.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun openLogin(reason: String?) {
        if (reason != null) {
            Snackbar.make(binding.root, reason, Snackbar.LENGTH_SHORT).show()
        }
        val intent = Intent(this, LoginActivity::class.java)
        loginLauncher.launch(intent)
    }

    private fun scrollMessagesToBottom() {
        if (chatAdapter.itemCount > 0) {
            binding.messagesList.scrollToPosition(chatAdapter.itemCount - 1)
        }
    }

    private fun showChatOptions(session: ChatSession, anchor: View) {
        val popup = PopupMenu(this, anchor)
        popup.menuInflater.inflate(R.menu.menu_chat_session, popup.menu)
        popup.setOnMenuItemClickListener { item -> handleChatOption(item, session) }
        popup.show()
    }

    private fun handleChatOption(item: MenuItem, session: ChatSession): Boolean {
        return when (item.itemId) {
            R.id.action_rename -> {
                showRenameDialog(session)
                true
            }
            R.id.action_delete -> {
                viewModel.onDeleteChat(session.id)
                true
            }
            else -> false
        }
    }

    private fun showRenameDialog(session: ChatSession) {
        val input = EditText(this).apply {
            setText(session.title)
            setSelection(session.title.length)
        }
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.action_rename_chat)
            .setView(input)
            .setPositiveButton(android.R.string.ok) { dialog, _ ->
                val newTitle = input.text?.toString().orEmpty()
                viewModel.onRenameChat(session.id, newTitle)
                dialog.dismiss()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    inner class ChatVmFactory(
        private val chatRepository: ChatRepository,
        private val userRepository: UserRepository
    ) : androidx.lifecycle.ViewModelProvider.Factory {
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
            val viewModel = ChatViewModel(
                observeChats = ObserveChatSessionsUseCase(chatRepository),
                observeActiveChat = ObserveActiveChatUseCase(chatRepository),
                observeChatMessages = ObserveChatMessagesUseCase(chatRepository),
                createChat = CreateChatUseCase(chatRepository),
                selectChat = SelectChatUseCase(chatRepository),
                sendMessage = SendMessageUseCase(chatRepository),
                renameChat = RenameChatUseCase(chatRepository),
                deleteChat = DeleteChatUseCase(chatRepository),
                observeUser = ObserveUserUseCase(userRepository),
                signOut = SignOutUseCase(userRepository)
            )
            @Suppress("UNCHECKED_CAST")
            return viewModel as T
        }
    }
}
