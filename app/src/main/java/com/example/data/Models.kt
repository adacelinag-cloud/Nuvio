package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Usuario",
    val handle: String = "usuario",
    val photoUrl: String? = null,
    val language: String = "Español",
    val modelTier: String = "Nuvio Rápido",
    val responseTone: String = "Natural",
    val saveHistory: Boolean = true,
    val privacyMode: String = "Solo yo",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatConversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "Nuevo chat",
    val lastMessagePreview: String = "",
    val pinned: Boolean = false,
    val messageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val text: String = "",
    val modelLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PromptTemplate(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val category: String = "Escritura",
    val usageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object NuvioConstants {
    val LANGUAGES = listOf("Español", "English", "Português", "Français")
    val MODEL_TIERS = listOf("Nuvio Rápido", "Nuvio Pro")
    val RESPONSE_TONES = listOf("Natural", "Formal", "Conciso", "Creativo")
    val PRIVACY_MODES = listOf("Solo yo", "Temporal")
    val PROMPT_CATEGORIES = listOf("Escritura", "Trabajo", "Estudio", "Código", "Hogar", "Personal")

    data class StarterPrompt(
        val title: String,
        val content: String,
        val category: String
    )

    val STARTER_PROMPTS = listOf(
        StarterPrompt(
            title = "Resumir texto largo",
            content = "Resume el siguiente texto en 5 puntos clave, claros y fáciles de recordar:",
            category = "Escritura"
        ),
        StarterPrompt(
            title = "Mejorar correo",
            content = "Reescribe este correo para que suene profesional, cordial y directo:",
            category = "Trabajo"
        ),
        StarterPrompt(
            title = "Explicar como a un niño",
            content = "Explica este tema con palabras sencillas y un ejemplo cotidiano:",
            category = "Estudio"
        ),
        StarterPrompt(
            title = "Revisar código",
            content = "Encuentra posibles errores y sugiere mejoras claras para este código:",
            category = "Código"
        ),
        StarterPrompt(
            title = "Plan de comidas semanal",
            content = "Crea un menú semanal equilibrado de lunes a viernes con recetas rápidas y lista de compras:",
            category = "Hogar"
        ),
        StarterPrompt(
            title = "Ideas de regalo",
            content = "Dame 8 ideas originales de regalo según estos gustos y presupuesto:",
            category = "Personal"
        )
    )
}
