package com.example.chatapp.data.repo_impl

import android.content.Context
import androidx.core.content.edit
import com.example.chatapp.core.util.Result
import com.example.chatapp.data.repo.UserRepository
import com.example.chatapp.domain.model.UserAccount
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.util.UUID

private const val PREFS_NAME = "chat_user_prefs"
private const val KEY_ID = "id"
private const val KEY_NAME = "name"
private const val KEY_EMAIL = "email"
private const val KEY_PASSWORD = "password"

class UserRepositoryImpl(
    context: Context,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) : UserRepository {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val userFlow = MutableStateFlow(loadUser())

    override val currentUser: Flow<UserAccount?> = userFlow.asStateFlow()

    override suspend fun signIn(email: String, password: String): Result<UserAccount> = withContext(dispatcher) {
        if (email.isBlank() || password.isBlank()) {
            return@withContext Result.Error(IllegalArgumentException("Email и пароль обязательны"))
        }

        val normalizedEmail = email.trim()
        val passwordHash = hashPassword(password.trim())
        val storedEmail = prefs.getString(KEY_EMAIL, null)
        val storedPassword = prefs.getString(KEY_PASSWORD, null)

        if (storedEmail != null &&
            storedEmail.equals(normalizedEmail, ignoreCase = true) &&
            storedPassword != null &&
            storedPassword != passwordHash
        ) {
            return@withContext Result.Error(IllegalArgumentException("Неверный пароль"))
        }

        val account = (userFlow.value?.takeIf { it.email.equals(normalizedEmail, ignoreCase = true) }
            ?: UserAccount(
                id = prefs.getString(KEY_ID, null) ?: UUID.randomUUID().toString(),
                displayName = buildDisplayName(normalizedEmail),
                email = normalizedEmail
            )).copy(
            displayName = buildDisplayName(normalizedEmail),
            email = normalizedEmail
        )

        prefs.edit(commit = true) {
            putString(KEY_ID, account.id)
            putString(KEY_NAME, account.displayName)
            putString(KEY_EMAIL, account.email)
            putString(KEY_PASSWORD, passwordHash)
        }

        userFlow.value = account
        Result.Success(account)
    }

    override suspend fun signOut() = withContext(dispatcher) {
        prefs.edit(commit = true) { clear() }
        userFlow.value = null
    }

    private fun loadUser(): UserAccount? {
        val id = prefs.getString(KEY_ID, null) ?: return null
        val email = prefs.getString(KEY_EMAIL, null) ?: return null
        val name = prefs.getString(KEY_NAME, null) ?: buildDisplayName(email)
        return UserAccount(id = id, displayName = name, email = email)
    }

    private fun hashPassword(password: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hash = digest.digest(password.toByteArray())
        return hash.joinToString("") { byte ->
            ((byte.toInt() and 0xff) + 0x100).toString(16).substring(1)
        }
    }

    private fun buildDisplayName(email: String): String =
        email.substringBefore('@', email).ifBlank { email }
}
