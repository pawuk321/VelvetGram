package org.telegram.messenger.velvet;

import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessagesController;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_account;
import org.telegram.tgnet.tl.TL_stories;

/**
 * AyuGram-grade Ghost Mode engine for VelvetGram.
 *
 * Intercepts outgoing MTProto read receipts, online status updates, typing/recording indicators,
 * and story views centrally before serialization in {@link ConnectionsManager}, plus coordinates
 * automatic offline pings and optional read-on-send after sending messages.
 *
 * All request classification and peer-extraction logic is pure Java and unit-testable without native Telegram bindings.
 */
public final class VelvetGhostEngine {

    public enum RequestDecision {
        /** Let the request proceed normally. */
        ALLOW,
        /** Block the request completely so it is never sent to Telegram servers. */
        BLOCK,
        /** Allow the request (a message send), then immediately follow up with an offline ping. */
        ALLOW_AND_SEND_OFFLINE
    }

    private static volatile long readOnSendBypassDialogId = 0L;
    private static volatile long readOnSendBypassUntilMs = 0L;

    private VelvetGhostEngine() {
    }

    public static boolean isGhostActive() {
        return VelvetConfig.ghostModeEnabled;
    }

    public static boolean shouldBlockMessageReadLocally() {
        return VelvetConfig.ghostModeEnabled && VelvetConfig.ghostDontReadMessages;
    }

    public static boolean shouldBlockStoryReadLocally() {
        return VelvetConfig.ghostModeEnabled && VelvetConfig.ghostDontReadStories;
    }

    public static boolean shouldBlockTypingLocally() {
        return VelvetConfig.ghostModeEnabled && VelvetConfig.ghostDontSendTyping;
    }

    public static boolean shouldForceOfflineLocally() {
        return VelvetConfig.ghostModeEnabled && VelvetConfig.ghostDontSendOnline;
    }

    /**
     * Temporarily permits a single dialog's read receipt when the user sends a message
     * and {@link VelvetConfig#ghostReadOnSend} is enabled.
     */
    public static void allowReadForDialogTemporarily(long dialogId, long nowMs) {
        if (dialogId != 0L) {
            readOnSendBypassDialogId = dialogId;
            readOnSendBypassUntilMs = nowMs + 3000L;
        }
    }

    public static boolean isReadTemporarilyAllowed(long dialogId, long nowMs) {
        return dialogId != 0L
                && readOnSendBypassDialogId == dialogId
                && nowMs <= readOnSendBypassUntilMs;
    }

    public static void clearTemporaryReadBypass() {
        readOnSendBypassDialogId = 0L;
        readOnSendBypassUntilMs = 0L;
    }

    /**
     * Extracts the target dialogId from an outgoing {@link TLRPC.InputPeer}.
     * Pure Java — safe to call in unit tests.
     */
    public static long dialogIdFromInputPeer(TLRPC.InputPeer peer) {
        if (peer == null) {
            return 0L;
        }
        if (peer.user_id != 0L) {
            return peer.user_id;
        }
        if (peer.channel_id != 0L) {
            return -peer.channel_id;
        }
        if (peer.chat_id != 0L) {
            return -peer.chat_id;
        }
        return 0L;
    }

    /**
     * Extracts the target dialogId from an outgoing message-send TL request, or {@code 0L} if unknown.
     */
    public static long extractDialogIdFromSendRequest(TLObject request) {
        if (request instanceof TLRPC.TL_messages_sendMessage) {
            return dialogIdFromInputPeer(((TLRPC.TL_messages_sendMessage) request).peer);
        }
        if (request instanceof TLRPC.TL_messages_sendMedia) {
            return dialogIdFromInputPeer(((TLRPC.TL_messages_sendMedia) request).peer);
        }
        if (request instanceof TLRPC.TL_messages_sendMultiMedia) {
            return dialogIdFromInputPeer(((TLRPC.TL_messages_sendMultiMedia) request).peer);
        }
        if (request instanceof TLRPC.TL_messages_forwardMessages) {
            return dialogIdFromInputPeer(((TLRPC.TL_messages_forwardMessages) request).to_peer);
        }
        if (request instanceof TLRPC.TL_messages_sendInlineBotResult) {
            return dialogIdFromInputPeer(((TLRPC.TL_messages_sendInlineBotResult) request).peer);
        }
        if (request instanceof TLRPC.TL_messages_sendEncrypted) {
            TLRPC.TL_inputEncryptedChat peer = ((TLRPC.TL_messages_sendEncrypted) request).peer;
            return peer != null ? DialogObject.makeEncryptedDialogId(peer.chat_id) : 0L;
        }
        if (request instanceof TLRPC.TL_messages_sendEncryptedFile) {
            TLRPC.TL_inputEncryptedChat peer = ((TLRPC.TL_messages_sendEncryptedFile) request).peer;
            return peer != null ? DialogObject.makeEncryptedDialogId(peer.chat_id) : 0L;
        }
        if (request instanceof TLRPC.TL_messages_sendEncryptedService) {
            TLRPC.TL_inputEncryptedChat peer = ((TLRPC.TL_messages_sendEncryptedService) request).peer;
            return peer != null ? DialogObject.makeEncryptedDialogId(peer.chat_id) : 0L;
        }
        return 0L;
    }

    /**
     * Extracts the target dialogId from an outgoing read-receipt TL request, or {@code 0L} if unknown.
     */
    public static long extractDialogIdFromReadRequest(TLObject request) {
        if (request instanceof TLRPC.TL_messages_readHistory) {
            return dialogIdFromInputPeer(((TLRPC.TL_messages_readHistory) request).peer);
        }
        if (request instanceof TLRPC.TL_channels_readHistory) {
            TLRPC.InputChannel ch = ((TLRPC.TL_channels_readHistory) request).channel;
            return ch != null && ch.channel_id != 0L ? -ch.channel_id : 0L;
        }
        if (request instanceof TLRPC.TL_channels_readMessageContents) {
            TLRPC.InputChannel ch = ((TLRPC.TL_channels_readMessageContents) request).channel;
            return ch != null && ch.channel_id != 0L ? -ch.channel_id : 0L;
        }
        if (request instanceof TLRPC.TL_messages_readEncryptedHistory) {
            TLRPC.TL_inputEncryptedChat peer = ((TLRPC.TL_messages_readEncryptedHistory) request).peer;
            return peer != null ? DialogObject.makeEncryptedDialogId(peer.chat_id) : 0L;
        }
        if (request instanceof TLRPC.TL_messages_readDiscussion) {
            return dialogIdFromInputPeer(((TLRPC.TL_messages_readDiscussion) request).peer);
        }
        if (request instanceof TLRPC.TL_messages_readSavedHistory) {
            return dialogIdFromInputPeer(((TLRPC.TL_messages_readSavedHistory) request).peer);
        }
        if (request instanceof TLRPC.TL_messages_readMentions) {
            return dialogIdFromInputPeer(((TLRPC.TL_messages_readMentions) request).peer);
        }
        if (request instanceof TLRPC.TL_messages_readReactions) {
            return dialogIdFromInputPeer(((TLRPC.TL_messages_readReactions) request).peer);
        }
        return 0L;
    }

    /**
     * Classifies an outgoing MTProto request under current {@link VelvetConfig} Ghost Mode flags.
     */
    public static RequestDecision evaluateOutgoingRequest(TLObject request) {
        return evaluateOutgoingRequest(request, System.currentTimeMillis());
    }

    /**
     * Deterministic overload for unit testing.
     */
    public static RequestDecision evaluateOutgoingRequest(TLObject request, long nowMs) {
        if (request == null || !VelvetConfig.ghostModeEnabled) {
            return RequestDecision.ALLOW;
        }

        // 1. Online status pings: block offline=false; always allow offline=true
        if (request instanceof TL_account.updateStatus) {
            TL_account.updateStatus status = (TL_account.updateStatus) request;
            if (!status.offline && VelvetConfig.ghostDontSendOnline) {
                return RequestDecision.BLOCK;
            }
            return RequestDecision.ALLOW;
        }

        // 2. Typing / recording / uploading indicators
        if (request instanceof TLRPC.TL_messages_setTyping
                || request instanceof TLRPC.TL_messages_setEncryptedTyping) {
            return VelvetConfig.ghostDontSendTyping ? RequestDecision.BLOCK : RequestDecision.ALLOW;
        }

        // 3. Story read receipts & view increments
        if (request instanceof TL_stories.TL_stories_readStories
                || request instanceof TL_stories.TL_stories_incrementStoryViews) {
            return VelvetConfig.ghostDontReadStories ? RequestDecision.BLOCK : RequestDecision.ALLOW;
        }

        // 4. Message read receipts (chats, channels, secret chats, discussions, voice/video contents, mentions, reactions, saved)
        if (isMessageReadRequest(request)) {
            if (!VelvetConfig.ghostDontReadMessages) {
                return RequestDecision.ALLOW;
            }
            if (VelvetConfig.ghostReadOnSend && nowMs <= readOnSendBypassUntilMs && readOnSendBypassDialogId != 0L) {
                long reqDialogId = extractDialogIdFromReadRequest(request);
                // If peer is known, only allow reading the exact dialog we just replied to
                if (reqDialogId == 0L || reqDialogId == readOnSendBypassDialogId) {
                    return RequestDecision.ALLOW;
                }
            }
            return RequestDecision.BLOCK;
        }

        // 5. Outgoing messages: Telegram automatically sets the sender online server-side,
        //    so schedule an immediate offline ping when ghostOfflineAfterSend is active.
        if (isMessageSendRequest(request)) {
            if (VelvetConfig.ghostOfflineAfterSend) {
                return RequestDecision.ALLOW_AND_SEND_OFFLINE;
            }
            return RequestDecision.ALLOW;
        }

        return RequestDecision.ALLOW;
    }

    public static boolean isMessageReadRequest(TLObject request) {
        return request instanceof TLRPC.TL_messages_readHistory
                || request instanceof TLRPC.TL_channels_readHistory
                || request instanceof TLRPC.TL_messages_readEncryptedHistory
                || request instanceof TLRPC.TL_messages_readMessageContents
                || request instanceof TLRPC.TL_channels_readMessageContents
                || request instanceof TLRPC.TL_messages_readDiscussion
                || request instanceof TLRPC.TL_messages_readSavedHistory
                || request instanceof TLRPC.TL_messages_readMentions
                || request instanceof TLRPC.TL_messages_readReactions;
    }

    public static boolean isMessageSendRequest(TLObject request) {
        return request instanceof TLRPC.TL_messages_sendMessage
                || request instanceof TLRPC.TL_messages_sendMedia
                || request instanceof TLRPC.TL_messages_sendMultiMedia
                || request instanceof TLRPC.TL_messages_forwardMessages
                || request instanceof TLRPC.TL_messages_sendInlineBotResult
                || request instanceof TLRPC.TL_messages_sendEncrypted
                || request instanceof TLRPC.TL_messages_sendEncryptedFile
                || request instanceof TLRPC.TL_messages_sendEncryptedService;
    }

    /**
     * Marks a dialog as read right after the user sends a message when {@link VelvetConfig#ghostReadOnSend}
     * is active, bypassing Ghost Mode's read block strictly for {@code dialogId}.
     */
    public static void markDialogReadAfterSend(int currentAccount, long dialogId) {
        if (!VelvetConfig.ghostModeEnabled || !VelvetConfig.ghostReadOnSend || dialogId == 0L) {
            return;
        }
        try {
            MessagesController mc = MessagesController.getInstance(currentAccount);
            if (mc == null) {
                return;
            }
            TLRPC.Dialog dialog = mc.dialogs_dict.get(dialogId);
            if (dialog != null && (dialog.unread_count > 0 || dialog.unread_mark)) {
                allowReadForDialogTemporarily(dialogId, System.currentTimeMillis());
                mc.markDialogAsRead(
                        dialogId,
                        dialog.top_message,
                        dialog.top_message,
                        dialog.last_message_date,
                        false,
                        0,
                        dialog.unread_count,
                        true,
                        0
                );
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * Immediately notifies Telegram servers that this account is offline.
     * Safe to invoke when enabling Ghost Mode or after sending a message.
     */
    public static void sendOfflineStatusNow(int currentAccount) {
        try {
            TL_account.updateStatus req = new TL_account.updateStatus();
            req.offline = true;
            ConnectionsManager.getInstance(currentAccount).sendRequest(req, null);
        } catch (Throwable ignored) {
        }
    }

    /**
     * Toggles Ghost Mode on/off, persists config, and immediately pushes offline status when enabled.
     */
    public static boolean toggleGhostMode(int currentAccount) {
        VelvetConfig.ghostModeEnabled = !VelvetConfig.ghostModeEnabled;
        VelvetConfig.saveConfig();
        if (VelvetConfig.ghostModeEnabled && VelvetConfig.ghostDontSendOnline) {
            sendOfflineStatusNow(currentAccount);
        }
        return VelvetConfig.ghostModeEnabled;
    }
}
