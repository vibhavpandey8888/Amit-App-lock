package com.applock.samsungstyle

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat

class LockScreenActivity : AppCompatActivity() {

    private lateinit var prefs: PrefsManager
    private var targetPackage: String = ""
    private var enteredPin = StringBuilder()

    private lateinit var tvAppName: TextView
    private lateinit var ivAppIcon: ImageView
    private lateinit var tvSubtitle: TextView
    private lateinit var pinContainer: LinearLayout
    private lateinit var patternContainer: LinearLayout
    private lateinit var patternView: PatternLockView
    private lateinit var btnSwitchMode: TextView
    private lateinit var btnFingerprint: ImageButton
    private lateinit var btnForgot: TextView
    private lateinit var pinDots: List<View>

    private var isPinMode = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_lock_screen)

        prefs = PrefsManager(this)
        targetPackage = intent.getStringExtra("TARGET_PACKAGE") ?: ""

        bindViews()
        loadTargetAppInfo()
        setupPinPad()
        setupPattern()
        setupButtons()

        isPinMode = prefs.defaultLockMode == "PIN"
        updateLockModeUI()

        // Prevent Back button from bypassing lock screen
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_HOME)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                startActivity(homeIntent)
                finish()
            }
        })

        if (prefs.fingerprintEnabled) {
            btnFingerprint.visibility = View.VISIBLE
            showBiometricPrompt()
        } else {
            btnFingerprint.visibility = View.GONE
        }
    }

    private fun bindViews() {
        tvAppName = findViewById(R.id.tvLockedAppName)
        ivAppIcon = findViewById(R.id.ivLockedAppIcon)
        tvSubtitle = findViewById(R.id.tvLockSubtitle)
        pinContainer = findViewById(R.id.pinContainer)
        patternContainer = findViewById(R.id.patternContainer)
        patternView = findViewById(R.id.patternLockView)
        btnSwitchMode = findViewById(R.id.btnSwitchLockMode)
        btnFingerprint = findViewById(R.id.btnFingerprint)
        btnForgot = findViewById(R.id.btnForgot)
        pinDots = listOf(
            findViewById(R.id.dot1),
            findViewById(R.id.dot2),
            findViewById(R.id.dot3),
            findViewById(R.id.dot4)
        )
    }

    private fun loadTargetAppInfo() {
        if (targetPackage.isEmpty()) {
            tvAppName.text = "App Lock"
            return
        }
        try {
            val appInfo = packageManager.getApplicationInfo(targetPackage, 0)
            tvAppName.text = packageManager.getApplicationLabel(appInfo)
            ivAppIcon.setImageDrawable(packageManager.getApplicationIcon(appInfo))
        } catch (e: Exception) {
            tvAppName.text = "Locked App"
        }
    }

    private fun setupPinPad() {
        val numberIds = listOf(
            R.id.btn0, R.id.btn1, R.id.btn2, R.id.btn3, R.id.btn4,
            R.id.btn5, R.id.btn6, R.id.btn7, R.id.btn8, R.id.btn9
        )
        for (id in numberIds) {
            findViewById<Button>(id).setOnClickListener { view ->
                val digit = (view as Button).text.toString()
                if (enteredPin.length < 4) {
                    enteredPin.append(digit)
                    updatePinDots()
                    if (enteredPin.length == 4) {
                        verifyPin()
                    }
                }
            }
        }

        findViewById<Button>(R.id.btnDelete).setOnClickListener {
            if (enteredPin.isNotEmpty()) {
                enteredPin.deleteCharAt(enteredPin.length - 1)
                updatePinDots()
            }
        }
    }

    private fun updatePinDots() {
        for (i in pinDots.indices) {
            pinDots[i].setBackgroundResource(
                if (i < enteredPin.length) R.drawable.bg_pin_dot_filled
                else R.drawable.bg_pin_dot_empty
            )
        }
    }

    private fun verifyPin() {
        if (enteredPin.toString() == prefs.pin) {
            unlockSuccess()
        } else {
            tvSubtitle.text = "Galat PIN! Dobara koshish karein"
            tvSubtitle.setTextColor(ContextCompat.getColor(this, R.color.error_red))
            enteredPin.clear()
            updatePinDots()
        }
    }

    private fun setupPattern() {
        patternView.onPatternComplete = { drawn ->
            if (drawn == prefs.pattern) {
                unlockSuccess()
            } else {
                tvSubtitle.text = "Galat Pattern! Dobara draw karein"
                tvSubtitle.setTextColor(ContextCompat.getColor(this, R.color.error_red))
                patternView.showErrorAndClear()
            }
        }
    }

    private fun setupButtons() {
        btnSwitchMode.setOnClickListener {
            isPinMode = !isPinMode
            updateLockModeUI()
        }

        btnFingerprint.setOnClickListener {
            showBiometricPrompt()
        }

        btnForgot.setOnClickListener {
            showRecoveryDialog()
        }
    }

    private fun updateLockModeUI() {
        tvSubtitle.setTextColor(ContextCompat.getColor(this, R.color.text_secondary))
        if (isPinMode) {
            pinContainer.visibility = View.VISIBLE
            patternContainer.visibility = View.GONE
            tvSubtitle.text = "Unlock karne ke liye PIN daalein"
            btnSwitchMode.text = "Pattern use karein"
            enteredPin.clear()
            updatePinDots()
        } else {
            pinContainer.visibility = View.GONE
            patternContainer.visibility = View.VISIBLE
            tvSubtitle.text = "Unlock karne ke liye Pattern draw karein"
            btnSwitchMode.text = "PIN use karein"
            patternView.clearPattern()
        }
    }

    private fun showBiometricPrompt() {
        val biometricManager = BiometricManager.from(this)
        val canAuth = biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) return

        val executor = ContextCompat.getMainExecutor(this)
        val biometricPrompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    unlockSuccess()
                }
            }
        )

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Fingerprint se Unlock karein")
            .setSubtitle("${tvAppName.text} lock hai")
            .setNegativeButtonText("PIN / Pattern use karein")
            .build()

        biometricPrompt.authenticate(promptInfo)
    }

    private fun showRecoveryDialog() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(56, 32, 56, 16)
        }

        val tvQ = TextView(this).apply {
            text = "Security Question:
${prefs.recoveryQuestion}"
            textSize = 15f
        }
        val etAnswer = EditText(this).apply {
            hint = "Apna recovery answer likhein"
        }
        val etNewPin = EditText(this).apply {
            hint = "Naya 4-digit PIN set karein"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }

        layout.addView(tvQ)
        layout.addView(etAnswer)
        layout.addView(etNewPin)

        AlertDialog.Builder(this)
            .setTitle("PIN / Pattern Recovery")
            .setView(layout)
            .setPositiveButton("Reset & Unlock") { _, _ ->
                val ans = etAnswer.text.toString().trim().lowercase()
                val newPin = etNewPin.text.toString().trim()
                if (ans == prefs.recoveryAnswer) {
                    if (newPin.length == 4) {
                        prefs.pin = newPin
                        Toast.makeText(this, "Naya PIN set ho gaya!", Toast.LENGTH_SHORT).show()
                        unlockSuccess()
                    } else {
                        Toast.makeText(this, "4 digit ka PIN daalein", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(this, "Recovery answer galat hai!", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun unlockSuccess() {
        if (targetPackage.isNotEmpty()) {
            AppLockAccessibilityService.markUnlocked(targetPackage)
        }
        finish()
    }
}
