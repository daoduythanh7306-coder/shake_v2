package com.shakelab.app.ui

import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.shakelab.app.R
import com.shakelab.app.databinding.ActivityMainBinding
import com.shakelab.app.model.IntensityPreset
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: MainViewModel by viewModels()
    private val logAdapter = ShakeLogAdapter()

    private val createCsvLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            try {
                contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(viewModel.buildCsvExport().toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(this, "Đã xuất file log CSV thành công!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this, "Lỗi xuất file: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRecyclerView()
        setupControls()
        observeState()

        if (!viewModel.isHardwareSensorAvailable) {
            Toast.makeText(
                this,
                "Thiết bị không có cảm biến gia tốc vật lý. Chỉ dùng được chế độ giả lập.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onResumeSensors()
    }

    override fun onPause() {
        super.onPause()
        viewModel.onPauseSensors()
    }

    private fun setupRecyclerView() {
        binding.rvLogs.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = logAdapter
            itemAnimator = null
        }
    }

    private fun setupControls() {
        // Nhóm 1: Nguồn dữ liệu
        binding.switchHardwareSensor.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setHardwareSensorEnabled(isChecked)
        }

        binding.switchHaptic.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setHapticEnabled(isChecked)
        }

        // Nhóm 2: Bộ phát xung giả lập
        binding.chipGroupIntensity.setOnCheckedStateChangeListener { _, checkedIds ->
            when (checkedIds.firstOrNull()) {
                R.id.chipLight -> viewModel.setIntensityPreset(IntensityPreset.LIGHT)
                R.id.chipMedium -> viewModel.setIntensityPreset(IntensityPreset.MEDIUM)
                R.id.chipHard -> viewModel.setIntensityPreset(IntensityPreset.HARD)
            }
        }

        binding.btnSingleShake.setOnClickListener {
            viewModel.triggerSingleMockShake()
        }

        binding.btnContinuousLoop.setOnClickListener {
            viewModel.toggleContinuousLoop()
        }

        // Nhóm 3: Tinh chỉnh tham số thuật toán
        binding.sliderThreshold.addOnChangeListener { _, value, _ ->
            viewModel.setThresholdG(value)
        }

        binding.sliderDebounce.addOnChangeListener { _, value, _ ->
            viewModel.setDebounceMs(value.toLong())
        }

        binding.sliderFrequency.addOnChangeListener { _, value, _ ->
            viewModel.setLoopFrequencyHz(value.toInt())
        }

        // Nhóm 4: Reset & Xuất CSV
        binding.btnReset.setOnClickListener {
            viewModel.resetLogs()
            binding.waveformView.clear()
        }

        binding.btnExportCsv.setOnClickListener {
            val fileName = "shakelab_log_${System.currentTimeMillis()}.csv"
            createCsvLauncher.launch(fileName)
        }
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.engine.latestSample.collect { sample ->
                        binding.tvAccelX.text = String.format(Locale.US, "X: %.2f", sample.x)
                        binding.tvAccelY.text = String.format(Locale.US, "Y: %.2f", sample.y)
                        binding.tvAccelZ.text = String.format(Locale.US, "Z: %.2f", sample.z)
                        binding.tvGForceValue.text = String.format(Locale.US, "%.2f G", sample.gForce)
                        binding.waveformView.pushGForce(sample.gForce)
                    }
                }

                launch {
                    viewModel.engine.shakeCount.collect { count ->
                        binding.tvShakeCount.text = count.toString()
                    }
                }

                launch {
                    viewModel.engine.history.collect { logs ->
                        logAdapter.submitList(logs)
                    }
                }

                launch {
                    viewModel.engine.shakeEvents.collect {
                        triggerVisualFlash()
                        if (viewModel.config.value.hapticEnabled) {
                            triggerHapticFeedback()
                        }
                    }
                }

                launch {
                    viewModel.config.collect { cfg ->
                        binding.tvThresholdLabel.text =
                            String.format(Locale.US, "Ngưỡng nhạy (G-Force): %.1f G", cfg.thresholdG)
                        binding.tvDebounceLabel.text =
                            "Chống dội (Debounce): ${cfg.debounceMs} ms"
                        binding.tvFrequencyLabel.text =
                            "Tần số lặp (Loop): ${cfg.loopFrequencyHz} nhịp/giây"
                        binding.waveformView.setThresholdG(cfg.thresholdG)
                    }
                }

                launch {
                    viewModel.isLoopRunning.collect { running ->
                        if (running) {
                            binding.btnContinuousLoop.text = "Dừng rung lặp"
                            binding.btnContinuousLoop.setBackgroundColor(Color.parseColor("#D50000"))
                        } else {
                            binding.btnContinuousLoop.text = "Rung lặp liên tục"
                            binding.btnContinuousLoop.setBackgroundColor(Color.parseColor("#2962FF"))
                        }
                    }
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun triggerHapticFeedback() {
        val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
        if (!vibrator.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(
                VibrationEffect.createOneShot(55L, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        } else {
            vibrator.vibrate(55L)
        }
    }

    private fun triggerVisualFlash() {
        val colorFrom = Color.parseColor("#00E676")
        val colorTo = Color.parseColor("#1E2430")
        ValueAnimator.ofObject(ArgbEvaluator(), colorFrom, colorTo).apply {
            duration = 280L
            addUpdateListener { animator ->
                binding.cardMonitor.setCardBackgroundColor(animator.animatedValue as Int)
            }
            start()
        }
    }
}
