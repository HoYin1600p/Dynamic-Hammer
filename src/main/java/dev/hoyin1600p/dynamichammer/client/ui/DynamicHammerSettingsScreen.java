package dev.hoyin1600p.dynamichammer.client.ui;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.hoyin1600p.dynamichammer.DynamicHammer;
import dev.hoyin1600p.dynamichammer.HammerSettings;
import dev.hoyin1600p.dynamichammer.client.ClientEvents;
import dev.hoyin1600p.dynamichammer.client.DynamicHammerClientConfig;
import dev.hoyin1600p.dynamichammer.client.HammerConfigScreen;
import dev.hoyin1600p.dynamichammer.client.HammerPresetScreen;
import dev.hoyin1600p.dynamichammer.client.HammerPresets;
import dev.hoyin1600p.dynamichammer.client.update.UpdateNotice;
import dev.hoyin1600p.dynamichammer.client.update.UpdateNoticeFilter;
import dev.hoyin1600p.dynamichammer.client.update.UpdateNoticeService;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;

/**
 * Native Vault Hunters-styled settings screen for Dynamic Hammer.
 */
public final class DynamicHammerSettingsScreen extends Screen {
    private static final int MAX_PANEL_WIDTH = 460;
    private static final int LINE_HEIGHT = 10;
    private static final int CARD_GAP = 5;
    private static final int SECTION_GAP = 9;
    private static final int SCROLLBAR_WIDTH = 7;
    private static final int CONTROL_HEIGHT = 18;

    private final Screen parent;
    private final String versionBadge;

    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;
    private int headerY;
    private int listX;
    private int listY;
    private int listW;
    private int listH;
    private int contentX;
    private int contentW;
    private int scrollbarX;
    private int footerY;
    private int controlW;

    private Rect btnDefaults;
    private Rect btnDone;
    private Rect updateBadgeRect;
    private UpdateNotice hoveredUpdateNotice;

    private final List<RowItem> rows = new ArrayList<>();
    private int totalContentHeight;
    private double scrollOffset;
    private double maxScroll;

    private boolean draggingScrollbar;
    private double scrollbarDragStartY;
    private double scrollbarDragStartOffset;

    private int savedPresetCount;
    private String measuredHammerSummary = "";

    private record Rect(int x, int y, int w, int h) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private enum RowKind {
        SECTION_HEADER,
        HELD_HAMMER,
        SAVED_PRESETS,
        CONTROLS_HINT,
        UPDATE_CHECKS,
        UPDATE_FILTER
    }

    private static final class RowItem {
        final RowKind kind;
        final String title;
        final List<FormattedCharSequence> summaryLines;
        final int y;
        final int height;

        RowItem(RowKind kind, String title, List<FormattedCharSequence> summaryLines, int y, int height) {
            this.kind = kind;
            this.title = title;
            this.summaryLines = summaryLines;
            this.y = y;
            this.height = height;
        }
    }

    public DynamicHammerSettingsScreen(Screen parent) {
        super(new TranslatableComponent("screen.dynamichammer.settings.title"));
        this.parent = parent;
        this.versionBadge = resolveModVersion();
    }

    public static Screen create(Screen parent) {
        return new DynamicHammerSettingsScreen(parent);
    }

    public static void open(Screen parent) {
        Minecraft.getInstance().setScreen(create(parent));
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    @Override
    protected void init() {
        this.savedPresetCount = HammerPresets.load().size();
        rebuildLayout();
    }

    private void rebuildLayout() {
        panelW = Math.min(Math.max(220, this.width - 24), MAX_PANEL_WIDTH);
        int maxPanelH = Math.max(150, this.height - 24);
        int topChrome = 30;
        int bottomChrome = 36;
        int maxListH = Math.max(60, maxPanelH - topChrome - bottomChrome);

        int innerListW = panelW - 20;
        int fullContentW = Math.max(160, innerListW - 12);
        String hammerSummary = currentHammerSummary(readHeldHammer());
        measuredHammerSummary = hammerSummary;

        // First pass: measure without reserving scrollbar space.
        controlW = Math.min(104, Math.max(78, fullContentW / 3));
        totalContentHeight = measureRows(fullContentW, hammerSummary);

        boolean needsScroll = totalContentHeight > maxListH;
        if (needsScroll) {
            contentW = Math.max(150, innerListW - 6 - SCROLLBAR_WIDTH - 4 - 6);
            controlW = Math.min(104, Math.max(76, contentW / 3));
            totalContentHeight = measureRows(contentW, hammerSummary);
            listH = maxListH;
            panelH = maxPanelH;
        } else {
            contentW = fullContentW;
            listH = Math.max(80, totalContentHeight);
            panelH = Math.min(maxPanelH, topChrome + listH + bottomChrome);
        }

        panelX = (this.width - panelW) / 2;
        panelY = (this.height - panelH) / 2;
        headerY = panelY + 8;
        listX = panelX + 10;
        listY = panelY + topChrome;
        listW = innerListW;
        footerY = panelY + panelH - 28;
        listH = Math.max(60, footerY - listY - 8);
        contentX = listX + 6;
        scrollbarX = listX + listW - SCROLLBAR_WIDTH - 4;

        maxScroll = Math.max(0.0, totalContentHeight - listH);
        scrollOffset = Mth.clamp(scrollOffset, 0.0, maxScroll);

        String defaultsText = I18n.get("screen.dynamichammer.settings.defaults");
        String doneText = I18n.get("gui.done");
        int defW = Math.max(76, this.font.width(defaultsText) + 18);
        int doneW = Math.max(76, this.font.width(doneText) + 18);
        btnDefaults = new Rect(panelX + 10, footerY, defW, 20);
        btnDone = new Rect(panelX + panelW - 10 - doneW, footerY, doneW, 20);
    }

    private int measureRows(int availableContentW, String hammerSummary) {
        rows.clear();
        int y = 6;
        int actionTextW = Math.max(96, availableContentW - controlW - 26);
        int fullTextW = Math.max(120, availableContentW - 20);

        // Section 1: Hammer Configuration
        rows.add(new RowItem(
                RowKind.SECTION_HEADER,
                I18n.get("screen.dynamichammer.settings.section.hammer"),
                List.of(),
                y,
                16
        ));
        y += 19;

        RowItem hammerRow = buildCardRow(
                RowKind.HELD_HAMMER,
                I18n.get("screen.dynamichammer.settings.hammer.title"),
                hammerSummary,
                actionTextW,
                y
        );
        rows.add(hammerRow);
        y += hammerRow.height + CARD_GAP;

        RowItem presetsRow = buildCardRow(
                RowKind.SAVED_PRESETS,
                I18n.get("screen.dynamichammer.settings.presets.title"),
                formatPresetSummary(savedPresetCount),
                actionTextW,
                y
        );
        rows.add(presetsRow);
        y += presetsRow.height + CARD_GAP;

        String keyName = ClientEvents.OPEN_CONFIG.getTranslatedKeyMessage().getString();
        RowItem controlsRow = buildCardRow(
                RowKind.CONTROLS_HINT,
                I18n.get("screen.dynamichammer.settings.controls.title"),
                I18n.get("screen.dynamichammer.settings.controls.summary", keyName),
                fullTextW,
                y
        );
        rows.add(controlsRow);
        y += controlsRow.height + SECTION_GAP;

        // Section 2: Update Notifications
        rows.add(new RowItem(
                RowKind.SECTION_HEADER,
                I18n.get("screen.dynamichammer.settings.section.updates"),
                List.of(),
                y,
                16
        ));
        y += 19;

        RowItem checkRow = buildCardRow(
                RowKind.UPDATE_CHECKS,
                I18n.get("screen.dynamichammer.settings.updates.check.title"),
                I18n.get("screen.dynamichammer.settings.updates.check.summary"),
                actionTextW,
                y
        );
        rows.add(checkRow);
        y += checkRow.height + CARD_GAP;

        RowItem filterRow = buildCardRow(
                RowKind.UPDATE_FILTER,
                I18n.get("screen.dynamichammer.settings.updates.filter.title"),
                I18n.get("screen.dynamichammer.settings.updates.filter.summary"),
                actionTextW,
                y
        );
        rows.add(filterRow);
        y += filterRow.height + 6;

        return y;
    }

    private RowItem buildCardRow(RowKind kind, String title, String summary, int wrapWidth, int y) {
        List<FormattedCharSequence> lines = this.font.split(new TextComponent(summary), wrapWidth);
        int textH = 19 + lines.size() * LINE_HEIGHT + 6;
        int height = Math.max(36, textH);
        return new RowItem(kind, title, lines, y, height);
    }

    @Override
    public void render(PoseStack pose, int mouseX, int mouseY, float partialTick) {
        VaultUiTheme.drawWithOwnColours(() -> renderVaultContent(pose, mouseX, mouseY));
    }

    private void renderVaultContent(PoseStack pose, int mouseX, int mouseY) {
        HammerSettings.Configuration heldConfig = readHeldHammer();
        String liveSummary = currentHammerSummary(heldConfig);
        if (!liveSummary.equals(measuredHammerSummary)) {
            rebuildLayout();
        }

        VaultUiTheme.Palette p = VaultUiTheme.currentPalette();
        fill(pose, 0, 0, this.width, this.height, p.light() ? 0xFF28282C : 0xFF101014);
        VaultUiTheme.drawBeveledPanel(pose, panelX, panelY, panelW, panelH, p);

        renderHeader(pose, mouseX, mouseY, p);
        renderList(pose, mouseX, mouseY, heldConfig, p);
        renderFooter(pose, mouseX, mouseY, p);
        renderUpdateTooltip(pose, mouseX, mouseY, p);
    }

    private void renderHeader(PoseStack pose, int mouseX, int mouseY, VaultUiTheme.Palette p) {
        updateBadgeRect = null;
        hoveredUpdateNotice = null;

        int tx = panelX + 12;
        int ty = headerY + 5;
        String titleStr = this.title.getString();
        drawText(pose, titleStr, tx, ty, p.light() ? p.titleTextRgb() : p.sectionAccentRgb(), p);

        int badgeX = tx + this.font.width(titleStr) + 8;
        if (!versionBadge.isEmpty()) {
            int bw = VaultUiTheme.drawPillBadge(
                    pose, this.font, badgeX, headerY + 4, "v" + versionBadge,
                    p.light() ? 0x3A5A8C : 0x7FB3FF, p
            );
            badgeX += bw + 5;
        }

        UpdateNotice notice = UpdateNoticeService.currentNotice();
        if (notice != null) {
            int availW = (panelX + panelW - 12) - badgeX;
            if (availW >= 36) {
                boolean critical = notice.severity() == UpdateNotice.Severity.CRITICAL;
                int accent = VaultUiTheme.updateAccentRgb(critical, p);
                String label = I18n.get(critical
                        ? "screen.dynamichammer.settings.update.badge.critical"
                        : "screen.dynamichammer.settings.update.badge.normal");
                String fitted = fitPillText(label, availW - 8);
                int pillW = this.font.width(fitted) + 8;
                int pillY = headerY + 4;
                Rect rect = new Rect(badgeX, pillY, pillW, 11);
                boolean hovered = rect.contains(mouseX, mouseY);
                VaultUiTheme.drawInteractivePillBadge(pose, this.font, badgeX, pillY, fitted, accent, hovered, p);
                updateBadgeRect = rect;
                if (hovered) {
                    hoveredUpdateNotice = notice;
                }
            }
        }
    }

    private void renderList(
            PoseStack pose,
            int mouseX,
            int mouseY,
            HammerSettings.Configuration heldConfig,
            VaultUiTheme.Palette p
    ) {
        VaultUiTheme.drawInsetPanel(pose, listX, listY, listW, listH, p);

        boolean updatesEnabled = DynamicHammerClientConfig.updateChecksEnabled();
        UpdateNoticeFilter filter = DynamicHammerClientConfig.updateNoticeFilter();

        enableListScissor();
        try {
            int scrollPx = (int) Math.round(scrollOffset);
            boolean mouseInList = hit(mouseX, mouseY, listX + 1, listY + 1, listW - 2, listH - 2);
            int effMouseX = mouseInList ? mouseX : -10000;
            int effMouseY = mouseInList ? mouseY : -10000;

            for (RowItem row : rows) {
                int ry = listY + row.y - scrollPx;
                if (ry + row.height < listY - 4) {
                    continue;
                }
                if (ry > listY + listH + 4) {
                    break;
                }
                switch (row.kind) {
                    case SECTION_HEADER -> VaultUiTheme.drawSectionHeader(
                            pose, this.font, contentX + 2, ry + 4, contentW - 4, row.title, p
                    );
                    case HELD_HAMMER -> renderActionCard(
                            pose, row, ry, effMouseX, effMouseY,
                            I18n.get("screen.dynamichammer.settings.hammer.configure"),
                            !heldConfig.hammer(), false, p
                    );
                    case SAVED_PRESETS -> renderActionCard(
                            pose, row, ry, effMouseX, effMouseY,
                            I18n.get("screen.dynamichammer.settings.presets.manage"),
                            false, false, p
                    );
                    case CONTROLS_HINT -> renderInfoCard(pose, row, ry, p);
                    case UPDATE_CHECKS -> renderToggleCard(pose, row, ry, effMouseX, effMouseY, updatesEnabled, p);
                    case UPDATE_FILTER -> renderActionCard(
                            pose, row, ry, effMouseX, effMouseY,
                            filterLabel(filter),
                            !updatesEnabled, !updatesEnabled, p
                    );
                }
            }
        } finally {
            RenderSystem.disableScissor();
        }

        if (maxScroll > 0) {
            boolean overScrollbar = hit(mouseX, mouseY, scrollbarX - 1, listY + 3, SCROLLBAR_WIDTH + 2, listH - 6)
                    || draggingScrollbar;
            VaultUiTheme.drawSlimScrollbar(
                    pose,
                    scrollbarX,
                    listY + 3,
                    listH - 6,
                    scrollOffset,
                    maxScroll,
                    listH,
                    totalContentHeight,
                    overScrollbar,
                    p
            );
        }
    }

    private void renderActionCard(
            PoseStack pose,
            RowItem row,
            int ry,
            int mouseX,
            int mouseY,
            String buttonLabel,
            boolean buttonDisabled,
            boolean dimText,
            VaultUiTheme.Palette p
    ) {
        boolean cardHovered = !dimText && hit(mouseX, mouseY, contentX, ry, contentW, row.height);
        drawCardFrame(pose, contentX, ry, contentW, row.height, cardHovered, p);

        int titleColor = dimText ? p.summaryRgb() : p.labelRgb();
        drawText(pose, row.title, contentX + 10, ry + 7, titleColor, p);

        int sy = ry + 19;
        for (FormattedCharSequence line : row.summaryLines) {
            drawSeq(pose, line, contentX + 10, sy, p.summaryRgb(), p);
            sy += LINE_HEIGHT;
        }

        Rect btn = controlRect(ry, row.height);
        boolean btnHovered = !buttonDisabled && btn.contains(mouseX, mouseY);
        VaultUiTheme.drawVaultButton(pose, this.font, btn.x, btn.y, btn.w, btn.h,
                buttonLabel, btnHovered, buttonDisabled, p);
    }

    private void renderToggleCard(
            PoseStack pose,
            RowItem row,
            int ry,
            int mouseX,
            int mouseY,
            boolean value,
            VaultUiTheme.Palette p
    ) {
        boolean cardHovered = hit(mouseX, mouseY, contentX, ry, contentW, row.height);
        drawCardFrame(pose, contentX, ry, contentW, row.height, cardHovered, p);

        drawText(pose, row.title, contentX + 10, ry + 7, p.labelRgb(), p);
        int sy = ry + 19;
        for (FormattedCharSequence line : row.summaryLines) {
            drawSeq(pose, line, contentX + 10, sy, p.summaryRgb(), p);
            sy += LINE_HEIGHT;
        }

        Rect ctrl = controlRect(ry, row.height);
        boolean toggleHovered = ctrl.contains(mouseX, mouseY);
        VaultUiTheme.drawPillToggle(pose, this.font, ctrl.x, ctrl.y, ctrl.w, ctrl.h, value, toggleHovered, p);
    }

    private void renderInfoCard(PoseStack pose, RowItem row, int ry, VaultUiTheme.Palette p) {
        drawCardFrame(pose, contentX, ry, contentW, row.height, false, p);
        drawText(pose, row.title, contentX + 10, ry + 7, p.labelRgb(), p);
        int sy = ry + 19;
        for (FormattedCharSequence line : row.summaryLines) {
            drawSeq(pose, line, contentX + 10, sy, p.summaryRgb(), p);
            sy += LINE_HEIGHT;
        }
    }

    private void renderFooter(PoseStack pose, int mouseX, int mouseY, VaultUiTheme.Palette p) {
        String defaultsText = I18n.get("screen.dynamichammer.settings.defaults");
        String doneText = I18n.get("gui.done");
        VaultUiTheme.drawVaultButton(pose, this.font, btnDefaults.x, btnDefaults.y, btnDefaults.w, btnDefaults.h,
                defaultsText, btnDefaults.contains(mouseX, mouseY), false, p);
        VaultUiTheme.drawVaultButton(pose, this.font, btnDone.x, btnDone.y, btnDone.w, btnDone.h,
                doneText, btnDone.contains(mouseX, mouseY), false, p);
    }

    private void renderUpdateTooltip(PoseStack pose, int mouseX, int mouseY, VaultUiTheme.Palette p) {
        UpdateNotice notice = hoveredUpdateNotice;
        if (notice == null) {
            return;
        }
        boolean critical = notice.severity() == UpdateNotice.Severity.CRITICAL;
        int headerRgb = VaultUiTheme.updateAccentRgb(critical, p);
        String header = I18n.get(
                critical
                        ? "screen.dynamichammer.settings.update.tooltip.critical"
                        : "screen.dynamichammer.settings.update.tooltip.normal",
                notice.targetVersion()
        );
        int bodyWrap = Math.min(260, Math.max(140, panelW - 24));
        List<FormattedCharSequence> body = notice.message().isBlank()
                ? List.of()
                : this.font.split(new TextComponent(notice.message()), bodyWrap);
        String hint = isSafeHttpsUrl(notice.downloadUrl())
                ? I18n.get("screen.dynamichammer.settings.update.tooltip.click")
                : null;
        int hintRgb = p.light() ? 0x1A6B8A : 0x55FFFF;
        VaultUiTheme.drawTooltipBox(
                pose, this.font, mouseX, mouseY, panelX, panelY, panelW, panelH,
                header, headerRgb, body, hint, hintRgb, p
        );
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        // Header update badge -> confirm & open CurseForge download page
        if (button == 0 && updateBadgeRect != null && updateBadgeRect.contains(mouseX, mouseY)) {
            UpdateNotice notice = UpdateNoticeService.currentNotice();
            if (notice != null && isSafeHttpsUrl(notice.downloadUrl()) && this.minecraft != null) {
                playClick();
                String url = notice.downloadUrl().trim();
                this.minecraft.setScreen(new ConfirmLinkScreen(confirmed -> {
                    if (confirmed) {
                        Util.getPlatform().openUri(url);
                    }
                    if (this.minecraft != null) {
                        this.minecraft.setScreen(this);
                    }
                }, url, true));
                return true;
            }
        }

        // Footer buttons
        if (button == 0) {
            if (btnDefaults != null && btnDefaults.contains(mouseX, mouseY)) {
                playClick();
                resetToDefaults();
                return true;
            }
            if (btnDone != null && btnDone.contains(mouseX, mouseY)) {
                playClick();
                onClose();
                return true;
            }
        }

        // Scrollbar drag or track jump
        if (button == 0 && maxScroll > 0
                && hit(mouseX, mouseY, scrollbarX - 2, listY + 3, SCROLLBAR_WIDTH + 4, listH - 6)) {
            draggingScrollbar = true;
            scrollbarDragStartY = mouseY;
            double trackH = Math.max(1, listH - 6);
            double fraction = Mth.clamp((mouseY - (listY + 3)) / trackH, 0.0, 1.0);
            scrollOffset = Mth.clamp(fraction * maxScroll, 0.0, maxScroll);
            scrollbarDragStartOffset = scrollOffset;
            return true;
        }

        // Rows inside viewport
        if (hit(mouseX, mouseY, listX + 1, listY + 1, listW - 2, listH - 2)) {
            int scrollPx = (int) Math.round(scrollOffset);
            for (RowItem row : rows) {
                int ry = listY + row.y - scrollPx;
                if (mouseY < ry || mouseY >= ry + row.height) {
                    continue;
                }
                Rect ctrl = controlRect(ry, row.height);
                if (row.kind == RowKind.HELD_HAMMER && button == 0 && ctrl.contains(mouseX, mouseY)) {
                    if (this.minecraft != null && this.minecraft.player != null) {
                        ItemStack stack = this.minecraft.player.getMainHandItem();
                        if (!stack.isEmpty() && HammerSettings.configuration(stack).hammer()) {
                            playClick();
                            this.minecraft.setScreen(new HammerConfigScreen(
                                    stack, this.minecraft.player.getInventory().selected, this
                            ));
                            return true;
                        }
                    }
                    return false;
                }
                if (row.kind == RowKind.SAVED_PRESETS && button == 0 && ctrl.contains(mouseX, mouseY)) {
                    if (this.minecraft != null) {
                        playClick();
                        this.minecraft.setScreen(new HammerPresetScreen(this));
                        return true;
                    }
                    return false;
                }
                if (row.kind == RowKind.UPDATE_CHECKS && button == 0 && ctrl.contains(mouseX, mouseY)) {
                    playClick();
                    boolean next = !DynamicHammerClientConfig.updateChecksEnabled();
                    DynamicHammerClientConfig.setUpdateChecksEnabled(next);
                    UpdateNoticeService.setEnabled(next);
                    return true;
                }
                if (row.kind == RowKind.UPDATE_FILTER && (button == 0 || button == 1)
                        && ctrl.contains(mouseX, mouseY)
                        && DynamicHammerClientConfig.updateChecksEnabled()) {
                    playClick();
                    UpdateNoticeFilter current = DynamicHammerClientConfig.updateNoticeFilter();
                    UpdateNoticeFilter next = current == UpdateNoticeFilter.CRITICAL
                            ? UpdateNoticeFilter.ALL
                            : UpdateNoticeFilter.CRITICAL;
                    DynamicHammerClientConfig.setUpdateNoticeFilter(next);
                    UpdateNoticeService.setFilter(next);
                    return true;
                }
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button == 0 && draggingScrollbar && maxScroll > 0) {
            int trackH = Math.max(1, listH - 6);
            int thumbH = Math.max(20, (int) Math.round(trackH * (listH / (double) Math.max(1, totalContentHeight))));
            int travel = Math.max(1, trackH - thumbH);
            double deltaRatio = (mouseY - scrollbarDragStartY) / (double) travel;
            scrollOffset = Mth.clamp(scrollbarDragStartOffset + deltaRatio * maxScroll, 0.0, maxScroll);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        draggingScrollbar = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (maxScroll > 0 && hit(mouseX, mouseY, listX, listY, listW, listH)) {
            scrollOffset = Mth.clamp(scrollOffset - delta * 24.0, 0.0, maxScroll);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
        }
    }

    private void resetToDefaults() {
        DynamicHammerClientConfig.setUpdateNoticeFilter(UpdateNoticeFilter.CRITICAL);
        UpdateNoticeService.setFilter(UpdateNoticeFilter.CRITICAL);
        DynamicHammerClientConfig.setUpdateChecksEnabled(true);
        UpdateNoticeService.setEnabled(true);
    }

    private Rect controlRect(int ry, int rowHeight) {
        int ctrlX = contentX + contentW - controlW - 8;
        int ctrlY = ry + Math.max(6, (rowHeight - CONTROL_HEIGHT) / 2);
        return new Rect(ctrlX, ctrlY, controlW, CONTROL_HEIGHT);
    }

    private void drawCardFrame(PoseStack pose, int x, int y, int w, int h, boolean hovered, VaultUiTheme.Palette p) {
        fill(pose, x, y, x + w, y + h, p.outlineArgb());
        fill(pose, x + 1, y + 1, x + w - 1, y + h - 1, p.panelArgb());
        fill(pose, x + 1, y + 1, x + w - 2, y + 2, p.lightEdgeArgb());
        fill(pose, x + 2, y + h - 2, x + w - 1, y + h - 1, p.shadowArgb());
        if (hovered) {
            fill(pose, x + 1, y + 1, x + w - 1, y + h - 1, p.rowHoverArgb());
        }
    }

    private void drawText(PoseStack pose, String text, int x, int y, int rgb, VaultUiTheme.Palette p) {
        if (p.light()) {
            this.font.draw(pose, text, x, y, rgb);
        } else {
            this.font.drawShadow(pose, text, x, y, rgb);
        }
    }

    private void drawSeq(PoseStack pose, FormattedCharSequence seq, int x, int y, int rgb, VaultUiTheme.Palette p) {
        if (p.light()) {
            this.font.draw(pose, seq, x, y, rgb);
        } else {
            this.font.drawShadow(pose, seq, x, y, rgb);
        }
    }

    private void enableListScissor() {
        if (this.minecraft == null) {
            return;
        }
        Window window = this.minecraft.getWindow();
        double scale = window.getGuiScale();
        int sx = Math.max(0, (int) Math.floor((listX + 1) * scale));
        int sy = Math.max(0, (int) Math.floor(window.getHeight() - (listY + listH - 1) * scale));
        int sw = Math.max(0, (int) Math.ceil((listW - 2) * scale));
        int sh = Math.max(0, (int) Math.ceil((listH - 2) * scale));
        RenderSystem.enableScissor(sx, sy, sw, sh);
    }

    private HammerSettings.Configuration readHeldHammer() {
        if (this.minecraft == null || this.minecraft.player == null) {
            return HammerSettings.configuration(ItemStack.EMPTY);
        }
        ItemStack stack = this.minecraft.player.getMainHandItem();
        if (stack.isEmpty()) {
            return HammerSettings.configuration(ItemStack.EMPTY);
        }
        return HammerSettings.configuration(stack);
    }

    private static String currentHammerSummary(HammerSettings.Configuration config) {
        if (!config.hammer()) {
            return I18n.get("screen.dynamichammer.settings.hammer.none");
        }
        int widthBlocks = HammerSettings.diameter(config.widthRadius());
        int heightBlocks = HammerSettings.diameter(config.heightRadius());
        if (config.customShape()) {
            return I18n.get("screen.dynamichammer.settings.hammer.custom_area", widthBlocks, heightBlocks);
        }
        return I18n.get("screen.dynamichammer.settings.hammer.area", widthBlocks, heightBlocks);
    }

    private static String formatPresetSummary(int count) {
        if (count <= 0) {
            return I18n.get("screen.dynamichammer.settings.presets.none");
        }
        if (count == 1) {
            return I18n.get("screen.dynamichammer.settings.presets.one");
        }
        return I18n.get("screen.dynamichammer.settings.presets.many", count);
    }

    private static String filterLabel(UpdateNoticeFilter filter) {
        if (filter == UpdateNoticeFilter.ALL) {
            return I18n.get("screen.dynamichammer.settings.updates.filter.all");
        }
        return I18n.get("screen.dynamichammer.settings.updates.filter.critical");
    }

    private String fitPillText(String text, int maxTextWidth) {
        if (maxTextWidth <= 0) {
            return "";
        }
        if (this.font.width(text) <= maxTextWidth) {
            return text;
        }
        String ellipsis = "...";
        int ellipsisW = this.font.width(ellipsis);
        if (maxTextWidth <= ellipsisW) {
            return this.font.plainSubstrByWidth(text, maxTextWidth);
        }
        return this.font.plainSubstrByWidth(text, maxTextWidth - ellipsisW) + ellipsis;
    }

    static boolean isSafeHttpsUrl(String url) {
        if (url == null || url.isBlank()) {
            return false;
        }
        try {
            URI uri = URI.create(url.trim());
            String host = uri.getHost();
            return "https".equalsIgnoreCase(uri.getScheme())
                    && host != null
                    && (host.equalsIgnoreCase("curseforge.com")
                    || host.toLowerCase(Locale.ROOT).endsWith(".curseforge.com"));
        } catch (IllegalArgumentException ignored) {
            return false;
        }
    }

    private static boolean hit(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static void playClick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.getSoundManager() != null) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }
    }

    private static String resolveModVersion() {
        try {
            return ModList.get().getModContainerById(DynamicHammer.MOD_ID)
                    .map(c -> c.getModInfo().getVersion().toString())
                    .orElse("");
        } catch (Throwable ignored) {
            return "";
        }
    }
}
