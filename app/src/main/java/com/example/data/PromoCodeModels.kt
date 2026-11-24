package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.security.SecureRandom
import java.util.Date
import java.util.Locale

@Keep
@IgnoreExtraProperties
data class PromoCode(
    @DocumentId val id: String = "",
    val code: String = "",
    val titleAr: String = "",
    val titleEn: String = "",
    val active: Boolean = true,
    val coins: Long = 0L,
    val keys: Long = 0L,
    val mysteryBoxes: Long = 0L,
    val goldenBoxes: Long = 0L,
    val diamondBoxes: Long = 0L,
    val hoverboards: Long = 0L,
    val scoreBoosters: Long = 0L,
    val headstarts: Long = 0L,
    val maxUses: Long = 0L,
    val expiresAt: Timestamp? = null,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val effectiveCode: String
        get() = code.ifBlank { id }

    fun isExpired(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val expiry = expiresAt ?: return false
        return expiry.toDate().time <= nowMillis
    }

    fun hasAnyReward(): Boolean =
        coins > 0L ||
            keys > 0L ||
            mysteryBoxes > 0L ||
            goldenBoxes > 0L ||
            diamondBoxes > 0L ||
            hoverboards > 0L ||
            scoreBoosters > 0L ||
            headstarts > 0L
}

data class PromoCodeDraft(
    val code: String = "",
    val titleAr: String = "",
    val titleEn: String = "",
    val active: Boolean = true,
    val coins: Long = 0L,
    val keys: Long = 0L,
    val mysteryBoxes: Long = 0L,
    val goldenBoxes: Long = 0L,
    val diamondBoxes: Long = 0L,
    val hoverboards: Long = 0L,
    val scoreBoosters: Long = 0L,
    val headstarts: Long = 0L,
    val maxUses: Long = 0L,
    val expiresAtMillis: Long? = null,
) {
    fun toTimestampOrNull(): Timestamp? =
        expiresAtMillis?.let { Timestamp(Date(it)) }

    companion object {
        fun fromPromoCode(promo: PromoCode): PromoCodeDraft = PromoCodeDraft(
            code = promo.effectiveCode,
            titleAr = promo.titleAr,
            titleEn = promo.titleEn,
            active = promo.active,
            coins = promo.coins,
            keys = promo.keys,
            mysteryBoxes = promo.mysteryBoxes,
            goldenBoxes = promo.goldenBoxes,
            diamondBoxes = promo.diamondBoxes,
            hoverboards = promo.hoverboards,
            scoreBoosters = promo.scoreBoosters,
            headstarts = promo.headstarts,
            maxUses = promo.maxUses,
            expiresAtMillis = promo.expiresAt?.toDate()?.time,
        )
    }
}

@Keep
data class RedemptionRecord(
    val id: String = "",
    val playerUid: String = "",
    val playerName: String = "",
    val playerEmail: String = "",
    val redeemedAt: Timestamp? = null,
) {
    companion object {
        fun fromSnapshot(doc: DocumentSnapshot): RedemptionRecord {
            val data = doc.data ?: emptyMap()
            val candidateName = listOf(
                data["playerName"],
                data["displayName"],
                data["username"],
                data["userName"],
                data["name"],
                data["nickname"],
            ).firstNotNullOfOrNull { (it as? String)?.trim()?.takeIf(String::isNotEmpty) }

            val candidateUid = listOf(
                data["uid"],
                data["userId"],
                data["playerId"],
            ).firstNotNullOfOrNull { (it as? String)?.trim()?.takeIf(String::isNotEmpty) }
                ?: doc.id

            val candidateEmail = (data["email"] as? String)?.trim().orEmpty()

            val timestamp = listOf("redeemedAt", "createdAt", "timestamp", "claimedAt")
                .firstNotNullOfOrNull { field ->
                    doc.getTimestamp(field, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }

            return RedemptionRecord(
                id = doc.id,
                playerUid = candidateUid,
                playerName = candidateName ?: candidateEmail.substringBefore("@").ifBlank { "" },
                playerEmail = candidateEmail,
                redeemedAt = timestamp,
            )
        }
    }
}

object PromoCodeValidator {
    private val CODE_REGEX = Regex("^[A-Z0-9_-]{3,24}$")
    const val MAX_TITLE_LENGTH = 120
    const val MAX_NUMERIC_VALUE = 100_000_000L

    private val RANDOM_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val RANDOM_PREFIXES = listOf("BLITZ", "METRO", "VIP", "GOLD", "GIFT", "TURBO", "STAR")
    private val secureRandom = SecureRandom()

    fun normalizeCode(raw: String): String =
        raw.replace(Regex("\\s+"), "")
            .uppercase(Locale.ROOT)
            .filter { it in 'A'..'Z' || it in '0'..'9' || it == '_' || it == '-' }
            .take(24)

    fun isValidCode(code: String): Boolean = CODE_REGEX.matches(code)

    fun generateRandomCode(): String {
        val prefix = RANDOM_PREFIXES[secureRandom.nextInt(RANDOM_PREFIXES.size)]
        val suffix = buildString {
            repeat(6) {
                append(RANDOM_ALPHABET[secureRandom.nextInt(RANDOM_ALPHABET.length)])
            }
        }
        return "$prefix$suffix".take(24)
    }

    fun validateDraft(draft: PromoCodeDraft): String? {
        val code = draft.code.trim()
        if (!isValidCode(code)) {
            return "يجب أن يكون الكود بين 3 و 24 حرفاً إنجليزياً كبيراً أو أرقاماً بدون مسافات."
        }
        val titleAr = draft.titleAr.trim()
        if (titleAr.isEmpty() || titleAr.length > MAX_TITLE_LENGTH) {
            return "يرجى إدخال العنوان بالعربية (حتى 120 حرفاً)."
        }
        val titleEn = draft.titleEn.trim()
        if (titleEn.isEmpty() || titleEn.length > MAX_TITLE_LENGTH) {
            return "يرجى إدخال العنوان بالإنجليزية (حتى 120 حرفاً)."
        }
        val numericFields = listOf(
            draft.coins,
            draft.keys,
            draft.mysteryBoxes,
            draft.goldenBoxes,
            draft.diamondBoxes,
            draft.hoverboards,
            draft.scoreBoosters,
            draft.headstarts,
            draft.maxUses,
        )
        if (numericFields.any { it < 0L || it > MAX_NUMERIC_VALUE }) {
            return "يجب أن تكون جميع القيم الرقمية أعداداً موجبة ضمن الحد المسموح."
        }
        return null
    }
}
