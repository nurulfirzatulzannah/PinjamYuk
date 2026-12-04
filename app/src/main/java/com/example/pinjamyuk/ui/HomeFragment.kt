package com.example.pinjamyuk.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.pinjamyuk.DetailActivity
import com.example.pinjamyuk.FormActivity
import com.example.pinjamyuk.MainActivity
import com.example.pinjamyuk.R
import com.example.pinjamyuk.databinding.FragmentHomeBinding
import com.example.pinjamyuk.model.Peminjaman
import com.example.pinjamyuk.model.Stats
import com.example.pinjamyuk.util.DateUtils
import com.example.pinjamyuk.util.ErrorMessages
import com.example.pinjamyuk.util.UserUtils

/** Beranda: ringkasan jumlah peminjaman dan daftar peminjaman terbaru. */
class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: PeminjamanViewModel
    private lateinit var adapter: PeminjamanAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel = ViewModelProvider(requireActivity())[PeminjamanViewModel::class.java]

        adapter = PeminjamanAdapter { openDetail(it) }
        binding.rvRecent.layoutManager = LinearLayoutManager(requireContext())
        binding.rvRecent.adapter = adapter
        binding.rvRecent.isNestedScrollingEnabled = false

        val firstName = UserUtils.displayName(requireContext()).substringBefore(' ')
        binding.tvGreeting.text = getString(R.string.home_greeting, firstName)

        binding.btnTambah.setOnClickListener { openForm() }
        binding.btnTambahEmpty.setOnClickListener { openForm() }
        binding.tvLihatSemua.setOnClickListener {
            (activity as? MainActivity)?.selectTab(R.id.nav_list)
        }
        binding.btnRetryHome.setOnClickListener { viewModel.start() }

        viewModel.state.observe(viewLifecycleOwner) { render(it) }
    }

    private fun render(state: UiState) {
        val stats = Stats.from(state.items, DateUtils.todayUtc())
        binding.tvTotal.text = stats.total.toString()
        binding.tvDipinjam.text = stats.dipinjam.toString()
        binding.tvDikembalikan.text = stats.dikembalikan.toString()
        binding.tvTerlambat.text = stats.terlambat.toString()

        val recents = state.items.take(RECENT_LIMIT)
        val hasError = state.error != null

        binding.progressHome.isVisible = state.loading && state.items.isEmpty() && !hasError
        binding.layoutErrorHome.isVisible = hasError
        if (hasError) {
            binding.tvErrorHome.text = ErrorMessages.firestore(requireContext(), state.error)
        }
        binding.layoutEmptyHome.isVisible = !state.loading && !hasError && state.items.isEmpty()
        binding.rvRecent.isVisible = !hasError && recents.isNotEmpty()
        binding.tvLihatSemua.isVisible = !hasError && state.items.isNotEmpty()

        adapter.submitList(recents)
    }

    private fun openForm() {
        startActivity(Intent(requireContext(), FormActivity::class.java))
    }

    private fun openDetail(item: Peminjaman) {
        startActivity(
            Intent(requireContext(), DetailActivity::class.java)
                .putExtra(DetailActivity.EXTRA_ID, item.id)
        )
    }

    override fun onDestroyView() {
        binding.rvRecent.adapter = null
        _binding = null
        super.onDestroyView()
    }

    private companion object {
        const val RECENT_LIMIT = 5
    }
}
