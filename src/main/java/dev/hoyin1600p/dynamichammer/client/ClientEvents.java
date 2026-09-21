package dev.hoyin1600p.dynamichammer.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.hoyin1600p.dynamichammer.DynamicHammer;
import dev.hoyin1600p.dynamichammer.HammerSettings;
import dev.hoyin1600p.dynamichammer.network.ModNetwork;
import dev.hoyin1600p.dynamichammer.network.ResizeHammerPacket;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ClientRegistry;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFW;

public final class ClientEvents {
    public static final KeyMapping OPEN_CONFIG = new KeyMapping(
            "key.dynamichammer.open_config",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_F8,
            "key.categories.dynamichammer"
    );

    private ClientEvents() {
    }

    @Mod.EventBusSubscriber(modid = DynamicHammer.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ModBus {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            ClientRegistry.registerKeyBinding(OPEN_CONFIG);
        }
    }

    @Mod.EventBusSubscriber(modid = DynamicHammer.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class ForgeBus {
        @SubscribeEvent
        public static void onKeyInput(InputEvent.KeyInputEvent event) {
            Minecraft minecraft = Minecraft.getInstance();
            while (OPEN_CONFIG.consumeClick()) {
                if (minecraft.player == null || minecraft.screen != null) {
                    continue;
                }
                ItemStack stack = minecraft.player.getMainHandItem();
                if (HammerSettings.configuration(stack).hammer()) {
                    minecraft.setScreen(new HammerConfigScreen(
                            stack, minecraft.player.getInventory().selected));
                } else {
                    minecraft.player.displayClientMessage(
                            new TranslatableComponent("message.dynamichammer.hold_hammer"), true);
                }
            }
        }

        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public static void onMouseScroll(InputEvent.MouseScrollEvent event) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player == null || minecraft.screen != null || !minecraft.player.isShiftKeyDown()) {
                return;
            }
            ItemStack stack = minecraft.player.getMainHandItem();
            if (!HammerSettings.configuration(stack).hammer() || event.getScrollDelta() == 0.0D) {
                return;
            }

            int direction = event.getScrollDelta() > 0.0D ? 1 : -1;
            ModNetwork.CHANNEL.sendToServer(new ResizeHammerPacket(
                    direction, minecraft.player.getInventory().selected));
            event.setCanceled(true);
        }
    }
}
