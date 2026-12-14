/*
 * Main author(s): Caio (51%), Artiom (42%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.NavigationEventInput
import androidx.navigationevent.compose.rememberNavigationEventDispatcherOwner
import com.example.rnd_transit_mtl.data.authentication.AccountSession
import com.example.rnd_transit_mtl.data.authentication.AuthRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import java.io.File
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class GuestAuthRepository : AuthRepository {
    override val session = MutableStateFlow<AccountSession>(AccountSession.Guest)
    override suspend fun signIn(email: String, password: String): Unit = error("Unexpected sign-in")
    override suspend fun signUp(email: String, password: String): Boolean = error("Unexpected signup")
    override suspend fun signOut(): Unit = error("Unexpected sign-out")
    override suspend fun changePassword(password: String): Unit = error("Unexpected password change")
}

/** Runs the whole App off screen: start a trip, cancel it, keep it, and find it in History. */
@OptIn(ExperimentalComposeUiApi::class)
class CancelAndSaveFlowTest {
    private class BackInput : NavigationEventInput() {
        fun back() = dispatchOnBackCompleted()
    }

    private class Host : AutoCloseable {
        private val authRepository = GuestAuthRepository()
        private val lifecycleOwner = object : LifecycleOwner {
            override val lifecycle = LifecycleRegistry.createUnsafe(this).apply {
                currentState = Lifecycle.State.RESUMED
            }
        }
        private val models = object : ViewModelStoreOwner { override val viewModelStore = ViewModelStore() }
        private val backInput = BackInput()
        private val scene = ImageComposeScene(412, 900) {
            val dispatcher = rememberNavigationEventDispatcherOwner(parent = null)
            DisposableEffect(dispatcher) {
                dispatcher.navigationEventDispatcher.addInput(backInput)
                onDispose { dispatcher.navigationEventDispatcher.removeInput(backInput) }
            }
            CompositionLocalProvider(
                LocalNavigationEventDispatcherOwner provides dispatcher,
                LocalLifecycleOwner provides lifecycleOwner,
                LocalViewModelStoreOwner provides models
            ) {
                App(authRepository = authRepository)
            }
        }
        private var time = 0L

        suspend fun render(frames: Int = 8) {
            repeat(frames) { yield(); time += 16_000_000; scene.render(time).close() }
        }

        private fun all(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::all)
        private fun nodes() = scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }
        private fun texts(node: SemanticsNode): List<String> =
            node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } +
                node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() +
                listOfNotNull(node.config.getOrNull(SemanticsActions.OnClick)?.label)

        fun has(label: String) = nodes().any { label in texts(it) }
        fun hasTextContaining(part: String) = nodes().any { node -> texts(node).any { part in it } }
        fun bounds(label: String) = nodes().first { label in texts(it) }.boundsInRoot
        fun back() = backInput.back()

        suspend fun click(label: String) {
            await(label)
            // Let screen transitions finish; buttons stay disabled while a screen slides in.
            render(60)
            val point = nodes().first { label in texts(it) }.boundsInRoot.center
            scene.sendPointerEvent(PointerEventType.Press, point, timeMillis = time / 1_000_000)
            scene.sendPointerEvent(PointerEventType.Release, point, timeMillis = time / 1_000_000 + 1)
            render()
        }

        suspend fun continueAsGuest() = click("Continue as guest")

        suspend fun await(label: String) {
            repeat(200) {
                render(2)
                if (has(label)) return
                delay(5)
            }
            snapshot("Cancel-flow-failure.png")
            error("Screen did not show \"$label\"; visible: " + nodes().flatMap(::texts).joinToString())
        }

        fun snapshot(name: String) {
            val folder = File("build/planner-previews").apply { mkdirs() }
            scene.render(time + 1).use { image ->
                image.encodeToData()!!.use { File(folder, name).writeBytes(it.bytes) }
            }
        }

        override fun close() {
            scene.close()
            models.viewModelStore.clear()
        }
    }

    @Test
    fun cancelledTripKeptByTheUserAppearsInHistoryAndDetails() = runBlocking(Dispatchers.Main) {
        Host().use { host ->
            host.continueAsGuest()
            host.click("Generate trip")
            host.click("Start Trip")
            host.await("Expand directions")
            host.render(60)
            val directions = host.bounds("Expand directions")
            assertTrue(directions.top <= 1f)
            assertTrue(host.bounds("Profile").top >= directions.bottom)
            host.click("Cancel")
            host.snapshot("Cancel-flow-popup.png")
            host.click("Cancel and save to History")

            host.click("History")
            host.await("Cancelled")
            assertTrue(host.has("1 saved trip"))
            assertFalse(host.has("Actions") || host.has("Hide actions"))
            host.click("Show trip actions")
            host.await("Remove")
            host.click("Hide trip actions")
            host.await("Show trip actions")
            host.render(60)
            assertFalse(host.has("Remove"))
            // The card starts collapsed: two summary lines and a More button.
            assertTrue(host.hasTextContaining(" min · "))
            assertFalse(host.has("Cancelled before the end, so it cannot be reviewed."))
            host.snapshot("Cancel-flow-history.png")

            host.click("More")
            host.await("Cancelled before the end, so it cannot be reviewed.")
            assertTrue(host.hasTextContaining("Cancelled: "))
            assertTrue(host.has("Less"))
            host.render(60)
            host.snapshot("Cancel-flow-history-expanded.png")

            host.click("Details")
            host.await("Repeat as a new trip")
            host.snapshot("Cancel-flow-details.png")
            assertTrue(host.hasTextContaining("Cancelled · "))
            assertFalse(host.has("Review trip"))
            host.back()
            host.await("1 saved trip")
            host.render(30)
            assertFalse(host.has("Repeat as a new trip"))

            host.click("Compass")
            host.await("Ready to explore?")
            host.back()
            host.await("Generate trip")
        }
    }

    @Test
    fun cancelledTripTheUserDiscardsIsNotInHistory() = runBlocking(Dispatchers.Main) {
        Host().use { host ->
            host.continueAsGuest()
            host.click("Generate trip")
            host.click("Start Trip")
            host.click("Cancel")
            host.click("Cancel without saving")

            host.click("History")
            host.await("No trips yet")
            // "Cancelled" is also a filter chip label, so check for a cancelled card instead.
            assertFalse(host.has("Cancelled before the end, so it cannot be reviewed."))
        }
    }
}
