package com.example.goalconnect

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
import android.text.Editable
import android.text.TextWatcher

class EditProfileFragment : Fragment() {

    private lateinit var etFullName: EditText
    private lateinit var etPhone: EditText
    private lateinit var etAddress: EditText
    private lateinit var etNewPassword: EditText
    private lateinit var btnSaveChanges: MaterialButton
    private lateinit var btnCancel: MaterialButton

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_edit_profile, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        etFullName = view.findViewById(R.id.etFullName)
        etPhone = view.findViewById(R.id.etPhone)
        etAddress = view.findViewById(R.id.etAddress)
        etNewPassword = view.findViewById(R.id.etNewPassword)
        btnSaveChanges = view.findViewById(R.id.btnSaveChanges)
        btnCancel = view.findViewById(R.id.btnCancel)
        btnSaveChanges.isEnabled = false
        btnSaveChanges.alpha = 0.5f

        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                updateSaveButtonState()
            }

            override fun afterTextChanged(s: Editable?) {}
        }

        etFullName.addTextChangedListener(watcher)
        etPhone.addTextChangedListener(watcher)
        etNewPassword.addTextChangedListener(watcher)
        etFullName.setText(UserProfileRepository.fullName)
        etPhone.setText(UserProfileRepository.phone)
        etAddress.setText(UserProfileRepository.address)

        btnSaveChanges.setOnClickListener {
            saveProfileChanges()
        }

        btnCancel.setOnClickListener {
            parentFragmentManager.popBackStack()
        }
    }


    private fun updateSaveButtonState() {
        val fullName = etFullName.text.toString().trim()
        val phone = etPhone.text.toString().trim()
        val password = etNewPassword.text.toString().trim()

        val canSave = fullName.isNotEmpty() &&
                phone.isNotEmpty() &&
                password.length >= 6

        btnSaveChanges.isEnabled = canSave
        btnSaveChanges.alpha = if (canSave) 1f else 0.5f
    }
    private fun saveProfileChanges() {
        val fullName = etFullName.text.toString().trim()
        val phone = etPhone.text.toString().trim()
        val address = etAddress.text.toString().trim()
        val newPassword = etNewPassword.text.toString().trim()

        if (fullName.isEmpty()) {
            etFullName.error = "Атыңызды енгізіңіз"
            return
        }

        if (phone.isEmpty()) {
            etPhone.error = "Телефон нөмірін енгізіңіз"
            return
        }

        UserProfileRepository.updateProfile(
            fullName = fullName,
            phone = phone,
            address = address
        )

        MatchesRepository.updateCurrentUserNameInMatches(
            newFullName = fullName
        )

        if (newPassword.length < 6) {
            etNewPassword.error = "Құпиясөз кемінде 6 таңба болуы керек"
            return
        }

        UserProfileRepository.updatePassword(newPassword)

        Toast.makeText(requireContext(), "Аккаунт мәліметтері жаңартылды", Toast.LENGTH_SHORT).show()

        parentFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, AccountDetailsFragment())
            .commit()
    }
}