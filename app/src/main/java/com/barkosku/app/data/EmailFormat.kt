package com.barkosku.app.data

import android.util.Patterns

const val INVALID_EMAIL_MESSAGE = "Format email tidak valid."

fun isValidEmail(email: String): Boolean = Patterns.EMAIL_ADDRESS.matcher(email).matches()
