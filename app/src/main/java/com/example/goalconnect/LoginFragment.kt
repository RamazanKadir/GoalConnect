package com.example.goalconnect

import android.os.Bundle
import android.util.Patterns
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth

class LoginFragment : Fragment() {

    private lateinit var etLoginEmail: EditText
    private lateinit var etLoginPassword: EditText
    private lateinit var btnLogin: MaterialButton
    private lateinit var btnBack: MaterialButton

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_login, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        etLoginEmail = view.findViewById(R.id.etLoginEmail)
        etLoginPassword = view.findViewById(R.id.etLoginPassword)
        btnLogin = view.findViewById(R.id.btnLogin)
        btnBack = view.findViewById(R.id.btnBack)

        btnLogin.setOnClickListener {
            loginUser()
        }

        btnBack.setOnClickListener {
            parentFragmentManager.popBackStack()
        }
    }

    private fun loginUser() {
        val email = etLoginEmail.text.toString().trim()
        val password = etLoginPassword.text.toString().trim()

        if (email.isEmpty()) {
            etLoginEmail.error = "Gmail енгізіңіз"
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etLoginEmail.error = "Gmail дұрыс емес"
            return
        }

        if (password.isEmpty()) {
            etLoginPassword.error = "Құпиясөз енгізіңіз"
            return
        }

        btnLogin.isEnabled = false
        btnLogin.text = "Жүктелуде..."

        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener {
                UserProfileRepository.loadUserFromFirestore(
                    onSuccess = {
                        Toast.makeText(requireContext(), "Аккаунтқа кірдіңіз", Toast.LENGTH_SHORT).show()

                        parentFragmentManager.beginTransaction()
                            .replace(R.id.fragmentContainer, AccountDetailsFragment())
                            .commit()
                    },
                    onFailure = { exception ->
                        btnLogin.isEnabled = true
                        btnLogin.text = "Кіру"

                        Toast.makeText(
                            requireContext(),
                            "Профиль жүктелмеді: ${exception.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                )
            }
            .addOnFailureListener { exception ->
                btnLogin.isEnabled = true
                btnLogin.text = "Кіру"

                Toast.makeText(
                    requireContext(),
                    "Gmail немесе құпиясөз дұрыс емес: ${exception.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}