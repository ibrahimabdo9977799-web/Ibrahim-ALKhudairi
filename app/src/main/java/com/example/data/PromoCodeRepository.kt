package com.example.data

import android.content.Context
import com.example.R
import com.example.auth.isAuthorizedAdmin
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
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

class PromoCodeRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireAdminUid(): String {
        val user = auth.currentUser
            ?: throw IllegalStateException("يجب تسجيل الدخول بحساب Google قبل الوصول إلى قاعدة البيانات.")
        if (!isAuthorizedAdmin(user)) {
            throw SecurityException("هذا الحساب غير مصرح له بإدارة أكواد مترو بليتز.")
        }
        return user.uid
    }

    fun observePromoCodes(): Flow<List<PromoCode>> = flow {
        val uid = requireAdminUid()
        emitAll(
            db.collection(COLLECTION_PROMO_CODES)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PromoCode::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending {
                        it.createdAt ?: it.updatedAt ?: Timestamp(0, 0)
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(
                            exceptionToLog,
                            OperationType.LIST,
                            COLLECTION_PROMO_CODES
                        )
                    }
                    throw error
                }
        )
    }

    fun observeRedemptions(codeId: String): Flow<List<RedemptionRecord>> = flow {
        val uid = requireAdminUid()
        require(PromoCodeValidator.isValidCode(codeId)) { "معرّف الكود غير صالح." }
        val path = "$COLLECTION_PROMO_CODES/$codeId/$SUBCOLLECTION_REDEMPTIONS"
        emitAll(
            db.collection(COLLECTION_PROMO_CODES)
                .document(codeId)
                .collection(SUBCOLLECTION_REDEMPTIONS)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents
                        .map { RedemptionRecord.fromSnapshot(it) }
                        .sortedByDescending { it.redeemedAt ?: Timestamp(0, 0) }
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

    fun observeRedemptionCount(codeId: String): Flow<Int> = flow {
        val uid = requireAdminUid()
        if (!PromoCodeValidator.isValidCode(codeId)) {
            emit(0)
            return@flow
        }
        val path = "$COLLECTION_PROMO_CODES/$codeId/$SUBCOLLECTION_REDEMPTIONS"
        emitAll(
            db.collection(COLLECTION_PROMO_CODES)
                .document(codeId)
                .collection(SUBCOLLECTION_REDEMPTIONS)
                .snapshots()
                .map { it.size() }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    emit(0)
                }
        )
    }

    suspend fun createPromoCode(draft: PromoCodeDraft): Result<Unit> {
        val normalizedCode = PromoCodeValidator.normalizeCode(draft.code)
        val cleanDraft = draft.copy(code = normalizedCode)
        val validationError = PromoCodeValidator.validateDraft(cleanDraft)
        if (validationError != null) {
            return Result.failure(IllegalArgumentException(validationError))
        }

        val docPath = "$COLLECTION_PROMO_CODES/$normalizedCode"
        return try {
            val uid = requireAdminUid()
            val docRef = db.collection(COLLECTION_PROMO_CODES).document(normalizedCode)
            val existingSnapshot = docRef.get().await()
            if (existingSnapshot.exists()) {
                return Result.failure(
                    IllegalStateException("الكود «$normalizedCode» موجود مسبقاً. اختر كوداً آخر.")
                )
            }

            val rawPayload: Map<String, Any?> = mapOf(
                "code" to normalizedCode,
                "titleAr" to cleanDraft.titleAr.trim(),
                "titleEn" to cleanDraft.titleEn.trim(),
                "active" to cleanDraft.active,
                "coins" to cleanDraft.coins,
                "keys" to cleanDraft.keys,
                "mysteryBoxes" to cleanDraft.mysteryBoxes,
                "goldenBoxes" to cleanDraft.goldenBoxes,
                "diamondBoxes" to cleanDraft.diamondBoxes,
                "hoverboards" to cleanDraft.hoverboards,
                "scoreBoosters" to cleanDraft.scoreBoosters,
                "headstarts" to cleanDraft.headstarts,
                "maxUses" to cleanDraft.maxUses,
                "expiresAt" to cleanDraft.toTimestampOrNull(),
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            @Suppress("UNCHECKED_CAST")
            val payload = rawPayload.filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePromoCode(codeId: String, draft: PromoCodeDraft): Result<Unit> {
        val cleanDraft = draft.copy(code = codeId)
        val validationError = PromoCodeValidator.validateDraft(cleanDraft)
        if (validationError != null) {
            return Result.failure(IllegalArgumentException(validationError))
        }

        val docPath = "$COLLECTION_PROMO_CODES/$codeId"
        return try {
            requireAdminUid()
            val docRef = db.collection(COLLECTION_PROMO_CODES).document(codeId)
            val expiresAtValue: Any = cleanDraft.toTimestampOrNull() ?: FieldValue.delete()

            val updates: Map<String, Any> = mapOf(
                "titleAr" to cleanDraft.titleAr.trim(),
                "titleEn" to cleanDraft.titleEn.trim(),
                "active" to cleanDraft.active,
                "coins" to cleanDraft.coins,
                "keys" to cleanDraft.keys,
                "mysteryBoxes" to cleanDraft.mysteryBoxes,
                "goldenBoxes" to cleanDraft.goldenBoxes,
                "diamondBoxes" to cleanDraft.diamondBoxes,
                "hoverboards" to cleanDraft.hoverboards,
                "scoreBoosters" to cleanDraft.scoreBoosters,
                "headstarts" to cleanDraft.headstarts,
                "maxUses" to cleanDraft.maxUses,
                "expiresAt" to expiresAtValue,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun togglePromoCodeActive(codeId: String, active: Boolean): Result<Unit> {
        val docPath = "$COLLECTION_PROMO_CODES/$codeId"
        return try {
            requireAdminUid()
            require(PromoCodeValidator.isValidCode(codeId)) { "معرّف الكود غير صالح." }
            db.collection(COLLECTION_PROMO_CODES)
                .document(codeId)
                .update(
                    mapOf(
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePromoCode(codeId: String): Result<Unit> {
        val docPath = "$COLLECTION_PROMO_CODES/$codeId"
        return try {
            requireAdminUid()
            require(PromoCodeValidator.isValidCode(codeId)) { "معرّف الكود غير صالح." }
            db.collection(COLLECTION_PROMO_CODES)
                .document(codeId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    companion object {
        const val COLLECTION_PROMO_CODES = "promo_codes"
        const val SUBCOLLECTION_REDEMPTIONS = "redemptions"
    }
}
