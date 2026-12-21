package com.applock.samsungstyle

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.RadioButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.materialswitch.MaterialSwitch

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: PrefsManager
    private lateinit var adapter: AppListAdapter
    private var allApps = mutableListOf<AppItem>()

    private lateinit var tvPermissionStatus: TextView
    private lateinit var btnAccessibility: Button
    private lateinit var btnOverlay: Button
    private lateinit var swMasterLock: MaterialSwitch
    private lateinit var etSearch: EditText
    private lateinit var rvApps: RecyclerView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        prefs = PrefsManager(this)

        tvPermissionStatus = findViewById(R.id.tvPermissionStatus)
        btnAccessibility = findViewById(R.id.btnAccessibilityPerm)
        btnOverlay = findViewById(R.id.btnOverlayPerm)
        swMasterLock = findViewById(R.id.swMasterLock)
        etSearch = findViewById(R.id.etSearchApps)
        rvApps = findViewById(R.id.rvApps)

        swMasterLock.isChecked = prefs.isMasterLockEnabled
        swMasterLock.setOnCheckedChangeListener { _, isChecked ->
            prefs.isMasterLockEnabled = isChecked
        }

        btnAccessibility.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        btnOverlay.setOnClickListener {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
        }

        findViewById<ImageButton>(R.id.btnSettings).setOnClickListener {
            showSecuritySettingsDialog()
        }

        findViewById<Button>(R.id.btnTestLock).setOnClickListener {
            val intent = Intent(this, LockScreenActivity::class.java)
            startActivity(intent)
        }

        rvApps.layoutManager = LinearLayoutManager(this)
        adapter = AppListAdapter(emptyList()) { appItem, isLocked ->
            prefs.setAppLocked(appItem.packageName, isLocked)
        }
        rvApps.adapter = adapter

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val query = s.toString().trim().lowercase()
                val filtered = allApps.filter { it.name.lowercase().contains(query) }
                adapter.updateList(filtered)
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        loadInstalledApps()
    }

    override fun onResume() {
        super.onResume()
        updatePermissionStatus()
    }

    private fun updatePermissionStatus() {
        val hasOverlay = Settings.canDrawOverlays(this)
        val hasAccessibility = isAccessibilityEnabled()

        btnOverlay.text = if (hasOverlay) "Overlay: ON" else "Allow Overlay"
        btnAccessibility.text = if (hasAccessibility) "Service: ON" else "Enable Service"

        tvPermissionStatus.text = if (hasOverlay && hasAccessibility) {
            "Sabhi permissions active hain. Locked apps ab surakshit hain."
        } else {
            "Asli apps lock karne ke liye dono permissions ON karein."
        }
    }

    private fun isAccessibilityEnabled(): Boolean {
        val enabledServices = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabledServices.contains("$packageName/.AppLockAccessibilityService") ||
            enabledServices.contains("$packageName/${AppLockAccessibilityService::class.java.name}")
    }

    private fun loadInstalledApps() {
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = pm.queryIntentActivities(intent, 0)
        val list = mutableListOf<AppItem>()
        val seen = HashSet<String>()

        for (ri in resolveInfos) {
            val pkg = ri.activityInfo.packageName
            if (pkg == packageName || seen.contains(pkg)) continue
            seen.add(pkg)
            val name = ri.loadLabel(pm).toString()
            val icon = ri.loadIcon(pm)
            list.add(AppItem(name, pkg, icon, prefs.isAppLocked(pkg)))
        }

        allApps = list.sortedWith(compareByDescending<AppItem> { it.isLocked }.thenBy { it.name.lowercase() }).toMutableList()
        adapter.updateList(allApps)
    }

    private fun showSecuritySettingsDialog() {
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_settings, null)
        val etPin = view.findViewById<EditText>(R.id.etNewPin)
        val etPattern = view.findViewById<EditText>(R.id.etNewPattern)
        val etRecQ = view.findViewById<EditText>(R.id.etRecoveryQuestion)
        val etRecA = view.findViewById<EditText>(R.id.etRecoveryAnswer)
        val swFinger = view.findViewById<MaterialSwitch>(R.id.swFingerprintSetting)
        val rbPin = view.findViewById<RadioButton>(R.id.rbModePin)
        val rbPattern = view.findViewById<RadioButton>(R.id.rbModePattern)

        etPin.setText(prefs.pin)
        etPattern.setText(prefs.pattern)
        etRecQ.setText(prefs.recoveryQuestion)
        etRecA.setText(prefs.recoveryAnswer)
        swFinger.isChecked = prefs.fingerprintEnabled
        if (prefs.defaultLockMode == "PIN") rbPin.isChecked = true else rbPattern.isChecked = true

        AlertDialog.Builder(this)
            .setTitle("Security Settings")
            .setView(view)
            .setPositiveButton("Save") { _, _ ->
                val newPin = etPin.text.toString().trim()
                val newPat = etPattern.text.toString().trim()
                if (newPin.length == 4) prefs.pin = newPin
                if (newPat.length >= 4) prefs.pattern = newPat
                if (etRecQ.text.isNotBlank()) prefs.recoveryQuestion = etRecQ.text.toString().trim()
                if (etRecA.text.isNotBlank()) prefs.recoveryAnswer = etRecA.text.toString().trim()
                prefs.fingerprintEnabled = swFinger.isChecked
                prefs.defaultLockMode = if (rbPin.isChecked) "PIN" else "PATTERN"
                Toast.makeText(this, "Settings save ho gayi!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
