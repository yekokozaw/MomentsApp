package com.padc.moments.activities

import android.Manifest
import androidx.compose.runtime.mutableStateOf
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.os.Build
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.android.material.snackbar.Snackbar
import com.padc.moments.R
import com.padc.moments.databinding.ActivityMainBinding
import com.padc.moments.utils.AppReview
import com.padc.moments.fragments.MomentFragment
import com.padc.moments.fragments.SettingFragment
import com.padc.moments.fragments.PenaltyFragment
import com.padc.moments.network.storage.subscribeToTopic

class MainActivity : AppCompatActivity() {

    private lateinit var binding:ActivityMainBinding
    private var isNetworkConnected = false
    companion object {
        fun newIntent(context: Context): Intent {
            return Intent(context, MainActivity::class.java)
        }
    }

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            // Permission was granted. You can show notifications here.

        } else {
            // Permission was denied. Handle the denial appropriately.
            Toast.makeText(this, "Permission was denied", Toast.LENGTH_SHORT).show()
        }
    }

    @RequiresApi(Build.VERSION_CODES.N)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        if (savedInstanceState == null) AppReview(this).recordLaunch()
        checkNetwork()
        setUpBottomNavigationView()
        checkAndRequestNotificationPermission()
        subscribeToTopic("bat365")
    }

    private fun setUpBottomNavigationView() {
        val fragments = supportFragmentManager
        val current = fragments.findFragmentById(R.id.fragmentContainer)
        val selected = mutableStateOf(when (current) {
            is SettingFragment -> CommunityTab.SETTINGS
            is PenaltyFragment -> CommunityTab.PLAY
            else -> CommunityTab.HOME
        })
        if (current == null) switchFragment(MomentFragment())

        binding.bottomNavigationView.setContent {
            CommunityNavigation(selected.value) { tab ->
                if (!fragments.isStateSaved && tab != selected.value) {
                    val screen = when (tab) {
                        CommunityTab.HOME -> MomentFragment()
                        CommunityTab.PLAY -> PenaltyFragment()
                        CommunityTab.SETTINGS -> SettingFragment()
                    }
                    switchFragment(screen)
                    selected.value = tab
                }
            }
        }
    }


    @RequiresApi(Build.VERSION_CODES.N)
    private fun checkNetwork(){
        val connectivityManager =
            getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

        val networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                super.onAvailable(network)
                // Network is available
                isNetworkConnected = if (isNetworkConnected){
                    snackBar("Your internet connection was restored.")
                    true
                }else{
                    true
                }
            }

            override fun onLost(network: Network) {
                super.onLost(network)
                // Network is lost
                snackBar("You are currently offline.")
            }
        }
        connectivityManager.registerDefaultNetworkCallback(networkCallback)
    }

    private fun switchFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer,fragment)
            .commit()
    }

    fun checkAndRequestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            when {
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED -> {
                    // Permission is granted. You can show notifications here.

                }

                shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) -> {

                }

                else -> {
                    // Request the permission
                    requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        } else {
            //show
        }
    }

    private fun snackBar(message: String){
        val snackBar = Snackbar.make(window.decorView,message, Snackbar.LENGTH_LONG)
        snackBar.setBackgroundTint(ContextCompat.getColor(this,R.color.black))
        snackBar.setTextColor(ContextCompat.getColor(this,R.color.white))
        snackBar.show()
    }
}