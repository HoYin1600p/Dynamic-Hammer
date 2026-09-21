package dev.hoyin1600p.dynamichammer.network;

import dev.hoyin1600p.dynamichammer.HammerSettings;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record ConfigureHammerPacket(int widthRadius, int heightRadius, int offsetRight, int offsetUp,
                                    int selectedSlot) {
    public static void encode(ConfigureHammerPacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.widthRadius);
        buffer.writeVarInt(packet.heightRadius);
        buffer.writeInt(packet.offsetRight);
        buffer.writeInt(packet.offsetUp);
        buffer.writeByte(packet.selectedSlot);
    }

    public static ConfigureHammerPacket decode(FriendlyByteBuf buffer) {
        return new ConfigureHammerPacket(buffer.readVarInt(), buffer.readVarInt(), buffer.readInt(), buffer.readInt(),
                buffer.readUnsignedByte());
    }

    public static void handle(ConfigureHammerPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || packet.selectedSlot < 0 || packet.selectedSlot >= 9
                    || player.getInventory().selected != packet.selectedSlot) {
                return;
            }
            ItemStack stack = player.getInventory().getItem(packet.selectedSlot);
            HammerSettings.Configuration configured = HammerSettings.configure(stack,
                    packet.widthRadius, packet.heightRadius, packet.offsetRight, packet.offsetUp);
            if (!configured.hammer()) {
                return;
            }
            ResizeHammerPacket.sync(player);
        });
        NetworkCompletion.finish(context);
    }
}
