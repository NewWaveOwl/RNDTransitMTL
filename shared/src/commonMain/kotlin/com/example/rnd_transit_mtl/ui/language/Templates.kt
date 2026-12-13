package com.example.rnd_transit_mtl.ui.language

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.StringResource
import com.example.rnd_transit_mtl.layout.LocalBrowserPlatform
import org.jetbrains.compose.resources.stringResource as composeString
import rnd_transit_mtl.shared.generated.resources.*

internal const val APP_DISPLAY_NAME = "RND Tranzit MTL"

private val featureWord = Regex("""\b(compass|shared)\b""")
private val goWord = Regex("""\bgo\b""")

private fun String.webCopy(): String = lowercase().replace(goWord, "GO")
    .replace(featureWord) { match ->
        // Preserve feature names without capitalizing ordinary verbs like "shared".
        val name = match.value.replaceFirstChar(Char::uppercase)
        if (contains(name)) name else match.value
    }
    .replace(APP_DISPLAY_NAME.lowercase(), APP_DISPLAY_NAME)

/** Lowercase only translated interface copy on web. Insert names, codes and other data afterwards. */
@Composable
internal fun stringResource(resource: StringResource): String {
    val text = composeString(resource)
    if (!LocalBrowserPlatform.current) return text
    return when (resource) {
        Res.string.title_compass, Res.string.title_shared,
        Res.string.map_attribution, Res.string.map_attribution_sample, Res.string.nav_rnd_transit_logo,
        Res.string.cardinal_n, Res.string.cardinal_ne, Res.string.cardinal_e, Res.string.cardinal_se,
        Res.string.cardinal_s, Res.string.cardinal_sw, Res.string.cardinal_w, Res.string.cardinal_nw -> text
        else -> text.webCopy()
    }
}

@Composable
internal fun stringResource(resource: StringResource, vararg args: Any): String =
    if (LocalBrowserPlatform.current) template(resource, args.size)(*args)
    else composeString(resource, *args)

/**
 * A translated string with numbered blanks, filled later outside composition,
 * for example by model code that builds sentences.
 */
class Template internal constructor(private val text: String) {
    operator fun invoke(vararg args: Any): String =
        args.foldIndexed(text) { index, result, arg -> result.replace(blank(index), arg.toString()) }
}

private fun blank(index: Int) = "\u0000$index\u0000"

/** Looks up [resource] in the app's language, keeping its [argCount] arguments as blanks. */
@Composable
fun template(resource: StringResource, argCount: Int): Template =
    Template(composeString(resource, *Array<Any>(argCount) { blank(it) }).let {
        if (LocalBrowserPlatform.current) it.webCopy() else it
    })
