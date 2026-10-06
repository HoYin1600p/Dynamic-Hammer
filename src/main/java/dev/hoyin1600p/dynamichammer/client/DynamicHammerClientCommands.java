package dev.hoyin1600p.dynamichammer.client;

import com.mojang.brigadier.CommandDispatcher;
import dev.hoyin1600p.dynamichammer.DynamicHammer;
import dev.hoyin1600p.dynamichammer.client.update.UpdateNoticeFilter;
import dev.hoyin1600p.dynamichammer.client.update.UpdateNoticeService;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;

import static net.minecraft.commands.Commands.literal;

/** Client-only commands for the update notifier. */
public final class DynamicHammerClientCommands {
    private DynamicHammerClientCommands() {
    }

    public static void register(RegisterClientCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(literal(DynamicHammer.MOD_ID)
                .then(literal("updates")
                        .executes(context -> report(context.getSource()))
                        .then(literal("status")
                                .executes(context -> report(context.getSource())))
                        .then(literal("on")
                                .executes(context -> setEnabled(
                                        context.getSource(), true)))
                        .then(literal("off")
                                .executes(context -> setEnabled(
                                        context.getSource(), false)))
                        .then(literal("critical")
                                .executes(context -> setFilter(
                                        context.getSource(),
                                        UpdateNoticeFilter.CRITICAL)))
                        .then(literal("all")
                                .executes(context -> setFilter(
                                        context.getSource(),
                                        UpdateNoticeFilter.ALL)))));
    }

    private static int report(CommandSourceStack source) {
        source.sendSuccess(new TranslatableComponent(
                "dynamichammer.command.updates.status",
                state(DynamicHammerClientConfig.updateChecksEnabled()),
                DynamicHammerClientConfig.updateNoticeFilter().name()
        ).withStyle(ChatFormatting.AQUA), false);
        return 1;
    }

    private static int setEnabled(CommandSourceStack source, boolean enabled) {
        DynamicHammerClientConfig.setUpdateChecksEnabled(enabled);
        UpdateNoticeService.setEnabled(enabled);
        source.sendSuccess(new TranslatableComponent(
                "dynamichammer.command.updates.toggled",
                state(enabled)
        ).withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    private static int setFilter(
            CommandSourceStack source,
            UpdateNoticeFilter filter
    ) {
        DynamicHammerClientConfig.setUpdateNoticeFilter(filter);
        UpdateNoticeService.setFilter(filter);
        source.sendSuccess(new TranslatableComponent(
                "dynamichammer.command.updates.filter",
                filter.name()
        ).withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    private static TranslatableComponent state(boolean enabled) {
        return new TranslatableComponent(enabled
                ? "dynamichammer.command.updates.enabled"
                : "dynamichammer.command.updates.disabled");
    }
}
