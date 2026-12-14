/*
 * Main author(s): Caio (91%)
 * AI-generated: ~95% (source: README ML3 contribution table)
 * Not counted as human-written code: AI level-up (live group trips #122), ~91% of the lines
 */

package com.example.rnd_transit_mtl.data.group

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * The signed-in user's group repository, provided per account by App for screens that read
 * group details (History, saved trip details). The live group itself is in
 * [com.example.rnd_transit_mtl.ViewModels.together.LocalTogetherViewModel].
 * Null for guests and before sign-in, since groups need an account.
 */
internal val LocalGroupRepository = staticCompositionLocalOf<GroupRepository?> { null }
