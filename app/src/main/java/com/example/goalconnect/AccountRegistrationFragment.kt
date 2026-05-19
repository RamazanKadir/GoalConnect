package com.example.goalconnect

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Patterns
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton

class AccountRegistrationFragment : Fragment() {

    private lateinit var etFullName: EditText
    private lateinit var etEmail: EditText
    private lateinit var etPhone: EditText
    private lateinit var etAddress: EditText
    private lateinit var etPassword: EditText
    private lateinit var etConfirmPassword: EditText

    private lateinit var tvFullNameCheck: TextView
    private lateinit var tvEmailCheck: TextView
    private lateinit var tvPhoneCheck: TextView
    private lateinit var tvPasswordCheck: TextView
    private lateinit var tvConfirmPasswordCheck: TextView

    private lateinit var tvFullNameError: TextView
    private lateinit var tvEmailError: TextView
    private lateinit var tvPhoneError: TextView
    private lateinit var tvPasswordError: TextView
    private lateinit var tvConfirmPasswordError: TextView

    private lateinit var btnCreateAccount: MaterialButton

    private val greenColor = Color.parseColor("#0B8F64")
    private val redColor = Color.parseColor("#DC2626")
    private val disabledColor = Color.parseColor("#D1D5DB")

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_account_registration, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        etFullName = view.findViewById(R.id.etFullName)
        etEmail = view.findViewById(R.id.etEmail)
        etPhone = view.findViewById(R.id.etPhone)
        etAddress = view.findViewById(R.id.etAddress)
        etPassword = view.findViewById(R.id.etPassword)
        etConfirmPassword = view.findViewById(R.id.etConfirmPassword)

        tvFullNameCheck = view.findViewById(R.id.tvFullNameCheck)
        tvEmailCheck = view.findViewById(R.id.tvEmailCheck)
        tvPhoneCheck = view.findViewById(R.id.tvPhoneCheck)
        tvPasswordCheck = view.findViewById(R.id.tvPasswordCheck)
        tvConfirmPasswordCheck = view.findViewById(R.id.tvConfirmPasswordCheck)

        tvFullNameError = view.findViewById(R.id.tvFullNameError)
        tvEmailError = view.findViewById(R.id.tvEmailError)
        tvPhoneError = view.findViewById(R.id.tvPhoneError)
        tvPasswordError = view.findViewById(R.id.tvPasswordError)
        tvConfirmPasswordError = view.findViewById(R.id.tvConfirmPasswordError)

        btnCreateAccount = view.findViewById(R.id.btnCreateAccount)

        btnCreateAccount.text = "Аккаунт ашу"
        updateButtonState(false)

        setupValidation()

        btnCreateAccount.setOnClickListener {
            createAccount()
        }
    }

    private fun setupValidation() {
        etFullName.addTextChangedListener(simpleWatcher {
            validateFullName()
            updateButtonState(isFormValid())
        })

        etEmail.addTextChangedListener(simpleWatcher {
            validateEmail()
            updateButtonState(isFormValid())
        })

        etPhone.addTextChangedListener(simpleWatcher {
            validatePhone()
            updateButtonState(isFormValid())
        })

        etPassword.addTextChangedListener(simpleWatcher {
            validatePassword()
            if (etConfirmPassword.text.toString().isNotEmpty()) {
                validateConfirmPassword()
            }
            updateButtonState(isFormValid())
        })

        etConfirmPassword.addTextChangedListener(simpleWatcher {
            validateConfirmPassword()
            updateButtonState(isFormValid())
        })
    }

    private fun simpleWatcher(action: () -> Unit): TextWatcher {
        return object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                action()
            }

            override fun afterTextChanged(s: Editable?) {}
        }
    }

    private fun validateFullName(): Boolean {
        val fullName = etFullName.text.toString().trim()

        return if (fullName.isNotEmpty()) {
            showSuccess(tvFullNameCheck, tvFullNameError)
            true
        } else {
            showEmpty(tvFullNameCheck, tvFullNameError)
            false
        }
    }

    private fun validateEmail(): Boolean {
        val email = etEmail.text.toString().trim()

        if (email.isEmpty()) {
            showEmpty(tvEmailCheck, tvEmailError)
            return false
        }

        return if (Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            showSuccess(tvEmailCheck, tvEmailError)
            true
        } else {
            showError(tvEmailCheck, tvEmailError, "Email дұрыс емес")
            false
        }
    }

    private fun validatePhone(): Boolean {
        val phone = etPhone.text.toString().trim()

        return if (phone.isNotEmpty()) {
            showSuccess(tvPhoneCheck, tvPhoneError)
            true
        } else {
            showEmpty(tvPhoneCheck, tvPhoneError)
            false
        }
    }

    private fun validatePassword(): Boolean {
        val password = etPassword.text.toString()

        if (password.isEmpty()) {
            showEmpty(tvPasswordCheck, tvPasswordError)
            return false
        }

        return if (password.length >= 8) {
            showSuccess(tvPasswordCheck, tvPasswordError)
            true
        } else {
            showError(tvPasswordCheck, tvPasswordError, "Құпия сөз кемінде 8 символ болуы керек")
            false
        }
    }

    private fun validateConfirmPassword(): Boolean {
        val password = etPassword.text.toString()
        val confirmPassword = etConfirmPassword.text.toString()

        if (confirmPassword.isEmpty()) {
            showEmpty(tvConfirmPasswordCheck, tvConfirmPasswordError)
            return false
        }

        return if (confirmPassword == password) {
            showSuccess(tvConfirmPasswordCheck, tvConfirmPasswordError)
            true
        } else {
            showError(tvConfirmPasswordCheck, tvConfirmPasswordError, "Құпия сөздер бірдей емес")
            false
        }
    }

    private fun showSuccess(iconView: TextView, errorView: TextView) {
        iconView.text = "✓"
        iconView.setTextColor(greenColor)
        iconView.visibility = View.VISIBLE

        errorView.text = ""
        errorView.visibility = View.GONE
    }

    private fun showError(iconView: TextView, errorView: TextView, message: String) {
        iconView.text = "✕"
        iconView.setTextColor(redColor)
        iconView.visibility = View.VISIBLE

        errorView.text = message
        errorView.setTextColor(redColor)
        errorView.visibility = View.VISIBLE
    }

    private fun showEmpty(iconView: TextView, errorView: TextView) {
        iconView.visibility = View.GONE
        errorView.text = ""
        errorView.visibility = View.GONE
    }

    private fun updateButtonState(isEnabled: Boolean) {
        btnCreateAccount.isEnabled = isEnabled

        val color = if (isEnabled) greenColor else disabledColor
        btnCreateAccount.backgroundTintList = ColorStateList.valueOf(color)
    }

    private fun createAccount() {
        val isValid = validateFullName() &&
                validateEmail() &&
                validatePhone() &&
                validatePassword() &&
                validateConfirmPassword()

        updateButtonState(isValid)

        if (!isValid) {
            Toast.makeText(requireContext(), "Ақпараттарды дұрыс толтырыңыз", Toast.LENGTH_SHORT).show()
            return
        }

        val fullName = etFullName.text.toString().trim()
        val email = etEmail.text.toString().trim()
        val phone = etPhone.text.toString().trim()
        val address = etAddress.text.toString().trim()
        val password = etPassword.text.toString().trim()

        btnCreateAccount.isEnabled = false
        btnCreateAccount.text = "Жүктелуде..."

        com.google.firebase.auth.FirebaseAuth.getInstance()
            .createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener {
                UserProfileRepository.saveUser(
                    fullName = fullName,
                    email = email,
                    phone = phone,
                    address = address,
                    password = password
                )

                UserProfileRepository.saveUserToFirestore(
                    onSuccess = {
                        Toast.makeText(requireContext(), "Аккаунт ашылды", Toast.LENGTH_SHORT).show()

                        parentFragmentManager.beginTransaction()
                            .replace(R.id.fragmentContainer, AccountDetailsFragment())
                            .commit()
                    },
                    onFailure = { exception ->
                        btnCreateAccount.text = "Аккаунт ашу"
                        updateButtonState(true)

                        Toast.makeText(
                            requireContext(),
                            "Firestore қатесі: ${exception.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                )
            }
            .addOnFailureListener { exception ->
                btnCreateAccount.text = "Аккаунт ашу"
                updateButtonState(true)

                Toast.makeText(
                    requireContext(),
                    "Аккаунт ашылмады: ${exception.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
    private fun isFormValid(): Boolean {
        val fullName = etFullName.text.toString().trim()
        val email = etEmail.text.toString().trim()
        val phone = etPhone.text.toString().trim()
        val password = etPassword.text.toString()
        val confirmPassword = etConfirmPassword.text.toString()

        return fullName.isNotEmpty() &&
                Patterns.EMAIL_ADDRESS.matcher(email).matches() &&
                phone.isNotEmpty() &&
                password.length >= 8 &&
                confirmPassword.isNotEmpty() &&
                confirmPassword == password
    }
}