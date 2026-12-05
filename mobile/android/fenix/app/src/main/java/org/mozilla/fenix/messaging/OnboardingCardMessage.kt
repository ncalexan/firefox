/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.messaging

import mozilla.components.service.nimbus.messaging.Message
import mozilla.components.service.nimbus.messaging.MessageAction
import org.mozilla.fenix.R
import org.mozilla.fenix.onboarding.view.Action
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
        primaryButton =
            Action(
                text = buttonLabel.orEmpty(),
                onClick = {
                    messageController.onMessagePressed(id, MessageController.ActionName.PRIMARY_BUTTON, messageAction)
                },
            ),
        secondaryButton =
            config.secondaryButtonLabel?.let { label ->
                Action(
                    text = label,
                    onClick = {
                        val action = config.secondaryButtonAction
                        if (action == null) {
                            messageController.onMessageDismissed(id)
                        } else {
                            messageController.onMessagePressed(
                                id,
                                MessageController.ActionName.SECONDARY_BUTTON,
                                MessageAction(action = action, actionParams = config.secondaryButtonActionParams),
                            )
                        }
                    },
                )
            },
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
        primaryButton =
            Action(
                text = buttonLabel.orEmpty(),
                onClick = {
                    messageController.onMessagePressed(id, MessageController.ActionName.PRIMARY_BUTTON, messageAction)
                },
            ),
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

private fun MessageController.onLinkPressed(id: String, action: String?, actionParams: Map<String, String>) {
    if (action != null) {
        onMessagePressed(
            id,
            MessageController.ActionName.LEARN_MORE_LINK,
            MessageAction(action = action, actionParams = actionParams),
        )
    }
}
