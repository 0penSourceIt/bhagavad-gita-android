package io.github.opensourceit.bhagavadgita.core.common

import android.content.Context
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName

data class UpodghatSection(
    @SerializedName("id") val id: String,
    @SerializedName("title") val title: String,
    @SerializedName("content") val content: String
)

private data class UpodghatFile(
    @SerializedName("source") val source: String = "",
    @SerializedName("languages") val languages: Map<String, List<UpodghatSection>> = emptyMap()
)

/**
 * Single-Source-of-Truth loader for the standalone `assets/gita_data/content/upodghat.json` asset.
 * Loads once lazily and caches in memory for instant zero-lag opening across EN, HI, and MR.
 */
object UpodghatRepository {
    private const val ASSET_PATH = "gita_data/content/upodghat.json"

    @Volatile
    private var cachedFile: UpodghatFile? = null

    fun parseSections(json: String, languageCode: String): List<UpodghatSection> {
        val data = Gson().fromJson(json, UpodghatFile::class.java)
        val key = languageCode.lowercase()
        return data.languages[key]
            ?: data.languages["en"]
            ?: emptyList()
    }

    fun getSections(context: Context, languageCode: String): List<UpodghatSection> {
        val data = cachedFile ?: synchronized(this) {
            cachedFile ?: run {
                val json = context.assets.open(ASSET_PATH).bufferedReader(Charsets.UTF_8).use { it.readText() }
                Gson().fromJson(json, UpodghatFile::class.java)
            }.also { cachedFile = it }
        }
        val key = languageCode.lowercase()
        return data.languages[key]
            ?: data.languages["en"]
            ?: emptyList()
    }
}
