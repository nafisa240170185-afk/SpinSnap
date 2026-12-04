package com.example.spinsnap

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.spinsnap.databinding.ItemOptionBinding

class OptionsAdapter(
    private val onEdit: (SpinOption) -> Unit,
    private val onDelete: (SpinOption) -> Unit
) : RecyclerView.Adapter<OptionsAdapter.ViewHolder>() {

    private var items: List<SpinOption> = emptyList()

    class ViewHolder(val binding: ItemOptionBinding) : RecyclerView.ViewHolder(binding.root)

    fun submit(list: List<SpinOption>) {
        items = list
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemOptionBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.binding.tvLabel.text = item.label
        holder.binding.viewDot.backgroundTintList =
            ColorStateList.valueOf(WheelView.colorFor(position))
        holder.binding.btnEdit.setOnClickListener { onEdit(item) }
        holder.binding.btnDelete.setOnClickListener { onDelete(item) }
    }

    override fun getItemCount(): Int = items.size
}