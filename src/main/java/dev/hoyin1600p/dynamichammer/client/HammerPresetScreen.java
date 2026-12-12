package dev.hoyin1600p.dynamichammer.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.hoyin1600p.dynamichammer.HammerSettings;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

public final class HammerPresetScreen extends Screen {
    private static final int ROW_HEIGHT = 28;
    private static final int ROWS = 8;
    private final Screen parent;
    private final HammerConfigScreen hammerScreen;
    private final List<HammerPresets.Preset> presets;
    private EditBox nameBox;
    private List<FormattedCharSequence> manageHelpLines = List.of();
    private int rowsTop = 72;
    private int visibleRows = ROWS;
    private int scroll;

    public HammerPresetScreen(HammerConfigScreen parent) {
        this(parent, parent);
    }

    public HammerPresetScreen(Screen parent) {
        this(parent, parent instanceof HammerConfigScreen configScreen ? configScreen : null);
    }

    private HammerPresetScreen(Screen parent, HammerConfigScreen hammerScreen) {
        super(new TranslatableComponent("screen.dynamichammer.presets.title"));
        this.parent = parent;
        this.hammerScreen = hammerScreen;
        this.presets = HammerPresets.load();
    }

    @Override
    protected void init() {
        int left = this.width / 2 - 190;
        if (this.hammerScreen != null) {
            // init() also runs when the rows are rebuilt or the window resizes: keep what the player typed.
            String typed = this.nameBox == null ? "" : this.nameBox.getValue();
            this.nameBox = new EditBox(this.font, left, 38, 250, 20,
                    new TranslatableComponent("screen.dynamichammer.presets.name"));
            this.nameBox.setMaxLength(64);
            this.nameBox.setValue(typed);
            addRenderableWidget(this.nameBox);
            addRenderableWidget(new Button(left + 258, 38, 122, 20,
                    new TranslatableComponent("screen.dynamichammer.presets.save"), button -> savePreset()));
            this.manageHelpLines = List.of();
            this.rowsTop = 72;
        } else {
            this.nameBox = null;
            this.manageHelpLines = this.font.split(
                    new TranslatableComponent("screen.dynamichammer.presets.manage_help"), 380);
            this.rowsTop = 34 + this.manageHelpLines.size() * 10 + 8;
        }

        this.visibleRows = Math.max(1, Math.min(ROWS, (this.height - 32 - this.rowsTop) / ROW_HEIGHT));
        this.scroll = Math.max(0, Math.min(this.scroll, Math.max(0, this.presets.size() - this.visibleRows)));

        addRenderableWidget(new Button(left, this.height - 28, 100, 20,
                new TranslatableComponent("screen.dynamichammer.presets.back"), button -> onClose()));
        rebuildRows();
    }

    private void rebuildRows() {
        // Row buttons are rebuilt after saves/deletes so the list remains simple and scrollable.
        int left = this.width / 2 - 190;
        for (int i = 0; i < this.visibleRows; i++) {
            int index = this.scroll + i;
            if (index >= this.presets.size()) {
                break;
            }
            HammerPresets.Preset preset = this.presets.get(index);
            int y = this.rowsTop + i * ROW_HEIGHT;
            if (this.hammerScreen != null) {
                addRenderableWidget(new Button(left, y, 270, 20,
                        new TextComponent(preset.name), button -> loadPreset(preset)));
            } else {
                Button infoButton = new Button(left, y, 270, 20,
                        presetSummaryComponent(preset), button -> {});
                infoButton.active = false;
                addRenderableWidget(infoButton);
            }
            addRenderableWidget(new Button(left + 278, y, 102, 20,
                    new TranslatableComponent("screen.dynamichammer.presets.delete"), button -> deletePreset(preset)));
        }
    }

    private static TranslatableComponent presetSummaryComponent(HammerPresets.Preset preset) {
        int widthBlocks = HammerSettings.diameter(Math.max(1, preset.widthRadius));
        int heightBlocks = HammerSettings.diameter(Math.max(1, preset.heightRadius));
        boolean custom = preset.customMask != null && preset.customMask.length > 0;
        return new TranslatableComponent(
                custom ? "screen.dynamichammer.presets.entry_custom" : "screen.dynamichammer.presets.entry_area",
                preset.name,
                widthBlocks,
                heightBlocks
        );
    }

    private void savePreset() {
        if (this.hammerScreen == null || this.nameBox == null) {
            return;
        }
        String name = this.nameBox.getValue().trim();
        if (name.isEmpty()) {
            return;
        }
        HammerPresets.Preset preset = this.hammerScreen.createPreset(name);
        this.presets.removeIf(existing -> existing.name.equalsIgnoreCase(name));
        this.presets.add(preset);
        HammerPresets.save(this.presets);
        this.nameBox.setValue("");
        this.scroll = Math.max(0, this.presets.size() - this.visibleRows);
        clearWidgets();
        init();
    }

    private void loadPreset(HammerPresets.Preset preset) {
        if (this.hammerScreen == null) {
            return;
        }
        this.hammerScreen.applyPreset(preset);
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
        }
    }

    private void deletePreset(HammerPresets.Preset preset) {
        this.presets.remove(preset);
        HammerPresets.save(this.presets);
        this.scroll = Math.min(this.scroll, Math.max(0, this.presets.size() - this.visibleRows));
        clearWidgets();
        init();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int max = Math.max(0, this.presets.size() - this.visibleRows);
        int next = Math.max(0, Math.min(max, this.scroll + (delta < 0 ? 1 : -1)));
        if (next != this.scroll) {
            this.scroll = next;
            clearWidgets();
            init();
        }
        return true;
    }

    @Override
    public void render(PoseStack poseStack, int mouseX, int mouseY, float partialTick) {
        renderBackground(poseStack);
        drawCenteredString(poseStack, this.font, this.title, this.width / 2, 12, 0xFFFFFF);
        int left = this.width / 2 - 190;
        if (this.hammerScreen != null) {
            drawString(poseStack, this.font, new TranslatableComponent("screen.dynamichammer.presets.help"),
                    left, 62, 0xA0A0A0);
        } else {
            int y = 34;
            for (FormattedCharSequence line : this.manageHelpLines) {
                this.font.drawShadow(poseStack, line, left, y, 0xA0A0A0);
                y += 10;
            }
            if (this.presets.isEmpty()) {
                drawCenteredString(poseStack, this.font,
                        new TranslatableComponent("screen.dynamichammer.presets.empty"),
                        this.width / 2, this.rowsTop + 24, 0xA0A0A0);
            }
        }
        super.render(poseStack, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return this.hammerScreen == null && this.parent != null && this.parent.isPauseScreen();
    }
}
