package com.example.spinsnap

import android.content.DialogInterface
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.spinsnap.databinding.DialogOptionInputBinding
import com.example.spinsnap.databinding.FragmentSpinBinding
import com.example.spinsnap.databinding.SheetOptionsBinding
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import kotlin.random.Random

class SpinFragment : Fragment() {

    companion object {
        private const val MAX_OPTIONS = 12
        private const val MIN_OPTIONS_TO_SPIN = 2
    }

    private var _binding: FragmentSpinBinding? = null
    private val binding get() = _binding!!

    private lateinit var dao: SpinOptionDao
    private val uid: String get() = FirebaseAuth.getInstance().currentUser?.uid ?: ""

    private var options: List<SpinOption> = emptyList()

    private var sheetDialog: BottomSheetDialog? = null
    private var sheetBinding: SheetOptionsBinding? = null
    private var sheetAdapter: OptionsAdapter? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSpinBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dao = AppDatabase.get(requireContext()).spinOptionDao()

        binding.btnSpin.setOnClickListener { spin() }
        binding.btnAddOption.setOnClickListener {
            if (!isBusy()) showInputDialog(null)
        }
        binding.btnEditOptions.setOnClickListener { showOptionsSheet() }

        viewLifecycleOwner.lifecycleScope.launch {
            SpinDefaults.ensureSeeded(requireContext(), uid)
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                dao.observeAll(uid).collect { list ->
                    options = list
                    binding.wheelSpin.setOptions(list.map { it.label })
                    binding.tvOptionCount.text = if (list.size < MIN_OPTIONS_TO_SPIN) {
                        getString(R.string.spin_count_min, MIN_OPTIONS_TO_SPIN)
                    } else {
                        getString(R.string.spin_count_info, list.size, MAX_OPTIONS)
                    }
                    sheetAdapter?.submit(list)
                    sheetBinding?.tvSheetEmpty?.visibility =
                        if (list.isEmpty()) View.VISIBLE else View.GONE
                }
            }
        }
    }

    // ---------- Spin ----------

    private fun spin() {
        if (isBusy()) return
        if (options.size < MIN_OPTIONS_TO_SPIN) {
            toast(getString(R.string.spin_toast_min, MIN_OPTIONS_TO_SPIN))
            return
        }

        // Hasil dipilih acak dari daftar pilihan
        val index = Random.nextInt(options.size)
        val result = options[index].label

        setControlsEnabled(false)
        binding.wheelSpin.spinTo(index) {
            if (_binding == null || !isAdded) return@spinTo
            setControlsEnabled(true)
            val intent = Intent(requireContext(), SpinResultActivity::class.java)
                .putExtra(SpinResultActivity.EXTRA_RESULT, result)
            startActivity(intent)
        }
    }

    private fun setControlsEnabled(enabled: Boolean) {
        val b = _binding ?: return
        b.btnSpin.isEnabled = enabled
        b.btnAddOption.isEnabled = enabled
        b.btnEditOptions.isEnabled = enabled
    }

    private fun isBusy(): Boolean {
        val spinning = _binding?.wheelSpin?.isSpinning == true
        if (spinning) toast(getString(R.string.spin_toast_wait))
        return spinning
    }

    // ---------- Edit / hapus pilihan ----------

    private fun showOptionsSheet() {
        if (isBusy()) return

        val sb = SheetOptionsBinding.inflate(layoutInflater)
        val adapter = OptionsAdapter(
            onEdit = { showInputDialog(it) },
            onDelete = { confirmDelete(it) }
        )
        sb.rvOptions.adapter = adapter
        adapter.submit(options)
        sb.tvSheetEmpty.visibility = if (options.isEmpty()) View.VISIBLE else View.GONE
        sb.btnSheetAdd.setOnClickListener { showInputDialog(null) }

        val dialog = BottomSheetDialog(requireContext())
        dialog.setContentView(sb.root)
        dialog.setOnDismissListener {
            sheetDialog = null
            sheetBinding = null
            sheetAdapter = null
        }

        sheetDialog = dialog
        sheetBinding = sb
        sheetAdapter = adapter
        dialog.show()
    }

    private fun showInputDialog(existing: SpinOption?) {
        if (existing == null && options.size >= MAX_OPTIONS) {
            toast(getString(R.string.spin_toast_max, MAX_OPTIONS))
            return
        }

        val db = DialogOptionInputBinding.inflate(layoutInflater)
        db.etOption.setText(existing?.label)
        db.etOption.setSelection(db.etOption.text?.length ?: 0)

        val titleRes = if (existing == null) {
            R.string.spin_dialog_add_title
        } else {
            R.string.spin_dialog_edit_title
        }

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(titleRes)
            .setView(db.root)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_save, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener {
                val text = db.etOption.text.toString().trim()
                val duplicate = options.any {
                    it.id != existing?.id && it.label.equals(text, ignoreCase = true)
                }
                when {
                    text.isEmpty() -> db.tilOption.error = getString(R.string.spin_error_empty)
                    duplicate -> db.tilOption.error = getString(R.string.spin_error_duplicate)
                    else -> {
                        saveOption(existing, text)
                        dialog.dismiss()
                    }
                }
            }
        }
        dialog.show()
    }

    private fun saveOption(existing: SpinOption?, label: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            if (existing == null) {
                dao.insert(SpinOption(userId = uid, label = label))
            } else {
                dao.update(existing.copy(label = label))
            }
        }
    }

    private fun confirmDelete(option: SpinOption) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.spin_delete_title)
            .setMessage(getString(R.string.spin_delete_message, option.label))
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_delete) { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch { dao.delete(option) }
            }
            .show()
    }

    private fun toast(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }

    override fun onDestroyView() {
        sheetDialog?.dismiss()
        super.onDestroyView()
        _binding = null
    }
}