/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.messaging

import mozilla.components.service.nimbus.messaging.Message
import mozilla.components.service.nimbus.messaging.MessageAction
import org.mozilla.fenix.onboarding.view.Action
import org.mozilla.fenix.onboarding.view.OnboardingPageState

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
