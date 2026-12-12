package dev.hoyin1600p.dynamichammer.client.ui;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Shared base for Dynamic Hammer child screens that return to a parent screen on close. */
abstract class HammerChildScreen extends Screen {
    protected final Screen parent;

    protected HammerChildScreen(Component title, Screen parent) {
        super(title);
        this.parent = parent;
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return this.parent != null && this.parent.isPauseScreen();
    }
}
