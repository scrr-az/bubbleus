
package com.example.bubbleus.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

import com.example.bubbleus.data.model.Interest
import com.example.bubbleus.data.repository.BubbleRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.tasks.await

class AuthController {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private val bubbleRepository = BubbleRepository()

    var currentUser by mutableStateOf(auth.currentUser)
        private set

    var isLoading by mutableStateOf(false)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    var successMessage by mutableStateOf<String?>(null)
        private set

    var availableInterests by mutableStateOf<List<Interest>>(emptyList())
        private set

    private val authListener =
        FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }

    private var interestsListener: ListenerRegistration? = null

    var isLoadingInterests by mutableStateOf(true)
        private set

    var interestError by mutableStateOf<String?>(null)
        private set

    init {
        auth.addAuthStateListener(authListener)
        loadInterests()
    }



    private fun loadInterests() {

        isLoadingInterests = true
        interestError = null

        interestsListener = db.collection("interests")
            .addSnapshotListener { snapshot, error ->

                if (error != null) {

                    isLoadingInterests = false

                    interestError = error.localizedMessage
                        ?: "Unknown Firestore error"

                    android.util.Log.e(
                        "FIRESTORE_INTERESTS",
                        "Failed to load interests",
                        error
                    )

                    return@addSnapshotListener
                }

                if (snapshot == null) {

                    isLoadingInterests = false
                    interestError = "Firestore returned no data."

                    return@addSnapshotListener
                }

                availableInterests = snapshot.documents.mapNotNull { document ->

                    val interestName = document.getString("name")

                    if (interestName.isNullOrBlank()) {
                        return@mapNotNull null
                    }

                    Interest(
                        id = document.id,
                        name = interestName
                    )
                }

                isLoadingInterests = false

                if (availableInterests.isEmpty()) {
                    interestError = "No interests found in Firestore."
                }

                android.util.Log.d(
                    "FIRESTORE_INTERESTS",
                    "Successfully loaded ${availableInterests.size} interests"
                )
            }
    }



    fun register(
        email: String,
        password: String,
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
            errorMessage = "Please complete your name, occupation and company."
            return
        }

        if (selectedInterests.size !in 3..5) {
            errorMessage = "Please select between 3 and 5 interests."
            return
        }

        if (email.isBlank() || password.length < 6) {
            errorMessage = "Enter a valid email and a password of at least 6 characters."
            return
        }

        isLoading = true
        errorMessage = null
        successMessage = null

        auth.createUserWithEmailAndPassword(
            email.trim(),
            password
        ).addOnCompleteListener { task ->

            if (!task.isSuccessful) {
                isLoading = false
                errorMessage =
                    task.exception?.localizedMessage
                        ?: "Registration failed."
                return@addOnCompleteListener
            }

            val uid = auth.currentUser?.uid

            if (uid == null) {
                isLoading = false
                errorMessage = "Could not retrieve user ID."
                auth.signOut()
                return@addOnCompleteListener
            }

            // Public profile.
            // Notice that email is NOT stored here.

            val userProfile = hashMapOf(
                "name" to name.trim(),
                "occupation" to occupation.trim(),
                "company" to company.trim(),
                "linkedinUrl" to linkedinUrl.trim(),
                "interestIds" to selectedInterests,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
                "currentBubbleId" to null,
                "currentMembershipId" to null
            )

            db.collection("users")
                .document(uid)
                .set(userProfile)
                .addOnSuccessListener {

                    isLoading = false
                    successMessage = "Account created successfully!"

                }
                .addOnFailureListener { exception ->

                    isLoading = false
                    errorMessage =
                        "Account created, but profile could not be saved: " +
                                (exception.localizedMessage ?: "Unknown error")

                    // Avoid leaving a partially initialized session active.
                    auth.signOut()
                }
        }
    }

    fun login(email: String, password: String) {

        if (email.isBlank() || password.isBlank()) {
            errorMessage = "Please enter your email and password."
            return
        }

        isLoading = true
        errorMessage = null
        successMessage = null

        auth.signInWithEmailAndPassword(
            email.trim(),
            password
        ).addOnCompleteListener { task ->

            isLoading = false

            if (task.isSuccessful) {
                successMessage = "Login successful!"
            } else {
                errorMessage =
                    task.exception?.localizedMessage
                        ?: "Login failed."
            }
        }
    }

    suspend fun logout() {

        try {
            val user = auth.currentUser
                ?: return

            val userSnapshot = FirebaseFirestore.getInstance()
                .collection("users")
                .document(user.uid)
                .get()
                .await()

            val bubbleId = userSnapshot.getString("currentBubbleId")

            // Leave bubble if the user belongs to one.
            if (bubbleId != null) {
                bubbleRepository.leaveBubble(bubbleId)
            }

            // Sign out only after successfully leaving.
            auth.signOut()

            errorMessage = null
            successMessage = null

        } catch (e: Exception) {

            errorMessage = e.message ?: "Failed to logout"
        }
    }

    fun clearMessages() {
        errorMessage = null
        successMessage = null
    }

    fun dispose() {
        auth.removeAuthStateListener(authListener)
        interestsListener?.remove()
    }
}
