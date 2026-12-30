package com.example.bubbleus.data.repository

import com.example.bubbleus.data.model.Bubble
import com.example.bubbleus.data.model.Interest
import com.example.bubbleus.data.model.User
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class BubbleRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {

    private val usersRef = db.collection("users")
    private val bubblesRef = db.collection("bubbles")
    private val interestsRef = db.collection("interests")
    private val bubbleMembershipsRef = db.collection("bubbleMemberships")

    private fun currentUserId(): String {
        return auth.currentUser?.uid
            ?: throw Exception("User is not authenticated")
    }

    fun observeMembersofBubble(bubbleId: String): Flow<List<User>> = callbackFlow {

        val registration: ListenerRegistration =
            usersRef
                .whereEqualTo("currentBubbleId", bubbleId)
                .addSnapshotListener { snapshot, error ->

                    if (error != null) {
                        close(error)
                        return@addSnapshotListener
                    }

                    launch {
                        val memberSnapshots = snapshot?.documents ?: emptyList()

                        // Retrieve all interest IDs from the members.
                        val allInterestIds = memberSnapshots
                            .flatMap { doc ->
                                doc.get("interestIds") as? List<String>
                                    ?: emptyList()
                            }
                            .distinct()

                        // Retrieve interest names.
                        val interestNames = allInterestIds.associateWith { id ->
                            interestsRef.document(id)
                                .get()
                                .await()
                                .getString("name") ?: "Unknown"
                        }

                        // Build users with interest names.
                        val users = memberSnapshots.map { doc ->

                            val interestIds = doc.get("interestIds") as? List<String>
                                ?: emptyList()

                            User(
                                id = doc.id,
                                name = doc.getString("name") ?: "",
                                interests = interestIds.mapNotNull { id ->
                                    Interest(id= id, name = interestNames[id] ?: "")
                                },
                                currentBubbleId = doc.getString("currentBubbleId"),
                                occupation = doc.getString("occupation") ?: "",
                                company = doc.getString("company") ?: ""
                            )
                        }

                        trySend(users)
                    }
                }

        awaitClose {
            registration.remove()
        }
    }

    fun observeBubbles(): Flow<List<Bubble>> = callbackFlow {

        val registration: ListenerRegistration =
            bubblesRef.addSnapshotListener { snapshot, error ->

                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val bubbles = snapshot?.documents?.map { doc ->

                    Bubble(
                        id = doc.id,
                        name = doc.getString("name") ?: "Be the first one to join this bubble!",
                        activeAt = doc.getTimestamp("activeAt"),
                        members = doc.get("members") as? List<String>
                            ?: emptyList()
                    )

                } ?: emptyList()

                trySend(bubbles)
            }

        awaitClose {
            registration.remove()
        }
    }

    fun observeCurrentBubbleId(): Flow<String?> = callbackFlow {

        val userId = currentUserId()

        val registration = usersRef.document(userId)
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                trySend(
                    snapshot?.getString("currentBubbleId")
                )
            }

        awaitClose {
            registration.remove()
        }
    }

    private fun calculateTheme(
        memberInterests: List<List<String>>,
        interestNames: Map<String, String>
    ): String {

        val counts = memberInterests
            .flatten()
            .groupingBy { it }
            .eachCount()

        if (counts.isEmpty()) {
            return "Be the first one to join this bubble!"
        }

        val winningInterestId = counts.entries
            .sortedWith(
                compareByDescending<Map.Entry<String, Int>> { it.value }
                    .thenBy {
                        interestNames[it.key] ?: it.key
                    }
            )
            .first()
            .key

        return interestNames[winningInterestId] ?: "Be the first one to join this bubble!"
    }

    private fun getThemeData(
        transaction: com.google.firebase.firestore.Transaction,
        memberIds: List<String>
    ): String {

        // Retrieve every member's profile.
        val memberSnapshots = memberIds.map { id ->
            transaction.get(usersRef.document(id))
        }

        val memberInterests = memberSnapshots.map { snapshot ->

            snapshot.get("interestIds") as? List<String>
                ?: emptyList()
        }

        // Collect unique interest IDs.
        val allInterestIds = memberInterests
            .flatten()
            .distinct()

        // Retrieve interest names.
        val interestNames = allInterestIds.associateWith { id ->

            transaction.get(interestsRef.document(id))
                .getString("name") ?: "Unknown"
        }

        return calculateTheme(
            memberInterests,
            interestNames
        )
    }

    suspend fun joinBubble(bubbleId: String) {

        val userId = currentUserId()

        val userRef = usersRef.document(userId)
        val bubbleRef = bubblesRef.document(bubbleId)
        val membershipRef = bubbleMembershipsRef.document()

        db.runTransaction { transaction ->

            // Read user and group.
            val userSnapshot = transaction.get(userRef)
            val bubbleSnapshot = transaction.get(bubbleRef)

            if (!userSnapshot.exists()) {
                throw Exception("User profile does not exist")
            }

            if (!bubbleSnapshot.exists()) {
                throw Exception("Bubble does not exist")
            }

            val currentBubbleId =
                userSnapshot.getString("currentBubbleId")

            if (currentBubbleId != null) {

                if (currentBubbleId == bubbleId) {
                    throw Exception("Already a member of this bubble")
                }

                throw Exception("You already belong to another bubble")
            }

            val members = bubbleSnapshot.get("members")
                    as? List<String> ?: emptyList()

            if (userId in members) {
                throw Exception("Membership data is inconsistent")
            }

            // Add the user.
            val updatedMembers = members + userId

            // Calculate the new theme.
            val newTheme = getThemeData(
                transaction,
                updatedMembers
            )

            // Set activeAt only when the first member joins.
            val activeAt = if (members.isEmpty()) {
                Timestamp.now()
            } else {
                bubbleSnapshot.getTimestamp("activeAt")
                    ?: Timestamp.now()
            }

            // Update group.
            transaction.update(
                bubbleRef,
                mapOf(
                    "members" to updatedMembers,
                    "name" to newTheme,
                    "activeAt" to activeAt
                )
            )

            // Add membership entry.
            transaction.set(
                membershipRef,
                mapOf(
                    "bubbleId" to bubbleId,
                    "userId" to userId,
                    "joinedAt" to Timestamp.now(),
                    "leftAt" to null
                )
            )

            // Update user.
            transaction.update(
                userRef,
                mapOf(
                    "currentBubbleId" to bubbleId,
                    "updatedAt" to Timestamp.now(),
                    "currentMembershipId" to membershipRef.id
                )
            )

            null

        }.await()
    }

    suspend fun leaveBubble(bubbleId: String) {

        val userId = currentUserId()

        val userRef = usersRef.document(userId)
        val bubbleRef = bubblesRef.document(bubbleId)

        db.runTransaction { transaction ->

            val userSnapshot = transaction.get(userRef)
            val bubbleSnapshot = transaction.get(bubbleRef)

            val membershipId =
                userSnapshot.getString("currentMembershipId")
                    ?: throw Exception("Active membership not found")

            val membershipRef =
                bubbleMembershipsRef.document(membershipId)

            val membershipSnapshot = transaction.get(membershipRef)

            if (!userSnapshot.exists() || !bubbleSnapshot.exists()) {
                throw Exception("User or bubble does not exist")
            }

            val currentBubbleId =
                userSnapshot.getString("currentBubbleId")

            if (currentBubbleId != bubbleId) {
                throw Exception("You are not in this bubble")
            }

            val members = bubbleSnapshot.get("members")
                    as? List<String> ?: emptyList()

            if (userId !in members) {
                throw Exception("Membership data is inconsistent")
            }

            // Remove the user.
            val updatedMembers = members - userId

            // Recalculate the theme.
            val newTheme = getThemeData(
                transaction,
                updatedMembers
            )

            val activeAt = if (updatedMembers.isEmpty()) {
                null
            } else {
                bubbleSnapshot.getTimestamp("activeAt")
                    ?: Timestamp.now()
            }

            // Update group.
            transaction.update(
                bubbleRef,
                mapOf(
                    "members" to updatedMembers,
                    "name" to newTheme,
                    "activeAt" to activeAt
                )
            )

            // Remove user's current group.
            transaction.update(
                userRef,
                mapOf(
                    "currentBubbleId" to null,
                    "updatedAt" to Timestamp.now(),
                    "currentMembershipId" to null
                )
            )

            // Add leftAt timestamp to membership,
            transaction.update(
                membershipRef,
                "leftAt",
                Timestamp.now()
            )

            null

        }.await()
    }
}
