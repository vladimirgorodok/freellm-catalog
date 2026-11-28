package co.freellm.freeaikeys.data

import kotlinx.serialization.Serializable

@Serializable
data class Provider(
    val id: String,
    val name: String,
    val description: String = "",
    val baseUrl: String = "",
    val keyUrl: String = "",
    val placeholder: String = "",
    val color: String = "",
    val category: String = "chat",
    val keyless: Boolean = false,
    val icon: String = "",
)

@Serializable
data class ModelInfo(
    val platform: String,
    val modelId: String,
    val displayName: String = "",
    val sizeLabel: String? = null,
    val contextWindow: Long? = null,
    val monthlyTokenBudget: String? = null,
    val supportsVision: Boolean? = null,
    val supportsTools: Boolean? = null,
    val enabled: Boolean? = null,
    val intelligenceRank: Int? = null,
    val speedRank: Int? = null,
    val quirks: String? = null,
    val kind: String = "chat",
)

@Serializable
data class Announcement(
    val slug: String,
    val title: String,
    val severity: String = "info",
    val body: String = "",
)

@Serializable
data class SavedKey(
    val id: String,
    val providerId: String,
    val value: String,
    val label: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
)

/** Portable backup / transfer document. */
@Serializable
data class BackupFile(
    val app: String = "free-ai-keys",
    val formatVersion: Int = 1,
    val exportedAt: Long = 0L,
    val appVersion: String = "",
    val keys: List<SavedKey> = emptyList(),
    val customProviders: List<Provider> = emptyList(),
    /** Catalog providers that need no key, optionally carried in the backup. */
    val keylessProviders: List<Provider> = emptyList(),
)

@Serializable
data class UpdateInfo(
    val version: String,
    val notes: String = "",
    val releaseUrl: String = "",
    val apkUrl: String = "",
    val publishedAt: String = "",
)
