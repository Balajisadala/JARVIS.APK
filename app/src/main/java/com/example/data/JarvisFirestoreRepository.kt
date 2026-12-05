package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.AssistantLanguage
import com.example.model.ChatMessage
import com.example.model.Conversation
import com.example.model.ReminderItem
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

interface JarvisDataRepository {
    fun observeConversations(userId: String): Flow<List<Conversation>>
    fun observeMessages(userId: String, conversationId: String): Flow<List<ChatMessage>>
    suspend fun createConversation(
        userId: String,
        title: String,
        preview: String,
        language: AssistantLanguage
    ): Result<String>

    suspend fun appendMessage(
        userId: String,
        conversationId: String,
        role: String,
        text: String,
        language: AssistantLanguage,
        sourceKind: String,
        updatedTitle: String? = null,
        newMessageCount: Long
    ): Result<Unit>

    suspend fun deleteConversation(userId: String, conversationId: String): Result<Unit>
    suspend fun clearAllConversations(userId: String): Result<Unit>

    fun observeReminders(userId: String): Flow<List<ReminderItem>>
    suspend fun createReminder(
        userId: String,
        title: String,
        notes: String,
        triggerAtMillis: Long
    ): Result<String>

    suspend fun toggleReminderCompleted(
        userId: String,
        reminderId: String,
        completed: Boolean
    ): Result<Unit>

    suspend fun deleteReminder(userId: String, reminderId: String): Result<Unit>
}

class JarvisFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) : JarvisDataRepository {

    // Always initialize Firestore with the provisioned named database ID.
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireMatchingUser(expectedUid: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        check(uid == expectedUid) { "Signed-in user changed; refusing cross-user operation." }
        return uid
    }

    private fun conversationsRef(userId: String) =
        db.collection("users").document(userId).collection("conversations")

    private fun messagesRef(userId: String, conversationId: String) =
        conversationsRef(userId).document(conversationId).collection("messages")

    private fun remindersRef(userId: String) =
        db.collection("users").document(userId).collection("reminders")

    override fun observeConversations(userId: String): Flow<List<Conversation>> = flow {
        val uid = requireMatchingUser(userId)
        val path = "users/$uid/conversations"
        emitAll(
            conversationsRef(uid)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Conversation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeMessages(userId: String, conversationId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireMatchingUser(userId)
        require(conversationId.isNotBlank()) { "Conversation ID must not be blank" }
        val path = "users/$uid/conversations/$conversationId/messages"
        emitAll(
            messagesRef(uid, conversationId)
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override suspend fun createConversation(
        userId: String,
        title: String,
        preview: String,
        language: AssistantLanguage
    ): Result<String> {
        var docPath = "users/$userId/conversations"
        return try {
            val uid = requireMatchingUser(userId)
            val safeTitle = title.trim().ifBlank { "New Session" }.take(120)
            val safePreview = preview.trim().take(300)
            val docRef = conversationsRef(uid).document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to safeTitle,
                "preview" to safePreview,
                "languageCode" to language.code,
                "messageCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun appendMessage(
        userId: String,
        conversationId: String,
        role: String,
        text: String,
        language: AssistantLanguage,
        sourceKind: String,
        updatedTitle: String?,
        newMessageCount: Long
    ): Result<Unit> {
        var docPath = "users/$userId/conversations/$conversationId/messages"
        return try {
            val uid = requireMatchingUser(userId)
            require(conversationId.isNotBlank()) { "Conversation ID must not be blank" }
            val safeText = text.trim().take(16000)
            require(safeText.isNotEmpty()) { "Message text cannot be blank" }
            val safeRole = if (role in setOf(
                    ChatMessage.ROLE_USER,
                    ChatMessage.ROLE_MODEL,
                    ChatMessage.ROLE_SYSTEM
                )
            ) role else ChatMessage.ROLE_USER
            val safeSource = if (sourceKind in setOf(
                    ChatMessage.SOURCE_USER,
                    ChatMessage.SOURCE_AI,
                    ChatMessage.SOURCE_ACTION
                )
            ) sourceKind else ChatMessage.SOURCE_USER

            val convRef = conversationsRef(uid).document(conversationId)
            val msgRef = messagesRef(uid, conversationId).document()
            docPath = msgRef.path

            val msgPayload = mapOf(
                "userId" to uid,
                "conversationId" to conversationId,
                "role" to safeRole,
                "text" to safeText,
                "languageCode" to language.code,
                "sourceKind" to safeSource,
                "createdAt" to FieldValue.serverTimestamp()
            )

            val convUpdate = mutableMapOf<String, Any>(
                "preview" to safeText.take(300),
                "languageCode" to language.code,
                "messageCount" to newMessageCount.coerceIn(0L, 10000L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!updatedTitle.isNullOrBlank()) {
                convUpdate["title"] = updatedTitle.trim().take(120)
            }

            val batch = db.batch()
            batch.set(msgRef, msgPayload)
            batch.update(convRef, convUpdate)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteConversation(userId: String, conversationId: String): Result<Unit> {
        val docPath = "users/$userId/conversations/$conversationId"
        return try {
            val uid = requireMatchingUser(userId)
            require(conversationId.isNotBlank()) { "Conversation ID must not be blank" }
            val messagesSnap = messagesRef(uid, conversationId).get().await()
            val batch = db.batch()
            messagesSnap.documents.forEach { batch.delete(it.reference) }
            batch.delete(conversationsRef(uid).document(conversationId))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun clearAllConversations(userId: String): Result<Unit> {
        val path = "users/$userId/conversations"
        return try {
            val uid = requireMatchingUser(userId)
            val convSnap = conversationsRef(uid).get().await()
            for (convDoc in convSnap.documents) {
                val msgSnap = messagesRef(uid, convDoc.id).get().await()
                val batch = db.batch()
                msgSnap.documents.forEach { batch.delete(it.reference) }
                batch.delete(convDoc.reference)
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override fun observeReminders(userId: String): Flow<List<ReminderItem>> = flow {
        val uid = requireMatchingUser(userId)
        val path = "users/$uid/reminders"
        emitAll(
            remindersRef(uid)
                .orderBy("triggerAtMillis", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ReminderItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override suspend fun createReminder(
        userId: String,
        title: String,
        notes: String,
        triggerAtMillis: Long
    ): Result<String> {
        var docPath = "users/$userId/reminders"
        return try {
            val uid = requireMatchingUser(userId)
            val safeTitle = title.trim().take(140)
            require(safeTitle.isNotEmpty()) { "Reminder title cannot be empty" }
            val safeNotes = notes.trim().take(400)
            val safeTrigger = triggerAtMillis.coerceAtLeast(1L)
            val docRef = remindersRef(uid).document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to safeTitle,
                "notes" to safeNotes,
                "triggerAtMillis" to safeTrigger,
                "completed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun toggleReminderCompleted(
        userId: String,
        reminderId: String,
        completed: Boolean
    ): Result<Unit> {
        val docPath = "users/$userId/reminders/$reminderId"
        return try {
            val uid = requireMatchingUser(userId)
            require(reminderId.isNotBlank()) { "Reminder ID must not be blank" }
            remindersRef(uid).document(reminderId).update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteReminder(userId: String, reminderId: String): Result<Unit> {
        val docPath = "users/$userId/reminders/$reminderId"
        return try {
            val uid = requireMatchingUser(userId)
            require(reminderId.isNotBlank()) { "Reminder ID must not be blank" }
            remindersRef(uid).document(reminderId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
