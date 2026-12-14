/*
 * Main author(s): Artiom (100%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.input.pointer.PointerEventType
import com.example.rnd_transit_mtl.View.main.*
import com.example.rnd_transit_mtl.layout.LocalBrowserLayout
import com.example.rnd_transit_mtl.layout.LocalBrowserPlatform
import com.example.rnd_transit_mtl.ui.theme.RNDTransitTheme
import kotlinx.coroutines.*
import kotlin.test.*
@OptIn(ExperimentalComposeUiApi::class)
class WebPlannerUiTest {
    @Test fun durationOnlyPlannerAcceptsEditsAndPresets() = runBlocking(Dispatchers.Main) {
        var minutes by mutableStateOf(30)
        var submittedMinutes: Int? = null
        val scene = ImageComposeScene(1208,708) {
            CompositionLocalProvider(LocalBrowserPlatform provides true, LocalBrowserLayout provides true) {
                RNDTransitTheme {
                    WebPlannerContent(minutes,{minutes=it},emptyList(),emptyList(),{},true,true,null,{}, {},"",true,{}, {},
                        { submittedMinutes = minutes })
                }
            }
        }
        var time = 0L
        suspend fun render() { repeat(10) { yield(); time += 16_000_000; scene.render(time).close() } }
        fun all(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::all)
        fun nodes() = scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }
        fun input(label: String) = nodes().first { it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains(label) == true && it.config.getOrNull(SemanticsActions.SetText) != null }
        suspend fun edit(label: String,text: String) {
            val node = input(label)
            scene.sendPointerEvent(PointerEventType.Press,node.boundsInRoot.center)
            scene.sendPointerEvent(PointerEventType.Release,node.boundsInRoot.center)
            render()
            input(label).config[SemanticsActions.SetText].action!!.invoke(AnnotatedString(text))
            render()
            input(label).config[SemanticsActions.OnImeAction].action!!.invoke()
            render()
        }
        fun value(label: String) = input(label).config[SemanticsProperties.EditableText].text
        try {
            render()
            val fields = nodes().filter { it.config.getOrNull(SemanticsActions.SetText) != null }
            assertEquals(listOf("Time available"), fields.flatMap { it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() })
            edit("Time available","37")
            assertEquals(37,minutes)
            edit("Time available","9999")
            assertEquals("37",value("Time available"))
            val preset = nodes().first { it.config.getOrNull(SemanticsProperties.Text)?.any { it.text == "60 min" } == true }
            scene.sendPointerEvent(PointerEventType.Press,preset.boundsInRoot.center)
            scene.sendPointerEvent(PointerEventType.Release,preset.boundsInRoot.center)
            render()
            assertEquals(60,minutes); assertEquals("60",value("Time available"))
            val duration = input("Time available")
            scene.sendPointerEvent(PointerEventType.Press,duration.boundsInRoot.center)
            scene.sendPointerEvent(PointerEventType.Release,duration.boundsInRoot.center)
            render()
            input("Time available").config[SemanticsActions.SetText].action!!.invoke(AnnotatedString("37"))
            render()
            val go = nodes().first { it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains("Generate trip") == true }
            scene.sendPointerEvent(PointerEventType.Press,go.boundsInRoot.center)
            scene.sendPointerEvent(PointerEventType.Release,go.boundsInRoot.center)
            render()
            assertEquals(37,submittedMinutes)

        } finally { scene.close() }
    }
}
