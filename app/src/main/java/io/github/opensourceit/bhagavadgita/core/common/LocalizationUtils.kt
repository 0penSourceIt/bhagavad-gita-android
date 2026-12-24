package io.github.opensourceit.bhagavadgita.core.common

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

/**
 * Extension for resolving string resources based on the application's language StateFlow.
 * This avoids dependency on the system locale.
 */
@Composable
@ReadOnlyComposable
fun stringResource(id: Int, lang: String): String {
    val context = LocalContext.current
    val config = Configuration(context.resources.configuration)
    config.setLocale(Locale(lang))
    return context.createConfigurationContext(config).resources.getString(id)
}

/**
 * Variant that supports string formatting.
 */
@Composable
@ReadOnlyComposable
fun stringResource(id: Int, lang: String, vararg formatArgs: Any): String {
    val context = LocalContext.current
    val config = Configuration(context.resources.configuration)
    config.setLocale(Locale(lang))
    return context.createConfigurationContext(config).resources.getString(id, *formatArgs)
}
