package com.example.pinjamyuk.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.pinjamyuk.LoginActivity
import com.example.pinjamyuk.R
import com.example.pinjamyuk.databinding.FragmentProfileBinding
import com.example.pinjamyuk.util.ThemeManager
import com.example.pinjamyuk.util.UserUtils
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val user = FirebaseAuth.getInstance().currentUser

        showName(UserUtils.displayName(requireContext()))
        binding.tvEmail.text = user?.email ?: getString(R.string.profile_no_email)

        if (user != null) {
            FirebaseFirestore.getInstance()
                .collection("users")
                .document(user.uid)
                .get()
                .addOnSuccessListener { doc ->
                    val name = doc.getString("nama")
                    if (_binding != null && !name.isNullOrBlank()) {
                        showName(name)
                    }
                }
        }

        // Pengaturan Mode Gelap
        binding.switchDarkMode.isChecked =
            ThemeManager.isDarkMode(requireContext())

        binding.switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            ThemeManager.setDarkMode(requireContext(), isChecked)
        }

        binding.btnLogout.setOnClickListener {
            confirmLogout()
        }
    }

    private fun showName(name: String) {
        binding.tvNama.text = name
    }

    private fun confirmLogout() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.logout_title)
            .setMessage(R.string.logout_message)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_yes_logout) { _, _ ->
                FirebaseAuth.getInstance().signOut()

                startActivity(
                    Intent(requireContext(), LoginActivity::class.java)
                        .addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK or
                                    Intent.FLAG_ACTIVITY_CLEAR_TASK
                        )
                )

                activity?.finish()
            }
            .show()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
