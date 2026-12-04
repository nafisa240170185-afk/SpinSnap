package com.example.spinsnap

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.example.spinsnap.databinding.FragmentProfileBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth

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

        val openEditProfile = View.OnClickListener {
            startActivity(Intent(requireContext(), EditProfileActivity::class.java))
        }
        binding.frameAvatar.setOnClickListener(openEditProfile)
        binding.tvEditProfile.setOnClickListener(openEditProfile)

        binding.rowMyMoments.setOnClickListener {
            (requireActivity() as MainActivity).navigateTo(R.id.nav_gallery)
        }

        binding.rowSettings.setOnClickListener {
            startActivity(Intent(requireContext(), SettingsActivity::class.java))
        }

        binding.rowAbout.setOnClickListener {
            Toast.makeText(
                requireContext(),
                getString(R.string.profile_about_toast),
                Toast.LENGTH_LONG
            ).show()
        }

        binding.btnLogout.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.logout_title)
                .setMessage(R.string.logout_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.logout_title) { _, _ ->
                    FirebaseAuth.getInstance().signOut()
                    val intent = Intent(requireContext(), LoginActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }
                    startActivity(intent)
                }
                .show()
        }
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null) refreshProfile()
    }

    private fun refreshProfile() {
        val user = FirebaseAuth.getInstance().currentUser
        binding.tvProfileName.text =
            user?.displayName?.takeIf { it.isNotBlank() }
                ?: getString(R.string.profile_default_name)
        binding.tvProfileEmail.text = user?.email ?: "-"
        AvatarStore.bind(binding.ivAvatar, user?.uid ?: "")
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}