package dev.hoyin1600p.dynamichammer.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.hoyin1600p.dynamichammer.HammerSettings;
import dev.hoyin1600p.dynamichammer.network.ConfigureHammerPacket;
import dev.hoyin1600p.dynamichammer.network.ModNetwork;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

public final class HammerConfigScreen extends Screen {
    private static final int CANVAS_RADIUS = HammerSettings.ABSOLUTE_MAX_RADIUS;
    private static final int CANVAS_SIZE = CANVAS_RADIUS * 2 + 1;
    private static final int GRID_TOP = 62;
    private static final int MIN_BOTTOM_MARGIN = 5;
    private static final int CONTENT_BELOW_GRID = 78;
    private static final int CELL_BORDER_COLOR = 0xFF090B0E;
    private static final int SELECTED_COLOR = 0xFFFFCC33;
    private static final int MINED_COLOR = 0xFF2E9B4F;
    private static final int CUSTOM_OUTLINE_COLOR = 0xFF3A9DFF;
    private static final int CUSTOM_EXCLUDED_COLOR = 0xFF343A42;
    private static final int AVAILABLE_COLOR = 0xFF505863;
    private static final int UNAVAILABLE_COLOR = 0xFF272B31;
    private final ItemStack stack;
    private final int selectedSlot;
    private final Screen parent;
    private final int maximumRadius;
    private int widthRadius;
    private int heightRadius;
    private int offsetRight;
    private int offsetUp;
    private long[] customMask;
    private boolean customShape;
    private boolean shapeEditing;
    private Button shapeButton;
    private int gridLeft;
    private int gridTop;
    private int gridPixels;
    private int cellPixels;

    public HammerConfigScreen(ItemStack stack, int selectedSlot) {
        this(stack, selectedSlot, null);
    }

    public HammerConfigScreen(ItemStack stack, int selectedSlot, Screen parent) {
        super(new TranslatableComponent("screen.dynamichammer.title"));
        this.stack = stack;
        this.selectedSlot = selectedSlot;
        this.parent = parent;
        HammerSettings.Configuration configuration = HammerSettings.configuration(stack);
        this.maximumRadius = configuration.maximumRadius();
        this.widthRadius = configuration.widthRadius();
        this.heightRadius = configuration.heightRadius();
        this.offsetRight = configuration.offsetRight();
        this.offsetUp = configuration.offsetUp();
        this.customMask = configuration.customMask();
        this.customShape = configuration.customShape();
        if (customShape) {
            HammerSettings.setMaskBit(customMask, -offsetRight, -offsetUp, true);
        }
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int targetGridPixels = Math.min(
                Math.min(this.height / 2, this.width - 32),
                this.height - GRID_TOP - CONTENT_BELOW_GRID - MIN_BOTTOM_MARGIN
        );
        this.cellPixels = Math.max(1, Math.round((float) targetGridPixels / CANVAS_SIZE));
        this.gridPixels = cellPixels * CANVAS_SIZE;
        this.gridLeft = centerX - gridPixels / 2;
        this.gridTop = GRID_TOP;

        addRenderableWidget(new Button(centerX - 112, 32, 20, 20, new TextComponent("−"),
                button -> resizeWidth(-1)));
        addRenderableWidget(new Button(centerX - 88, 32, 20, 20, new TextComponent("+"),
                button -> resizeWidth(1)));
        addRenderableWidget(new Button(centerX + 68, 32, 20, 20, new TextComponent("−"),
                button -> resizeHeight(-1)));
        addRenderableWidget(new Button(centerX + 92, 32, 20, 20, new TextComponent("+"),
                button -> resizeHeight(1)));

        int shapeButtonY = gridTop + gridPixels + 30;
        this.shapeButton = addRenderableWidget(new Button(centerX - 104, shapeButtonY, 208, 20,
                shapeButtonText(), button -> toggleShapeEditing()));

        addRenderableWidget(new Button(this.width - 112, 32, 100, 20,
                new TranslatableComponent("screen.dynamichammer.presets.button"),
                button -> {
                    if (this.minecraft != null) {
                        this.minecraft.setScreen(new HammerPresetScreen(this));
                    }
                }));

        int buttonsY = gridTop + gridPixels + 54;
        addRenderableWidget(new Button(centerX - 104, buttonsY, 100, 20,
                new TranslatableComponent("screen.dynamichammer.apply"), button -> applyAndClose()));
        addRenderableWidget(new Button(centerX + 4, buttonsY, 100, 20,
                new TranslatableComponent("screen.dynamichammer.cancel"), button -> onClose()));
    }

    private void applyAndClose() {
        ModNetwork.CHANNEL.sendToServer(new ConfigureHammerPacket(
                widthRadius, heightRadius, offsetRight, offsetUp, selectedSlot,
                customShape ? customMask : null));
        onClose();
    }

    HammerPresets.Preset createPreset(String name) {
        return new HammerPresets.Preset(name, widthRadius, heightRadius, offsetRight, offsetUp,
                customShape ? customMask : null);
    }

    void applyPreset(HammerPresets.Preset preset) {
        widthRadius = Mth.clamp(preset.widthRadius, 1, maximumRadius);
        heightRadius = Mth.clamp(preset.heightRadius, 1, maximumRadius);
        offsetRight = Mth.clamp(preset.offsetRight, -widthRadius, widthRadius);
        offsetUp = Mth.clamp(preset.offsetUp, -heightRadius, heightRadius);
        // normalizeCustomMask returns null for a mask it cannot use; the preset is then a plain rectangle.
        customMask = HammerSettings.normalizeCustomMask(preset.maskCopy(), widthRadius, heightRadius,
                -offsetRight, -offsetUp);
        customShape = customMask != null;
        shapeEditing = false;
        updateShapeButton();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 || button == 1) {
            int column = (int) ((mouseX - gridLeft) / cellPixels);
            int row = (int) ((mouseY - gridTop) / cellPixels);
            if (mouseX >= gridLeft && mouseY >= gridTop && column >= 0 && row >= 0
                    && column < CANVAS_SIZE && row < CANVAS_SIZE) {
                int clickedRight = column - CANVAS_RADIUS;
                int clickedUp = CANVAS_RADIUS - row;
                if (isAvailable(clickedRight, clickedUp) && isInsideSelection(clickedRight, clickedUp)) {
                    if (button == 0 && (shapeEditing || hasControlDown())) {
                        toggleMaskCell(clickedRight, clickedUp);
                    } else {
                        selectStrikeCell(clickedRight, clickedUp);
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(PoseStack poseStack, int mouseX, int mouseY, float partialTick) {
        renderBackground(poseStack);
        int centerX = this.width / 2;
        drawCenteredString(poseStack, this.font, this.title, centerX, 10, 0xFFFFFF);
        drawString(poseStack, this.font,
                new TranslatableComponent("screen.dynamichammer.width", HammerSettings.diameter(widthRadius)),
                centerX - 65, 38, 0xFFFFFF);
        drawString(poseStack, this.font,
                new TranslatableComponent("screen.dynamichammer.height", HammerSettings.diameter(heightRadius)),
                centerX + 115, 38, 0xFFFFFF);

        renderGrid(poseStack);
        int gridBottom = gridTop + gridPixels;
        drawCenteredString(poseStack, this.font,
                new TranslatableComponent("screen.dynamichammer.center", -offsetRight, -offsetUp),
                centerX, gridBottom + 6, 0xFFFFFF);
        drawCenteredString(poseStack, this.font,
                new TranslatableComponent(shapeEditing
                        ? "screen.dynamichammer.instructions_shape"
                        : "screen.dynamichammer.instructions"),
                centerX, gridBottom + 18, 0xA0A0A0);
        super.render(poseStack, mouseX, mouseY, partialTick);
    }

    private void renderGrid(PoseStack poseStack) {
        int displayedRight = -offsetRight;
        int displayedUp = -offsetUp;
        for (int row = 0; row < CANVAS_SIZE; row++) {
            int relativeUp = CANVAS_RADIUS - row;
            for (int column = 0; column < CANVAS_SIZE; column++) {
                int relativeRight = column - CANVAS_RADIUS;
                boolean available = isAvailable(relativeRight, relativeUp);
                boolean selected = relativeRight == displayedRight && relativeUp == displayedUp;
                boolean insideSelection = isInsideSelection(relativeRight, relativeUp);
                boolean customIncluded = !customShape
                        || HammerSettings.maskContains(customMask, relativeRight, relativeUp);
                boolean mined = available && insideSelection && customIncluded;
                int color = selected ? SELECTED_COLOR
                        : mined ? MINED_COLOR
                        : available && insideSelection && customShape ? CUSTOM_EXCLUDED_COLOR
                        : available ? AVAILABLE_COLOR
                        : UNAVAILABLE_COLOR;
                int x = gridLeft + column * cellPixels;
                int y = gridTop + row * cellPixels;
                int right = x + cellPixels;
                int bottom = y + cellPixels;
                fill(poseStack, x, y, right, bottom, CELL_BORDER_COLOR);
                if (cellPixels > 2) {
                    fill(poseStack, x + 1, y + 1, right - 1, bottom - 1, color);
                } else {
                    fill(poseStack, x, y, right, bottom, color);
                }
                if (customShape && customIncluded && available && insideSelection && cellPixels > 4) {
                    fill(poseStack, x + 1, y + 1, right - 1, y + 2, CUSTOM_OUTLINE_COLOR);
                    fill(poseStack, x + 1, bottom - 2, right - 1, bottom - 1, CUSTOM_OUTLINE_COLOR);
                    fill(poseStack, x + 1, y + 1, x + 2, bottom - 1, CUSTOM_OUTLINE_COLOR);
                    fill(poseStack, right - 2, y + 1, right - 1, bottom - 1, CUSTOM_OUTLINE_COLOR);
                }
            }
        }
    }

    private boolean isAvailable(int relativeRight, int relativeUp) {
        return Math.abs(relativeRight) <= maximumRadius && Math.abs(relativeUp) <= maximumRadius;
    }

    private boolean isInsideSelection(int relativeRight, int relativeUp) {
        return Math.abs(relativeRight) <= widthRadius && Math.abs(relativeUp) <= heightRadius;
    }

    private void resizeWidth(int direction) {
        int newRadius = Mth.clamp(widthRadius + direction, 1, maximumRadius);
        if (newRadius == widthRadius) {
            return;
        }
        offsetRight = HammerSettings.preserveEdgeOffset(widthRadius, newRadius, offsetRight);
        widthRadius = newRadius;
        clearCustomShape();
    }

    private void resizeHeight(int direction) {
        int newRadius = Mth.clamp(heightRadius + direction, 1, maximumRadius);
        if (newRadius == heightRadius) {
            return;
        }
        offsetUp = HammerSettings.preserveEdgeOffset(heightRadius, newRadius, offsetUp);
        heightRadius = newRadius;
        clearCustomShape();
    }

    private void toggleShapeEditing() {
        if (!customShape) {
            customMask = HammerSettings.fullMask(widthRadius, heightRadius);
            customShape = true;
        }
        shapeEditing = !shapeEditing;
        updateShapeButton();
    }

    private void toggleMaskCell(int relativeRight, int relativeUp) {
        if (!customShape) {
            customMask = HammerSettings.fullMask(widthRadius, heightRadius);
            customShape = true;
        }
        int strikeRight = -offsetRight;
        int strikeUp = -offsetUp;
        if (relativeRight == strikeRight && relativeUp == strikeUp) {
            HammerSettings.setMaskBit(customMask, relativeRight, relativeUp, true);
            return;
        }
        boolean enabled = HammerSettings.maskContains(customMask, relativeRight, relativeUp);
        HammerSettings.setMaskBit(customMask, relativeRight, relativeUp, !enabled);
        updateShapeButton();
    }

    private void selectStrikeCell(int relativeRight, int relativeUp) {
        offsetRight = -relativeRight;
        offsetUp = -relativeUp;
        if (customShape) {
            HammerSettings.setMaskBit(customMask, relativeRight, relativeUp, true);
        }
    }

    private void clearCustomShape() {
        customMask = null;
        customShape = false;
        shapeEditing = false;
        updateShapeButton();
    }

    private void updateShapeButton() {
        if (shapeButton != null) {
            shapeButton.setMessage(shapeButtonText());
        }
    }

    private TranslatableComponent shapeButtonText() {
        return new TranslatableComponent(shapeEditing
                ? "screen.dynamichammer.custom_shape_on"
                : customShape
                ? "screen.dynamichammer.custom_shape_saved"
                : "screen.dynamichammer.custom_shape_off");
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
