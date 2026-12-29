package com.example.data

import android.content.Context
import com.example.R
import com.example.model.MakerProject
import com.example.model.ProjectType
import com.example.model.QuizQuestion
import com.example.model.ShareCodeGenerator
import com.example.model.ShopProduct
import com.example.model.ThemeKey
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ProjectRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth
    private val collection = db.collection("projects")

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Google hisobiga kirmasdan saqlash mumkin emas.")

    private fun DocumentSnapshot.toMakerProject(): MakerProject? {
        val data = data ?: return null
        val questionsRaw = (data["quizQuestions"] as? List<*>) ?: emptyList<Any>()
        val questions = questionsRaw.mapNotNull { entry ->
            val map = entry as? Map<*, *> ?: return@mapNotNull null
            val opts = (map["options"] as? List<*>)?.map { it?.toString().orEmpty() }
                ?.takeIf { it.size >= 2 } ?: listOf("", "")
            QuizQuestion(
                prompt = map["prompt"]?.toString().orEmpty(),
                options = opts.take(4),
                correctIndex = (map["correctIndex"] as? Number)?.toInt() ?: 0,
                explanation = map["explanation"]?.toString().orEmpty()
            )
        }

        val productsRaw = (data["shopProducts"] as? List<*>) ?: emptyList<Any>()
        val products = productsRaw.mapNotNull { entry ->
            val map = entry as? Map<*, *> ?: return@mapNotNull null
            ShopProduct(
                name = map["name"]?.toString().orEmpty(),
                price = (map["price"] as? Number)?.toLong() ?: 0L,
                description = map["description"]?.toString().orEmpty(),
                emoji = map["emoji"]?.toString()?.ifBlank { "📦" } ?: "📦"
            )
        }

        val coverImage = data["coverImageData"]?.toString()?.takeIf { it.isNotBlank() }

        return MakerProject(
            id = id,
            ownerId = data["ownerId"]?.toString().orEmpty(),
            authorName = data["authorName"]?.toString().orEmpty(),
            shareCode = data["shareCode"]?.toString().orEmpty(),
            type = ProjectType.fromRaw(data["type"]?.toString()).name,
            title = data["title"]?.toString().orEmpty(),
            description = data["description"]?.toString().orEmpty(),
            themeKey = ThemeKey.fromRaw(data["themeKey"]?.toString()).name,
            publicVisible = data["publicVisible"] as? Boolean ?: false,
            playCount = (data["playCount"] as? Number)?.toLong() ?: 0L,
            coverEmoji = data["coverEmoji"]?.toString().orEmpty(),
            coverImageData = coverImage,
            quizQuestions = questions,
            quizTimerSeconds = (data["quizTimerSeconds"] as? Number)?.toLong() ?: 20L,
            quizShuffle = data["quizShuffle"] as? Boolean ?: false,
            quizPointsPerCorrect = (data["quizPointsPerCorrect"] as? Number)?.toLong() ?: 10L,
            shopCurrency = data["shopCurrency"]?.toString()?.ifBlank { "so'm" } ?: "so'm",
            shopContact = data["shopContact"]?.toString().orEmpty(),
            shopButtonLabel = data["shopButtonLabel"]?.toString()?.ifBlank { "Buyurtma berish" }
                ?: "Buyurtma berish",
            shopProducts = products,
            createdAt = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    fun observeMyProjects(uid: String): Flow<List<MakerProject>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "projects"
        emitAll(
            collection
                .whereEqualTo("ownerId", uid)
                .snapshots()
                .map { snap ->
                    snap.documents
                        .mapNotNull { it.toMakerProject() }
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePublicProjects(): Flow<List<MakerProject>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "projects"
        emitAll(
            collection
                .whereEqualTo("publicVisible", true)
                .limit(60)
                .snapshots()
                .map { snap ->
                    snap.documents
                        .mapNotNull { it.toMakerProject() }
                        .sortedByDescending { it.playCount }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun findByShareCode(rawCode: String): Result<MakerProject?> {
        val code = ShareCodeGenerator.normalize(rawCode)
        if (!ShareCodeGenerator.isValid(code)) {
            return Result.failure(IllegalArgumentException("Kod 6 ta harf yoki raqamdan iborat bo'lishi kerak."))
        }
        val path = "projects"
        return try {
            val uid = requireUserId()
            // First check public projects matching shareCode (rules aligned)
            val publicSnap = collection
                .whereEqualTo("shareCode", code)
                .whereEqualTo("publicVisible", true)
                .limit(1)
                .get()
                .await()
            val publicMatch = publicSnap.documents.firstOrNull()?.toMakerProject()
            if (publicMatch != null) return Result.success(publicMatch)

            // Fallback: check owner's own private draft with same code
            val ownSnap = collection
                .whereEqualTo("shareCode", code)
                .whereEqualTo("ownerId", uid)
                .limit(1)
                .get()
                .await()
            Result.success(ownSnap.documents.firstOrNull()?.toMakerProject())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun saveProject(project: MakerProject): Result<MakerProject> {
        var docPath = "projects"
        return try {
            val uid = requireUserId()
            val cleanTitle = project.title.trim()
            require(cleanTitle.isNotEmpty()) { "Loyiha nomini kiriting." }

            val validCode = if (ShareCodeGenerator.isValid(project.shareCode)) {
                project.shareCode
            } else {
                ShareCodeGenerator.generate()
            }

            val cleanQuestions = project.quizQuestions
                .filter { it.prompt.isNotBlank() && it.options.count { opt -> opt.isNotBlank() } >= 2 }
                .take(30)
                .map { q ->
                    val nonEmptyOptions = q.options.filter { it.isNotBlank() }.take(4)
                    q.copy(
                        options = nonEmptyOptions,
                        correctIndex = q.correctIndex.coerceIn(0, (nonEmptyOptions.size - 1).coerceAtLeast(0))
                    ).toFirestoreMap()
                }

            val cleanProducts = project.shopProducts
                .filter { it.name.isNotBlank() }
                .take(40)
                .map { it.toFirestoreMap() }

            val sanitizedCover = project.coverImageData
                ?.takeIf { it.isNotBlank() && it.length <= 250000 }

            val isExisting = project.id.isNotBlank() && project.ownerId == uid
            val docRef = if (isExisting) {
                collection.document(project.id)
            } else {
                collection.document()
            }
            docPath = docRef.path

            val authorName = project.authorName.trim().ifBlank {
                auth.currentUser?.displayName?.trim().orEmpty().ifBlank { "Ijodkor" }
            }.take(60)

            val commonFields = mutableMapOf<String, Any?>(
                "authorName" to authorName,
                "shareCode" to validCode,
                "type" to ProjectType.fromRaw(project.type).name,
                "title" to cleanTitle.take(80),
                "description" to project.description.trim().take(300),
                "themeKey" to ThemeKey.fromRaw(project.themeKey).name,
                "publicVisible" to project.publicVisible,
                "coverEmoji" to project.coverEmoji.trim().take(16).ifEmpty { "🎯" },
                "coverImageData" to sanitizedCover,
                "quizQuestions" to cleanQuestions,
                "quizTimerSeconds" to project.quizTimerSeconds.coerceIn(0L, 180L),
                "quizShuffle" to project.quizShuffle,
                "quizPointsPerCorrect" to project.quizPointsPerCorrect.coerceIn(1L, 1000L),
                "shopCurrency" to project.shopCurrency.trim().take(16).ifEmpty { "so'm" },
                "shopContact" to project.shopContact.trim().take(80),
                "shopButtonLabel" to project.shopButtonLabel.trim().take(40)
                    .ifEmpty { "Buyurtma berish" },
                "shopProducts" to cleanProducts,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (isExisting) {
                // Partial update: preserves ownerId, createdAt, and playCount
                val updatePayload = mutableMapOf<String, Any>()
                commonFields.forEach { (k, v) ->
                    if (v != null) {
                        updatePayload[k] = v
                    } else if (k == "coverImageData") {
                        updatePayload[k] = FieldValue.delete()
                    }
                }
                docRef.update(updatePayload).await()
            } else {
                // Create: never include "id"; initialize playCount = 0L and createdAt
                val createPayload = commonFields
                    .filterValues { it != null }
                    .mapValues { it.value as Any }
                    .toMutableMap()
                createPayload["ownerId"] = uid
                createPayload["playCount"] = 0L
                createPayload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(createPayload).await()
            }

            Result.success(
                project.copy(
                    id = docRef.id,
                    ownerId = uid,
                    authorName = authorName,
                    shareCode = validCode,
                    coverImageData = sanitizedCover
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (project.id.isNotBlank()) OperationType.UPDATE else OperationType.CREATE,
                docPath
            )
            Result.failure(e)
        }
    }

    suspend fun incrementPlayCount(project: MakerProject): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        // Skip self-plays and private drafts per security rules
        if (!project.publicVisible || project.id.isBlank() || project.ownerId == uid) {
            return Result.success(Unit)
        }
        val path = "projects/${project.id}"
        return try {
            collection.document(project.id)
                .update("playCount", FieldValue.increment(1L))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProject(projectId: String): Result<Unit> {
        val path = "projects/$projectId"
        return try {
            requireUserId()
            require(projectId.isNotBlank())
            collection.document(projectId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
