package com.example.spinsnap

import android.content.Context
import android.content.res.ColorStateList
import android.widget.ImageView
import androidx.core.content.ContextCompat
import androidx.core.widget.ImageViewCompat
import com.bumptech.glide.Glide
import java.io.File

object AvatarStore {

    private const val PREFS = "spinsnap_prefs"

    private fun key(uid: String) = "avatar_$uid"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun get(context: Context, uid: String): String? {
        val path = prefs(context).getString(key(uid), null)
        return if (PhotoHelper.exists(path)) path else null
    }

    /** Menyimpan foto profil baru (atau menghapus kalau null). Foto lama ikut dihapus. */
    fun set(context: Context, uid: String, path: String?) {
        val old = prefs(context).getString(key(uid), null)
        if (old != null && old != path) PhotoHelper.delete(old)
        prefs(context).edit().apply {
            if (path == null) remove(key(uid)) else putString(key(uid), path)
        }.apply()
    }

    /** Menampilkan foto profil bulat, atau ikon orang kalau belum ada foto. */
    fun bind(imageView: ImageView, uid: String) {
        val context = imageView.context
        val path = get(context, uid)
        if (path != null) {
            imageView.setPadding(0, 0, 0, 0)
            ImageViewCompat.setImageTintList(imageView, null)
            Glide.with(imageView).load(File(path)).circleCrop().into(imageView)
        } else {
            Glide.with(imageView).clear(imageView)
            val pad = (24 * context.resources.displayMetrics.density).toInt()
            imageView.setPadding(pad, pad, pad, pad)
            imageView.setImageResource(R.drawable.ic_person)
            ImageViewCompat.setImageTintList(
                imageView,
                ColorStateList.valueOf(ContextCompat.getColor(context, R.color.purple_primary))
            )
        }
    }
}