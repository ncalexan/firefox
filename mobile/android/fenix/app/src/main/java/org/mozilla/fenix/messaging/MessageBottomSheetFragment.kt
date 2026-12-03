/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.messaging

import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.fragment.compose.content
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import mozilla.components.compose.base.button.FilledButton
import mozilla.components.service.nimbus.messaging.Message
import mozilla.components.service.nimbus.messaging.MessageSurfaceId
import org.mozilla.fenix.HomeActivity
import org.mozilla.fenix.ext.requireComponents
import org.mozilla.fenix.messaging.MessageFragmentFeature.Companion.getMessageIdFromArgs
import org.mozilla.fenix.theme.FirefoxTheme

/**
 * Bottom sheet displaying the message to show for a surface.
 *
 * It is shown and dismissed by a [MessageFragmentFeature]. When the user cancels the bottom sheet, for example by
 * swiping it away, the message is dismissed.
 */
class MessageBottomSheetFragment : BottomSheetDialogFragment() {
    private val surface: MessageSurfaceId by lazy { requireNotNull(requireArguments().getString(ARG_SURFACE)) }

    private val messageController by lazy {
        DefaultMessageController(
            appStore = requireComponents.appStore,
            messagingController = requireComponents.nimbus.messaging,
            processIntent = { intent -> intent?.let { (activity as? HomeActivity)?.processIntent(it) } },
        )
    }

    private val message: Message? by lazy {
        requireComponents.appStore.state.messaging.messageToShow[surface]?.takeIf { it.id == getMessageIdFromArgs() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val message = message
        if (message != null && savedInstanceState == null) {
            messageController.onMessageDisplayed(message.id)
        }
    }

    override fun onCancel(dialog: DialogInterface) {
        super.onCancel(dialog)
        getMessageIdFromArgs()?.let { messageController.onMessageDismissed(it) }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ) = content {
        message?.let {
            FirefoxTheme {
                MessageBottomSheet(
                    message = it,
                    onAccept = {
                        messageController.onMessagePressed(
                            it.id,
                            MessageController.ActionName.PRIMARY_BUTTON,
                            it.messageAction,
                        )
                    },
                )
            }
        }
    }

    companion object {
        private const val ARG_SURFACE = "MESSAGE_BOTTOM_SHEET_SURFACE"

        /**
         * Returns a new [MessageBottomSheetFragment] for the message to show for [surface].
         *
         * @param surface The surface whose message is shown in the bottom sheet.
         */
        fun newInstance(surface: MessageSurfaceId) =
            MessageBottomSheetFragment().apply { arguments = Bundle().apply { putString(ARG_SURFACE, surface) } }
    }
}

@Composable
private fun MessageBottomSheet(message: Message, onAccept: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(FirefoxTheme.layout.space.static200),
        verticalArrangement = Arrangement.spacedBy(FirefoxTheme.layout.space.static200),
    ) {
        message.title?.let { Text(text = it, style = FirefoxTheme.typography.headline6) }

        Text(text = message.text, style = FirefoxTheme.typography.body1)

        message.buttonLabel?.let {
            FilledButton(
                text = it,
                modifier = Modifier.fillMaxWidth(),
                onClick = onAccept,
            )
        }
    }
}
