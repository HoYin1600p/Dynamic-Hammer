package dev.hoyin1600p.dynamichammer.network;

import dev.hoyin1600p.dynamichammer.DynamicHammer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public final class ModNetwork {
    private static final String PROTOCOL = "3";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(DynamicHammer.MOD_ID, "main"),
            () -> PROTOCOL,
            PROTOCOL::equals,
            PROTOCOL::equals
    );

    private ModNetwork() {
    }

    public static void register() {
        CHANNEL.registerMessage(0, ResizeHammerPacket.class,
                ResizeHammerPacket::encode, ResizeHammerPacket::decode, ResizeHammerPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(1, ConfigureHammerPacket.class,
                ConfigureHammerPacket::encode, ConfigureHammerPacket::decode, ConfigureHammerPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }
}
