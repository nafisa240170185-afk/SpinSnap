package com.example.spinsnap

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.spinsnap.databinding.FragmentGalleryBinding
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class GalleryFragment : Fragment() {

    private var _binding: FragmentGalleryBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: MomentAdapter
    private var allMoments: List<Moment> = emptyList()
    private var query: String = ""

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentGalleryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = MomentAdapter { moment ->
            val intent = Intent(requireContext(), MomentDetailActivity::class.java)
                .putExtra(MomentDetailActivity.EXTRA_MOMENT_ID, moment.id)
            startActivity(intent)
        }
        binding.rvMoments.adapter = adapter

        binding.etSearch.doAfterTextChanged {
            query = it?.toString().orEmpty()
            render()
        }

        binding.btnStartSpin.setOnClickListener {
            (requireActivity() as MainActivity).navigateTo(R.id.nav_spin)
        }

        binding.btnCapture.setOnClickListener {
            startActivity(Intent(requireContext(), CaptureMomentActivity::class.java))
        }

        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
        val dao = AppDatabase.get(requireContext()).momentDao()

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                dao.observeAll(uid)
                    .catch {
                        if (_binding != null) {
                            binding.progressLoading.visibility = View.GONE
                            Toast.makeText(
                                requireContext(),
                                getString(R.string.gallery_load_failed),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                    .collect { list ->
                        allMoments = list
                        render()
                    }
            }
        }
    }

    private fun render() {
        val b = _binding ?: return
        val q = query.trim()

        val filtered = if (q.isEmpty()) {
            allMoments
        } else {
            allMoments.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.caption.contains(q, ignoreCase = true) ||
                    (it.spinResult?.contains(q, ignoreCase = true) == true)
            }
        }
        adapter.submit(filtered)

        b.progressLoading.visibility = View.GONE
        when {
            allMoments.isEmpty() -> {
                b.rvMoments.visibility = View.GONE
                b.tvNoResult.visibility = View.GONE
                b.layoutEmpty.visibility = View.VISIBLE
            }
            filtered.isEmpty() -> {
                b.rvMoments.visibility = View.GONE
                b.layoutEmpty.visibility = View.GONE
                b.tvNoResult.visibility = View.VISIBLE
            }
            else -> {
                b.layoutEmpty.visibility = View.GONE
                b.tvNoResult.visibility = View.GONE
                b.rvMoments.visibility = View.VISIBLE
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}