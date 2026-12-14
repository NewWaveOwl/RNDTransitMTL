/*
 * Main author(s): Caio (90%)
 * AI-generated: ~95% (source: README ML3 contribution table)
 * Not counted as human-written code: AI level-up (live group trips #122), ~90% of the lines
 */

package com.example.rnd_transit_mtl.ViewModels.together

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * The signed-in user's group state, created once per account by App so the Together tab
 * and the planner see the same live group. Null for guests and before sign-in, since
 * groups need an account.
 */
internal val LocalTogetherViewModel = staticCompositionLocalOf<TogetherViewModel?> { null }
