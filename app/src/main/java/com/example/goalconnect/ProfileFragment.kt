package com.example.goalconnect

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton

class ProfileFragment : Fragment() {

    private lateinit var btnGmailAccount: MaterialButton
    private lateinit var btnAlreadyHaveAccount: MaterialButton

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return if (UserProfileRepository.isAccountCreated) {
            inflater.inflate(R.layout.fragment_account_details, container, false)
        } else {
            inflater.inflate(R.layout.fragment_profile, container, false)
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        if (UserProfileRepository.isAccountCreated) {
            UserProfileRepository.loadUserFromFirestore(
                onSuccess = {
                    if (!isAdded) return@loadUserFromFirestore

                    parentFragmentManager.beginTransaction()
                        .replace(R.id.fragmentContainer, AccountDetailsFragment())
                        .commitAllowingStateLoss()
                },
                onFailure = { exception ->
                    if (!isAdded) return@loadUserFromFirestore

                    Toast.makeText(
                        requireContext(),
                        "Профиль жүктелмеді: ${exception.message}",
                        Toast.LENGTH_LONG
                    ).show()

                    parentFragmentManager.beginTransaction()
                        .replace(R.id.fragmentContainer, AccountDetailsFragment())
                        .commitAllowingStateLoss()
                }
            )
            return
        }

        btnGmailAccount = view.findViewById(R.id.btnGmailAccount)
        btnAlreadyHaveAccount = view.findViewById(R.id.btnAlreadyHaveAccount)

        btnGmailAccount.setOnClickListener {
            if (!isAdded) return@setOnClickListener

            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, AccountRegistrationFragment())
                .addToBackStack(null)
                .commit()
        }

        btnAlreadyHaveAccount.setOnClickListener {
            if (!isAdded) return@setOnClickListener

            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, LoginFragment())
                .addToBackStack(null)
                .commit()
        }
    }
}