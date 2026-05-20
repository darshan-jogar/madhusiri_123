package com.madhusiri.app.ui

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.animation.AnimationUtils
import androidx.appcompat.app.AppCompatActivity
import com.madhusiri.app.R
import com.madhusiri.app.databinding.ActivitySplashBinding

@SuppressLint("CustomSplashScreen")
class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            binding = ActivitySplashBinding.inflate(layoutInflater)
            setContentView(binding.root)
            playAnimations()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        handler.postDelayed({ navigate() }, 2500)
    }

    private fun playAnimations() {
        try {
            binding.ivBeeLogo.startAnimation(
                AnimationUtils.loadAnimation(this, R.anim.bee_float)
            )
        } catch (_: Exception) {}

        binding.tvAppName.alpha = 0f
        binding.tvTagline.alpha = 0f

        binding.tvAppName.animate().alpha(1f).setDuration(700).setStartDelay(300).start()
        binding.tvTagline.animate().alpha(1f).setDuration(700).setStartDelay(600).start()
    }

    private fun navigate() {
        if (isDestroyed || isFinishing) return
        val loggedIn = try {
            com.google.firebase.auth.FirebaseAuth.getInstance().currentUser != null
        } catch (_: Exception) { false }

        startActivity(Intent(this,
            if (loggedIn) MainActivity::class.java else AuthActivity::class.java
        ))
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        finish()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
