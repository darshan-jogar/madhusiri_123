package com.madhusiri.app.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.madhusiri.app.data.model.User
import com.madhusiri.app.data.model.UserType
import com.madhusiri.app.data.repository.MadhuSiriRepository
import com.madhusiri.app.databinding.ActivityAuthBinding
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class AuthActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAuthBinding
    private var auth: FirebaseAuth? = null
    private val repository = MadhuSiriRepository()

    private var verificationId: String? = null
    private var selectedUserType = UserType.BEEKEEPER
    private var step = 1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAuthBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Safe Firebase init
        try {
            auth = FirebaseAuth.getInstance()
        } catch (e: Exception) {
            Toast.makeText(this, "Firebase setup required. See README.", Toast.LENGTH_LONG).show()
        }

        setupTypeCards()
        setupClickListeners()
    }

    private fun setupTypeCards() {
        updateTypeSelection()
        binding.cardBeekeeper.setOnClickListener {
            selectedUserType = UserType.BEEKEEPER
            updateTypeSelection()
        }
        binding.cardFarmer.setOnClickListener {
            selectedUserType = UserType.FARMER
            updateTypeSelection()
        }
    }

    private fun updateTypeSelection() {
        if (selectedUserType == UserType.BEEKEEPER) {
            binding.cardBeekeeper.setCardBackgroundColor(getColor(com.madhusiri.app.R.color.honey_pale))
            binding.cardFarmer.setCardBackgroundColor(getColor(com.madhusiri.app.R.color.bg_card))
            binding.ivCheckBeekeeper.visibility = View.VISIBLE
            binding.ivCheckFarmer.visibility = View.GONE
        } else {
            binding.cardBeekeeper.setCardBackgroundColor(getColor(com.madhusiri.app.R.color.bg_card))
            binding.cardFarmer.setCardBackgroundColor(getColor(com.madhusiri.app.R.color.nature_pale))
            binding.ivCheckBeekeeper.visibility = View.GONE
            binding.ivCheckFarmer.visibility = View.VISIBLE
        }
    }

    private fun setupClickListeners() {
        binding.btnContinueType.setOnClickListener { showStep(2) }

        binding.btnSendOtp.setOnClickListener {
            val phone = binding.etPhone.text.toString().trim()
            if (phone.length < 10) {
                binding.tilPhone.error = "ಸರಿಯಾದ ಫೋನ್ ಸಂಖ್ಯೆ ನಮೂದಿಸಿ"
                return@setOnClickListener
            }
            binding.tilPhone.error = null
            sendOtp("+91$phone")
        }

        binding.btnVerifyOtp.setOnClickListener {
            val otp = binding.etOtp.text.toString().trim()
            if (otp.length != 6) {
                binding.tilOtp.error = "6 ಅಂಕಿ OTP ನಮೂದಿಸಿ"
                return@setOnClickListener
            }
            verifyOtp(otp)
        }

        binding.btnSaveProfile.setOnClickListener { saveProfile() }

        binding.ivBack.setOnClickListener { handleBack() }
    }

    private fun showStep(newStep: Int) {
        binding.layoutTypeSelect.visibility = if (newStep == 1) View.VISIBLE else View.GONE
        binding.layoutPhone.visibility = if (newStep == 2) View.VISIBLE else View.GONE
        binding.layoutOtp.visibility = if (newStep == 3) View.VISIBLE else View.GONE
        binding.layoutProfile.visibility = if (newStep == 4) View.VISIBLE else View.GONE
        step = newStep
    }

    private fun sendOtp(phoneNumber: String) {
        val firebaseAuth = auth ?: run {
            Toast.makeText(this, "Firebase not configured", Toast.LENGTH_SHORT).show()
            return
        }
        binding.btnSendOtp.isEnabled = false
        binding.progressPhone.visibility = View.VISIBLE

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                signInWithCredential(credential)
            }
            override fun onVerificationFailed(e: com.google.firebase.FirebaseException) {
                binding.btnSendOtp.isEnabled = true
                binding.progressPhone.visibility = View.GONE
                Toast.makeText(this@AuthActivity, "OTP ವಿಫಲ: ${e.message}", Toast.LENGTH_LONG).show()
            }
            override fun onCodeSent(vId: String, token: PhoneAuthProvider.ForceResendingToken) {
                verificationId = vId
                binding.btnSendOtp.isEnabled = true
                binding.progressPhone.visibility = View.GONE
                showStep(3)
                Toast.makeText(this@AuthActivity, "OTP ಕಳುಹಿಸಲಾಗಿದೆ!", Toast.LENGTH_SHORT).show()
            }
        }

        PhoneAuthProvider.verifyPhoneNumber(
            PhoneAuthOptions.newBuilder(firebaseAuth)
                .setPhoneNumber(phoneNumber)
                .setTimeout(60L, TimeUnit.SECONDS)
                .setActivity(this)
                .setCallbacks(callbacks)
                .build()
        )
    }

    private fun verifyOtp(otp: String) {
        val vId = verificationId ?: return
        binding.btnVerifyOtp.isEnabled = false
        binding.progressOtp.visibility = View.VISIBLE
        val credential = PhoneAuthProvider.getCredential(vId, otp)
        signInWithCredential(credential)
    }

    private fun signInWithCredential(credential: PhoneAuthCredential) {
        val firebaseAuth = auth ?: return
        firebaseAuth.signInWithCredential(credential).addOnCompleteListener { task ->
            binding.progressOtp.visibility = View.GONE
            binding.btnVerifyOtp.isEnabled = true
            if (task.isSuccessful) {
                lifecycleScope.launch {
                    try {
                        val uid = firebaseAuth.currentUser?.uid ?: return@launch
                        val existing = repository.getUser(uid)
                        if (existing != null) goToMain() else showStep(4)
                    } catch (e: Exception) {
                        showStep(4)
                    }
                }
            } else {
                Toast.makeText(this, "OTP ತಪ್ಪಾಗಿದೆ", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun saveProfile() {
        val name = binding.etName.text.toString().trim()
        val village = binding.etVillage.text.toString().trim()
        if (name.isEmpty()) { binding.tilName.error = "ಹೆಸರು ನಮೂದಿಸಿ"; return }
        if (village.isEmpty()) { binding.tilVillage.error = "ಹಳ್ಳಿ ನಮೂದಿಸಿ"; return }

        binding.btnSaveProfile.isEnabled = false
        binding.progressProfile.visibility = View.VISIBLE

        val firebaseAuth = auth ?: return
        val uid = firebaseAuth.currentUser?.uid ?: return
        val phone = firebaseAuth.currentUser?.phoneNumber ?: ""
        val user = User(uid = uid, name = name, phone = phone, village = village, userType = selectedUserType)

        lifecycleScope.launch {
            try {
                repository.saveUser(user)
                goToMain()
            } catch (e: Exception) {
                Toast.makeText(this@AuthActivity, "ದೋಷ: ${e.message}", Toast.LENGTH_SHORT).show()
                binding.btnSaveProfile.isEnabled = true
                binding.progressProfile.visibility = View.GONE
            }
        }
    }

    private fun goToMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun handleBack() {
        when (step) {
            2 -> showStep(1)
            3 -> showStep(2)
            4 -> showStep(3)
            else -> finish()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (step > 1) handleBack() else super.onBackPressed()
    }
}
