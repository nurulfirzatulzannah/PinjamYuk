package com.example.pinjamyuk.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.pinjamyuk.R
import com.example.pinjamyuk.databinding.ItemPeminjamanBinding
import com.example.pinjamyuk.model.Peminjaman
import com.example.pinjamyuk.util.DateUtils
import com.example.pinjamyuk.util.ImageUtils
import com.example.pinjamyuk.util.StatusUi

class PeminjamanAdapter(
    private val onItemClick: (Peminjaman) -> Unit
) : ListAdapter<Peminjaman, PeminjamanAdapter.ViewHolder>(DiffCallback) {

    class ViewHolder(val binding: ItemPeminjamanBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
        ViewHolder(ItemPeminjamanBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = getItem(position)
        val binding = holder.binding
        val context = binding.root.context

        binding.tvNamaBarang.text = item.namaBarang
        binding.tvPeminjam.text = context.getString(R.string.item_borrower, item.namaPeminjam)
        binding.tvTanggal.text = context.getString(
            R.string.item_date_range,
            DateUtils.format(item.tanggalPinjam),
            DateUtils.format(item.tanggalKembali)
        )
        StatusUi.apply(binding.tvStatus, item.efektifStatus(DateUtils.todayUtc()))

        val thumbnail = ImageUtils.decode(item.fotoBase64, 160)
        if (thumbnail != null) {
            binding.imgThumb.setPadding(0, 0, 0, 0)
            binding.imgThumb.setImageBitmap(thumbnail)
        } else {
            val padding = (16 * context.resources.displayMetrics.density).toInt()
            binding.imgThumb.setPadding(padding, padding, padding, padding)
            binding.imgThumb.setImageResource(R.drawable.ic_box)
        }

        binding.cardRoot.setOnClickListener { onItemClick(item) }
    }

    private object DiffCallback : DiffUtil.ItemCallback<Peminjaman>() {
        override fun areItemsTheSame(oldItem: Peminjaman, newItem: Peminjaman) =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: Peminjaman, newItem: Peminjaman) =
            oldItem == newItem
    }
}
