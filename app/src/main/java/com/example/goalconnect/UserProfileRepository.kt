package com.example.goalconnect

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

object UserProfileRepository {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()

    var isAccountCreated: Boolean = auth.currentUser != null

    var fullName: String = ""
    var email: String = auth.currentUser?.email ?: ""
    var phone: String = ""
    var address: String = ""
    var password: String = ""
    var avatarUri: String = ""

    var lastPlayedTime: Long = 0L
    var playedMatchesCount: Int = 0
    var fcmToken: String = ""

    fun saveUser(
        fullName: String,
        email: String,
        phone: String,
        address: String,
        password: String = ""
    ) {
        this.isAccountCreated = true
        this.fullName = fullName
        this.email = email
        this.phone = phone
        this.address = address
        this.password = password
    }

    fun saveUserToFirestore(
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val user = auth.currentUser
        val uid = user?.uid

        if (uid == null) {
            onFailure(Exception("User not found"))
            return
        }

        if (email.isEmpty()) {
            email = user.email ?: ""
        }

        val userMap = hashMapOf(
            "fullName" to fullName,
            "email" to email,
            "phone" to phone,
            "address" to address,
            "avatarUri" to avatarUri,
            "lastPlayedTime" to lastPlayedTime,
            "playedMatchesCount" to playedMatchesCount,
            "fcmToken" to fcmToken
        )

        db.collection("users")
            .document(uid)
            .set(userMap)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { exception -> onFailure(exception) }
    }

    fun loadUserFromFirestore(
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val user = auth.currentUser
        val uid = user?.uid

        if (uid == null) {
            isAccountCreated = false
            onFailure(Exception("User not found"))
            return
        }

        email = user.email ?: email
        isAccountCreated = true

        db.collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    fullName = document.getString("fullName") ?: fullName
                    email = document.getString("email") ?: user.email.orEmpty()
                    phone = document.getString("phone") ?: phone
                    address = document.getString("address") ?: address
                    avatarUri = document.getString("avatarUri") ?: avatarUri
                    lastPlayedTime = document.getLong("lastPlayedTime") ?: lastPlayedTime
                    playedMatchesCount =
                        document.getLong("playedMatchesCount")?.toInt() ?: playedMatchesCount
                    fcmToken = document.getString("fcmToken") ?: fcmToken
                } else {
                    saveUserToFirestore(
                        onSuccess = {},
                        onFailure = {}
                    )
                }

                onSuccess()
            }
            .addOnFailureListener { exception ->
                onFailure(exception)
            }
    }

    fun updateProfile(
        fullName: String,
        phone: String,
        address: String
    ) {
        this.fullName = fullName
        this.phone = phone
        this.address = address

        saveUserToFirestore(
            onSuccess = {},
            onFailure = {}
        )
    }

    fun updatePassword(newPassword: String) {
        password = newPassword
        auth.currentUser?.updatePassword(newPassword)
    }

    fun saveAvatar(uri: String) {
        avatarUri = uri

        saveUserToFirestore(
            onSuccess = {},
            onFailure = {}
        )
    }

    fun saveLastPlayedTime(time: Long) {
        lastPlayedTime = time

        saveUserToFirestore(
            onSuccess = {},
            onFailure = {}
        )
    }

    fun increasePlayedMatchesCount() {
        playedMatchesCount++

        saveUserToFirestore(
            onSuccess = {},
            onFailure = {}
        )
    }

    fun decreasePlayedMatchesCount() {
        if (playedMatchesCount > 0) {
            playedMatchesCount--
        }

        saveUserToFirestore(
            onSuccess = {},
            onFailure = {}
        )
    }

    fun saveFcmToken(token: String) {
        fcmToken = token

        val uid = auth.currentUser?.uid ?: return

        db.collection("users")
            .document(uid)
            .update("fcmToken", token)
    }

    fun logout() {
        auth.signOut()

        isAccountCreated = false
        fullName = ""
        email = ""
        phone = ""
        address = ""
        password = ""
        avatarUri = ""
        lastPlayedTime = 0L
        playedMatchesCount = 0
        fcmToken = ""
    }
}