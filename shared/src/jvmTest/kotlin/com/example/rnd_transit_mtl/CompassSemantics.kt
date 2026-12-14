package com.example.rnd_transit_mtl

import androidx.compose.ui.semantics.SemanticsNode

/** Traverses the unmerged tree so tests can inspect nested compass controls. */
internal fun descendants(node: SemanticsNode): List<SemanticsNode> =
    listOf(node) + node.children.flatMap(::descendants)
