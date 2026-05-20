package com.example.goalconnect

import android.app.AlertDialog
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
import java.util.concurrent.TimeUnit

class AccountDetailsFragment : Fragment() {

    private lateinit var imgProfileAvatar: ImageView
    private lateinit var tvProfileName: TextView
    private lateinit var tvProfileEmail: TextView
    private lateinit var tvPhone: TextView
    private lateinit var tvAddress: TextView
    private lateinit var tvMatchesCount: TextView
    private lateinit var tvStatusValue: TextView
    private lateinit var btnEditProfile: MaterialButton
    private lateinit var btnLogout: MaterialButton

    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            UserProfileRepository.saveAvatar(uri.toString())
            imgProfileAvatar.setImageURI(uri)
            Toast.makeText(requireContext(), "Сурет сақталды", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_account_details, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        imgProfileAvatar = view.findViewById(R.id.imgProfileAvatar)
        tvProfileName = view.findViewById(R.id.tvProfileName)
        tvProfileEmail = view.findViewById(R.id.tvProfileEmail)
        tvPhone = view.findViewById(R.id.tvPhone)
        tvAddress = view.findViewById(R.id.tvAddress)
        tvMatchesCount = view.findViewById(R.id.tvMatchesCount)
        tvStatusValue = view.findViewById(R.id.tvStatusValue)
        btnEditProfile = view.findViewById(R.id.btnEditProfile)
        btnLogout = view.findViewById(R.id.btnLogout)

        imgProfileAvatar.clipToOutline = true

        loadAndShowUserInfo()

        imgProfileAvatar.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        btnEditProfile.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, EditProfileFragment())
                .addToBackStack(null)
                .commit()
        }

        btnLogout.setOnClickListener {
            showLogoutDialog()
        }
    }

    override fun onResume() {
        super.onResume()
        loadAndShowUserInfo()
    }

    private fun loadAndShowUserInfo() {
        if (!UserProfileRepository.isAccountCreated) {
            showUserInfo()
            return
        }

        UserProfileRepository.loadUserFromFirestore(
            onSuccess = {
                if (!isAdded) return@loadUserFromFirestore
                showUserInfo()
            },
            onFailure = { exception ->
                if (!isAdded) return@loadUserFromFirestore

                Toast.makeText(
                    requireContext(),
                    "Профиль жүктелмеді: ${exception.message}",
                    Toast.LENGTH_LONG
                ).show()

                showUserInfo()
            }
        )
    }

    private fun showUserInfo() {
        if (!isAdded) return

        tvProfileName.text = if (UserProfileRepository.fullName.isNotEmpty()) {
            UserProfileRepository.fullName
        } else {
            "Аты көрсетілмеген"
        }

        tvProfileEmail.text = UserProfileRepository.email

        tvPhone.text = if (UserProfileRepository.phone.isNotEmpty()) {
            "Телефон: ${UserProfileRepository.phone}"
        } else {
            "Телефон: көрсетілмеген"
        }

        val address = UserProfileRepository.address
        tvAddress.text = if (address.isEmpty()) {
            "Мекенжай: көрсетілмеген"
        } else {
            "Мекенжай: $address"
        }

        val avatarUri = UserProfileRepository.avatarUri

        if (avatarUri.isNotEmpty()) {
            imgProfileAvatar.setImageURI(Uri.parse(avatarUri))
        } else {
            imgProfileAvatar.setImageResource(R.drawable.ic_default_avatar)
        }

        tvMatchesCount.text = UserProfileRepository.playedMatchesCount.toString()
        tvStatusValue.text = getUserStatus()
    }

    private fun getUserStatus(): String {
        val lastPlayedTime = UserProfileRepository.lastPlayedTime

        if (lastPlayedTime == 0L) {
            return "Пассивті"
        }

        val currentTime = System.currentTimeMillis()
        val differenceMillis = currentTime - lastPlayedTime
        val days = TimeUnit.MILLISECONDS.toDays(differenceMillis)

        return when {
            days <= 7 -> "Белсенді"
            days <= 30 -> "Орташа"
            else -> "Пассивті"
        }
    }

    private fun showLogoutDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("Аккаунттан шығу")
            .setMessage("Сіз аккаунтыңыздан шыққыңыз келе ме?")
            .setNegativeButton("Жоқ") { dialog, _ ->
                dialog.dismiss()
            }
            .setPositiveButton("Иә") { _, _ ->
                UserProfileRepository.logout()

                parentFragmentManager.beginTransaction()
                    .replace(R.id.fragmentContainer, ProfileFragment())
                    .commit()
            }
            .show()
    }
}