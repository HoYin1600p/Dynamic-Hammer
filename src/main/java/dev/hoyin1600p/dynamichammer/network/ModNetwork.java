package dev.hoyin1600p.dynamichammer.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Objects;
import java.util.Optional;

public final class ModNetwork {
    private static final String PROTOCOL = "3";
    private static volatile SimpleChannel channel;

    private ModNetwork() {
    }

    public static void register(String modId) {
        Objects.requireNonNull(modId, "modId");
        if (channel != null) {
            return;
        }
        channel = NetworkRegistry.newSimpleChannel(
                ResourceLocation.fromNamespaceAndPath(modId, "main"),
                () -> PROTOCOL,
                PROTOCOL::equals,
                PROTOCOL::equals
        );
        channel.registerMessage(0, ResizeHammerPacket.class,
                ResizeHammerPacket::encode, ResizeHammerPacket::decode, ResizeHammerPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        channel.registerMessage(1, ConfigureHammerPacket.class,
                ConfigureHammerPacket::encode, ConfigureHammerPacket::decode, ConfigureHammerPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    public static void sendToServer(Object packet) {
        Objects.requireNonNull(packet, "packet");
        if (channel == null) {
            throw new IllegalStateException("Dynamic Hammer network channel has not been registered");
        }
        channel.sendToServer(packet);
    }

    static boolean isValidHotbarSlot(int slot) {
        return slot >= 0 && slot < Inventory.getSelectionSize();
    }

    static void syncInventory(ServerPlayer player) {
        player.getInventory().setChanged();
        player.inventoryMenu.broadcastChanges();
        if (player.containerMenu != player.inventoryMenu) {
            player.containerMenu.broadcastChanges();
        }
    }
}
