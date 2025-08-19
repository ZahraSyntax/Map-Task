package com.bazzi.map

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Looper
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.bazzi.map.data.AppDatabase
import com.bazzi.map.data.RouteRepository
import com.bazzi.map.databinding.ActivityMapBinding
import com.bazzi.map.ui.CsvExporter
import com.bazzi.map.ui.RouteTracker
import com.bazzi.map.ui.UserMarkerManager
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.neshan.common.model.LatLng

class MapActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMapBinding

    private lateinit var fused: FusedLocationProviderClient
    private lateinit var settings: SettingsClient
    private lateinit var request: LocationRequest
    private lateinit var callback: LocationCallback
    private lateinit var settingsReq: LocationSettingsRequest
    private var updatesRunning = false

    private val REQ_LOC_PERM = 100
    private val REQ_CHECK_SETTINGS = 101

    private lateinit var userMarker: UserMarkerManager
    private lateinit var tracker: RouteTracker
    private lateinit var repo: RouteRepository
    private var currentRouteId: Long? = null

    private val createCsv = registerForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri: Uri? ->
        uri?.let { writeCsv(it) }
    }
    private var pendingCsv: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMapBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val db = AppDatabase.getDatabase(this)
        repo = RouteRepository(db.routeDao())

        userMarker = UserMarkerManager(binding.map, resources, R.drawable.location_ic)
        tracker = RouteTracker(binding.map)

        initUi()

        initLocation()
    }

    private fun initUi() {
        binding.logOutBtn.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("خروج از حساب")
                .setMessage("از حساب خود خارج می‌شوید؟")
                .setPositiveButton("بله") { _, _ ->
                    getSharedPreferences("user_session", MODE_PRIVATE).edit().putBoolean("isLoggedIn", false).apply()
                    Intent(this, MainActivity::class.java).also {
                        it.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        startActivity(it)
                    }
                }.setNegativeButton("لغو", null).show()
        }

        binding.map.moveCamera(LatLng(35.767234, 51.330743), 0f)
        binding.map.setZoom(15f, 0f)

        binding.btnStart.setOnClickListener {
            if (!tracker.isTracking) {
                tracker.start()
                lifecycleScope.launch(Dispatchers.IO) {
                    currentRouteId = repo.openRoute()
                }
                swapStartStopStyles(true)
                Toast.makeText(this, "ردیابی شروع شد", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnStop.setOnClickListener {
            if (tracker.isTracking) {
                tracker.stop()
                swapStartStopStyles(false)
                saveAndOfferCsv()
            }
        }

        swapStartStopStyles(false)
    }

    private fun initLocation() {
        fused = LocationServices.getFusedLocationProviderClient(this)
        settings = LocationServices.getSettingsClient(this)

        request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2000L)
            .setMinUpdateIntervalMillis(1000L)
            .setWaitForAccurateLocation(true)
            .build()

        callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                val here = LatLng(loc.latitude, loc.longitude)
                userMarker.update(here)
                tracker.onLocation(here, System.currentTimeMillis())
                binding.map.moveCamera(here, 0.25f)
                binding.map.showAccuracyCircle(loc)
            }
        }

        settingsReq = LocationSettingsRequest.Builder()
            .addLocationRequest(request)
            .setAlwaysShow(true)
            .build()
    }

    private fun startLocationUpdates() {
        val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (fine != PackageManager.PERMISSION_GRANTED || coarse != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                REQ_LOC_PERM)
            return
        }
        settings.checkLocationSettings(settingsReq)
            .addOnSuccessListener { actuallyStart() }
            .addOnFailureListener { e ->
                if (e is ResolvableApiException) try { e.startResolutionForResult(this, REQ_CHECK_SETTINGS) } catch (_: Exception) {}
                else Toast.makeText(this, "تنظیمات مکان مناسب نیست", Toast.LENGTH_SHORT).show()
            }
    }

    private fun actuallyStart() {
        if (updatesRunning) return
        fused.requestLocationUpdates(request, callback, Looper.getMainLooper())
        updatesRunning = true
    }

    private fun stopLocationUpdates() {
        if (!updatesRunning) return
        fused.removeLocationUpdates(callback)
        updatesRunning = false
    }

    private fun saveAndOfferCsv() {
        val rid = currentRouteId
        if (rid == null) { Toast.makeText(this, "مسیر باز نشده بود", Toast.LENGTH_SHORT).show(); return }
        val pts = tracker.snapshotPoints()
        if (pts.size < 2) { Toast.makeText(this, "مسیر کافی نیست", Toast.LENGTH_SHORT).show(); return }

        lifecycleScope.launch(Dispatchers.IO) {
            repo.savePoints(rid, pts, tracker.snapshotTimes())
            pendingCsv = CsvExporter.buildCsv(pts)
            withContext(Dispatchers.Main) {
                AlertDialog.Builder(this@MapActivity)
                    .setTitle("دانلود مسیر")
                    .setMessage("خروجی CSV ذخیره شود؟")
                    .setPositiveButton("بله") { _, _ -> createCsv.launch("route_${System.currentTimeMillis()}.csv") }
                    .setNegativeButton("خیر", null)
                    .show()
            }
        }
    }

    private fun writeCsv(uri: Uri) {
        try {
            contentResolver.openOutputStream(uri)?.use { it.write(pendingCsv.toByteArray()) }
            Toast.makeText(this, "CSV ذخیره شد", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(this, "خطا در ذخیره CSV", Toast.LENGTH_SHORT).show()
        }
    }

    private fun swapStartStopStyles(tracking: Boolean) {
        val blue = ContextCompat.getColor(this, R.color.btn_start_bg)
        val white = ContextCompat.getColor(this, R.color.btn_start_text)
        val ripple = ContextCompat.getColor(this, R.color.btn_ripple)
        if (tracking) {
            binding.btnStart.setStrokeColorResource(R.color.btn_stop_stroke)
            binding.btnStart.strokeWidth = (2 * resources.displayMetrics.density).toInt()
            binding.btnStart.setTextColor(ContextCompat.getColor(this, R.color.btn_stop_text))
            binding.btnStart.backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.TRANSPARENT)
            binding.btnStart.rippleColor = android.content.res.ColorStateList.valueOf(ripple)

            binding.btnStop.strokeWidth = 0
            binding.btnStop.setTextColor(white)
            binding.btnStop.backgroundTintList = android.content.res.ColorStateList.valueOf(blue)
            binding.btnStop.rippleColor = android.content.res.ColorStateList.valueOf(ripple)
        } else {
            binding.btnStart.strokeWidth = 0
            binding.btnStart.setTextColor(white)
            binding.btnStart.backgroundTintList = android.content.res.ColorStateList.valueOf(blue)
            binding.btnStart.rippleColor = android.content.res.ColorStateList.valueOf(ripple)

            binding.btnStop.setStrokeColorResource(R.color.btn_stop_stroke)
            binding.btnStop.strokeWidth = (2 * resources.displayMetrics.density).toInt()
            binding.btnStop.setTextColor(ContextCompat.getColor(this, R.color.btn_stop_text))
            binding.btnStop.backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.TRANSPARENT)
            binding.btnStop.rippleColor = android.content.res.ColorStateList.valueOf(ripple)
        }
    }

    override fun onStart() { super.onStart(); startLocationUpdates() }
    override fun onStop() { stopLocationUpdates(); super.onStop() }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        if (requestCode == REQ_LOC_PERM && grantResults.all { it == PackageManager.PERMISSION_GRANTED }) startLocationUpdates()
        else Toast.makeText(this, "مجوز مکان داده نشد", Toast.LENGTH_SHORT).show()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_CHECK_SETTINGS && resultCode == RESULT_OK) actuallyStart()
    }
}
