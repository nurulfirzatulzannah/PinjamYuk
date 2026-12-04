package com.example.pinjamyuk.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.widget.SearchView
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.pinjamyuk.DetailActivity
import com.example.pinjamyuk.FormActivity
import com.example.pinjamyuk.R
import com.example.pinjamyuk.databinding.FragmentListBinding
import com.example.pinjamyuk.model.Peminjaman
import com.example.pinjamyuk.util.DateUtils
import com.example.pinjamyuk.util.ErrorMessages

/** Daftar peminjaman dengan pencarian (nama barang / peminjam) dan filter status. */
class ListFragment : Fragment() {

    private var _binding: FragmentListBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: PeminjamanViewModel
    private lateinit var adapter: PeminjamanAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel = ViewModelProvider(requireActivity())[PeminjamanViewModel::class.java]

        adapter = PeminjamanAdapter { openDetail(it) }
        binding.rvPeminjaman.layoutManager = LinearLayoutManager(requireContext())
        binding.rvPeminjaman.adapter = adapter

        // Pulihkan pencarian dan filter (mis. setelah layar diputar)
        binding.searchView.setQuery(viewModel.query, false)
        binding.chipGroup.check(
            when (viewModel.filter) {
                Peminjaman.STATUS_DIPINJAM -> R.id.chipDipinjam
                Peminjaman.STATUS_DIKEMBALIKAN -> R.id.chipDikembalikan
                Peminjaman.STATUS_TERLAMBAT -> R.id.chipTerlambat
                else -> R.id.chipSemua
            }
        )

        binding.searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                viewModel.query = query.orEmpty()
                render()
                binding.searchView.clearFocus()
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                viewModel.query = newText.orEmpty()
                render()
                return true
            }
        })

        binding.chipGroup.setOnCheckedStateChangeListener { _, checkedIds ->
            viewModel.filter = when (checkedIds.firstOrNull()) {
                R.id.chipDipinjam -> Peminjaman.STATUS_DIPINJAM
                R.id.chipDikembalikan -> Peminjaman.STATUS_DIKEMBALIKAN
                R.id.chipTerlambat -> Peminjaman.STATUS_TERLAMBAT
                else -> null
            }
            render()
        }

        binding.fabTambah.setOnClickListener {
            startActivity(Intent(requireContext(), FormActivity::class.java))
        }
        binding.btnRetryList.setOnClickListener { viewModel.start() }

        viewModel.state.observe(viewLifecycleOwner) { render() }
    }

    private fun render() {
        val state = viewModel.state.value ?: return
        val hasError = state.error != null

        val query = viewModel.query.trim().lowercase()
        val filter = viewModel.filter
        val today = DateUtils.todayUtc()
        val result = state.items.filter { item ->
            val statusOk = filter == null || item.efektifStatus(today) == filter
            val queryOk = query.isEmpty() ||
                item.namaBarang.lowercase().contains(query) ||
                item.namaPeminjam.lowercase().contains(query)
            statusOk && queryOk
        }

        binding.progressList.isVisible = state.loading && state.items.isEmpty() && !hasError
        binding.layoutErrorList.isVisible = hasError
        if (hasError) {
            binding.tvErrorList.text = ErrorMessages.firestore(requireContext(), state.error)
        }

        val showEmpty = !state.loading && !hasError && result.isEmpty()
        binding.layoutEmptyList.isVisible = showEmpty
        if (showEmpty) {
            if (state.items.isEmpty()) {
                binding.tvEmptyTitle.setText(R.string.list_empty_title)
                binding.tvEmptyMessage.setText(R.string.list_empty_message)
            } else {
                binding.tvEmptyTitle.setText(R.string.list_not_found_title)
                binding.tvEmptyMessage.setText(R.string.list_not_found_message)
            }
        }

        binding.rvPeminjaman.isVisible = !hasError && result.isNotEmpty()
        adapter.submitList(result)
    }

    private fun openDetail(item: Peminjaman) {
        startActivity(
            Intent(requireContext(), DetailActivity::class.java)
                .putExtra(DetailActivity.EXTRA_ID, item.id)
        )
    }

    override fun onDestroyView() {
        binding.rvPeminjaman.adapter = null
        _binding = null
        super.onDestroyView()
    }
}
