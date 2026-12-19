package gg.darkutils.utils;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundChatCommandPacket;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

final class ProfileReplyTest {
    private final SkyblockProfileUtils.ProfileReply reply = new SkyblockProfileUtils.ProfileReply();

    private void automatic(final long now) {
        final var packet = this.reply.begin(now);
        Assertions.assertNotNull(packet);
        this.reply.onCommand(packet, now);
    }

    private void manual(final long now) {
        this.reply.onCommand(new ServerboundChatCommandPacket("profileid"), now);
    }

    private void assertReply(final long now, final boolean hidden) {
        for (int line = 1; line <= 3; ++line) {
            Assertions.assertEquals(hidden, this.reply.hideLine(line, now), "Line " + line);
        }
    }

    @Test
    final void missingLastLineExpiresBeforeBegin() {
        this.manual(0);
        Assertions.assertFalse(this.reply.hideLine(1, 10));
        Assertions.assertFalse(this.reply.hideLine(2, 20));
        Assertions.assertNull(this.reply.begin(4999));
        this.automatic(5000);
        this.assertReply(5010, true);
        Assertions.assertFalse(this.reply.isPending(5010));
    }

    @Test
    final void lobbySwitchDisarmsButKeepsOverlapGuardUntilTimeout() {
        this.automatic(0);
        this.reply.disarm();
        Assertions.assertNull(this.reply.begin(1500));
        Assertions.assertFalse(this.reply.hideLine(1, 1600));
        this.automatic(5100);
        this.assertReply(5110, true);
    }

    @Test
    final void manualCommandAfterLostReplyStartsFresh() {
        this.automatic(0);
        this.manual(5000);
        this.assertReply(5010, false);
        this.automatic(5020);
        this.assertReply(5030, true);
    }

    @Test
    final void overlappingCommandsKeepBothRepliesVisible() {
        this.automatic(0);
        this.manual(100);
        this.assertReply(200, false);
        Assertions.assertNull(this.reply.begin(250));
        this.assertReply(300, false);
        this.automatic(400);
        this.assertReply(500, true);
    }

    @Test
    final void expiredPacketCannotClaimSuppression() {
        final var packet = this.reply.begin(0);
        Assertions.assertNotNull(packet);
        this.reply.onCommand(packet, 5000);
        this.assertReply(5010, false);
    }

    @Test
    final void lateSuggestionsStayVisible() {
        this.automatic(0);
        Assertions.assertTrue(this.reply.hideLine(1, 4999));
        Assertions.assertFalse(this.reply.hideLine(2, 5000));
        Assertions.assertFalse(this.reply.hideLine(3, 5001));
        Assertions.assertFalse(this.reply.isPending(5001));
    }

    @Test
    final void onlyOriginalComponentCanClaimEachLineOnce() {
        this.automatic(0);
        for (int line = 1; line <= 3; ++line) {
            final var message = Component.literal("line " + line);
            this.reply.remember(this.reply.hideLine(line, 100) ? message : null);
            Assertions.assertFalse(this.reply.consume(message.copy()));
            Assertions.assertTrue(this.reply.consume(message));
            Assertions.assertFalse(this.reply.consume(message));
        }
    }

    @Test
    final void nestedDeliveryCannotStealCapturedDecision() {
        final var original = Component.literal("original");
        this.reply.remember(original);
        final var hide = this.reply.consume(original);
        Assertions.assertFalse(this.reply.consume(original));
        Assertions.assertFalse(this.reply.consume(Component.literal("modified")));
        Assertions.assertTrue(hide);
    }

    @Test
    final void skippedDeliveryIsClearedByNextPacketOrLobbyChange() {
        final var skipped = Component.literal("skipped");
        this.reply.remember(skipped);
        this.reply.remember(null);
        Assertions.assertFalse(this.reply.consume(skipped));
        this.reply.remember(skipped);
        this.reply.disarm();
        Assertions.assertFalse(this.reply.consume(skipped));
    }
}
