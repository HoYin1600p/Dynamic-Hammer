package dev.hoyin1600p.dynamichammer.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;

import java.util.List;

public final class HammerPresetScreen extends Screen {
    private static final int ROW_HEIGHT = 28;
    private static final int ROWS = 8;
    private final HammerConfigScreen parent;
    private final List<HammerPresets.Preset> presets;
    private EditBox nameBox;
    private int scroll;

    public HammerPresetScreen(HammerConfigScreen parent) {
        super(new TranslatableComponent("screen.dynamichammer.presets.title"));
        this.parent = parent;
        this.presets = HammerPresets.load();
    }

    @Override
    protected void init() {
        int left = this.width / 2 - 190;
        // init() also runs when the rows are rebuilt or the window resizes: keep what the player typed.
        String typed = this.nameBox == null ? "" : this.nameBox.getValue();
        this.nameBox = new EditBox(this.font, left, 38, 250, 20,
                new TranslatableComponent("screen.dynamichammer.presets.name"));
        this.nameBox.setMaxLength(64);
        this.nameBox.setValue(typed);
        addRenderableWidget(nameBox);
        addRenderableWidget(new Button(left + 258, 38, 122, 20,
                new TranslatableComponent("screen.dynamichammer.presets.save"), button -> savePreset()));
        addRenderableWidget(new Button(left, this.height - 28, 100, 20,
                new TranslatableComponent("screen.dynamichammer.presets.back"), button -> onClose()));
        rebuildRows();
    }

    private void rebuildRows() {
        // Row buttons are rebuilt after saves/deletes so the list remains simple and scrollable.
        for (int i = 0; i < ROWS; i++) {
            int index = scroll + i;
            if (index >= presets.size()) continue;
            HammerPresets.Preset preset = presets.get(index);
            int y = 72 + i * ROW_HEIGHT;
            int left = this.width / 2 - 190;
            addRenderableWidget(new Button(left, y, 270, 20,
                    new TextComponent(preset.name), button -> loadPreset(preset)));
            addRenderableWidget(new Button(left + 278, y, 102, 20,
                    new TranslatableComponent("screen.dynamichammer.presets.delete"), button -> deletePreset(preset)));
        }
    }

    private void savePreset() {
        String name = nameBox.getValue().trim();
        if (name.isEmpty()) return;
        HammerPresets.Preset preset = parent.createPreset(name);
        presets.removeIf(existing -> existing.name.equalsIgnoreCase(name));
        presets.add(preset);
        HammerPresets.save(presets);
        nameBox.setValue("");
        scroll = Math.max(0, presets.size() - ROWS);
        clearWidgets();
        init();
    }

    private void loadPreset(HammerPresets.Preset preset) {
        parent.applyPreset(preset);
        minecraft.setScreen(parent);
    }

    private void deletePreset(HammerPresets.Preset preset) {
        presets.remove(preset);
        HammerPresets.save(presets);
        scroll = Math.min(scroll, Math.max(0, presets.size() - ROWS));
        clearWidgets();
        init();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int max = Math.max(0, presets.size() - ROWS);
        scroll = Math.max(0, Math.min(max, scroll + (delta < 0 ? 1 : -1)));
        clearWidgets();
        init();
        return true;
    }

    @Override
    public void render(PoseStack poseStack, int mouseX, int mouseY, float partialTick) {
        renderBackground(poseStack);
        drawCenteredString(poseStack, this.font, this.title, this.width / 2, 12, 0xFFFFFF);
        drawString(poseStack, this.font, new TranslatableComponent("screen.dynamichammer.presets.help"),
                this.width / 2 - 190, 62, 0xA0A0A0);
        super.render(poseStack, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
