/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.messaging

import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentActivity
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import mozilla.components.service.nimbus.messaging.Message
import mozilla.components.service.nimbus.messaging.MessageData
import mozilla.components.service.nimbus.messaging.MessageSurfaceId
import mozilla.components.service.nimbus.messaging.StyleData
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mozilla.fenix.components.AppStore
import org.mozilla.fenix.components.appstate.AppAction.MessagingAction.ConsumeMessageToShow
import org.mozilla.fenix.components.appstate.AppAction.MessagingAction.UpdateMessageToShow
import org.mozilla.fenix.messaging.MessageFragmentFeature.Companion.getMessageIdFromArgs
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MessageFragmentFeatureTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var activity: FragmentActivity
    private lateinit var appStore: AppStore
    private lateinit var feature: MessageFragmentFeature

    @Before
    fun setup() {
        activity = Robolectric.buildActivity(FragmentActivity::class.java).create().start().resume().get()
        appStore = AppStore()
        feature =
            MessageFragmentFeature(
                appStore = appStore,
                surface = FenixMessageSurfaceId.SURVEY,
                fragmentManager = activity.supportFragmentManager,
                createDialog = { DialogFragment() },
                mainDispatcher = testDispatcher,
            )
    }

    @Test
    fun `GIVEN no message to show WHEN started THEN no dialog is shown`() =
        runTest(testDispatcher) {
            feature.start()
            settle()

            assertEquals(emptyList<String?>(), shownMessageIds())
        }

    @Test
    fun `GIVEN a message to show WHEN started THEN a dialog for the message is shown`() =
        runTest(testDispatcher) {
            appStore.dispatch(UpdateMessageToShow(createMessage("survey-1")))
            settle()

            feature.start()
            settle()

            assertEquals(listOf("survey-1"), shownMessageIds())
        }

    @Test
    fun `GIVEN started WHEN a message to show is added THEN a dialog for the message is shown`() =
        runTest(testDispatcher) {
            feature.start()
            settle()

            appStore.dispatch(UpdateMessageToShow(createMessage("survey-1")))
            settle()

            assertEquals(listOf("survey-1"), shownMessageIds())
        }

    @Test
    fun `GIVEN a shown dialog WHEN the message to show is consumed THEN the dialog is dismissed`() =
        runTest(testDispatcher) {
            feature.start()
            settle()
            appStore.dispatch(UpdateMessageToShow(createMessage("survey-1")))
            settle()

            appStore.dispatch(ConsumeMessageToShow(FenixMessageSurfaceId.SURVEY))
            settle()

            assertEquals(emptyList<String?>(), shownMessageIds())
        }

    @Test
    fun `GIVEN a shown dialog WHEN the message to show is replaced THEN the dialog is replaced`() =
        runTest(testDispatcher) {
            feature.start()
            settle()
            appStore.dispatch(UpdateMessageToShow(createMessage("survey-1")))
            settle()

            appStore.dispatch(UpdateMessageToShow(createMessage("survey-2")))
            settle()

            assertEquals(listOf("survey-2"), shownMessageIds())
        }

    @Test
    fun `GIVEN a shown dialog WHEN the message to show is updated THEN the dialog is kept`() =
        runTest(testDispatcher) {
            feature.start()
            settle()
            appStore.dispatch(UpdateMessageToShow(createMessage("survey-1")))
            settle()
            val shown = activity.supportFragmentManager.fragments.single()

            appStore.dispatch(UpdateMessageToShow(createMessage("survey-1", text = "updated")))
            settle()

            assertEquals(listOf(shown), activity.supportFragmentManager.fragments)
        }

    @Test
    fun `GIVEN started WHEN a message for another surface is added THEN no dialog is shown`() =
        runTest(testDispatcher) {
            feature.start()
            settle()

            appStore.dispatch(UpdateMessageToShow(createMessage("homescreen-1", FenixMessageSurfaceId.HOMESCREEN)))
            settle()

            assertEquals(emptyList<String?>(), shownMessageIds())
        }

    @Test
    fun `GIVEN a shown dialog WHEN the message to show is consumed while stopped THEN the dialog is dismissed on start`() =
        runTest(testDispatcher) {
            feature.start()
            settle()
            appStore.dispatch(UpdateMessageToShow(createMessage("survey-1")))
            settle()
            feature.stop()

            appStore.dispatch(ConsumeMessageToShow(FenixMessageSurfaceId.SURVEY))
            settle()

            assertEquals(listOf("survey-1"), shownMessageIds())

            feature.start()
            settle()

            assertEquals(emptyList<String?>(), shownMessageIds())
        }

    private fun TestScope.settle() = testScheduler.advanceUntilIdle()

    private fun shownMessageIds(): List<String?> =
        activity.supportFragmentManager.fragments.filterIsInstance<DialogFragment>().map { it.getMessageIdFromArgs() }

    private fun createMessage(
        id: String,
        surface: MessageSurfaceId = FenixMessageSurfaceId.SURVEY,
        text: String = "text",
    ): Message {
        val data: MessageData =
            mockk(relaxed = true) {
                every { this@mockk.surface } returns surface
                every { this@mockk.text } returns text
            }
        return Message(
            id = id,
            data = data,
            action = "action",
            style = StyleData(),
            triggerIfAll = listOf(),
            metadata = Message.Metadata(id = id),
        )
    }
}
