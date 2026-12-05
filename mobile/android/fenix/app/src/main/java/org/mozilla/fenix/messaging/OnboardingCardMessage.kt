/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.messaging

import mozilla.components.service.nimbus.messaging.Message
import mozilla.components.service.nimbus.messaging.MessageAction
import mozilla.components.service.nimbus.messaging.OnboardingCardMarketingVariant
import org.mozilla.fenix.R
import org.mozilla.fenix.nimbus.MarketingCardVariant
import org.mozilla.fenix.onboarding.view.Action
import org.mozilla.fenix.onboarding.view.OnboardingMarketingData
import org.mozilla.fenix.onboarding.view.OnboardingPageState
import org.mozilla.fenix.onboarding.view.OnboardingTermsOfService
import org.mozilla.fenix.onboarding.view.OnboardingTermsOfServiceEventHandler

/**
 * Returns the [OnboardingPageState] that shows this message as a continuous onboarding card, or null if this message
 * has no onboarding card configuration.
 *
 * @param messageController The [MessageController] that handles the interactions with the card.
 */
internal fun Message.toOnboardingPageState(messageController: MessageController): OnboardingPageState? {
    val config = onboardingCard ?: return null

    return OnboardingPageState(
        imageRes = config.image.resourceId,
        title = title.orEmpty(),
        description = text,
        primaryButton = primaryButton(messageController),
        secondaryButton =
            secondaryButton(
                messageController,
                config.secondaryButtonLabel,
                config.secondaryButtonAction,
                config.secondaryButtonActionParams,
            ),
    )
}

/**
 * Returns the [OnboardingPageState] that shows this message as a terms of service onboarding card, or null if this
 * message has no terms of service onboarding card configuration.
 *
 * @param messageController The [MessageController] that handles the interactions with the card.
 */
internal fun Message.toTermsOfServicePageState(messageController: MessageController): OnboardingPageState? {
    val config = onboardingCardTou ?: return null

    return OnboardingPageState(
        imageRes = R.drawable.nova_onboarding_tou,
        title = title.orEmpty(),
        description = text,
        primaryButton = primaryButton(messageController),
        termsOfService =
            OnboardingTermsOfService(
                subheaderOneText = config.subheaderText,
                lineOneText = config.lineOneText,
                lineOneLinkText = config.lineOneLinkText,
                lineOneLinkUrl = "",
                lineTwoText = config.lineTwoText,
                lineTwoLinkText = config.lineTwoLinkText,
                lineTwoLinkUrl = "",
                lineThreeText = config.lineThreeText,
                lineThreeLinkText = config.lineThreeLinkText,
            ),
    )
}

/**
 * Returns the [OnboardingTermsOfServiceEventHandler] that handles the links of this message as a terms of service
 * onboarding card, or null if this message has no terms of service onboarding card configuration.
 *
 * @param messageController The [MessageController] that handles the interactions with the card.
 */
internal fun Message.toTermsOfServiceEventHandler(
    messageController: MessageController
): OnboardingTermsOfServiceEventHandler? {
    val config = onboardingCardTou ?: return null

    return object : OnboardingTermsOfServiceEventHandler {
        override fun onTermsOfServiceLinkClicked(url: String) =
            messageController.onLinkPressed(id, config.lineOneLinkAction, config.lineOneLinkActionParams)

        override fun onPrivacyNoticeLinkClicked(url: String) =
            messageController.onLinkPressed(id, config.lineTwoLinkAction, config.lineTwoLinkActionParams)

        override fun onManagePrivacyPreferencesLinkClicked() =
            messageController.onLinkPressed(id, config.lineThreeLinkAction, config.lineThreeLinkActionParams)
    }
}

/**
 * Returns the [OnboardingPageState] that shows this message as a marketing data onboarding card, or null if this
 * message has no marketing data onboarding card configuration.
 *
 * @param messageController The [MessageController] that handles the interactions with the card.
 */
internal fun Message.toMarketingDataPageState(messageController: MessageController): OnboardingPageState? {
    val config = onboardingCardMarketing ?: return null

    return OnboardingPageState(
        imageRes = config.image.resourceId,
        title = title.orEmpty(),
        description = text,
        primaryButton = primaryButton(messageController),
        secondaryButton =
            secondaryButton(
                messageController,
                config.secondaryButtonLabel,
                config.secondaryButtonAction,
                config.secondaryButtonActionParams,
            ),
        marketingData =
            OnboardingMarketingData(
                marketingCardVariant =
                    when (config.variant) {
                        OnboardingCardMarketingVariant.DEFAULT -> MarketingCardVariant.DEFAULT
                        OnboardingCardMarketingVariant.TREATMENT_C -> MarketingCardVariant.TREATMENT_C
                    },
                bodyOneText = config.bodyLineOneText,
                bodyOneLinkText = config.bodyLineOneLinkText,
                bodyTwoText = config.bodyLineTwoText,
                bodyThreeText = config.bodyLineThreeText,
            ),
    )
}

/**
 * Handles a click on the link of this message as a marketing data onboarding card. Does nothing if this message has no
 * marketing data onboarding card configuration.
 *
 * @param messageController The [MessageController] that handles the interactions with the card.
 */
internal fun Message.onMarketingDataLearnMoreClicked(messageController: MessageController) {
    val config = onboardingCardMarketing ?: return
    messageController.onLinkPressed(id, config.bodyLineOneLinkAction, config.bodyLineOneLinkActionParams)
}

private fun Message.primaryButton(messageController: MessageController) =
    Action(
        text = buttonLabel.orEmpty(),
        onClick = {
            messageController.onMessagePressed(id, MessageController.ActionName.PRIMARY_BUTTON, messageAction)
        },
    )

private fun Message.secondaryButton(
    messageController: MessageController,
    label: String?,
    action: String?,
    actionParams: Map<String, String>,
) = label?.let {
    Action(
        text = it,
        onClick = {
            if (action == null) {
                messageController.onMessageDismissed(id)
            } else {
                messageController.onMessagePressed(
                    id,
                    MessageController.ActionName.SECONDARY_BUTTON,
                    MessageAction(action = action, actionParams = actionParams),
                )
            }
        },
    )
}

private fun MessageController.onLinkPressed(id: String, action: String?, actionParams: Map<String, String>) {
    if (action != null) {
        onMessagePressed(
            id,
            MessageController.ActionName.LEARN_MORE_LINK,
            MessageAction(action = action, actionParams = actionParams),
        )
    }
}
