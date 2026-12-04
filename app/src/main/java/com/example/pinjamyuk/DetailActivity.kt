package com.example.pinjamyuk

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.example.pinjamyuk.data.PeminjamanRepository
import com.example.pinjamyuk.databinding.ActivityDetailBinding
import com.example.pinjamyuk.model.Peminjaman
import com.example.pinjamyuk.ui.DetailState
import com.example.pinjamyuk.ui.DetailViewModel
import com.example.pinjamyuk.util.DateUtils
import com.example.pinjamyuk.util.ErrorMessages
import com.example.pinjamyuk.util.ImageUtils
import com.example.pinjamyuk.util.StatusUi
import com.example.pinjamyuk.util.applySystemBarInsets
import com.example.pinjamyuk.util.awaitOrTimeout
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/** Detail peminjaman: lihat semua informasi, edit, hapus, dan tandai dikembalikan. */
class DetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDetailBinding
    private lateinit var viewModel: DetailViewModel
    private var itemId: String = ""
    private var currentItem: Peminjaman? = null
    private var deleting = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val id = intent.getStringExtra(EXTRA_ID)
        if (id.isNullOrEmpty()) {
            Toast.makeText(this, R.string.err_data_not_found, Toast.LENGTH_LONG).show()
            finish()
            return
        }
        itemId = id

        enableEdgeToEdge()
        binding = ActivityDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.toolbar.applySystemBarInsets(top = true, bottom = false)
        binding.scroll.applySystemBarInsets(top = false, bottom = true)

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.btnEdit.setOnClickListener {
            startActivity(
                Intent(this, FormActivity::class.java).putExtra(FormActivity.EXTRA_ID, itemId)
            )
        }
        binding.btnDelete.setOnClickListener { confirmDelete() }
        binding.btnMarkReturned.setOnClickListener { markReturned() }
        binding.btnRetryDetail.setOnClickListener { viewModel.start(itemId, force = true) }

        viewModel = ViewModelProvider(this)[DetailViewModel::class.java]
        viewModel.state.observe(this) { render(it) }
        viewModel.start(itemId)
    }

    private fun render(state: DetailState) {
        binding.progress.visibility = if (state.loading) View.VISIBLE else View.GONE
        binding.layoutErrorDetail.visibility = if (state.error != null) View.VISIBLE else View.GONE
        if (state.error != null) {
            binding.tvErrorDetail.text = ErrorMessages.firestore(this, state.error)
        }

        if (state.notFound) {
            // Saat penghapusan sedang berjalan, activity ditutup oleh callback hapus.
            if (!deleting) {
                Toast.makeText(this, R.string.err_data_not_found, Toast.LENGTH_LONG).show()
                finish()
            }
            return
        }

        val item = state.item
        currentItem = item
        binding.scroll.visibility = if (item != null) View.VISIBLE else View.GONE
        if (item != null) bindItem(item)
    }

    private fun bindItem(item: Peminjaman) {
        val status = item.efektifStatus(DateUtils.todayUtc())

        binding.tvNamaBarang.text = item.namaBarang
        StatusUi.apply(binding.tvStatus, status)
        binding.tvPeminjam.text = item.namaPeminjam
        binding.tvTelepon.text = item.nomorTelepon
        binding.tvTanggalPinjam.text = DateUtils.format(item.tanggalPinjam)
        binding.tvTanggalKembali.text = DateUtils.format(item.tanggalKembali)
        binding.tvKeterangan.text =
            item.keterangan.ifBlank { getString(R.string.value_empty) }

        val photo = ImageUtils.decode(item.fotoBase64, 1080)
        if (photo != null) {
            binding.imgFoto.setPadding(0, 0, 0, 0)
            binding.imgFoto.setImageBitmap(photo)
        } else {
            val padding = (56 * resources.displayMetrics.density).toInt()
            binding.imgFoto.setPadding(padding, padding, padding, padding)
            binding.imgFoto.setImageResource(R.drawable.ic_image)
        }

        // Tombol ini tidak berguna jika barang sudah dikembalikan.
        binding.btnMarkReturned.visibility =
            if (item.status == Peminjaman.STATUS_DIKEMBALIKAN) View.GONE else View.VISIBLE
    }

    private fun setBusy(busy: Boolean) {
        binding.progress.visibility = if (busy) View.VISIBLE else View.GONE
        binding.btnEdit.isEnabled = !busy
        binding.btnDelete.isEnabled = !busy
        binding.btnMarkReturned.isEnabled = !busy
    }

    private fun markReturned() {
        setBusy(true)
        PeminjamanRepository.updateStatus(itemId, Peminjaman.STATUS_DIKEMBALIKAN).awaitOrTimeout(
            timeoutMs = 5000L,
            onSuccess = {
                setBusy(false)
                Toast.makeText(this, R.string.msg_marked_returned, Toast.LENGTH_SHORT).show()
            },
            onFailure = { error ->
                setBusy(false)
                Toast.makeText(this, ErrorMessages.firestore(this, error), Toast.LENGTH_LONG).show()
            },
            onTimeout = {
                setBusy(false)
                Toast.makeText(this, R.string.msg_saved_offline, Toast.LENGTH_LONG).show()
            }
        )
    }

    private fun confirmDelete() {
        val name = currentItem?.namaBarang.orEmpty()
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.delete_title)
            .setMessage(getString(R.string.delete_message, name))
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_delete) { _, _ -> deleteItem() }
            .show()
    }

    private fun deleteItem() {
        deleting = true
        setBusy(true)
        PeminjamanRepository.delete(itemId).awaitOrTimeout(
            timeoutMs = 5000L,
            onSuccess = {
                Toast.makeText(this, R.string.msg_deleted, Toast.LENGTH_SHORT).show()
                finish()
            },
            onFailure = { error ->
                deleting = false
                setBusy(false)
                Toast.makeText(this, ErrorMessages.firestore(this, error), Toast.LENGTH_LONG).show()
            },
            onTimeout = {
                Toast.makeText(this, R.string.msg_deleted_offline, Toast.LENGTH_LONG).show()
                finish()
            }
        )
    }

    companion object {
        const val EXTRA_ID = "extra_id"
    }
}
