package org.telegram.messenger.velvet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_account;
import org.telegram.tgnet.tl.TL_stories;

public class VelvetGhostEngineTest {

    @Before
    public void setUp() {
        VelvetConfig.ghostModeEnabled = false;
        VelvetConfig.ghostDontReadMessages = true;
        VelvetConfig.ghostDontReadStories = true;
        VelvetConfig.ghostDontSendOnline = true;
        VelvetConfig.ghostDontSendTyping = true;
        VelvetConfig.ghostOfflineAfterSend = true;
        VelvetConfig.ghostReadOnSend = false;
        VelvetGhostEngine.clearTemporaryReadBypass();
    }

    @After
    public void tearDown() {
        VelvetGhostEngine.clearTemporaryReadBypass();
        VelvetConfig.ghostModeEnabled = false;
    }

    @Test
    public void ghostOff_allowsEveryRequest() {
        VelvetConfig.ghostModeEnabled = false;
        TL_account.updateStatus online = new TL_account.updateStatus();
        online.offline = false;

        TLObject[] requests = new TLObject[] {
                online,
                new TLRPC.TL_messages_readHistory(),
                new TLRPC.TL_channels_readHistory(),
                new TLRPC.TL_messages_readEncryptedHistory(),
                new TLRPC.TL_messages_readMessageContents(),
                new TLRPC.TL_channels_readMessageContents(),
                new TLRPC.TL_messages_readDiscussion(),
                new TLRPC.TL_messages_readSavedHistory(),
                new TLRPC.TL_messages_setTyping(),
                new TLRPC.TL_messages_setEncryptedTyping(),
                new TL_stories.TL_stories_readStories(),
                new TL_stories.TL_stories_incrementStoryViews(),
                new TLRPC.TL_messages_sendMessage(),
                null
        };
        for (TLObject req : requests) {
            assertEquals(VelvetGhostEngine.RequestDecision.ALLOW,
                    VelvetGhostEngine.evaluateOutgoingRequest(req, 10_000L));
        }
        assertFalse(VelvetGhostEngine.shouldBlockMessageReadLocally());
        assertFalse(VelvetGhostEngine.shouldBlockStoryReadLocally());
        assertFalse(VelvetGhostEngine.shouldForceOfflineLocally());
        assertFalse(VelvetGhostEngine.shouldBlockTypingLocally());
    }

    @Test
    public void ghostOn_blocksAllReadTypingStoryAndOnlinePings_butAllowsOfflinePing() {
        VelvetConfig.ghostModeEnabled = true;

        // Online ping blocked
        TL_account.updateStatus online = new TL_account.updateStatus();
        online.offline = false;
        assertEquals(VelvetGhostEngine.RequestDecision.BLOCK,
                VelvetGhostEngine.evaluateOutgoingRequest(online, 10_000L));

        // Offline ping MUST always be allowed (prevents infinite loop / lets us go offline)
        TL_account.updateStatus offline = new TL_account.updateStatus();
        offline.offline = true;
        assertEquals(VelvetGhostEngine.RequestDecision.ALLOW,
                VelvetGhostEngine.evaluateOutgoingRequest(offline, 10_000L));

        // All 9 message read variants blocked
        assertEquals(VelvetGhostEngine.RequestDecision.BLOCK,
                VelvetGhostEngine.evaluateOutgoingRequest(new TLRPC.TL_messages_readHistory(), 10_000L));
        assertEquals(VelvetGhostEngine.RequestDecision.BLOCK,
                VelvetGhostEngine.evaluateOutgoingRequest(new TLRPC.TL_channels_readHistory(), 10_000L));
        assertEquals(VelvetGhostEngine.RequestDecision.BLOCK,
                VelvetGhostEngine.evaluateOutgoingRequest(new TLRPC.TL_messages_readEncryptedHistory(), 10_000L));
        assertEquals(VelvetGhostEngine.RequestDecision.BLOCK,
                VelvetGhostEngine.evaluateOutgoingRequest(new TLRPC.TL_messages_readMessageContents(), 10_000L));
        assertEquals(VelvetGhostEngine.RequestDecision.BLOCK,
                VelvetGhostEngine.evaluateOutgoingRequest(new TLRPC.TL_channels_readMessageContents(), 10_000L));
        assertEquals(VelvetGhostEngine.RequestDecision.BLOCK,
                VelvetGhostEngine.evaluateOutgoingRequest(new TLRPC.TL_messages_readDiscussion(), 10_000L));
        assertEquals(VelvetGhostEngine.RequestDecision.BLOCK,
                VelvetGhostEngine.evaluateOutgoingRequest(new TLRPC.TL_messages_readSavedHistory(), 10_000L));
        assertEquals(VelvetGhostEngine.RequestDecision.BLOCK,
                VelvetGhostEngine.evaluateOutgoingRequest(new TLRPC.TL_messages_readMentions(), 10_000L));
        assertEquals(VelvetGhostEngine.RequestDecision.BLOCK,
                VelvetGhostEngine.evaluateOutgoingRequest(new TLRPC.TL_messages_readReactions(), 10_000L));

        // Typing blocked
        assertEquals(VelvetGhostEngine.RequestDecision.BLOCK,
                VelvetGhostEngine.evaluateOutgoingRequest(new TLRPC.TL_messages_setTyping(), 10_000L));
        assertEquals(VelvetGhostEngine.RequestDecision.BLOCK,
                VelvetGhostEngine.evaluateOutgoingRequest(new TLRPC.TL_messages_setEncryptedTyping(), 10_000L));

        // Story views blocked
        assertEquals(VelvetGhostEngine.RequestDecision.BLOCK,
                VelvetGhostEngine.evaluateOutgoingRequest(new TL_stories.TL_stories_readStories(), 10_000L));
        assertEquals(VelvetGhostEngine.RequestDecision.BLOCK,
                VelvetGhostEngine.evaluateOutgoingRequest(new TL_stories.TL_stories_incrementStoryViews(), 10_000L));

        assertTrue(VelvetGhostEngine.shouldBlockMessageReadLocally());
        assertTrue(VelvetGhostEngine.shouldBlockStoryReadLocally());
        assertTrue(VelvetGhostEngine.shouldForceOfflineLocally());
        assertTrue(VelvetGhostEngine.shouldBlockTypingLocally());
    }

    @Test
    public void ghostOn_sendMessageTriggersOfflineAfterSend_whenEnabled() {
        VelvetConfig.ghostModeEnabled = true;
        VelvetConfig.ghostOfflineAfterSend = true;

        assertEquals(VelvetGhostEngine.RequestDecision.ALLOW_AND_SEND_OFFLINE,
                VelvetGhostEngine.evaluateOutgoingRequest(new TLRPC.TL_messages_sendMessage(), 10_000L));
        assertEquals(VelvetGhostEngine.RequestDecision.ALLOW_AND_SEND_OFFLINE,
                VelvetGhostEngine.evaluateOutgoingRequest(new TLRPC.TL_messages_sendMedia(), 10_000L));
        assertEquals(VelvetGhostEngine.RequestDecision.ALLOW_AND_SEND_OFFLINE,
                VelvetGhostEngine.evaluateOutgoingRequest(new TLRPC.TL_messages_sendMultiMedia(), 10_000L));
        assertEquals(VelvetGhostEngine.RequestDecision.ALLOW_AND_SEND_OFFLINE,
                VelvetGhostEngine.evaluateOutgoingRequest(new TLRPC.TL_messages_forwardMessages(), 10_000L));

        VelvetConfig.ghostOfflineAfterSend = false;
        assertEquals(VelvetGhostEngine.RequestDecision.ALLOW,
                VelvetGhostEngine.evaluateOutgoingRequest(new TLRPC.TL_messages_sendMessage(), 10_000L));
    }

    @Test
    public void ghostOn_granularSubTogglesWorkIndependently() {
        VelvetConfig.ghostModeEnabled = true;
        VelvetConfig.ghostDontReadMessages = false;
        assertEquals(VelvetGhostEngine.RequestDecision.ALLOW,
                VelvetGhostEngine.evaluateOutgoingRequest(new TLRPC.TL_messages_readHistory(), 10_000L));
        assertEquals(VelvetGhostEngine.RequestDecision.BLOCK,
                VelvetGhostEngine.evaluateOutgoingRequest(new TL_stories.TL_stories_readStories(), 10_000L));

        VelvetConfig.ghostDontReadMessages = true;
        VelvetConfig.ghostDontReadStories = false;
        assertEquals(VelvetGhostEngine.RequestDecision.ALLOW,
                VelvetGhostEngine.evaluateOutgoingRequest(new TL_stories.TL_stories_readStories(), 10_000L));
        assertEquals(VelvetGhostEngine.RequestDecision.BLOCK,
                VelvetGhostEngine.evaluateOutgoingRequest(new TLRPC.TL_messages_readHistory(), 10_000L));

        VelvetConfig.ghostDontSendTyping = false;
        assertEquals(VelvetGhostEngine.RequestDecision.ALLOW,
                VelvetGhostEngine.evaluateOutgoingRequest(new TLRPC.TL_messages_setTyping(), 10_000L));

        VelvetConfig.ghostDontSendOnline = false;
        TL_account.updateStatus online = new TL_account.updateStatus();
        online.offline = false;
        assertEquals(VelvetGhostEngine.RequestDecision.ALLOW,
                VelvetGhostEngine.evaluateOutgoingRequest(online, 10_000L));
    }

    @Test
    public void ghostOn_readOnSendTemporaryBypassRespectsDialogAndExpiry() {
        VelvetConfig.ghostModeEnabled = true;
        VelvetConfig.ghostDontReadMessages = true;
        VelvetConfig.ghostReadOnSend = true;

        long t0 = 50_000L;
        assertFalse(VelvetGhostEngine.isReadTemporarilyAllowed(12345L, t0));
        assertEquals(VelvetGhostEngine.RequestDecision.BLOCK,
                VelvetGhostEngine.evaluateOutgoingRequest(new TLRPC.TL_messages_readHistory(), t0));

        VelvetGhostEngine.allowReadForDialogTemporarily(12345L, t0);
        assertTrue(VelvetGhostEngine.isReadTemporarilyAllowed(12345L, t0 + 1000L));
        assertFalse(VelvetGhostEngine.isReadTemporarilyAllowed(99999L, t0 + 1000L));
        assertEquals(VelvetGhostEngine.RequestDecision.ALLOW,
                VelvetGhostEngine.evaluateOutgoingRequest(new TLRPC.TL_messages_readHistory(), t0 + 1000L));

        // After 3s window expires, blocks again
        assertFalse(VelvetGhostEngine.isReadTemporarilyAllowed(12345L, t0 + 4000L));
        assertEquals(VelvetGhostEngine.RequestDecision.BLOCK,
                VelvetGhostEngine.evaluateOutgoingRequest(new TLRPC.TL_messages_readHistory(), t0 + 4000L));
    }

    @Test
    public void ghostOn_readOnSendBypassBlocksOtherDialogsWithExplicitPeer() {
        VelvetConfig.ghostModeEnabled = true;
        VelvetConfig.ghostDontReadMessages = true;
        VelvetConfig.ghostReadOnSend = true;

        long t0 = 60_000L;
        VelvetGhostEngine.allowReadForDialogTemporarily(12345L, t0);

        TLRPC.TL_messages_readHistory sameDialogRead = new TLRPC.TL_messages_readHistory();
        TLRPC.TL_inputPeerUser samePeer = new TLRPC.TL_inputPeerUser();
        samePeer.user_id = 12345L;
        sameDialogRead.peer = samePeer;
        assertEquals(VelvetGhostEngine.RequestDecision.ALLOW,
                VelvetGhostEngine.evaluateOutgoingRequest(sameDialogRead, t0 + 500L));

        TLRPC.TL_messages_readHistory otherDialogRead = new TLRPC.TL_messages_readHistory();
        TLRPC.TL_inputPeerUser otherPeer = new TLRPC.TL_inputPeerUser();
        otherPeer.user_id = 99999L;
        otherDialogRead.peer = otherPeer;
        assertEquals(VelvetGhostEngine.RequestDecision.BLOCK,
                VelvetGhostEngine.evaluateOutgoingRequest(otherDialogRead, t0 + 500L));

        TLRPC.TL_channels_readHistory otherChannelRead = new TLRPC.TL_channels_readHistory();
        TLRPC.TL_inputChannel ch = new TLRPC.TL_inputChannel();
        ch.channel_id = 777L;
        otherChannelRead.channel = ch;
        assertEquals(VelvetGhostEngine.RequestDecision.BLOCK,
                VelvetGhostEngine.evaluateOutgoingRequest(otherChannelRead, t0 + 500L));
    }

    @Test
    public void extractDialogIdFromSendAndReadRequests_handlesAllPeerTypes() {
        TLRPC.TL_messages_sendMessage sendUser = new TLRPC.TL_messages_sendMessage();
        TLRPC.TL_inputPeerUser userPeer = new TLRPC.TL_inputPeerUser();
        userPeer.user_id = 42L;
        sendUser.peer = userPeer;
        assertEquals(42L, VelvetGhostEngine.extractDialogIdFromSendRequest(sendUser));

        TLRPC.TL_messages_sendMedia sendChannel = new TLRPC.TL_messages_sendMedia();
        TLRPC.TL_inputPeerChannel chPeer = new TLRPC.TL_inputPeerChannel();
        chPeer.channel_id = 1001L;
        sendChannel.peer = chPeer;
        assertEquals(-1001L, VelvetGhostEngine.extractDialogIdFromSendRequest(sendChannel));

        TLRPC.TL_messages_forwardMessages fwdChat = new TLRPC.TL_messages_forwardMessages();
        TLRPC.TL_inputPeerChat chatPeer = new TLRPC.TL_inputPeerChat();
        chatPeer.chat_id = 555L;
        fwdChat.to_peer = chatPeer;
        assertEquals(-555L, VelvetGhostEngine.extractDialogIdFromSendRequest(fwdChat));

        TLRPC.TL_channels_readHistory readCh = new TLRPC.TL_channels_readHistory();
        TLRPC.TL_inputChannel inputCh = new TLRPC.TL_inputChannel();
        inputCh.channel_id = 900L;
        readCh.channel = inputCh;
        assertEquals(-900L, VelvetGhostEngine.extractDialogIdFromReadRequest(readCh));
    }

    @Test
    public void selfGhostLastSeen_preservesRealOfflineAndNeverShowsOnlineWhenGhostForcesOffline() {
        VelvetGhostEngine.clearSelfOfflineCache();
        int now = 1_750_000_000;

        // 1. Authentic server offline status (e.g., 2 hours ago) must be preserved verbatim
        TLRPC.TL_userStatusOffline realOffline = new TLRPC.TL_userStatusOffline();
        realOffline.expires = now - 7200;
        assertEquals(now - 7200, VelvetGhostEngine.resolveEffectiveSelfStatusExpires(realOffline, now, now - 60, true));

        // 2. Stale local TL_userStatusOnline while Ghost Mode is forcing offline must NEVER stay > now
        TLRPC.TL_userStatusOnline staleOnline = new TLRPC.TL_userStatusOnline();
        staleOnline.expires = now + 300;
        assertEquals(now - 900, VelvetGhostEngine.resolveEffectiveSelfStatusExpires(staleOnline, now, now - 900, true));
        assertEquals(now, VelvetGhostEngine.resolveEffectiveSelfStatusExpires(staleOnline, now, 0, true));

        // 3. When Ghost Mode is OFF, online status passes through normally
        assertEquals(now + 300, VelvetGhostEngine.resolveEffectiveSelfStatusExpires(staleOnline, now, now - 900, false));

        // 4. Null status falls back to cached offline timestamp when Ghost Mode is ON, else 0
        assertEquals(now - 500, VelvetGhostEngine.resolveEffectiveSelfStatusExpires(null, now, now - 500, true));
        assertEquals(0, VelvetGhostEngine.resolveEffectiveSelfStatusExpires(null, now, 0, true));
        assertEquals(0, VelvetGhostEngine.resolveEffectiveSelfStatusExpires(null, now, now - 500, false));

        // 5. Expired past TL_userStatusOnline (expires <= now, e.g. cold start after 5 hours)
        //    must NEVER fabricate "just now" (now) when cache is empty; it must keep the real past timestamp!
        TLRPC.TL_userStatusOnline expiredOnline = new TLRPC.TL_userStatusOnline();
        expiredOnline.expires = now - 18_000;
        assertEquals(now - 18_000, VelvetGhostEngine.resolveEffectiveSelfStatusExpires(expiredOnline, now, 0, true));
        // If server was_online is cached, exact cached was_online wins over expired online timestamp
        assertEquals(now - 17_700, VelvetGhostEngine.resolveEffectiveSelfStatusExpires(expiredOnline, now, now - 17_700, true));

        // 6. TL_userStatusEmpty (expires == 0) falls back to cached offline timestamp when Ghost Mode is ON
        TLRPC.TL_userStatusEmpty emptyStatus = new TLRPC.TL_userStatusEmpty();
        emptyStatus.expires = 0;
        assertEquals(now - 3600, VelvetGhostEngine.resolveEffectiveSelfStatusExpires(emptyStatus, now, now - 3600, true));
        assertEquals(0, VelvetGhostEngine.resolveEffectiveSelfStatusExpires(emptyStatus, now, 0, true));

        // 7. Special sentinel statuses (Recently = -100) are preserved
        TLRPC.TL_userStatusRecently recently = new TLRPC.TL_userStatusRecently();
        recently.expires = -100;
        assertEquals(-100, VelvetGhostEngine.resolveEffectiveSelfStatusExpires(recently, now, 0, true));

        // 8. Per-account cache bounds safety
        VelvetGhostEngine.recordSelfOfflineSec(0, now - 120);
        assertEquals(now - 120, VelvetGhostEngine.getLastKnownSelfOfflineSec(0));
        VelvetGhostEngine.recordSelfOfflineSec(-1, now);
        VelvetGhostEngine.recordSelfOfflineSec(99, now);
        assertEquals(0, VelvetGhostEngine.getLastKnownSelfOfflineSec(-1));
        assertEquals(0, VelvetGhostEngine.getLastKnownSelfOfflineSec(99));
        VelvetGhostEngine.clearSelfOfflineCache();
        assertEquals(0, VelvetGhostEngine.getLastKnownSelfOfflineSec(0));
    }

    @Test
    public void ghostOn_explicitMarkReadBypassWorksEvenWhenReadOnSendIsOff_andTracksLocalReads() {
        VelvetConfig.ghostModeEnabled = true;
        VelvetConfig.ghostDontReadMessages = true;
        VelvetConfig.ghostReadOnSend = false; // Read-on-reply is OFF!
        VelvetGhostEngine.clearAllGhostLocalReads();

        long dialogA = 555_001L;
        long dialogB = 555_002L;

        // Track locally cleared unread max ID monotonically
        assertFalse(VelvetGhostEngine.hasGhostLocalRead(dialogA));
        VelvetGhostEngine.recordGhostLocalRead(dialogA, 100);
        VelvetGhostEngine.recordGhostLocalRead(dialogA, 80); // older ID must not downgrade
        assertTrue(VelvetGhostEngine.hasGhostLocalRead(dialogA));
        assertEquals(100, VelvetGhostEngine.getGhostLocalReadMaxId(dialogA));
        VelvetGhostEngine.recordGhostLocalRead(dialogA, 145);
        assertEquals(145, VelvetGhostEngine.getGhostLocalReadMaxId(dialogA));

        // Explicit "Mark as Read" bypass works for dialogA even though ghostReadOnSend == false
        long t0 = 90_000L;
        TLRPC.TL_messages_readHistory reqA = new TLRPC.TL_messages_readHistory();
        TLRPC.TL_inputPeerUser peerA = new TLRPC.TL_inputPeerUser();
        peerA.user_id = dialogA;
        reqA.peer = peerA;

        TLRPC.TL_messages_readHistory reqB = new TLRPC.TL_messages_readHistory();
        TLRPC.TL_inputPeerUser peerB = new TLRPC.TL_inputPeerUser();
        peerB.user_id = dialogB;
        reqB.peer = peerB;

        assertEquals(VelvetGhostEngine.RequestDecision.BLOCK,
                VelvetGhostEngine.evaluateOutgoingRequest(reqA, t0));

        VelvetGhostEngine.allowReadForDialogTemporarily(dialogA, t0);
        assertEquals(VelvetGhostEngine.RequestDecision.ALLOW,
                VelvetGhostEngine.evaluateOutgoingRequest(reqA, t0 + 300L));
        assertEquals(VelvetGhostEngine.RequestDecision.BLOCK,
                VelvetGhostEngine.evaluateOutgoingRequest(reqB, t0 + 300L));

        // Expires cleanly
        assertEquals(VelvetGhostEngine.RequestDecision.BLOCK,
                VelvetGhostEngine.evaluateOutgoingRequest(reqA, t0 + 3500L));

        VelvetGhostEngine.clearGhostLocalRead(dialogA);
        assertFalse(VelvetGhostEngine.hasGhostLocalRead(dialogA));
        assertEquals(0, VelvetGhostEngine.getGhostLocalReadMaxId(dialogA));
    }

    @Test
    public void ghostOn_dialogSyncReconciliationHidesAlreadyViewedMessages_butShowsNewIncomingMessages() {
        VelvetConfig.ghostModeEnabled = true;
        VelvetConfig.ghostDontReadMessages = true;
        VelvetGhostEngine.clearAllGhostLocalReads();

        long dialogId = 888_001L;
        VelvetGhostEngine.recordGhostLocalRead(dialogId, 200);

        // Case 1: Server resync returns unread_count=5 up to top_message=200 -> cleared cleanly
        TLRPC.TL_dialog syncedSame = new TLRPC.TL_dialog();
        syncedSame.id = dialogId;
        syncedSame.top_message = 200;
        syncedSame.read_inbox_max_id = 195;
        syncedSame.unread_count = 5;
        syncedSame.unread_mark = true;
        assertTrue(VelvetGhostEngine.reconcileDialogUnreadWithGhostLocalRead(syncedSame));
        assertEquals(0, syncedSame.unread_count);
        assertFalse(syncedSame.unread_mark);
        assertEquals(200, syncedSame.read_inbox_max_id);

        // Case 2: Two NEW messages arrive (top_message=202, server says unread_count=7) -> shows only 2 unread
        TLRPC.TL_dialog syncedNewer = new TLRPC.TL_dialog();
        syncedNewer.id = dialogId;
        syncedNewer.top_message = 202;
        syncedNewer.read_inbox_max_id = 195;
        syncedNewer.unread_count = 7;
        assertTrue(VelvetGhostEngine.reconcileDialogUnreadWithGhostLocalRead(syncedNewer));
        assertEquals(2, syncedNewer.unread_count);
        assertEquals(200, syncedNewer.read_inbox_max_id);

        // Case 3: Server caught up (read on another device or via "Mark as Read") -> auto-clears tracking
        TLRPC.TL_dialog syncedRead = new TLRPC.TL_dialog();
        syncedRead.id = dialogId;
        syncedRead.top_message = 202;
        syncedRead.read_inbox_max_id = 202;
        syncedRead.unread_count = 0;
        assertFalse(VelvetGhostEngine.reconcileDialogUnreadWithGhostLocalRead(syncedRead));
        assertFalse(VelvetGhostEngine.hasGhostLocalRead(dialogId));

        // Case 4: Secret chat ghost local read clears unread on resync
        long secretDialogId = org.telegram.messenger.DialogObject.makeEncryptedDialogId(77);
        VelvetGhostEngine.recordGhostLocalReadSecret(secretDialogId, 1_760_000_500);
        TLRPC.TL_dialog secretDialog = new TLRPC.TL_dialog();
        secretDialog.id = secretDialogId;
        secretDialog.last_message_date = 1_760_000_500;
        secretDialog.unread_count = 3;
        secretDialog.unread_mark = true;
        assertTrue(VelvetGhostEngine.reconcileDialogUnreadWithGhostLocalRead(secretDialog));
        assertEquals(0, secretDialog.unread_count);
        assertFalse(secretDialog.unread_mark);
        VelvetGhostEngine.clearAllGhostLocalReads();
    }
}
