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
}
