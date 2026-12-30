package com.example.bubbleus.data.repository

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.bubbleus.data.model.UserProfile
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

class ProfileRepository{

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()


    var isLoading by mutableStateOf(false)
        private set

    var isSaving by mutableStateOf(false)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    var successMessage by mutableStateOf<String?>(null)
        private set

    var userProfile by mutableStateOf<UserProfile?>(null)
        private set


    fun loadProfile() {

        val uid = auth.currentUser?.uid

        if (uid == null) {
            errorMessage = "User not authenticated."
            return
        }

        isLoading = true
        errorMessage = null

        db.collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { document ->

                if (document.exists()) {

                    userProfile = document.toObject(
                        UserProfile::class.java
                    )

                } else {

                    errorMessage = "Profile not found."
                }

                isLoading = false
            }
            .addOnFailureListener { exception ->

                isLoading = false

                errorMessage =
                    exception.localizedMessage
                        ?: "Could not load profile."
            }
    }


    fun updateProfile(
        name: String,
        occupation: String,
        company: String,
        linkedinUrl: String,
        selectedInterests: List<String>
    ) {

        if (name.isBlank() ||
            occupation.isBlank() ||
            company.isBlank()
        ) {

            errorMessage =
                "Please complete your name, occupation and company."

            return
        }

        if (selectedInterests.size !in 3..5) {

            errorMessage =
                "Please select between 3 and 5 interests."

            return
        }

        val uid = auth.currentUser?.uid

        if (uid == null) {

            errorMessage = "User not authenticated."
            return
        }

        isSaving = true
        errorMessage = null
        successMessage = null

        val updates = hashMapOf<String, Any>(
            "name" to name.trim(),
            "occupation" to occupation.trim(),
            "company" to company.trim(),
            "linkedinUrl" to linkedinUrl.trim(),
            "interestIds" to selectedInterests,
            "updatedAt" to FieldValue.serverTimestamp()
        )

        db.collection("users")
            .document(uid)
            .update(updates)
            .addOnSuccessListener {

                isSaving = false

                userProfile = UserProfile(
                    name = name.trim(),
                    occupation = occupation.trim(),
                    company = company.trim(),
                    linkedinUrl = linkedinUrl.trim(),
                    interestIds = selectedInterests
                )

                successMessage = "Profile updated successfully!"
            }
            .addOnFailureListener { exception ->

                isSaving = false

                errorMessage =
                    exception.localizedMessage
                        ?: "Could not update profile."
            }
    }
}