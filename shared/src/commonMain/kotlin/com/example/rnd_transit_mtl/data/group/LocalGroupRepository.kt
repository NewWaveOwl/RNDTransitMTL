package com.example.rnd_transit_mtl.data.group

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * The signed-in user's group repository, provided per account by App for screens that read
 * group details (History, saved trip details). The live group itself is in
 * [com.example.rnd_transit_mtl.ViewModels.together.LocalTogetherViewModel].
 * Null for guests and before sign-in, since groups need an account.
 */
internal val LocalGroupRepository = staticCompositionLocalOf<GroupRepository?> { null }
