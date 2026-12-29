package com.example.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.random.Random

enum class ProjectType(val labelUz: String) {
    QUIZ("Viktorina"),
    SHOP("Mini do'kon");

    companion object {
        fun fromRaw(raw: String?): ProjectType =
            entries.firstOrNull { it.name == raw } ?: QUIZ
    }
}

enum class ThemeKey(
    val labelUz: String,
    val primaryHex: String,
    val softHex: String,
    val primary: Color,
    val soft: Color
) {
    COBALT("Kobalt", "#2563EB", "#DBEAFE", Color(0xFF2563EB), Color(0xFFDBEAFE)),
    EMERALD("Zumrad", "#0D9488", "#CCFBF1", Color(0xFF0D9488), Color(0xFFCCFBF1)),
    AMBER("Kehribar", "#D97706", "#FEF3C7", Color(0xFFD97706), Color(0xFFFEF3C7)),
    ROSE("Atirgul", "#E11D48", "#FFE4E6", Color(0xFFE11D48), Color(0xFFFFE4E6)),
    SLATE("Grafit", "#334155", "#E2E8F0", Color(0xFF334155), Color(0xFFE2E8F0)),
    VIOLET("Binafsha", "#7C3AED", "#EDE9FE", Color(0xFF7C3AED), Color(0xFFEDE9FE));

    companion object {
        fun fromRaw(raw: String?): ThemeKey =
            entries.firstOrNull { it.name == raw } ?: COBALT
    }
}

@Keep
@IgnoreExtraProperties
data class QuizQuestion(
    val prompt: String = "",
    val options: List<String> = listOf("", ""),
    val correctIndex: Int = 0,
    val explanation: String = ""
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "prompt" to prompt.trim().take(240),
        "options" to options.map { it.trim().take(120) }.take(4),
        "correctIndex" to correctIndex.coerceIn(0, (options.size - 1).coerceAtLeast(0)),
        "explanation" to explanation.trim().take(240)
    )
}

@Keep
@IgnoreExtraProperties
data class ShopProduct(
    val name: String = "",
    val price: Long = 0L,
    val description: String = "",
    val emoji: String = "📦"
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "name" to name.trim().take(100),
        "price" to price.coerceAtLeast(0L),
        "description" to description.trim().take(240),
        "emoji" to emoji.trim().take(16).ifEmpty { "📦" }
    )
}

@Keep
@IgnoreExtraProperties
data class MakerProject(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val authorName: String = "",
    val shareCode: String = "",
    val type: String = ProjectType.QUIZ.name,
    val title: String = "",
    val description: String = "",
    val themeKey: String = ThemeKey.COBALT.name,
    val publicVisible: Boolean = true,
    val playCount: Long = 0L,
    val coverEmoji: String = "🎯",
    val coverImageData: String? = null,
    val quizQuestions: List<QuizQuestion> = emptyList(),
    val quizTimerSeconds: Long = 20L,
    val quizShuffle: Boolean = false,
    val quizPointsPerCorrect: Long = 10L,
    val shopCurrency: String = "so'm",
    val shopContact: String = "",
    val shopButtonLabel: String = "Buyurtma berish",
    val shopProducts: List<ShopProduct> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val projectType: ProjectType
        get() = ProjectType.fromRaw(type)

    val theme: ThemeKey
        get() = ThemeKey.fromRaw(themeKey)
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

object ShareCodeGenerator {
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    fun generate(): String = buildString(6) {
        repeat(6) {
            append(ALPHABET[Random.nextInt(ALPHABET.length)])
        }
    }

    fun normalize(raw: String): String =
        raw.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(6)

    fun isValid(code: String): Boolean =
        code.length == 6 && code.all { it in 'A'..'Z' || it in '0'..'9' }
}

object StarterTemplates {
    val QUIZ_EMOJIS = listOf("🎯", "🧠", "⚡", "🌍", "🚀", "📚", "🏆", "💡")
    val SHOP_EMOJIS = listOf("🛍️", "👕", "📚", "🎧", "🍰", "🎮", "🎁", "⚡")
    val PRODUCT_EMOJIS = listOf("🎧", "📘", "👕", "🎒", "🍪", "🎮", "⌚", "🎨", "💡", "📦")
    val CURRENCIES = listOf("so'm", "$", "tanga")

    fun createQuiz(ownerId: String, authorName: String): MakerProject = MakerProject(
        ownerId = ownerId,
        authorName = authorName.ifBlank { "Ijodkor" }.take(60),
        shareCode = ShareCodeGenerator.generate(),
        type = ProjectType.QUIZ.name,
        title = "Qiziqarli Viktorina",
        description = "Do'stlaringiz bilimini sinash uchun tezkor savol-javob o'yini.",
        themeKey = ThemeKey.COBALT.name,
        publicVisible = true,
        playCount = 0L,
        coverEmoji = "🎯",
        quizQuestions = listOf(
            QuizQuestion(
                prompt = "O'zbekiston poytaxti qaysi shahar?",
                options = listOf("Samarqand", "Toshkent", "Buxoro", "Xiva"),
                correctIndex = 1,
                explanation = "Toshkent — O'zbekistonning poytaxti va eng yirik shahri."
            ),
            QuizQuestion(
                prompt = "Quyosh sistemasidagi eng katta sayyora qaysi?",
                options = listOf("Mars", "Yer", "Yupiter", "Venera"),
                correctIndex = 2,
                explanation = "Yupiter — Quyosh sistemasidagi eng katta gaz giganti."
            ),
            QuizQuestion(
                prompt = "Bir kunda necha daqiqa bor?",
                options = listOf("1440", "1240", "1000", "2400"),
                correctIndex = 0,
                explanation = "24 × 60 = 1440 daqiqa."
            )
        ),
        quizTimerSeconds = 20L,
        quizShuffle = false,
        quizPointsPerCorrect = 10L
    )

    fun createShop(ownerId: String, authorName: String): MakerProject = MakerProject(
        ownerId = ownerId,
        authorName = authorName.ifBlank { "Ijodkor" }.take(60),
        shareCode = ShareCodeGenerator.generate(),
        type = ProjectType.SHOP.name,
        title = "Mening Mini Do'konim",
        description = "Sifatli va foydali mahsulotlar vitrinasi. Tezkor buyurtma!",
        themeKey = ThemeKey.EMERALD.name,
        publicVisible = true,
        playCount = 0L,
        coverEmoji = "🛍️",
        shopCurrency = "so'm",
        shopContact = "@mening_dokonim",
        shopButtonLabel = "Telegramda buyurtma",
        shopProducts = listOf(
            ShopProduct(
                name = "Minimalistik bloknot",
                price = 35000L,
                description = "A5 o'lcham, 160 varaq, qalin muqova.",
                emoji = "📘"
            ),
            ShopProduct(
                name = "Simsiz quloqchin",
                price = 185000L,
                description = "Toza ovoz va 20 soat quvvat.",
                emoji = "🎧"
            ),
            ShopProduct(
                name = "Stikerlar to'plami",
                price = 15000L,
                description = "Noutbuk va telefon uchun 25 dona.",
                emoji = "🎨"
            )
        )
    )
}
