package com.example.spinsnap

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.spinsnap.databinding.FragmentHomeBinding
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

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

        val user = FirebaseAuth.getInstance().currentUser
        val firstName = user?.displayName
            ?.takeIf { it.isNotBlank() }
            ?.trim()
            ?.substringBefore(" ")
            ?: getString(R.string.home_default_name)
        binding.tvGreeting.text = getString(R.string.home_greeting, firstName)

        val adapter = MomentAdapter { moment ->
            val intent = Intent(requireContext(), MomentDetailActivity::class.java)
                .putExtra(MomentDetailActivity.EXTRA_MOMENT_ID, moment.id)
            startActivity(intent)
        }
        binding.rvLatest.adapter = adapter

        val uid = user?.uid ?: ""
        viewLifecycleOwner.lifecycleScope.launch {
            SpinDefaults.ensureSeeded(requireContext(), uid)
            val db = AppDatabase.get(requireContext())

            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    db.spinOptionDao().observeAll(uid).collect { list ->
                        binding.wheelPreview.setOptions(list.map { it.label })
                    }
                }
                launch {
                    db.momentDao().observeAll(uid).collect { list ->
                        val latest = list.take(4)
                        adapter.submit(latest)
                        binding.rvLatest.visibility =
                            if (latest.isEmpty()) View.GONE else View.VISIBLE
                        binding.cardEmpty.visibility =
                            if (latest.isEmpty()) View.VISIBLE else View.GONE
                    }
                }
            }
        }

        binding.btnSpinNow.setOnClickListener {
            (requireActivity() as MainActivity).navigateTo(R.id.nav_spin)
        }

        binding.btnCaptureHome.setOnClickListener {
            startActivity(Intent(requireContext(), CaptureMomentActivity::class.java))
        }

        binding.tvSeeAll.setOnClickListener {
            (requireActivity() as MainActivity).navigateTo(R.id.nav_gallery)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}