/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.experiments

import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.fragment.app.DialogFragment
import androidx.fragment.compose.content
import mozilla.components.service.nimbus.messaging.Message
import mozilla.components.service.nimbus.messaging.MessageContent
import org.mozilla.fenix.HomeActivity
import org.mozilla.fenix.R
import org.mozilla.fenix.experiments.view.ResearchSurfaceSurvey
import org.mozilla.fenix.ext.requireComponents
import org.mozilla.fenix.messaging.DefaultMessageController
import org.mozilla.fenix.messaging.FenixMessageSurfaceId
import org.mozilla.fenix.messaging.MessageController
import org.mozilla.fenix.messaging.MessageFragmentFeature
import org.mozilla.fenix.messaging.MessageFragmentFeature.Companion.getMessageIdFromArgs
import org.mozilla.fenix.messaging.onMarketingDataLearnMoreClicked
import org.mozilla.fenix.messaging.toMarketingDataPageState
import org.mozilla.fenix.messaging.toOnboardingPageState
import org.mozilla.fenix.messaging.toTermsOfServiceEventHandler
import org.mozilla.fenix.messaging.toTermsOfServicePageState
import org.mozilla.fenix.onboarding.continuous.CardContent
import org.mozilla.fenix.onboarding.view.MarketingDataOnboardingPage
import org.mozilla.fenix.onboarding.view.TermsOfServiceOnboardingPage
import org.mozilla.fenix.theme.FirefoxTheme

/**
 * Dialog displaying the fullscreen research surface message.
 *
 * The dialog displays the message to show for the [FenixMessageSurfaceId.SURVEY] surface. It is shown and dismissed by
 * a [MessageFragmentFeature] and it does not dismiss itself.
 */
class ResearchSurfaceDialogFragment : DialogFragment() {
    private val messageController by lazy {
        DefaultMessageController(
            appStore = requireComponents.appStore,
            messagingController = requireComponents.nimbus.messaging,
            processIntent = { intent -> intent?.let { (activity as? HomeActivity)?.processIntent(it) } },
        )
    }

    private val message: Message? by lazy {
        requireComponents.appStore.state.messaging.messageToShow[FenixMessageSurfaceId.SURVEY]?.takeIf {
            it.id == getMessageIdFromArgs()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val message = message
        val style =
            when (message?.content) {
                MessageContent.ONBOARDING_CARD -> R.style.OnboardingCardDialogStyle
                MessageContent.DEFAULT,
                MessageContent.ONBOARDING_CARD_TOU,
                MessageContent.ONBOARDING_CARD_MARKETING,
                null -> R.style.ResearchSurfaceDialogStyle
            }
        setStyle(STYLE_NO_TITLE, style)
        isCancelable = false

        if (message != null && savedInstanceState == null) {
            messageController.onMessageDisplayed(message.id)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ) = content {
        message?.let {
            FirefoxTheme {
                when (it.content) {
                    MessageContent.DEFAULT ->
                        ResearchSurfaceSurvey(
                            messageText = it.text,
                            onAcceptButtonText = it.buttonLabel ?: getString(R.string.preferences_take_survey),
                            onDismissButtonText = getString(R.string.preferences_not_take_survey),
                            onDismiss = { messageController.onMessageDismissed(it.id) },
                            onAccept = {
                                messageController.onMessagePressed(
                                    it.id,
                                    MessageController.ActionName.PRIMARY_BUTTON,
                                    it.messageAction,
                                )
                            },
                        )

                    MessageContent.ONBOARDING_CARD ->
                        it.toOnboardingPageState(messageController)?.let { pageState ->
                            CardContent(
                                pageState = pageState,
                                onCloseButtonClicked = { messageController.onMessageDismissed(it.id) },
                                removeDialogView = {},
                            )
                        }

                    MessageContent.ONBOARDING_CARD_TOU -> {
                        val pageState = it.toTermsOfServicePageState(messageController)
                        val eventHandler = it.toTermsOfServiceEventHandler(messageController)
                        if (pageState != null && eventHandler != null) {
                            FullscreenOnboardingPage { TermsOfServiceOnboardingPage(pageState, eventHandler) }
                        }
                    }

                    MessageContent.ONBOARDING_CARD_MARKETING ->
                        it.toMarketingDataPageState(messageController)?.let { pageState ->
                            FullscreenOnboardingPage {
                                MarketingDataOnboardingPage(
                                    state = pageState,
                                    onMarketingDataLearnMoreClick = {
                                        it.onMarketingDataLearnMoreClicked(messageController)
                                    },
                                    onMarketingOptInToggle = {},
                                    onMarketingDataContinueClick = { pageState.primaryButton.onClick() },
                                    onMarketingDataSkipClick = { pageState.secondaryButton?.onClick?.invoke() },
                                )
                            }
                        }
                }
            }
        }
    }
}

@Composable
private fun FullscreenOnboardingPage(page: @Composable () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().systemBarsPadding().padding(FirefoxTheme.layout.space.static200),
        contentAlignment = Alignment.Center,
    ) {
        page()
    }
}
