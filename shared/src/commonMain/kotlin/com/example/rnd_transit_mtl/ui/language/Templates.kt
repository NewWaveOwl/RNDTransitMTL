package com.example.rnd_transit_mtl.ui.language

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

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
    Template(stringResource(resource, *Array<Any>(argCount) { blank(it) }))
