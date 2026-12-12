package dev.hoyin1600p.dynamichammer.network;

import dev.hoyin1600p.dynamichammer.hammer.HammerSettings;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.Arrays;
import java.util.Objects;
import java.util.function.Supplier;

public record ConfigureHammerPacket(int widthRadius, int heightRadius, int offsetRight, int offsetUp,
                                    int selectedSlot, long[] customMask) {
    public ConfigureHammerPacket {
        customMask = customMask == null ? null : customMask.clone();
    }

    @Override
    public long[] customMask() {
        return customMask == null ? null : customMask.clone();
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ConfigureHammerPacket that)) {
            return false;
        }
        return widthRadius == that.widthRadius
                && heightRadius == that.heightRadius
                && offsetRight == that.offsetRight
                && offsetUp == that.offsetUp
                && selectedSlot == that.selectedSlot
                && Arrays.equals(customMask, that.customMask);
    }

    @Override
    public int hashCode() {
        int result = Objects.hash(widthRadius, heightRadius, offsetRight, offsetUp, selectedSlot);
        return 31 * result + Arrays.hashCode(customMask);
    }

    @Override
    public String toString() {
        return "ConfigureHammerPacket[widthRadius=" + widthRadius
                + ", heightRadius=" + heightRadius
                + ", offsetRight=" + offsetRight
                + ", offsetUp=" + offsetUp
                + ", selectedSlot=" + selectedSlot
                + ", customMask=" + Arrays.toString(customMask) + ']';
    }

    public static void encode(ConfigureHammerPacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.widthRadius);
        buffer.writeVarInt(packet.heightRadius);
        buffer.writeInt(packet.offsetRight);
        buffer.writeInt(packet.offsetUp);
        buffer.writeByte(packet.selectedSlot);
        long[] mask = packet.customMask == null ? new long[0] : packet.customMask;
        buffer.writeVarInt(mask.length);
        for (long word : mask) {
            buffer.writeLong(word);
        }
    }

    public static ConfigureHammerPacket decode(FriendlyByteBuf buffer) {
        int widthRadius = buffer.readVarInt();
        int heightRadius = buffer.readVarInt();
        int offsetRight = buffer.readInt();
        int offsetUp = buffer.readInt();
        int selectedSlot = buffer.readUnsignedByte();
        int maskLength = buffer.readVarInt();
        if (maskLength < 0 || maskLength > HammerSettings.MASK_LONG_COUNT) {
            throw new IllegalArgumentException("Invalid Dynamic Hammer custom mask length");
        }
        long[] customMask = maskLength == 0 ? null : new long[maskLength];
        for (int index = 0; index < maskLength; index++) {
            customMask[index] = buffer.readLong();
        }
        return new ConfigureHammerPacket(widthRadius, heightRadius, offsetRight, offsetUp,
                selectedSlot, customMask);
    }

    public static void handle(ConfigureHammerPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || !ModNetwork.isValidHotbarSlot(packet.selectedSlot)
                    || player.getInventory().selected != packet.selectedSlot) {
                return;
            }
            ItemStack stack = player.getInventory().getItem(packet.selectedSlot);
            HammerSettings.Configuration configured = HammerSettings.configure(stack,
                    packet.widthRadius, packet.heightRadius, packet.offsetRight, packet.offsetUp,
                    packet.customMask);
            if (!configured.hammer()) {
                return;
            }
            ModNetwork.syncInventory(player);
        });
        context.setPacketHandled(true);
    }
}
