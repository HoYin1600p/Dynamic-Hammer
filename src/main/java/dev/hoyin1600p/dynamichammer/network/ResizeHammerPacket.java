package dev.hoyin1600p.dynamichammer.network;

import dev.hoyin1600p.dynamichammer.HammerSettings;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record ResizeHammerPacket(int direction, int selectedSlot) {
    public static void encode(ResizeHammerPacket packet, FriendlyByteBuf buffer) {
        buffer.writeByte(packet.direction);
        buffer.writeByte(packet.selectedSlot);
    }

    public static ResizeHammerPacket decode(FriendlyByteBuf buffer) {
        return new ResizeHammerPacket(buffer.readByte(), buffer.readUnsignedByte());
    }

    public static void handle(ResizeHammerPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || Math.abs(packet.direction) != 1
                    || packet.selectedSlot < 0 || packet.selectedSlot >= 9
                    || player.getInventory().selected != packet.selectedSlot) {
                return;
            }
            ItemStack stack = player.getInventory().getItem(packet.selectedSlot);
            HammerSettings.Configuration resized = HammerSettings.resize(stack, packet.direction);
            if (!resized.hammer()) {
                return;
            }
            sync(player);
            player.displayClientMessage(new TranslatableComponent(
                    "message.dynamichammer.size",
                    HammerSettings.diameter(resized.widthRadius()),
                    HammerSettings.diameter(resized.heightRadius())), true);
        });
        NetworkCompletion.finish(context);
    }

    static void sync(ServerPlayer player) {
        player.getInventory().setChanged();
        player.inventoryMenu.broadcastChanges();
        if (player.containerMenu != player.inventoryMenu) {
            player.containerMenu.broadcastChanges();
        }
    }
}
