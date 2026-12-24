package org.plantaludum.mobileapp.core.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

private const val ROW = "row"
private const val TITLE = "title"

/** A row under a modal drawer, as the rows of Explore and Games are under the drawer of the shell. */
@OptIn(ExperimentalTestApi::class)
class KeepHorizontalDragsUiTest {

    private fun ComposeUiTest.setRow(drawer: DrawerState, cards: Int) = setContent {
        ModalNavigationDrawer(drawerContent = { ModalDrawerSheet { } }, drawerState = drawer) {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.testTag(TITLE).fillMaxWidth().height(80.dp))
                LazyRow(
                    Modifier.testTag(ROW).fillMaxWidth().height(120.dp).keepHorizontalDrags(),
                ) {
                    items(cards) { Box(Modifier.size(120.dp)) }
                }
            }
        }
    }

    private fun ComposeUiTest.swipeRightOn(tag: String, drawer: DrawerState): DrawerValue {
        onNodeWithTag(tag).performTouchInput { swipeRight() }
        waitForIdle()
        return drawer.currentValue
    }

    @Test
    fun aRowThatCannotScrollKeepsTheDrag() = runComposeUiTest {
        val drawer = DrawerState(DrawerValue.Closed)
        setRow(drawer, cards = 1)

        assertEquals(DrawerValue.Closed, swipeRightOn(ROW, drawer))
    }

    @Test
    fun aRowThatScrollsKeepsTheDragAtItsStartAndInItsMiddle() = runComposeUiTest {
        val drawer = DrawerState(DrawerValue.Closed)
        setRow(drawer, cards = 30)

        assertEquals(DrawerValue.Closed, swipeRightOn(ROW, drawer))

        onNodeWithTag(ROW).performTouchInput { swipeLeft() }
        waitForIdle()
        assertEquals(DrawerValue.Closed, swipeRightOn(ROW, drawer))
    }

    @Test
    fun aDragOutsideTheRowStillOpensTheDrawer() = runComposeUiTest {
        val drawer = DrawerState(DrawerValue.Closed)
        setRow(drawer, cards = 1)

        assertEquals(DrawerValue.Open, swipeRightOn(TITLE, drawer))
    }
}
