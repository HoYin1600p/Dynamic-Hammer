package dev.hoyin1600p.dynamichammer.network;

import dev.hoyin1600p.dynamichammer.hammer.HammerSettings;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class HammerPacketTest {
    @Test
    void configureHammerPacketRoundTripsWithCustomMask() {
        long[] mask = HammerSettings.fullMask(3, 2);
        HammerSettings.setMaskBit(mask, 2, -1, false);
        ConfigureHammerPacket original = new ConfigureHammerPacket(3, 2, -1, 2, 4, mask);
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());

        ConfigureHammerPacket.encode(original, buffer);
        ConfigureHammerPacket decoded = ConfigureHammerPacket.decode(buffer);

        assertEquals(0, buffer.readableBytes());
        assertEquals(original, decoded);
        assertEquals(original.hashCode(), decoded.hashCode());
        assertArrayEquals(mask, decoded.customMask());
    }

    @Test
    void configureHammerPacketRoundTripsWithNullMask() {
        ConfigureHammerPacket original = new ConfigureHammerPacket(5, 4, 2, -3, 8, null);
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());

        ConfigureHammerPacket.encode(original, buffer);
        ConfigureHammerPacket decoded = ConfigureHammerPacket.decode(buffer);

        assertEquals(0, buffer.readableBytes());
        assertNull(decoded.customMask());
        assertEquals(original, decoded);
        assertEquals(original.hashCode(), decoded.hashCode());
    }

    @Test
    void configureHammerPacketRejectsInvalidMaskLengthOnDecode() {
        FriendlyByteBuf oversized = new FriendlyByteBuf(Unpooled.buffer());
        oversized.writeVarInt(2);
        oversized.writeVarInt(2);
        oversized.writeInt(0);
        oversized.writeInt(0);
        oversized.writeByte(0);
        oversized.writeVarInt(HammerSettings.MASK_LONG_COUNT + 1);

        assertThrows(IllegalArgumentException.class, () -> ConfigureHammerPacket.decode(oversized));

        FriendlyByteBuf negative = new FriendlyByteBuf(Unpooled.buffer());
        negative.writeVarInt(2);
        negative.writeVarInt(2);
        negative.writeInt(0);
        negative.writeInt(0);
        negative.writeByte(0);
        negative.writeVarInt(-1);

        assertThrows(IllegalArgumentException.class, () -> ConfigureHammerPacket.decode(negative));
    }

    @Test
    void configureHammerPacketDefensivelyClonesAndComparesMaskByValue() {
        long[] maskA = HammerSettings.fullMask(2, 2);
        long[] maskB = HammerSettings.fullMask(2, 2);
        long[] maskC = HammerSettings.fullMask(2, 2);
        HammerSettings.setMaskBit(maskC, 1, 0, false);

        ConfigureHammerPacket packetA = new ConfigureHammerPacket(2, 2, 0, 0, 1, maskA);
        ConfigureHammerPacket packetB = new ConfigureHammerPacket(2, 2, 0, 0, 1, maskB);
        ConfigureHammerPacket packetC = new ConfigureHammerPacket(2, 2, 0, 0, 1, maskC);

        assertEquals(packetA, packetB);
        assertEquals(packetA.hashCode(), packetB.hashCode());
        assertNotEquals(packetA, packetC);
        assertFalse(packetA.toString().contains("[J@"));

        HammerSettings.setMaskBit(maskA, 0, 0, false);
        assertArrayEquals(maskB, packetA.customMask());

        long[] leaked = packetA.customMask();
        HammerSettings.setMaskBit(leaked, 0, 0, false);
        assertArrayEquals(maskB, packetA.customMask());
    }

    @Test
    void resizeHammerPacketRoundTripsDirectionAndHotbarSlot() {
        for (int direction : new int[]{-1, 1}) {
            for (int slot : new int[]{0, 4, 8}) {
                ResizeHammerPacket original = new ResizeHammerPacket(direction, slot);
                FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());

                ResizeHammerPacket.encode(original, buffer);
                ResizeHammerPacket decoded = ResizeHammerPacket.decode(buffer);

                assertEquals(0, buffer.readableBytes());
                assertEquals(original, decoded);
            }
        }
    }

    @Test
    void validatesHotbarSlotBounds() {
        assertFalse(ModNetwork.isValidHotbarSlot(-1));
        assertTrue(ModNetwork.isValidHotbarSlot(0));
        assertTrue(ModNetwork.isValidHotbarSlot(8));
        assertFalse(ModNetwork.isValidHotbarSlot(9));
    }
}
