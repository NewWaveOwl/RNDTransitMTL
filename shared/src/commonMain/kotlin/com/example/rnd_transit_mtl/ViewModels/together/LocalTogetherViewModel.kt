package com.example.rnd_transit_mtl.ViewModels.together

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * The signed-in user's group state, created once per account by App so the Together tab
 * and the planner see the same live group. Null for guests and before sign-in, since
 * groups need an account.
 */
internal val LocalTogetherViewModel = staticCompositionLocalOf<TogetherViewModel?> { null }
