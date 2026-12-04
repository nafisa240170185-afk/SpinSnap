package com.example.spinsnap

import android.content.Context
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException

object AuthHelper {

    fun errorMessage(context: Context, e: Exception?): String {
        val resId = when (e) {
            is FirebaseNetworkException -> R.string.auth_error_network
            is FirebaseAuthUserCollisionException -> R.string.auth_error_email_taken
            is FirebaseAuthWeakPasswordException -> R.string.auth_error_weak_password
            is FirebaseAuthInvalidUserException -> R.string.auth_error_wrong_credentials
            is FirebaseAuthInvalidCredentialsException ->
                if (e.errorCode == "ERROR_INVALID_EMAIL") {
                    R.string.auth_error_invalid_email
                } else {
                    R.string.auth_error_wrong_credentials
                }
            is FirebaseTooManyRequestsException -> R.string.auth_error_too_many
            else -> R.string.auth_error_generic
        }
        return context.getString(resId)
    }
}