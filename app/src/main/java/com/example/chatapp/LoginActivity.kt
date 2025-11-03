package com.example.chatapp

import android.os.Bundle
import android.util.Patterns
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.chatapp.core.AppDependencies
import com.example.chatapp.data.repo.UserRepository
import com.example.chatapp.databinding.ActivityLoginBinding
import com.example.chatapp.domain.usecase.SignInUseCase
import com.example.chatapp.ui.login.LoginEvent
import com.example.chatapp.ui.login.LoginViewModel
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding

    private val viewModel: LoginViewModel by viewModels {
        LoginVmFactory(AppDependencies.provideUserRepository(applicationContext))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupListeners()
        observeState()
        observeEvents()
    }

    private fun setupListeners() = with(binding) {
        loginButton.setOnClickListener {
            val email = emailInput.text?.toString().orEmpty()
            val password = passwordInput.text?.toString().orEmpty()
            if (validateInputs(email, password)) {
                viewModel.onLoginClicked(email, password)
            }
        }
    }

    private fun validateInputs(email: String, password: String): Boolean {
        var isValid = true
        binding.emailInputLayout.error = null
        binding.passwordInputLayout.error = null

        if (email.isBlank()) {
            binding.emailInputLayout.error = getString(R.string.error_field_required)
            isValid = false
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.emailInputLayout.error = getString(R.string.error_invalid_email)
            isValid = false
        }
        if (password.isBlank()) {
            binding.passwordInputLayout.error = getString(R.string.error_field_required)
            isValid = false
        } else if (password.length < 6) {
            binding.passwordInputLayout.error = getString(R.string.error_invalid_password)
            isValid = false
        }
        return isValid
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collectLatest { state ->
                    binding.loginProgress.visibility = if (state.isLoading) android.view.View.VISIBLE else android.view.View.GONE
                    binding.loginButton.isEnabled = !state.isLoading
                }
            }
        }
    }

    private fun observeEvents() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.events.collectLatest { event ->
                    when (event) {
                        LoginEvent.Success -> {
                            setResult(RESULT_OK)
                            finish()
                        }
                        is LoginEvent.Error -> {
                            Snackbar.make(binding.root, event.message, Snackbar.LENGTH_LONG).show()
                        }
                    }
                }
            }
        }
    }

    inner class LoginVmFactory(
        private val userRepository: UserRepository
    ) : androidx.lifecycle.ViewModelProvider.Factory {
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
            val viewModel = LoginViewModel(
                signIn = SignInUseCase(userRepository)
            )
            @Suppress("UNCHECKED_CAST")
            return viewModel as T
        }
    }
}
