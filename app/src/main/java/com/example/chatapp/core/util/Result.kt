package com.example.chatapp.core.util

sealed class Result<out T> {
    data class Success<out T>(val value: T): Result<T>()
    data class Error(val throwable: Throwable): Result<Nothing>()
    data object Loading: Result<Nothing>()
}
