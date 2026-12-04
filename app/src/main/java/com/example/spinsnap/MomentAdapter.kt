package com.example.spinsnap

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.spinsnap.databinding.ItemMomentBinding
import java.io.File

class MomentAdapter(
    private val onClick: (Moment) -> Unit
) : RecyclerView.Adapter<MomentAdapter.ViewHolder>() {

    private var items: List<Moment> = emptyList()

    class ViewHolder(val binding: ItemMomentBinding) : RecyclerView.ViewHolder(binding.root)

    fun submit(list: List<Moment>) {
        items = list
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemMomentBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val b = holder.binding
        val context = b.root.context
        val label = Formatters.primaryLabel(item)
        val spin = item.spinResult?.takeIf { it.isNotBlank() }
        val hasPhoto = PhotoHelper.exists(item.photoPath)

        b.tvTitle.text = item.title
        b.tvDate.text = Formatters.date(item.date)
        b.ivMusic.visibility = if (item.music.isNullOrBlank()) View.GONE else View.VISIBLE
        b.framePlaceholder.setBackgroundColor(WheelView.colorFor((item.id % 6).toInt()))

        if (hasPhoto) {
            b.ivPhoto.visibility = View.VISIBLE
            b.tvPlaceholder.visibility = View.GONE
            Glide.with(b.ivPhoto).load(File(item.photoPath!!)).centerCrop().into(b.ivPhoto)
        } else {
            Glide.with(b.ivPhoto).clear(b.ivPhoto)
            b.ivPhoto.visibility = View.GONE
            b.tvPlaceholder.visibility = View.VISIBLE
            b.tvPlaceholder.text = label
        }

        // Chip hasil spin hanya di atas foto (tanpa foto, hasil spin sudah jadi teks utama)
        if (hasPhoto && spin != null) {
            b.tvSpinChip.visibility = View.VISIBLE
            b.tvSpinChip.text = context.getString(R.string.moment_chip_spin, spin)
        } else {
            b.tvSpinChip.visibility = View.GONE
        }

        b.cardMoment.setOnClickListener { onClick(item) }
    }

    override fun getItemCount(): Int = items.size
}