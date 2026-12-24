package io.github.opensourceit.bhagavadgita.data.local

object GitaDataConstants {
    const val TOTAL_CHAPTERS = 18
    
    val SUPPORTED_LANGUAGES = listOf("en", "hi", "mr")
    
    object Assets {
        const val BASE_PATH = "gita_data"
        const val VERSES_DIR = "verses"
        const val CONTENT_DIR = "content"
        const val METADATA_DIR = "metadata"
        const val CHAPTERS_METADATA_FILE = "chapters.json"
    }
}
