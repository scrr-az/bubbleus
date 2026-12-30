package com.example.bubbleus.data.repository

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.bubbleus.data.model.BubbleHistoryItem
import com.example.bubbleus.data.model.UserProfile
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.example.bubbleus.data.model.BubbleMembership
import com.example.bubbleus.data.model.Interest
import com.example.bubbleus.data.model.User
import com.google.firebase.Timestamp
import kotlinx.coroutines.tasks.await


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

    private suspend fun getUsersByIds(
        userIds: List<String>,
        db: FirebaseFirestore
    ): List<User> {

        if (userIds.isEmpty()) return emptyList()

        val userSnapshots = userIds.mapNotNull { id ->
            db.collection("users").document(id)
                .get()
                .await()
                .takeIf { it.exists() }
        }

        val allInterestIds = userSnapshots
            .flatMap { doc ->
                doc.get("interestIds") as? List<String>
                    ?: emptyList()
            }
            .distinct()

        val interestNames = allInterestIds.associateWith { id ->

            db.collection("interests").document(id)
                .get()
                .await()
                .getString("name") ?: "Unknown"
        }

        return userSnapshots.map { doc ->

            val interestIds = doc.get("interestIds")
                    as? List<String> ?: emptyList()

            User(
                id = doc.id,
                name = doc.getString("name") ?: "",
                interests = interestIds.map { id ->
                    Interest(
                        id = id,
                        name = interestNames[id] ?: "Unknown"
                    )
                },
                currentBubbleId = doc.getString("currentBubbleId"),
                occupation = doc.getString("occupation") ?: "",
                company = doc.getString("company") ?: ""
            )
        }
    }

    suspend fun loadBubbleHistory(): List<BubbleHistoryItem> {

        val uid = auth.currentUser?.uid
            ?: return emptyList()

        // Retrieve user's memberships.
        val snapshot = db.collection("bubbleMemberships")
            .whereEqualTo("userId", uid)
            .get()
            .await()

        val myMemberships = snapshot.documents.mapNotNull {
            it.toObject(BubbleMembership::class.java)
                ?.copy(id = it.id)
        }

        // Process each participation session.
        return myMemberships.mapNotNull { myMembership ->

            val myStart = myMembership.joinedAt
                ?: return@mapNotNull null

            val myEnd = myMembership.leftAt
                ?: Timestamp.now()

            // Retrieve everyone who participated in this bubble.
            val bubbleSnapshot = db.collection("bubbleMemberships")
                .whereEqualTo("bubbleId", myMembership.bubbleId)
                .get()
                .await()

            // Identify overlapping users.
            val overlappingUserIds =
                bubbleSnapshot.documents.mapNotNull { document ->

                    val membership = document.toObject(
                        BubbleMembership::class.java
                    ) ?: return@mapNotNull null

                    if (membership.userId == uid) {
                        return@mapNotNull null
                    }

                    val otherStart = membership.joinedAt
                        ?: return@mapNotNull null

                    val otherEnd = membership.leftAt
                        ?: Timestamp.now()

                    val overlaps =
                        otherStart < myEnd &&
                                otherEnd > myStart

                    if (overlaps) {
                        membership.userId
                    } else {
                        null
                    }

                }.distinct()

            // Retrieve actual User objects.
            val overlappingUsers = getUsersByIds(
                overlappingUserIds, db
            )

            BubbleHistoryItem(
                bubbleId = myMembership.bubbleId,
                joinedAt = myStart,
                leftAt = myMembership.leftAt,
                members = overlappingUsers
            )
        }
    }
}