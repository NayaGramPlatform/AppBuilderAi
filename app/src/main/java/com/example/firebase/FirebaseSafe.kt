package com.example.firebase

import android.content.Context
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private const val TAG = "FirebaseSafe"

fun isFirebaseAvailable(context: Context): Boolean {
    return try {
        val appCtx = context.applicationContext
        if (FirebaseApp.getApps(appCtx).isNotEmpty()) {
            true
        } else {
            FirebaseApp.initializeApp(appCtx) != null && FirebaseApp.getApps(appCtx).isNotEmpty()
        }
    } catch (e: Throwable) {
        Log.w(TAG, "Firebase not configured; running in local studio mode: ${e.message}")
        false
    }
}

fun safeFirebaseAuth(context: Context): FirebaseAuth? {
    if (!isFirebaseAvailable(context)) return null
    return try {
        Firebase.auth
    } catch (e: Throwable) {
        Log.w(TAG, "FirebaseAuth unavailable: ${e.message}")
        null
    }
}
