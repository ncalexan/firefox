/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.messaging

import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.map
import mozilla.components.lib.state.ext.flowScoped
import mozilla.components.service.nimbus.messaging.Message
import mozilla.components.service.nimbus.messaging.MessageSurfaceId
import mozilla.components.support.base.feature.LifecycleAwareFeature
import org.mozilla.fenix.components.AppStore

/**
 * Keeps the dialog shown in [fragmentManager] in agreement with [MessagingState.messageToShow] for [surface].
 *
 * When the message to show for [surface] changes, the dialog for the old message is dismissed and a dialog for the new
 * message is shown. When there is no message to show, no dialog is shown. The dialog does not dismiss itself: it
 * dispatches its interactions to the [AppStore], and this feature dismisses it when the message is consumed.
 *
 * On [start], a dialog that the [fragmentManager] restored, for example after a configuration change or process death,
 * is compared with the current state like any other dialog.
 *
 * @param appStore [AppStore] to observe.
 * @param surface The surface whose message is shown in the dialog.
 * @param fragmentManager [FragmentManager] in which to show the dialog. Its owner determines the scope of the dialog.
 * @param createDialog Return a new dialog for the message. The dialog can get the message ID with
 *   [getMessageIdFromArgs].
 * @param mainDispatcher [CoroutineDispatcher] on which to observe the [appStore].
 */
class MessageFragmentFeature(
    private val appStore: AppStore,
    private val surface: MessageSurfaceId,
    private val fragmentManager: FragmentManager,
    private val createDialog: (Message) -> DialogFragment,
    private val mainDispatcher: CoroutineDispatcher = Dispatchers.Main,
) : LifecycleAwareFeature {
    private var scope: CoroutineScope? = null

    private val tag = "MESSAGE_FRAGMENT_FEATURE_$surface"

    override fun start() {
        scope =
            appStore.flowScoped(dispatcher = mainDispatcher) { flow ->
                flow
                    .map { it.messaging.messageToShow[surface] }
                    .distinctUntilChangedBy { it?.id }
                    .collect { reconcile(it) }
            }
    }

    override fun stop() {
        scope?.cancel()
        scope = null
    }

    private fun reconcile(message: Message?) {
        val shown = fragmentManager.findFragmentByTag(tag) as? DialogFragment
        if (shown?.getMessageIdFromArgs() == message?.id) {
            return
        }
        shown?.dismissNow()
        if (message != null) {
            createDialog(message)
                .apply { arguments = (arguments ?: bundleOf()).apply { putString(ARG_MESSAGE_ID, message.id) } }
                .showNow(fragmentManager, tag)
        }
    }

    companion object {
        private const val ARG_MESSAGE_ID = "MESSAGE_FRAGMENT_FEATURE_MESSAGE_ID"

        /** Returns the ID of the message that a dialog shown by a [MessageFragmentFeature] displays. */
        fun Fragment.getMessageIdFromArgs(): String? = arguments?.getString(ARG_MESSAGE_ID)
    }
}
