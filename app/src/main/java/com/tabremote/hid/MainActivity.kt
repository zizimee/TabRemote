package com.tabremote.hid

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlertDialog
import android.bluetooth.BluetoothAdapter
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.*
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import com.google.android.gms.ads.*
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.play.core.review.ReviewManagerFactory

class MainActivity : ComponentActivity() {

    private var hidService: HidConnectionService? = null
    private var isBound by mutableStateOf(false)
    private var isConnectedState by mutableStateOf(false)
    private var statusTextState by mutableStateOf("블루투스 초기화 중...")
    private var airMouseActiveState by mutableStateOf(false)

    private var billingManager: BillingManager? = null
    private var isPurchasedPro by mutableStateOf(false)
    private var trialUntilMillis by mutableStateOf(0L)

    private var interstitialAd: InterstitialAd? = null
    private var rewardedAd: RewardedAd? = null
    private var adCooldownTime = 0L

    private val airMouseController by lazy {
        AirMouseController(this) { dx, dy ->
            hidService?.hidController?.sendMouseMove(dx, dy)
        }
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as HidConnectionService.LocalBinder
            hidService = binder.getService()
            isBound = true
            statusTextState = hidService?.lastStatusText ?: "대기 중"
            isConnectedState = hidService?.hidController?.isConnected() == true

            hidService?.onConnectionStateListener = { _, statusText, isConnected ->
                statusTextState = statusText
                isConnectedState = isConnected
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            isBound = false
            hidService = null
        }
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val btGranted = results.filterKeys { it.contains("BLUETOOTH") }.values.all { it }
        if (btGranted) {
            startAndBindHidService()
        } else {
            Toast.makeText(this, "태블릿 연결을 위해 블루투스 권한이 필요합니다.", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("pro_billing_prefs", MODE_PRIVATE)
        trialUntilMillis = prefs.getLong("rewarded_trial_until", 0L)

        MobileAds.initialize(this) {}
        loadInterstitialAd()
        loadRewardedAd()

        billingManager = BillingManager(this) { purchased ->
            isPurchasedPro = purchased
        }

        checkPermissionsAndStart()

        setContent {
            val effectivePro = BuildConfig.DEBUG || isPurchasedPro || (System.currentTimeMillis() < trialUntilMillis)

            TabRemoteTheme {
                MainScreen(
                    statusText = statusTextState,
                    isConnected = isConnectedState,
                    isPro = effectivePro,
                    airMouseActive = airMouseActiveState,
                    onPairClick = { showPairingDialog() },
                    onSendText = { text, toggle -> sendTextToTablet(text, toggle) },
                    onKeyPress = { code, mod -> hidService?.hidController?.sendKeyPress(code, mod) },
                    onMediaCommand = { cmd -> hidService?.hidController?.sendMediaCommand(cmd) },
                    onMouseClick = { btn -> hidService?.hidController?.sendMouseClick(btn) },
                    onMouseMove = { dx, dy -> hidService?.hidController?.sendMouseMove(dx, dy) },
                    onMouseScroll = { wheel -> hidService?.hidController?.sendMouseMove(0, 0, wheel) },
                    onAirMouseToggle = { active -> toggleAirMouse(active) },
                    onWatchRewardedTrial = { showRewardedAdFor24hTrial() },
                    onBuyLifetimeClick = { billingManager?.launchPurchaseFlow(this, useSubscription = false) },
                    onBuyYearlyClick = { billingManager?.launchPurchaseFlow(this, useSubscription = true) },
                    onRestoreClick = { billingManager?.restorePurchases() }
                )
            }
        }
    }

    private fun checkPermissionsAndStart() {
        val needed = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            needed.add(Manifest.permission.BLUETOOTH_CONNECT)
            needed.add(Manifest.permission.BLUETOOTH_ADVERTISE)
            needed.add(Manifest.permission.BLUETOOTH_SCAN)
        } else {
            needed.add(Manifest.permission.BLUETOOTH)
            needed.add(Manifest.permission.BLUETOOTH_ADMIN)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS)
        }

        val missing = needed.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (missing.isEmpty()) {
            startAndBindHidService()
        } else {
            permissionLauncher.launch(missing.toTypedArray())
        }
    }

    private fun startAndBindHidService() {
        val intent = Intent(this, HidConnectionService::class.java)
        ContextCompat.startForegroundService(this, intent)
        bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
    }

    @SuppressLint("MissingPermission")
    private fun showPairingDialog() {
        val controller = hidService?.hidController ?: return
        val paired = controller.getPairedDevices()
        val names = paired.map { "${it.name ?: "알 수 없는 기기"} (${it.address})" }.toMutableList()
        names.add("+ 새 기기 검색 허용하기 (300초)")

        AlertDialog.Builder(this)
            .setTitle("태블릿 / PC 선택")
            .setItems(names.toTypedArray()) { _, index ->
                if (index < paired.size) {
                    controller.connectToHost(paired[index])
                    triggerInterstitialAd()
                } else {
                    val discoverIntent = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).apply {
                        putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 300)
                    }
                    startActivity(discoverIntent)
                }
            }
            .show()
    }

    private fun toggleAirMouse(active: Boolean) {
        if (active) {
            val ok = airMouseController.setActive(true)
            if (ok) {
                airMouseActiveState = true
            } else {
                airMouseActiveState = false
                Toast.makeText(this, "자이로스코프 센서가 지원되지 않는 기기입니다.", Toast.LENGTH_SHORT).show()
            }
        } else {
            airMouseController.setActive(false)
            airMouseActiveState = false
        }
    }

    private fun sendTextToTablet(text: String, toggleHangul: Boolean) {
        if (text.isBlank()) return
        val controller = hidService?.hidController ?: return
        if (!controller.isConnected()) {
            Toast.makeText(this, "먼저 태블릿과 블루투스로 연결해 주세요.", Toast.LENGTH_SHORT).show()
            return
        }
        controller.sendTextString(text, toggleHangul, submitEnter = true) {
            triggerInAppReview()
        }
    }

    private fun isEffectivePro(): Boolean {
        return BuildConfig.DEBUG || isPurchasedPro || (System.currentTimeMillis() < trialUntilMillis)
    }

    private fun loadInterstitialAd() {
        if (isEffectivePro()) return
        val adRequest = AdRequest.Builder().build()
        InterstitialAd.load(
            this,
            getString(R.string.admob_interstitial_id),
            adRequest,
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitialAd = ad
                }
                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitialAd = null
                }
            }
        )
    }

    private fun triggerInterstitialAd() {
        if (isEffectivePro()) return
        val now = SystemClock.elapsedRealtime()
        if (now - adCooldownTime > 180_000L && interstitialAd != null) {
            interstitialAd?.show(this)
            adCooldownTime = now
            loadInterstitialAd()
        }
    }

    private fun loadRewardedAd() {
        if (isEffectivePro()) return
        RewardedAd.load(
            this,
            getString(R.string.admob_rewarded_id),
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewardedAd = ad
                }
                override fun onAdFailedToLoad(error: LoadAdError) {
                    rewardedAd = null
                }
            }
        )
    }

    private fun showRewardedAdFor24hTrial() {
        val ad = rewardedAd
        if (ad == null) {
            Toast.makeText(this, "보상형 광고를 불러오는 중입니다. 잠시 후 다시 시도해 주세요.", Toast.LENGTH_SHORT).show()
            loadRewardedAd()
            return
        }
        ad.show(this) {
            val newExpiry = System.currentTimeMillis() + 24L * 60L * 60L * 1000L
            trialUntilMillis = newExpiry
            getSharedPreferences("pro_billing_prefs", MODE_PRIVATE)
                .edit()
                .putLong("rewarded_trial_until", newExpiry)
                .apply()
            Toast.makeText(this, "24시간 동안 모든 Pro 기능이 잠금 해제되었습니다!", Toast.LENGTH_LONG).show()
            loadRewardedAd()
        }
    }

    private fun triggerInAppReview() {
        val prefs = getSharedPreferences("app_stats", MODE_PRIVATE)
        val count = prefs.getInt("use_count", 0) + 1
        prefs.edit().putInt("use_count", count).apply()

        if (count == 15 || count == 50) {
            val manager = ReviewManagerFactory.create(this)
            manager.requestReviewFlow().addOnCompleteListener { request ->
                if (request.isSuccessful) {
                    manager.launchReviewFlow(this, request.result)
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        if (airMouseActiveState) {
            toggleAirMouse(false)
        }
    }

    override fun onDestroy() {
        if (isBound) {
            unbindService(serviceConnection)
            isBound = false
        }
        airMouseController.setActive(false)
        super.onDestroy()
    }
}

@Composable
fun TabRemoteTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Color(0xFF080D1A),
            surface = Color(0xFF11192E),
            primary = Color(0xFF38BDF8),
            onPrimary = Color(0xFF080D1A),
            secondary = Color(0xFF0EA5E9),
            surfaceVariant = Color(0xFF1E293B)
        ),
        content = content
    )
}
