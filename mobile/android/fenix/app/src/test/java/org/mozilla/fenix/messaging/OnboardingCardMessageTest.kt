/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.messaging

import mozilla.components.service.nimbus.messaging.Message
import mozilla.components.service.nimbus.messaging.MessageAction
import mozilla.components.service.nimbus.messaging.MessageContent
import mozilla.components.service.nimbus.messaging.MessageData
import mozilla.components.service.nimbus.messaging.OnboardingCardConfig
import mozilla.components.service.nimbus.messaging.OnboardingCardMarketingConfig
import mozilla.components.service.nimbus.messaging.OnboardingCardMarketingVariant
import mozilla.components.service.nimbus.messaging.OnboardingCardTouConfig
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
import org.mozilla.fenix.nimbus.MarketingCardVariant
import org.mozilla.fenix.onboarding.view.OnboardingMarketingData
import org.mozilla.fenix.onboarding.view.OnboardingTermsOfService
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

    @Test
    fun `WHEN the message has no terms of service configuration THEN the terms of service mappings return null`() {
        val message = createTestMessage(onboardingCardConfig = null)

        assertNull(message.toTermsOfServicePageState(messageController))
        assertNull(message.toTermsOfServiceEventHandler(messageController))
    }

    @Test
    fun `WHEN the message has a terms of service configuration THEN toTermsOfServicePageState returns the page state`() {
        val message = createTestMessage(onboardingCardConfig = null, onboardingCardTouConfig = touConfig())

        val pageState = message.toTermsOfServicePageState(messageController)!!

        assertEquals(R.drawable.nova_onboarding_tou, pageState.imageRes)
        assertEquals("title", pageState.title)
        assertEquals("text", pageState.description)
        assertEquals("primary label", pageState.primaryButton.text)
        assertNull(pageState.secondaryButton)
        assertEquals(
            OnboardingTermsOfService(
                subheaderOneText = "subheader",
                lineOneText = "line one %1${'$'}s",
                lineOneLinkText = "link one",
                lineOneLinkUrl = "",
                lineTwoText = "line two %1${'$'}s",
                lineTwoLinkText = "link two",
                lineTwoLinkUrl = "",
                lineThreeText = "line three %1${'$'}s",
                lineThreeLinkText = "link three",
            ),
            pageState.termsOfService,
        )
        assertEquals(emptyList<Call>(), messageController.calls)
    }

    @Test
    fun `WHEN the terms of service primary button is clicked THEN the message action is pressed`() {
        val message = createTestMessage(onboardingCardConfig = null, onboardingCardTouConfig = touConfig())

        message.toTermsOfServicePageState(messageController)!!.primaryButton.onClick()

        assertEquals(
            listOf(Call.Pressed(ID, "primary_button", "OPEN_URL", mapOf("url" to "https://example.com"))),
            messageController.calls,
        )
    }

    @Test
    fun `WHEN the terms of service links have actions and are clicked THEN the link actions are pressed`() {
        val message =
            createTestMessage(
                onboardingCardConfig = null,
                onboardingCardTouConfig =
                    touConfig(
                        lineOneLinkAction = "OPEN_SETTINGS",
                        lineOneLinkActionParams = mapOf("section" to "one"),
                        lineTwoLinkAction = "OPEN_SETTINGS_PRIVACY",
                        lineThreeLinkAction = "OPEN_SETTINGS",
                        lineThreeLinkActionParams = mapOf("section" to "three"),
                    ),
            )

        val eventHandler = message.toTermsOfServiceEventHandler(messageController)!!
        eventHandler.onTermsOfServiceLinkClicked("")
        eventHandler.onPrivacyNoticeLinkClicked("")
        eventHandler.onManagePrivacyPreferencesLinkClicked()

        assertEquals(
            listOf(
                Call.Pressed(ID, "learn_more_link", "OPEN_SETTINGS", mapOf("section" to "one")),
                Call.Pressed(ID, "learn_more_link", "OPEN_SETTINGS_PRIVACY", emptyMap()),
                Call.Pressed(ID, "learn_more_link", "OPEN_SETTINGS", mapOf("section" to "three")),
            ),
            messageController.calls,
        )
    }

    @Test
    fun `WHEN the terms of service links have no actions and are clicked THEN nothing is pressed`() {
        val message = createTestMessage(onboardingCardConfig = null, onboardingCardTouConfig = touConfig())

        val eventHandler = message.toTermsOfServiceEventHandler(messageController)!!
        eventHandler.onTermsOfServiceLinkClicked("")
        eventHandler.onPrivacyNoticeLinkClicked("")
        eventHandler.onManagePrivacyPreferencesLinkClicked()

        assertEquals(emptyList<Call>(), messageController.calls)
    }

    @Test
    fun `WHEN the message has no marketing data configuration THEN the marketing data mappings do nothing`() {
        val message = createTestMessage(onboardingCardConfig = null)

        assertNull(message.toMarketingDataPageState(messageController))
        message.onMarketingDataLearnMoreClicked(messageController)

        assertEquals(emptyList<Call>(), messageController.calls)
    }

    @Test
    fun `WHEN the message has a marketing data configuration THEN toMarketingDataPageState returns the page state`() {
        val message =
            createTestMessage(
                onboardingCardConfig = null,
                onboardingCardMarketingConfig =
                    marketingConfig(secondaryButtonLabel = StringHolder(null, "secondary label")),
            )

        val pageState = message.toMarketingDataPageState(messageController)!!

        assertEquals(R.drawable.nova_onboarding_marketing, pageState.imageRes)
        assertEquals("title", pageState.title)
        assertEquals("text", pageState.description)
        assertEquals("primary label", pageState.primaryButton.text)
        assertEquals("secondary label", pageState.secondaryButton?.text)
        assertEquals(
            OnboardingMarketingData(
                marketingCardVariant = MarketingCardVariant.TREATMENT_C,
                bodyOneText = "body one %1${'$'}s",
                bodyOneLinkText = "body link",
                bodyTwoText = "body two",
                bodyThreeText = "body three",
            ),
            pageState.marketingData,
        )
        assertEquals(emptyList<Call>(), messageController.calls)
    }

    @Test
    fun `WHEN the marketing data primary button is clicked THEN the message action is pressed`() {
        val message = createTestMessage(onboardingCardConfig = null, onboardingCardMarketingConfig = marketingConfig())

        message.toMarketingDataPageState(messageController)!!.primaryButton.onClick()

        assertEquals(
            listOf(Call.Pressed(ID, "primary_button", "OPEN_URL", mapOf("url" to "https://example.com"))),
            messageController.calls,
        )
    }

    @Test
    fun `WHEN the marketing data secondary button has no action and is clicked THEN the message is dismissed`() {
        val message =
            createTestMessage(
                onboardingCardConfig = null,
                onboardingCardMarketingConfig =
                    marketingConfig(secondaryButtonLabel = StringHolder(null, "secondary label")),
            )

        message.toMarketingDataPageState(messageController)!!.secondaryButton!!.onClick()

        assertEquals(listOf(Call.Dismissed(ID)), messageController.calls)
    }

    @Test
    fun `WHEN the marketing data secondary button has an action and is clicked THEN the secondary action is pressed`() {
        val message =
            createTestMessage(
                onboardingCardConfig = null,
                onboardingCardMarketingConfig =
                    marketingConfig(
                        secondaryButtonLabel = StringHolder(null, "secondary label"),
                        secondaryButtonAction = "OPEN_SETTINGS",
                        secondaryButtonActionParams = mapOf("section" to "privacy"),
                    ),
            )

        message.toMarketingDataPageState(messageController)!!.secondaryButton!!.onClick()

        assertEquals(
            listOf(Call.Pressed(ID, "secondary_button", "OPEN_SETTINGS", mapOf("section" to "privacy"))),
            messageController.calls,
        )
    }

    @Test
    fun `WHEN the marketing data link has an action and is clicked THEN the link action is pressed`() {
        val message =
            createTestMessage(
                onboardingCardConfig = null,
                onboardingCardMarketingConfig =
                    marketingConfig(
                        bodyLineOneLinkAction = "OPEN_SETTINGS_PRIVACY",
                        bodyLineOneLinkActionParams = mapOf("section" to "marketing"),
                    ),
            )

        message.onMarketingDataLearnMoreClicked(messageController)

        assertEquals(
            listOf(Call.Pressed(ID, "learn_more_link", "OPEN_SETTINGS_PRIVACY", mapOf("section" to "marketing"))),
            messageController.calls,
        )
    }

    @Test
    fun `WHEN the marketing data link has no action and is clicked THEN nothing is pressed`() {
        val message = createTestMessage(onboardingCardConfig = null, onboardingCardMarketingConfig = marketingConfig())

        message.onMarketingDataLearnMoreClicked(messageController)

        assertEquals(emptyList<Call>(), messageController.calls)
    }

    private fun marketingConfig(
        bodyLineOneLinkAction: String? = null,
        bodyLineOneLinkActionParams: Map<String, String> = emptyMap(),
        secondaryButtonLabel: StringHolder? = null,
        secondaryButtonAction: String? = null,
        secondaryButtonActionParams: Map<String, String> = emptyMap(),
    ) =
        OnboardingCardMarketingConfig(
            image = R.drawable.nova_onboarding_marketing,
            variant = OnboardingCardMarketingVariant.TREATMENT_C,
            bodyLineOneText = StringHolder(null, "body one %1${'$'}s"),
            bodyLineOneLinkText = StringHolder(null, "body link"),
            bodyLineOneLinkAction = bodyLineOneLinkAction,
            bodyLineOneLinkActionParams = bodyLineOneLinkActionParams,
            bodyLineTwoText = StringHolder(null, "body two"),
            bodyLineThreeText = StringHolder(null, "body three"),
            secondaryButtonLabel = secondaryButtonLabel,
            secondaryButtonAction = secondaryButtonAction,
            secondaryButtonActionParams = secondaryButtonActionParams,
        )

    private fun touConfig(
        lineOneLinkAction: String? = null,
        lineOneLinkActionParams: Map<String, String> = emptyMap(),
        lineTwoLinkAction: String? = null,
        lineThreeLinkAction: String? = null,
        lineThreeLinkActionParams: Map<String, String> = emptyMap(),
    ) =
        OnboardingCardTouConfig(
            subheaderText = StringHolder(null, "subheader"),
            lineOneText = StringHolder(null, "line one %1${'$'}s"),
            lineOneLinkText = StringHolder(null, "link one"),
            lineOneLinkAction = lineOneLinkAction,
            lineOneLinkActionParams = lineOneLinkActionParams,
            lineTwoText = StringHolder(null, "line two %1${'$'}s"),
            lineTwoLinkText = StringHolder(null, "link two"),
            lineTwoLinkAction = lineTwoLinkAction,
            lineThreeText = StringHolder(null, "line three %1${'$'}s"),
            lineThreeLinkText = StringHolder(null, "link three"),
            lineThreeLinkAction = lineThreeLinkAction,
            lineThreeLinkActionParams = lineThreeLinkActionParams,
        )

    private fun createTestMessage(
        onboardingCardConfig: OnboardingCardConfig?,
        onboardingCardTouConfig: OnboardingCardTouConfig? = null,
        onboardingCardMarketingConfig: OnboardingCardMarketingConfig? = null,
    ) =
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
                    onboardingCardTouConfig = onboardingCardTouConfig,
                    onboardingCardMarketingConfig = onboardingCardMarketingConfig,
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
