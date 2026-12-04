package com.example.spinsnap

import android.content.Context

object SpinDefaults {

    private val LABELS = listOf("Ngopi", "Makan", "Nonton", "Belanja", "Jalan-jalan")

    suspend fun ensureSeeded(context: Context, uid: String) {
        if (uid.isEmpty()) return
        val prefs = context.applicationContext
            .getSharedPreferences("spinsnap_prefs", Context.MODE_PRIVATE)
        val key = "seeded_$uid"
        if (prefs.getBoolean(key, false)) return

        val dao = AppDatabase.get(context).spinOptionDao()
        if (dao.count(uid) == 0) {
            dao.insertAll(LABELS.map { SpinOption(userId = uid, label = it) })
        }
        prefs.edit().putBoolean(key, true).apply()
    }
}