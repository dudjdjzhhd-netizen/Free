package com.example.data

import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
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

private val VALID_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]+$")

class FaruRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "Active account changed; refusing cross-user operation." }
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun chatsCol(uid: String) = userDoc(uid).collection("chats")
    private fun messagesCol(uid: String, chatId: String) = chatsCol(uid).document(chatId).collection("messages")
    private fun memoriesCol(uid: String) = userDoc(uid).collection("memories")
    private fun docsCol(uid: String) = userDoc(uid).collection("documents")
    private fun giftCodesCol() = db.collection("giftCodes")

    // --- Profile ---

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        userId: String,
        displayName: String,
        email: String?,
        photoUrl: String?,
        preferredLanguage: String = "English"
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid)
            val existing = docRef.get().await()
            val safeName = displayName.trim().ifBlank { "Friend" }.take(80)
            val safeEmail = email?.trim()?.take(120)
            val safePhoto = photoUrl?.trim()?.take(500)
            val safeLang = preferredLanguage.trim().ifBlank { "English" }.take(40)

            if (!existing.exists()) {
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", safeName)
                    if (!safeEmail.isNullOrBlank()) put("email", safeEmail)
                    if (!safePhoto.isNullOrBlank()) put("photoUrl", safePhoto)
                    put("preferredLanguage", safeLang)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            } else {
                val updates = buildMap<String, Any> {
                    if (existing.getString("displayName").isNullOrBlank()) put("displayName", safeName)
                    if (!safeEmail.isNullOrBlank()) put("email", safeEmail)
                    if (!safePhoto.isNullOrBlank()) put("photoUrl", safePhoto)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                if (updates.size > 1) {
                    docRef.update(updates).await()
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

    suspend fun updateProfile(
        userId: String,
        displayName: String,
        preferredLanguage: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val safeName = displayName.trim().take(80)
            require(safeName.isNotEmpty()) { "Display name cannot be empty." }
            val safeLang = preferredLanguage.trim().ifBlank { "English" }.take(40)
            userDoc(uid).update(
                mapOf(
                    "displayName" to safeName,
                    "preferredLanguage" to safeLang,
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

    suspend fun updateChatPersonality(
        userId: String,
        personality: ChatPersonality,
        customPrompt: String? = null
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val updates = buildMap<String, Any> {
                put("selectedPersonality", personality.id)
                if (customPrompt != null) {
                    put("customPersonalityPrompt", customPrompt.trim().take(500))
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            userDoc(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateVoiceEnabled(
        userId: String,
        enabled: Boolean
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).update(
                mapOf(
                    "voiceEnabled" to enabled,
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

    // --- Chats ---

    fun observeChats(userId: String): Flow<List<ChatThread>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/chats"
        emitAll(
            chatsCol(uid)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createChat(userId: String, title: String = "New Conversation"): Result<String> {
        val path = "users/$userId/chats"
        return try {
            val uid = requireUserId(userId)
            val safeTitle = title.trim().ifBlank { "New Conversation" }.take(120)
            val docRef = chatsCol(uid).document()
            docRef.set(
                mapOf(
                    "title" to safeTitle,
                    "lastMessagePreview" to "Start chatting with FARU AI",
                    "messageCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun renameChat(userId: String, chatId: String, newTitle: String): Result<Unit> {
        val path = "users/$userId/chats/$chatId"
        return try {
            val uid = requireUserId(userId)
            require(VALID_ID_REGEX.matches(chatId)) { "Invalid chat ID." }
            val safeTitle = newTitle.trim().take(120)
            require(safeTitle.isNotEmpty()) { "Chat title cannot be empty." }
            chatsCol(uid).document(chatId).update(
                mapOf(
                    "title" to safeTitle,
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

    suspend fun deleteChat(userId: String, chatId: String): Result<Unit> {
        val path = "users/$userId/chats/$chatId"
        return try {
            val uid = requireUserId(userId)
            require(VALID_ID_REGEX.matches(chatId)) { "Invalid chat ID." }
            // Delete messages first to keep subcollections clean
            val msgs = messagesCol(uid, chatId).get().await()
            val batch = db.batch()
            for (doc in msgs.documents) {
                batch.delete(doc.reference)
            }
            batch.delete(chatsCol(uid).document(chatId))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun clearChatMessages(userId: String, chatId: String): Result<Unit> {
        val path = "users/$userId/chats/$chatId"
        return try {
            val uid = requireUserId(userId)
            require(VALID_ID_REGEX.matches(chatId)) { "Invalid chat ID." }
            val msgs = messagesCol(uid, chatId).get().await()
            val chunks = msgs.documents.chunked(400)
            for (chunk in chunks) {
                val batch = db.batch()
                for (doc in chunk) {
                    batch.delete(doc.reference)
                }
                batch.commit().await()
            }
            chatsCol(uid).document(chatId).update(
                mapOf(
                    "lastMessagePreview" to "Conversation cleared",
                    "messageCount" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Messages ---

    fun observeMessages(userId: String, chatId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId(userId)
        if (!VALID_ID_REGEX.matches(chatId)) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/chats/$chatId/messages"
        emitAll(
            messagesCol(uid, chatId)
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addMessage(
        userId: String,
        chatId: String,
        role: String,
        content: String,
        attachmentLabel: String? = null,
        attachmentKind: AttachmentKind = AttachmentKind.NONE,
        updateChatTitleIfFirst: Boolean = false
    ): Result<String> {
        val path = "users/$userId/chats/$chatId/messages"
        return try {
            val uid = requireUserId(userId)
            require(VALID_ID_REGEX.matches(chatId)) { "Invalid chat ID." }
            val safeRole = if (role == "assistant") "assistant" else "user"
            val safeContent = content.trim().take(20000)
            val safeLabel = attachmentLabel?.trim()?.take(200)?.takeIf { it.isNotEmpty() }

            val msgRef = messagesCol(uid, chatId).document()
            val payload = mapOf(
                "role" to safeRole,
                "content" to safeContent,
                "attachmentLabel" to safeLabel,
                "attachmentKind" to attachmentKind.raw,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val chatRef = chatsCol(uid).document(chatId)
            val chatSnap = chatRef.get().await()
            val currentCount = chatSnap.getLong("messageCount") ?: 0L
            val currentTitle = chatSnap.getString("title").orEmpty()

            val chatUpdates = buildMap<String, Any> {
                put("lastMessagePreview", safeContent.replace("\n", " ").ifBlank { safeLabel ?: "Attachment" }.take(240))
                put("messageCount", (currentCount + 1L).coerceAtMost(100000L))
                put("updatedAt", FieldValue.serverTimestamp())
                if (updateChatTitleIfFirst && (currentTitle == "New Conversation" || currentCount == 0L) && safeContent.isNotBlank()) {
                    put("title", safeContent.replace("\n", " ").take(42))
                }
            }

            val batch = db.batch()
            batch.set(msgRef, payload)
            batch.update(chatRef, chatUpdates)
            batch.commit().await()
            Result.success(msgRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMessage(userId: String, chatId: String, messageId: String): Result<Unit> {
        val path = "users/$userId/chats/$chatId/messages/$messageId"
        return try {
            val uid = requireUserId(userId)
            require(VALID_ID_REGEX.matches(chatId) && VALID_ID_REGEX.matches(messageId))
            messagesCol(uid, chatId).document(messageId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Personal Memories ---

    fun observeMemories(userId: String): Flow<List<PersonalMemory>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/memories"
        emitAll(
            memoriesCol(uid)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PersonalMemory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addMemory(
        userId: String,
        title: String,
        content: String,
        category: MemoryCategory
    ): Result<String> {
        val path = "users/$userId/memories"
        return try {
            val uid = requireUserId(userId)
            val safeTitle = title.trim().take(80)
            val safeContent = content.trim().take(500)
            require(safeTitle.isNotEmpty() && safeContent.isNotEmpty()) { "Title and memory details are required." }
            val ref = memoriesCol(uid).document()
            ref.set(
                mapOf(
                    "title" to safeTitle,
                    "content" to safeContent,
                    "category" to category.label,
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

    suspend fun deleteMemory(userId: String, memoryId: String): Result<Unit> {
        val path = "users/$userId/memories/$memoryId"
        return try {
            val uid = requireUserId(userId)
            require(VALID_ID_REGEX.matches(memoryId)) { "Invalid memory ID." }
            memoriesCol(uid).document(memoryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Uploaded Document Records ---

    fun observeDocuments(userId: String): Flow<List<UploadedDocumentRecord>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/documents"
        emitAll(
            docsCol(uid)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(UploadedDocumentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveDocumentRecord(
        userId: String,
        fileName: String,
        fileType: String,
        extractedText: String,
        summary: String? = null
    ): Result<String> {
        val path = "users/$userId/documents"
        return try {
            val uid = requireUserId(userId)
            val safeName = fileName.trim().ifBlank { "Document" }.take(200)
            val safeType = if (fileType.equals("PDF", ignoreCase = true)) "PDF" else "TXT"
            val safeText = extractedText.take(50000)
            val safeSummary = summary?.take(8000)?.takeIf { it.isNotBlank() }

            val ref = docsCol(uid).document()
            val payload = mapOf(
                "fileName" to safeName,
                "fileType" to safeType,
                "extractedText" to safeText,
                "summary" to safeSummary,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDocumentSummary(userId: String, documentId: String, summary: String): Result<Unit> {
        val path = "users/$userId/documents/$documentId"
        return try {
            val uid = requireUserId(userId)
            require(VALID_ID_REGEX.matches(documentId)) { "Invalid document ID." }
            docsCol(uid).document(documentId).update(
                mapOf(
                    "summary" to summary.take(8000),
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

    suspend fun deleteDocumentRecord(userId: String, documentId: String): Result<Unit> {
        val path = "users/$userId/documents/$documentId"
        return try {
            val uid = requireUserId(userId)
            require(VALID_ID_REGEX.matches(documentId)) { "Invalid document ID." }
            docsCol(uid).document(documentId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Gift ID System ---

    fun observeCreatedGiftCodes(userId: String): Flow<List<GiftCode>> = flow {
        val uid = requireUserId(userId)
        val path = "giftCodes"
        emitAll(
            giftCodesCol()
                .whereEqualTo("creatorUid", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(GiftCode::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeGiftCode(userId: String, giftId: String): Flow<GiftCode?> = flow {
        val uid = requireUserId(userId)
        val normalized = GiftIdUtils.normalize(giftId)
        if (!GiftIdUtils.isValid(normalized)) {
            emit(null)
            return@flow
        }
        val path = "giftCodes/$normalized"
        emitAll(
            giftCodesCol().document(normalized).snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(GiftCode::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    emit(null)
                }
        )
    }

    suspend fun createGiftCode(
        userId: String,
        creatorName: String,
        recipientName: String,
        welcomeMessage: String
    ): Result<GiftCode> {
        var attemptPath = "giftCodes"
        return try {
            val uid = requireUserId(userId)
            val safeCreator = creatorName.trim().ifBlank { "Friend" }.take(80)
            val safeRecipient = recipientName.trim().take(80).takeIf { it.isNotEmpty() }
            val safeMessage = welcomeMessage.trim().take(300).takeIf { it.isNotEmpty() }

            // Retry rare code collision safely
            var chosenId = GiftIdUtils.generate()
            for (attempt in 0 until 4) {
                attemptPath = "giftCodes/$chosenId"
                val existing = giftCodesCol().document(chosenId).get().await()
                if (!existing.exists()) break
                chosenId = GiftIdUtils.generate()
            }

            val payload = mapOf(
                "creatorUid" to uid,
                "creatorName" to safeCreator,
                "recipientName" to safeRecipient,
                "welcomeMessage" to safeMessage,
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            giftCodesCol().document(chosenId).set(payload).await()
            Result.success(
                GiftCode(
                    id = chosenId,
                    creatorUid = uid,
                    creatorName = safeCreator,
                    recipientName = safeRecipient.orEmpty(),
                    welcomeMessage = safeMessage.orEmpty(),
                    active = true
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, attemptPath)
            Result.failure(e)
        }
    }

    suspend fun setGiftCodeActive(userId: String, giftId: String, active: Boolean): Result<Unit> {
        val normalized = GiftIdUtils.normalize(giftId)
        val path = "giftCodes/$normalized"
        return try {
            requireUserId(userId)
            require(GiftIdUtils.isValid(normalized)) { "Invalid Guest ID format." }
            giftCodesCol().document(normalized).update(
                mapOf(
                    "active" to active,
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

    suspend fun deleteGiftCode(userId: String, giftId: String): Result<Unit> {
        val normalized = GiftIdUtils.normalize(giftId)
        val path = "giftCodes/$normalized"
        return try {
            requireUserId(userId)
            require(GiftIdUtils.isValid(normalized)) { "Invalid Guest ID format." }
            giftCodesCol().document(normalized).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun redeemGiftCode(
        userId: String,
        redeemerName: String,
        rawGiftId: String
    ): Result<GiftCode> {
        val normalized = GiftIdUtils.normalize(rawGiftId)
        if (!GiftIdUtils.isValid(normalized)) {
            return Result.failure(IllegalArgumentException("Enter a valid Guest ID like FARU-ABCD-2345."))
        }
        val path = "giftCodes/$normalized"
        return try {
            val uid = requireUserId(userId)
            val safeName = redeemerName.trim().ifBlank { "Friend" }.take(80)
            val giftRef = giftCodesCol().document(normalized)
            val profileRef = userDoc(uid)

            val redeemed = db.runTransaction { tx ->
                val snap = tx.get(giftRef)
                val profileSnap = tx.get(profileRef)

                if (!snap.exists()) {
                    throw IllegalStateException("Guest ID $normalized was not found.")
                }
                val isActive = snap.getBoolean("active") ?: false
                if (!isActive) {
                    throw IllegalStateException("This Guest ID has been revoked by its sender.")
                }
                val existingRedeemer = snap.getString("redeemedByUid").orEmpty()
                if (existingRedeemer.isNotEmpty() && existingRedeemer != uid) {
                    throw IllegalStateException("This Guest ID has already been claimed by another account.")
                }
                if (existingRedeemer.isEmpty()) {
                    tx.update(
                        giftRef,
                        mapOf(
                            "redeemedByUid" to uid,
                            "redeemedByName" to safeName,
                            "redeemedAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                if (profileSnap.exists()) {
                    tx.update(
                        profileRef,
                        mapOf(
                            "activeGiftId" to normalized,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        profileRef,
                        mapOf(
                            "userId" to uid,
                            "displayName" to safeName,
                            "preferredLanguage" to "English",
                            "activeGiftId" to normalized,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                GiftCode(
                    id = normalized,
                    creatorUid = snap.getString("creatorUid").orEmpty(),
                    creatorName = snap.getString("creatorName").orEmpty(),
                    recipientName = snap.getString("recipientName").orEmpty(),
                    welcomeMessage = snap.getString("welcomeMessage").orEmpty(),
                    active = true,
                    redeemedByUid = uid,
                    redeemedByName = safeName
                )
            }.await()

            Result.success(redeemed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e is FirebaseFirestoreException) {
                handleFirestoreError(e, OperationType.WRITE, path)
            }
            Result.failure(e)
        }
    }
}
