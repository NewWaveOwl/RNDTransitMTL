/*
 * Main author(s): Caio (63%), Artiom (37%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.ui.language

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource as composeString

internal const val APP_DISPLAY_NAME = "RND Tranzit MTL"

@Composable
internal fun stringResource(resource: StringResource): String = composeString(resource)

@Composable
internal fun stringResource(resource: StringResource, vararg args: Any): String =
    composeString(resource, *args)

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
    Template(composeString(resource, *Array<Any>(argCount) { blank(it) }))
