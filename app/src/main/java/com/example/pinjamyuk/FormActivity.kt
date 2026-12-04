package com.example.pinjamyuk

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import com.example.pinjamyuk.data.PeminjamanRepository
import com.example.pinjamyuk.databinding.ActivityFormBinding
import com.example.pinjamyuk.model.Peminjaman
import com.example.pinjamyuk.ui.FormViewModel
import com.example.pinjamyuk.util.DateUtils
import com.example.pinjamyuk.util.ErrorMessages
import com.example.pinjamyuk.util.ImageUtils
import com.example.pinjamyuk.util.applySystemBarInsets
import com.example.pinjamyuk.util.awaitOrTimeout
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.firebase.auth.FirebaseAuth
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/** Form untuk menambah (tanpa extra) atau mengedit (EXTRA_ID) data peminjaman. */
class FormActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFormBinding
    private lateinit var viewModel: FormViewModel
    private var editingId: String? = null

    private val executor: ExecutorService = Executors.newSingleThreadExecutor()

    // Storage Access Framework (OpenDocument): menampilkan pemilih file sistem sehingga foto di
    // Downloads, Pictures, Drive, dan lokasi lain bisa dipilih, tidak hanya yang terindeks galeri.
    // Tidak memerlukan izin penyimpanan. uri bernilai null jika pengguna membatalkan pemilihan.
    private val photoPicker =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) loadPhoto(uri)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityFormBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.toolbar.applySystemBarInsets(top = true, bottom = false)
        binding.scroll.applySystemBarInsets(top = false, bottom = true)

        viewModel = ViewModelProvider(this)[FormViewModel::class.java]
        editingId = intent.getStringExtra(EXTRA_ID)

        binding.toolbar.setTitle(
            if (editingId == null) R.string.form_add_title else R.string.form_edit_title
        )
        binding.toolbar.setNavigationOnClickListener { finish() }

        setupStatusDropdown()
        setupListeners()
        viewModel.foto.observe(this) { renderPhoto(it.orEmpty()) }

        if (!viewModel.initialized) {
            val id = editingId
            if (id == null) {
                val today = DateUtils.todayUtc()
                viewModel.tanggalPinjam = today
                viewModel.tanggalKembali = today + 7 * DateUtils.ONE_DAY_MS
                viewModel.status = Peminjaman.STATUS_DIPINJAM
                viewModel.initialized = true
            } else {
                loadExisting(id)
            }
        }
        renderDatesAndStatus()
    }

    private fun setupStatusDropdown() {
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_dropdown_item_1line,
            Peminjaman.ALL_STATUS
        )
        binding.actStatus.setAdapter(adapter)
        binding.actStatus.setOnItemClickListener { _, _, position, _ ->
            viewModel.status = Peminjaman.ALL_STATUS[position]
        }
    }

    private fun setupListeners() {
        binding.edtNamaBarang.doAfterTextChanged { binding.tilNamaBarang.error = null }
        binding.edtNamaPeminjam.doAfterTextChanged { binding.tilNamaPeminjam.error = null }
        binding.edtTelepon.doAfterTextChanged { binding.tilTelepon.error = null }

        val pickPinjam = View.OnClickListener {
            pickDate(viewModel.tanggalPinjam) {
                viewModel.tanggalPinjam = it
                renderDatesAndStatus()
            }
        }
        val pickKembali = View.OnClickListener {
            pickDate(viewModel.tanggalKembali) {
                viewModel.tanggalKembali = it
                binding.tilTanggalKembali.error = null
                renderDatesAndStatus()
            }
        }
        binding.edtTanggalPinjam.setOnClickListener(pickPinjam)
        binding.tilTanggalPinjam.setEndIconOnClickListener(pickPinjam)
        binding.edtTanggalKembali.setOnClickListener(pickKembali)
        binding.tilTanggalKembali.setEndIconOnClickListener(pickKembali)

        binding.btnPilihFoto.setOnClickListener {
            try {
                photoPicker.launch(arrayOf("image/*"))
            } catch (e: android.content.ActivityNotFoundException) {
                Toast.makeText(this, R.string.err_photo_failed, Toast.LENGTH_LONG).show()
            }
        }
        binding.btnHapusFoto.setOnClickListener { viewModel.foto.value = "" }
        binding.btnSimpan.setOnClickListener { simpan() }
    }

    private fun pickDate(initial: Long, onPicked: (Long) -> Unit) {
        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText(R.string.form_pick_date)
            .setSelection(initial)
            .build()
        picker.addOnPositiveButtonClickListener { onPicked(it) }
        picker.show(supportFragmentManager, "date_picker")
    }

    private fun renderDatesAndStatus() {
        binding.edtTanggalPinjam.setText(DateUtils.format(viewModel.tanggalPinjam))
        binding.edtTanggalKembali.setText(DateUtils.format(viewModel.tanggalKembali))
        binding.actStatus.setText(viewModel.status, false)
    }

    private fun renderPhoto(base64: String) {
        val bitmap = ImageUtils.decode(base64, 480)
        if (bitmap != null) {
            binding.imgFoto.setPadding(0, 0, 0, 0)
            binding.imgFoto.setImageBitmap(bitmap)
            binding.btnHapusFoto.visibility = View.VISIBLE
        } else {
            val padding = (48 * resources.displayMetrics.density).toInt()
            binding.imgFoto.setPadding(padding, padding, padding, padding)
            binding.imgFoto.setImageResource(R.drawable.ic_image)
            binding.btnHapusFoto.visibility = View.GONE
        }
    }

    private fun loadPhoto(uri: android.net.Uri) {
        val appContext = applicationContext
        executor.execute {
            val encoded = ImageUtils.encode(appContext, uri)
            if (encoded == null) {
                runOnUiThread {
                    Toast.makeText(appContext, R.string.err_photo_failed, Toast.LENGTH_LONG).show()
                }
            } else {
                viewModel.foto.postValue(encoded)
            }
        }
    }

    private fun loadExisting(id: String) {
        setLoading(true)
        PeminjamanRepository.getOnce(id).addOnCompleteListener { task ->
            setLoading(false)
            val item = if (task.isSuccessful) PeminjamanRepository.parse(task.result) else null
            if (item == null) {
                val message = if (task.isSuccessful) {
                    getString(R.string.err_data_not_found)
                } else {
                    ErrorMessages.firestore(this, task.exception)
                }
                Toast.makeText(this, message, Toast.LENGTH_LONG).show()
                finish()
                return@addOnCompleteListener
            }
            viewModel.docId = item.id
            viewModel.createdAt = item.createdAt
            viewModel.tanggalPinjam = item.tanggalPinjam
            viewModel.tanggalKembali = item.tanggalKembali
            viewModel.status = item.status
            viewModel.foto.value = item.fotoBase64
            viewModel.initialized = true

            binding.edtNamaBarang.setText(item.namaBarang)
            binding.edtNamaPeminjam.setText(item.namaPeminjam)
            binding.edtTelepon.setText(item.nomorTelepon)
            binding.edtKeterangan.setText(item.keterangan)
            renderDatesAndStatus()
        }
    }

    private fun validate(): Boolean {
        var valid = true

        if (binding.edtNamaBarang.text.toString().trim().isEmpty()) {
            binding.tilNamaBarang.error = requiredMessage(R.string.hint_item_name)
            valid = false
        }
        if (binding.edtNamaPeminjam.text.toString().trim().isEmpty()) {
            binding.tilNamaPeminjam.error = requiredMessage(R.string.hint_borrower)
            valid = false
        }

        val phone = binding.edtTelepon.text.toString().replace(Regex("[\\s-]"), "")
        if (phone.isEmpty()) {
            binding.tilTelepon.error = requiredMessage(R.string.hint_phone)
            valid = false
        } else if (!Regex("^\\+?[0-9]{8,15}$").matches(phone)) {
            binding.tilTelepon.error = getString(R.string.err_phone_invalid)
            valid = false
        }

        if (viewModel.tanggalKembali < viewModel.tanggalPinjam) {
            binding.tilTanggalKembali.error = getString(R.string.err_return_before_borrow)
            valid = false
        }
        return valid
    }

    private fun requiredMessage(labelRes: Int): String =
        getString(R.string.err_field_required, getString(labelRes))

    private fun simpan() {
        if (!validate()) return

        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            Toast.makeText(this, R.string.err_session_expired, Toast.LENGTH_LONG).show()
            startActivity(
                Intent(this, LoginActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            )
            finish()
            return
        }

        // ID dibuat satu kali agar tekan simpan berulang tidak membuat data ganda.
        val id = editingId ?: viewModel.docId ?: PeminjamanRepository.newId()
        viewModel.docId = id

        val item = Peminjaman(
            id = id,
            namaBarang = binding.edtNamaBarang.text.toString().trim(),
            namaPeminjam = binding.edtNamaPeminjam.text.toString().trim(),
            nomorTelepon = binding.edtTelepon.text.toString().trim(),
            tanggalPinjam = viewModel.tanggalPinjam,
            tanggalKembali = viewModel.tanggalKembali,
            status = viewModel.status,
            keterangan = binding.edtKeterangan.text.toString().trim(),
            fotoBase64 = viewModel.foto.value.orEmpty(),
            userId = uid,
            createdAt = if (viewModel.createdAt > 0L) viewModel.createdAt else System.currentTimeMillis()
        )

        setLoading(true)
        PeminjamanRepository.save(item).awaitOrTimeout(
            onSuccess = {
                Toast.makeText(this, R.string.msg_saved, Toast.LENGTH_SHORT).show()
                finish()
            },
            onFailure = { error ->
                setLoading(false)
                Toast.makeText(this, ErrorMessages.firestore(this, error), Toast.LENGTH_LONG).show()
            },
            onTimeout = {
                Toast.makeText(this, R.string.msg_saved_offline, Toast.LENGTH_LONG).show()
                finish()
            }
        )
    }

    private fun setLoading(loading: Boolean) {
        binding.progress.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnSimpan.isEnabled = !loading
    }

    override fun onDestroy() {
        executor.shutdown()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_ID = "extra_id"
    }
}