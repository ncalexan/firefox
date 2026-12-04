/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.messaging

import mozilla.components.service.nimbus.messaging.Message
import mozilla.components.service.nimbus.messaging.MessageAction
import mozilla.components.service.nimbus.messaging.MessageContent
import mozilla.components.service.nimbus.messaging.MessageData
import mozilla.components.service.nimbus.messaging.OnboardingCardConfig
import mozilla.components.service.nimbus.messaging.StyleData
import mozilla.components.support.test.robolectric.testContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mozilla.experiments.nimbus.NullVariables
import org.mozilla.experiments.nimbus.StringHolder
import org.mozilla.fenix.R
import org.robolectric.RobolectricTestRunner

private const val ID = "onboarding-card-id"

@RunWith(RobolectricTestRunner::class)
class OnboardingCardMessageTest {
    private val messageController = RecordingMessageController()

    @Before
    fun setup() {
        NullVariables.instance.setContext(testContext)
    }

    @Test
    fun `WHEN the message has no onboarding card configuration THEN toOnboardingPageState returns null`() {
        val message = createTestMessage(onboardingCardConfig = null)

        assertNull(message.toOnboardingPageState(messageController))
    }

    @Test
    fun `WHEN the message has an onboarding card configuration THEN toOnboardingPageState returns the page state`() {
        val message =
            createTestMessage(
                onboardingCardConfig =
                    OnboardingCardConfig(
                        image = R.drawable.nova_onboarding_sync,
                        secondaryButtonLabel = StringHolder(null, "secondary label"),
                    )
            )

        val pageState = message.toOnboardingPageState(messageController)!!

        assertEquals(R.drawable.nova_onboarding_sync, pageState.imageRes)
        assertEquals("title", pageState.title)
        assertEquals("text", pageState.description)
        assertEquals("primary label", pageState.primaryButton.text)
        assertEquals("secondary label", pageState.secondaryButton?.text)
        assertEquals(emptyList<Call>(), messageController.calls)
    }

    @Test
    fun `WHEN the primary button is clicked THEN the message action is pressed`() {
        val message =
            createTestMessage(onboardingCardConfig = OnboardingCardConfig(image = R.drawable.nova_onboarding_sync))

        message.toOnboardingPageState(messageController)!!.primaryButton.onClick()

        assertEquals(
            listOf(Call.Pressed(ID, "primary_button", "OPEN_URL", mapOf("url" to "https://example.com"))),
            messageController.calls,
        )
    }

    @Test
    fun `WHEN the onboarding card has no secondary button label THEN there is no secondary button`() {
        val message =
            createTestMessage(
                onboardingCardConfig =
                    OnboardingCardConfig(
                        image = R.drawable.nova_onboarding_sync,
                        secondaryButtonAction = "OPEN_SETTINGS",
                    )
            )

        assertNull(message.toOnboardingPageState(messageController)!!.secondaryButton)
    }

    @Test
    fun `WHEN the secondary button has no action and is clicked THEN the message is dismissed`() {
        val message =
            createTestMessage(
                onboardingCardConfig =
                    OnboardingCardConfig(
                        image = R.drawable.nova_onboarding_sync,
                        secondaryButtonLabel = StringHolder(null, "secondary label"),
                    )
            )

        message.toOnboardingPageState(messageController)!!.secondaryButton!!.onClick()

        assertEquals(listOf(Call.Dismissed(ID)), messageController.calls)
    }

    @Test
    fun `WHEN the secondary button has an action and is clicked THEN the secondary action is pressed`() {
        val message =
            createTestMessage(
                onboardingCardConfig =
                    OnboardingCardConfig(
                        image = R.drawable.nova_onboarding_sync,
                        secondaryButtonLabel = StringHolder(null, "secondary label"),
                        secondaryButtonAction = "OPEN_SETTINGS",
                        secondaryButtonActionParams = mapOf("section" to "sync"),
                    )
            )

        message.toOnboardingPageState(messageController)!!.secondaryButton!!.onClick()

        assertEquals(
            listOf(Call.Pressed(ID, "secondary_button", "OPEN_SETTINGS", mapOf("section" to "sync"))),
            messageController.calls,
        )
    }

    private fun createTestMessage(onboardingCardConfig: OnboardingCardConfig?) =
        Message(
            id = ID,
            data =
                MessageData(
                    title = StringHolder(null, "title"),
                    text = StringHolder(null, "text"),
                    buttonLabel = StringHolder(null, "primary label"),
                    action = "OPEN_URL",
                    actionParams = mapOf("url" to "https://example.com"),
                    content = MessageContent.ONBOARDING_CARD,
                    onboardingCardConfig = onboardingCardConfig,
                ),
            action = "OPEN_URL",
            style = StyleData(),
            triggerIfAll = emptyList(),
            excludeIfAny = emptyList(),
            metadata = Message.Metadata(id = ID),
        )

    private sealed class Call {
        data class Pressed(
            val id: String,
            val actionName: String,
            val action: String,
            val actionParams: Map<String, String>,
        ) : Call()

        data class Dismissed(val id: String) : Call()
    }

    private class RecordingMessageController : MessageController {
        val calls = mutableListOf<Call>()

        override fun onMessageDisplayed(id: String) = Unit

        override fun onMessagePressed(
            id: String,
            actionName: MessageController.ActionName,
            messageAction: MessageAction,
        ) {
            calls.add(Call.Pressed(id, actionName.value, messageAction.action, messageAction.actionParams))
        }

        override fun onMessageDismissed(id: String) {
            calls.add(Call.Dismissed(id))
        }
    }
}
