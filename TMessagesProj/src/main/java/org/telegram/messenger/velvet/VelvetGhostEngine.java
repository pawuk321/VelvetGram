package org.telegram.messenger.velvet;

import android.content.Context;
import android.content.SharedPreferences;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.Vector;
import org.telegram.tgnet.tl.TL_account;
import org.telegram.tgnet.tl.TL_stories;

import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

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

    private static final String GHOST_READS_PREFS = "velvet_ghost_reads";
    private static final long SELF_STATUS_REFRESH_THROTTLE_MS = 15_000L;
    private static volatile long readOnSendBypassDialogId = 0L;
    private static volatile long readOnSendBypassUntilMs = 0L;
    private static final long[] lastSelfStatusRefreshMs = new long[UserConfig.MAX_ACCOUNT_COUNT];
    private static final int[] lastKnownSelfOfflineSec = new int[UserConfig.MAX_ACCOUNT_COUNT];
    private static final ConcurrentHashMap<Long, Integer> ghostLocallyReadMaxIds = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Long, Integer> ghostLocallyReadSecretDates = new ConcurrentHashMap<>();
    private static volatile boolean ghostReadsLoadedFromDisk = false;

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
     * When Ghost Mode hides online status, self profile & user cells must display the account's
     * real last-seen timestamp from Telegram rather than hardcoding "Online".
     */
    public static boolean shouldShowRealSelfLastSeen() {
        return shouldForceOfflineLocally();
    }

    public static boolean isSelfUser(int currentAccount, TLRPC.User user) {
        if (user == null) {
            return false;
        }
        try {
            return user.self || user.id == UserConfig.getInstance(currentAccount).getClientUserId();
        } catch (Throwable ignored) {
            return user.self;
        }
    }

    public static int getLastKnownSelfOfflineSec(int currentAccount) {
        if (currentAccount < 0 || currentAccount >= lastKnownSelfOfflineSec.length) {
            return 0;
        }
        return lastKnownSelfOfflineSec[currentAccount];
    }

    public static void recordSelfOfflineSec(int currentAccount, int wasOnlineSec) {
        if (currentAccount >= 0 && currentAccount < lastKnownSelfOfflineSec.length && wasOnlineSec > 0) {
            lastKnownSelfOfflineSec[currentAccount] = wasOnlineSec;
        }
    }

    public static void clearSelfOfflineCache() {
        for (int i = 0; i < lastKnownSelfOfflineSec.length; i++) {
            lastKnownSelfOfflineSec[i] = 0;
            lastSelfStatusRefreshMs[i] = 0L;
        }
    }

    /**
     * Pure-Java resolver for the effective {@code status.expires} timestamp of the current user
     * under Ghost Mode. Never fabricates "Online" ({@code > currentTimeSec}) when Ghost Mode is
     * hiding online presence; preserves authentic {@link TLRPC.TL_userStatusOffline} timestamps
     * returned by Telegram servers.
     */
    public static int resolveEffectiveSelfStatusExpires(
            TLRPC.UserStatus status,
            int currentTimeSec,
            int cachedOfflineSec,
            boolean ghostForceOffline) {
        if (status == null) {
            if (ghostForceOffline && cachedOfflineSec > 0) {
                return Math.min(cachedOfflineSec, currentTimeSec);
            }
            return 0;
        }
        if (!ghostForceOffline) {
            return status.expires;
        }
        if (status instanceof TLRPC.TL_userStatusOffline && status.expires > 0) {
            return Math.min(status.expires, currentTimeSec);
        }
        if (status.expires > currentTimeSec) {
            if (cachedOfflineSec > 0) {
                return Math.min(cachedOfflineSec, currentTimeSec);
            }
            return currentTimeSec;
        }
        if (status instanceof TLRPC.TL_userStatusOnline && status.expires > 0) {
            // Expired online status from an earlier session: prefer exact cached was_online,
            // otherwise preserve the real past expiry timestamp rather than fabricating "just now".
            if (cachedOfflineSec > 0) {
                return Math.min(cachedOfflineSec, currentTimeSec);
            }
            return status.expires;
        }
        if (status.expires == 0 && cachedOfflineSec > 0) {
            return Math.min(cachedOfflineSec, currentTimeSec);
        }
        return status.expires;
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

    private static void ensureGhostReadsLoaded() {
        if (ghostReadsLoadedFromDisk) {
            return;
        }
        ghostReadsLoadedFromDisk = true;
        try {
            Context ctx = ApplicationLoader.applicationContext;
            if (ctx == null) {
                return;
            }
            SharedPreferences prefs = ctx.getSharedPreferences(GHOST_READS_PREFS, Context.MODE_PRIVATE);
            Map<String, ?> all = prefs.getAll();
            if (all != null) {
                for (Map.Entry<String, ?> entry : all.entrySet()) {
                    String key = entry.getKey();
                    Object val = entry.getValue();
                    if (key == null || !(val instanceof Integer)) {
                        continue;
                    }
                    int v = (Integer) val;
                    if (v <= 0) {
                        continue;
                    }
                    if (key.startsWith("d_")) {
                        long did = Long.parseLong(key.substring(2));
                        ghostLocallyReadMaxIds.putIfAbsent(did, v);
                    } else if (key.startsWith("s_")) {
                        long did = Long.parseLong(key.substring(2));
                        ghostLocallyReadSecretDates.putIfAbsent(did, v);
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static void persistGhostReadPref(String key, int value) {
        try {
            Context ctx = ApplicationLoader.applicationContext;
            if (ctx == null) {
                return;
            }
            SharedPreferences prefs = ctx.getSharedPreferences(GHOST_READS_PREFS, Context.MODE_PRIVATE);
            if (value > 0) {
                prefs.edit().putInt(key, value).apply();
            } else {
                prefs.edit().remove(key).apply();
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * Records that messages up to {@code maxId} in {@code dialogId} were cleared locally while
     * Ghost Mode blocked the server read receipt, so explicit "Mark as Read", "Read on Reply",
     * and post-restart dialog syncs keep unread markers cleanly hidden until newer messages arrive.
     */
    public static void recordGhostLocalRead(long dialogId, int maxId) {
        if (dialogId == 0L || maxId <= 0) {
            return;
        }
        ensureGhostReadsLoaded();
        Integer prev = ghostLocallyReadMaxIds.get(dialogId);
        if (prev == null || maxId > prev) {
            ghostLocallyReadMaxIds.put(dialogId, maxId);
            persistGhostReadPref("d_" + dialogId, maxId);
        }
    }

    public static void recordGhostLocalReadSecret(long dialogId, int maxDate) {
        if (dialogId == 0L || maxDate <= 0) {
            return;
        }
        ensureGhostReadsLoaded();
        Integer prev = ghostLocallyReadSecretDates.get(dialogId);
        if (prev == null || maxDate > prev) {
            ghostLocallyReadSecretDates.put(dialogId, maxDate);
            persistGhostReadPref("s_" + dialogId, maxDate);
        }
    }

    public static boolean hasGhostLocalRead(long dialogId) {
        if (dialogId == 0L) {
            return false;
        }
        ensureGhostReadsLoaded();
        return ghostLocallyReadMaxIds.containsKey(dialogId) || ghostLocallyReadSecretDates.containsKey(dialogId);
    }

    public static int getGhostLocalReadMaxId(long dialogId) {
        if (dialogId == 0L) {
            return 0;
        }
        ensureGhostReadsLoaded();
        Integer v = ghostLocallyReadMaxIds.get(dialogId);
        return v != null ? v : 0;
    }

    public static int getGhostLocalReadSecretDate(long dialogId) {
        if (dialogId == 0L) {
            return 0;
        }
        ensureGhostReadsLoaded();
        Integer v = ghostLocallyReadSecretDates.get(dialogId);
        return v != null ? v : 0;
    }

    public static void clearGhostLocalRead(long dialogId) {
        if (dialogId != 0L) {
            ghostLocallyReadMaxIds.remove(dialogId);
            ghostLocallyReadSecretDates.remove(dialogId);
            persistGhostReadPref("d_" + dialogId, 0);
            persistGhostReadPref("s_" + dialogId, 0);
        }
    }

    public static void clearAllGhostLocalReads() {
        ghostLocallyReadMaxIds.clear();
        ghostLocallyReadSecretDates.clear();
        ghostReadsLoadedFromDisk = false;
        try {
            Context ctx = ApplicationLoader.applicationContext;
            if (ctx != null) {
                ctx.getSharedPreferences(GHOST_READS_PREFS, Context.MODE_PRIVATE).edit().clear().apply();
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * Reconciles a server-synced {@link TLRPC.Dialog}'s unread counters against locally ghost-viewed
     * messages so restarting the app or refreshing dialogs never brings back unread badges for
     * messages already viewed in Ghost Mode, while allowing newer incoming messages to appear unread.
     */
    public static boolean reconcileDialogUnreadWithGhostLocalRead(TLRPC.Dialog dialog) {
        if (!shouldBlockMessageReadLocally() || dialog == null || dialog.id == 0L) {
            return false;
        }
        if (DialogObject.isEncryptedDialog(dialog.id)) {
            int ghostDate = getGhostLocalReadSecretDate(dialog.id);
            if (ghostDate <= 0) {
                return false;
            }
            if (dialog.last_message_date > 0 && ghostDate >= dialog.last_message_date) {
                dialog.unread_count = 0;
                dialog.unread_mark = false;
                return true;
            }
            return false;
        }
        int ghostMax = getGhostLocalReadMaxId(dialog.id);
        if (ghostMax <= 0) {
            return false;
        }
        if (dialog.read_inbox_max_id >= ghostMax) {
            // Server has already marked up to ghostMax as read (e.g., from another device or explicit read)
            clearGhostLocalRead(dialog.id);
            return false;
        }
        if (dialog.top_message > 0 && ghostMax >= dialog.top_message) {
            dialog.unread_count = 0;
            dialog.unread_mark = false;
            dialog.read_inbox_max_id = Math.max(dialog.read_inbox_max_id, ghostMax);
            return true;
        }
        if (dialog.top_message > ghostMax) {
            dialog.read_inbox_max_id = Math.max(dialog.read_inbox_max_id, ghostMax);
            if (dialog.unread_count > 0) {
                int maxPossibleUnread = Math.max(1, dialog.top_message - ghostMax);
                if (dialog.unread_count > maxPossibleUnread) {
                    dialog.unread_count = maxPossibleUnread;
                }
            }
            return true;
        }
        return false;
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
            TLRPC.TL_messages_readSavedHistory saved = (TLRPC.TL_messages_readSavedHistory) request;
            long parentId = dialogIdFromInputPeer(saved.parent_peer);
            return parentId != 0L ? parentId : dialogIdFromInputPeer(saved.peer);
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
            if (nowMs <= readOnSendBypassUntilMs && readOnSendBypassDialogId != 0L) {
                long reqDialogId = extractDialogIdFromReadRequest(request);
                // If peer is known, only allow reading the exact dialog explicitly approved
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
            boolean hadLocalGhostRead = hasGhostLocalRead(dialogId);
            if (dialog != null && (dialog.unread_count > 0 || dialog.unread_mark || hadLocalGhostRead)) {
                boolean encrypted = DialogObject.isEncryptedDialog(dialogId);
                int targetMaxId = encrypted ? dialog.top_message : Math.max(dialog.top_message, getGhostLocalReadMaxId(dialogId));
                int targetDate = encrypted ? Math.max(dialog.last_message_date, getGhostLocalReadSecretDate(dialogId)) : dialog.last_message_date;
                if ((encrypted && targetDate > 0) || (!encrypted && targetMaxId > 0)) {
                    allowReadForDialogTemporarily(dialogId, System.currentTimeMillis());
                    clearGhostLocalRead(dialogId);
                    mc.markDialogAsRead(
                            dialogId,
                            encrypted ? 0 : targetMaxId,
                            targetMaxId,
                            targetDate,
                            false,
                            0,
                            dialog.unread_count,
                            true,
                            0
                    );
                }
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * Explicitly sends a real read receipt to Telegram servers up to {@code messageId} in
     * {@code dialogId} while Ghost Mode is active, so the recipient sees the messages as read.
     */
    public static void sendExplicitReadReceipt(
            int currentAccount,
            long dialogId,
            long threadId,
            int messageId,
            int messageDate) {
        if (dialogId == 0L || messageId == 0) {
            return;
        }
        try {
            MessagesController mc = MessagesController.getInstance(currentAccount);
            if (mc == null) {
                return;
            }
            boolean encrypted = DialogObject.isEncryptedDialog(dialogId);
            int maxPos = encrypted ? 0 : Math.max(1, messageId);
            int maxNeg = encrypted ? messageId : Math.max(1, messageId);
            int date = messageDate;
            if (date <= 0) {
                TLRPC.Dialog dialog = mc.dialogs_dict.get(dialogId);
                if (dialog != null) {
                    date = dialog.last_message_date;
                }
            }
            if (date <= 0) {
                date = ConnectionsManager.getInstance(currentAccount).getCurrentTime();
            }
            allowReadForDialogTemporarily(dialogId, System.currentTimeMillis());
            if (encrypted) {
                if (date >= getGhostLocalReadSecretDate(dialogId)) {
                    clearGhostLocalRead(dialogId);
                }
            } else if (maxPos >= getGhostLocalReadMaxId(dialogId)) {
                clearGhostLocalRead(dialogId);
            }
            mc.markDialogAsRead(
                    dialogId,
                    maxPos,
                    maxNeg,
                    date,
                    false,
                    threadId,
                    0,
                    true,
                    0
            );
        } catch (Throwable ignored) {
        }
    }

    /**
     * Fetches the current user's authentic server-side {@link TLRPC.UserStatus} ({@code was_online})
     * via {@code users.getUsers(inputUserSelf)} without triggering online status.
     */
    public static void refreshSelfStatusFromServer(int currentAccount, boolean force) {
        if (currentAccount < 0 || currentAccount >= lastSelfStatusRefreshMs.length) {
            return;
        }
        long nowMs = System.currentTimeMillis();
        if (!force && nowMs - lastSelfStatusRefreshMs[currentAccount] < SELF_STATUS_REFRESH_THROTTLE_MS) {
            return;
        }
        lastSelfStatusRefreshMs[currentAccount] = nowMs;
        try {
            TLRPC.TL_users_getUsers req = new TLRPC.TL_users_getUsers();
            req.id.add(new TLRPC.TL_inputUserSelf());
            ConnectionsManager.getInstance(currentAccount).sendRequest(req, (res, err) -> {
                if (err != null || !(res instanceof Vector)) {
                    return;
                }
                ArrayList<Object> objects = ((Vector) res).objects;
                ArrayList<TLRPC.User> users = new ArrayList<>(1);
                for (int i = 0; i < objects.size(); i++) {
                    if (objects.get(i) instanceof TLRPC.User) {
                        TLRPC.User self = (TLRPC.User) objects.get(i);
                        if (self.status instanceof TLRPC.TL_userStatusOffline && self.status.expires > 0) {
                            recordSelfOfflineSec(currentAccount, self.status.expires);
                        }
                        users.add(self);
                    }
                }
                if (!users.isEmpty()) {
                    MessagesController mc = MessagesController.getInstance(currentAccount);
                    if (mc != null) {
                        mc.putUsers(users, false);
                    }
                    notifySelfStatusChanged(currentAccount);
                }
            });
        } catch (Throwable ignored) {
        }
    }

    private static void notifySelfStatusChanged(int currentAccount) {
        try {
            AndroidUtilities.runOnUIThread(() -> {
                NotificationCenter.getInstance(currentAccount)
                        .postNotificationName(NotificationCenter.updateInterfaces, MessagesController.UPDATE_MASK_STATUS);
            });
        } catch (Throwable ignored) {
        }
    }

    /**
     * Immediately notifies Telegram servers that this account is offline and refreshes the real
     * {@code was_online} timestamp from Telegram so self profile reflects the true last seen time.
     */
    public static void sendOfflineStatusNow(int currentAccount) {
        try {
            TL_account.updateStatus req = new TL_account.updateStatus();
            req.offline = true;
            ConnectionsManager.getInstance(currentAccount).sendRequest(req, (res, err) -> {
                if (err == null) {
                    try {
                        int serverNow = ConnectionsManager.getInstance(currentAccount).getCurrentTime();
                        MessagesController mc = MessagesController.getInstance(currentAccount);
                        long selfId = UserConfig.getInstance(currentAccount).getClientUserId();
                        TLRPC.User self = mc != null ? mc.getUser(selfId) : null;
                        if (self != null && self.status != null && self.status.expires > serverNow) {
                            TLRPC.TL_userStatusOffline offline = new TLRPC.TL_userStatusOffline();
                            offline.expires = serverNow;
                            self.status = offline;
                            recordSelfOfflineSec(currentAccount, serverNow);
                            notifySelfStatusChanged(currentAccount);
                        }
                    } catch (Throwable ignored) {
                    }
                    refreshSelfStatusFromServer(currentAccount, true);
                }
            });
        } catch (Throwable ignored) {
        }
    }

    /**
     * Toggles Ghost Mode on/off, persists config, immediately pushes offline status when enabled,
     * and refreshes self profile status UI.
     */
    public static boolean toggleGhostMode(int currentAccount) {
        VelvetConfig.ghostModeEnabled = !VelvetConfig.ghostModeEnabled;
        VelvetConfig.saveConfig();
        if (VelvetConfig.ghostModeEnabled && VelvetConfig.ghostDontSendOnline) {
            sendOfflineStatusNow(currentAccount);
        }
        notifySelfStatusChanged(currentAccount);
        return VelvetConfig.ghostModeEnabled;
    }
}
