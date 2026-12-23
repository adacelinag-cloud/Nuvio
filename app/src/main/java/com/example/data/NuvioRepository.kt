package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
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

class NuvioRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google para continuar.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun conversationsCol(uid: String) = userDoc(uid).collection("conversations")
    private fun messagesCol(uid: String, convId: String) =
        conversationsCol(uid).document(convId).collection("messages")
    private fun promptsCol(uid: String) = userDoc(uid).collection("prompts")

    private fun handleStreamError(error: Throwable, uid: String, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val ex = firestoreError ?: (error as? Exception)
        if (ex != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(ex, OperationType.LIST, path)
        }
        throw error
    }

    // --- Profile ---

    fun observeProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error -> handleStreamError(error, uid, path) }
        )
    }

    suspend fun ensureUserInitialized(): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val user = auth.currentUser ?: return Result.failure(IllegalStateException("No authenticated user"))
            val uid = user.uid
            val ref = userDoc(uid)
            path = ref.path
            val snapshot = ref.get().await()
            if (!snapshot.exists()) {
                val rawName = user.displayName?.takeIf { it.isNotBlank() } ?: "Usuario Nuvio"
                val displayName = rawName.take(80)
                val emailPrefix = user.email?.substringBefore("@")?.lowercase()
                    ?.replace(Regex("[^a-z0-9_]"), "")
                    ?.take(24)
                    ?.ifBlank { null }
                val handle = emailPrefix ?: rawName.lowercase()
                    .replace(Regex("[^a-z0-9]"), "")
                    .take(20)
                    .ifBlank { "usuario" }

                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to displayName,
                    "handle" to handle,
                    "language" to "Español",
                    "modelTier" to "Nuvio Rápido",
                    "responseTone" to "Natural",
                    "saveHistory" to true,
                    "privacyMode" to "Solo yo",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val photo = user.photoUrl?.toString()?.take(500)
                if (!photo.isNullOrBlank()) {
                    payload["photoUrl"] = photo
                }
                ref.set(payload.filterValues { it != null }).await()

                // Seed starter template prompts only on first profile creation
                val existingPrompts = promptsCol(uid).limit(1).get().await()
                if (existingPrompts.isEmpty) {
                    val batch = db.batch()
                    NuvioConstants.STARTER_PROMPTS.forEach { starter ->
                        val pRef = promptsCol(uid).document()
                        batch.set(
                            pRef,
                            mapOf(
                                "userId" to uid,
                                "title" to starter.title,
                                "content" to starter.content,
                                "category" to starter.category,
                                "usageCount" to 0L,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfilePreferences(
        displayName: String? = null,
        handle: String? = null,
        language: String? = null,
        modelTier: String? = null,
        responseTone: String? = null,
        saveHistory: Boolean? = null,
        privacyMode: String? = null
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            displayName?.trim()?.takeIf { it.isNotEmpty() }?.let { updates["displayName"] = it.take(80) }
            handle?.trim()?.removePrefix("@")?.takeIf { it.isNotEmpty() }?.let { updates["handle"] = it.take(40) }
            language?.takeIf { it in NuvioConstants.LANGUAGES }?.let { updates["language"] = it }
            modelTier?.takeIf { it in NuvioConstants.MODEL_TIERS }?.let { updates["modelTier"] = it }
            responseTone?.takeIf { it in NuvioConstants.RESPONSE_TONES }?.let { updates["responseTone"] = it }
            saveHistory?.let { updates["saveHistory"] = it }
            privacyMode?.takeIf { it in NuvioConstants.PRIVACY_MODES }?.let { updates["privacyMode"] = it }

            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Conversations ---

    fun observeConversations(): Flow<List<ChatConversation>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/conversations"
        emitAll(
            conversationsCol(uid)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatConversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleStreamError(error, uid, path) }
        )
    }

    fun observeMessages(conversationId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/conversations/$conversationId/messages"
        emitAll(
            messagesCol(uid, conversationId)
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleStreamError(error, uid, path) }
        )
    }

    suspend fun createConversation(title: String, firstMessagePreview: String): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/conversations"
        return try {
            val uid = requireUserId()
            val ref = conversationsCol(uid).document()
            path = ref.path
            val safeTitle = title.trim().ifBlank { "Nuevo chat" }.take(120)
            val safePreview = firstMessagePreview.trim().take(300)
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to safeTitle,
                    "lastMessagePreview" to safePreview,
                    "pinned" to false,
                    "messageCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun appendMessage(
        conversationId: String,
        role: String,
        text: String,
        modelLabel: String
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/conversations/$conversationId/messages"
        return try {
            val uid = requireUserId()
            val safeText = text.trim().take(32000)
            if (safeText.isEmpty()) return Result.success(Unit)
            val msgRef = messagesCol(uid, conversationId).document()
            val convRef = conversationsCol(uid).document(conversationId)
            path = msgRef.path
            val preview = safeText.replace(Regex("\\s+"), " ").take(280)
            val batch = db.batch()
            batch.set(
                msgRef,
                mapOf(
                    "userId" to uid,
                    "role" to if (role == "model") "model" else "user",
                    "text" to safeText,
                    "modelLabel" to modelLabel.take(40),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                convRef,
                mapOf(
                    "lastMessagePreview" to preview,
                    "messageCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePinConversation(conversationId: String, pinned: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/conversations/$conversationId"
        return try {
            val uid = requireUserId()
            val ref = conversationsCol(uid).document(conversationId)
            path = ref.path
            ref.update(
                mapOf(
                    "pinned" to pinned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteConversation(conversationId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/conversations/$conversationId"
        return try {
            val uid = requireUserId()
            val convRef = conversationsCol(uid).document(conversationId)
            path = convRef.path
            // Clean up messages in chunks of 400 before deleting conversation doc
            val msgs = messagesCol(uid, conversationId).get().await()
            msgs.documents.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            convRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Prompts (Indicaciones) ---

    fun observePrompts(): Flow<List<PromptTemplate>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/prompts"
        emitAll(
            promptsCol(uid)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PromptTemplate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleStreamError(error, uid, path) }
        )
    }

    suspend fun createPrompt(title: String, content: String, category: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/prompts"
        return try {
            val uid = requireUserId()
            val ref = promptsCol(uid).document()
            path = ref.path
            val safeCategory = if (category in NuvioConstants.PROMPT_CATEGORIES) category else "Escritura"
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim().take(80),
                    "content" to content.trim().take(4000),
                    "category" to safeCategory,
                    "usageCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementPromptUsage(promptId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/prompts/$promptId"
        return try {
            val uid = requireUserId()
            val ref = promptsCol(uid).document(promptId)
            path = ref.path
            ref.update(
                mapOf(
                    "usageCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePrompt(promptId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/prompts/$promptId"
        return try {
            val uid = requireUserId()
            val ref = promptsCol(uid).document(promptId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
