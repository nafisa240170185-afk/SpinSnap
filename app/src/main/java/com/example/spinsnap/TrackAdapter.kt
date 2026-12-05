package com.example.spinsnap

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.spinsnap.databinding.ItemTrackBinding

class TrackAdapter(
    private val onSelect: (Track) -> Unit,
    private val onTogglePlay: (Track) -> Unit
) : RecyclerView.Adapter<TrackAdapter.ViewHolder>() {

    private var items: List<Track> = emptyList()
    private var playingId: Long? = null

    class ViewHolder(val binding: ItemTrackBinding) : RecyclerView.ViewHolder(binding.root)

    fun submit(list: List<Track>) {
        items = list
        notifyDataSetChanged()
    }

    fun setPlaying(id: Long?) {
        playingId = id
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemTrackBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val track = items[position]
        val b = holder.binding
        val context = b.root.context

        b.tvTrackTitle.text = track.title
        b.tvTrackArtist.text = track.artist

        Glide.with(b.ivArt)
            .load(track.artworkUrl)
            .placeholder(R.drawable.ic_music)
            .centerCrop()
            .into(b.ivArt)

        val playing = playingId == track.id
        b.btnPlay.setImageResource(if (playing) R.drawable.ic_pause else R.drawable.ic_play)
        b.btnPlay.contentDescription = context.getString(
            if (playing) R.string.music_cd_stop else R.string.music_cd_play
        )

        b.btnPlay.setOnClickListener { onTogglePlay(track) }
        b.rowTrack.setOnClickListener { onSelect(track) }
    }

    override fun getItemCount(): Int = items.size
}