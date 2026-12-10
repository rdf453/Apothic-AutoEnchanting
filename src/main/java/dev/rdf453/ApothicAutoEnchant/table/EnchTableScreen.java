package dev.rdf453.ApothicAutoEnchant.table;

import dev.shadowsoffire.apotheosis.ench.table.ApothEnchantScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.inventory.EnchantmentNames;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.EnchantmentMenu;

public class EnchTableScreen extends ApothEnchantScreen {
    private static final int CONTROL_WIDTH = 208;
    private static final int CONTROL_GAP = 8;
    private static final int BUTTON_GAP = 8;
    private static final int BUTTON_HEIGHT = 20;

    private int costSet = -1;
    private int controlX;
    private int controlY;
    private int controlWidth;
    private StringWidget levelLabel;
    private Button activation;

    private record XpButton(int column, int row, String label, int id, int color) {}

    private static final XpButton[] XP_BUTTONS = {
            new XpButton(0, 0, "+ALL", 6, 0x4CFC12),
            new XpButton(0, 1, "+10LV", 7, 0x4CFC12),
            new XpButton(1, 0, "-10LV", 8, 0xFC444A),
            new XpButton(1, 1, "-ALL", 9, 0xFC444A)
    };

    public EnchTableScreen(EnchantmentMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    private EnchantMenu autoMenu() {
        return (EnchantMenu) this.menu;
    }

    @Override
    protected void init() {
        super.init();
        int guiLeft = (this.width - this.imageWidth) / 2;
        this.controlWidth = Math.max(100, Math.min(CONTROL_WIDTH, guiLeft - CONTROL_GAP - 4));
        this.controlX = Math.max(4, guiLeft - this.controlWidth - CONTROL_GAP);
        this.controlY = (this.height - this.imageHeight) / 2;
        int buttonWidth = (this.controlWidth - BUTTON_GAP) / 2;

        for (XpButton data : XP_BUTTONS) {
            this.addRenderableWidget(Button.builder(
                    colored(data.label(), data.color()),
                    button -> this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, data.id()))
                    .bounds(this.controlX + data.column() * (buttonWidth + BUTTON_GAP),
                            this.controlY + data.row() * (BUTTON_HEIGHT + 4), buttonWidth, BUTTON_HEIGHT)
                    .build());
        }

        this.levelLabel = new StringWidget(xpLevelMessage(), this.font);
        this.levelLabel.setWidth(70);
        this.levelLabel.setHeight(20);
        this.levelLabel.setX(centeredXpLabelX());
        this.levelLabel.setY(this.controlY + 43);
        this.addRenderableWidget(this.levelLabel);

        int activationWidth = Math.min(120, this.controlWidth);
        this.activation = Button.builder(activationMessage(),
                button -> this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 10))
                .bounds(this.controlX + (this.controlWidth - activationWidth) / 2,
                        this.controlY + 72, activationWidth, BUTTON_HEIGHT)
                .build();
        this.addRenderableWidget(this.activation);
    }

    private static Component colored(String text, int color) {
        return Component.literal(text).withStyle(style -> style.withColor(TextColor.fromRgb(color)));
    }

    private Component activationMessage() {
        boolean enabled = this.autoMenu().getDisplayedActivation();
        return colored(enabled ? "ON" : "OFF", enabled ? 0x4CFC12 : 0xFC444A);
    }

    private Component xpLevelMessage() {
        return colored(Integer.toString(this.autoMenu().getDisplayedXpLevel()), 0x4CFC12);
    }

    private int centeredXpLabelX() {
        return this.controlX + (this.controlWidth - this.font.width(xpLevelMessage())) / 2;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int guiLeft = (this.width - this.imageWidth) / 2;
        int guiTop = (this.height - this.imageHeight) / 2;
        for (int slot = 0; slot < 3; slot++) {
            double x = mouseX - (guiLeft + 60);
            double y = mouseY - (guiTop + 14 + 19 * slot);
            if (x >= 0 && y >= 0 && x < 108 && y < 19) {
                int buttonId = this.costSet == slot ? -1 : slot + 3;
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, buttonId);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void containerTick() {
        float previousEterna = this.eterna;
        float previousQuanta = this.quanta;
        float previousArcana = this.arcana;
        super.containerTick();
        this.lastEterna = previousEterna;
        this.lastQuanta = previousQuanta;
        this.lastArcana = previousArcana;
        this.eterna = approach(previousEterna, this.autoMenu().getDisplayedEterna());
        this.quanta = approach(previousQuanta, this.autoMenu().getDisplayedQuanta());
        this.arcana = approach(previousArcana, this.autoMenu().getDisplayedArcana());
    }

    private static float approach(float current, float target) {
        float difference = target - current;
        float step = Math.max(0.16F, Math.abs(difference) * 0.1F);
        return current + Math.copySign(Math.min(Math.abs(difference), step), difference);
    }

    // Adapted from the Apothic Enchanting table screen (MIT License).
    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        super.renderBg(graphics, partialTick, mouseX, mouseY);
        this.costSet = this.autoMenu().getCostSetter();
        this.activation.setMessage(this.activationMessage());
        this.levelLabel.setMessage(this.xpLevelMessage());
        this.levelLabel.setX(this.centeredXpLabelX());

        int guiLeft = (this.width - this.imageWidth) / 2;
        int guiTop = (this.height - this.imageHeight) / 2;
        EnchantmentNames.getInstance().initSeed(this.menu.getEnchantmentSeed());

        for (int slot = 0; slot < 3; slot++) {
            int rowY = guiTop + 14 + 19 * slot;
            int rowX = guiLeft + 60;
            boolean selected = this.costSet == slot;
            boolean hovered = mouseX >= rowX && mouseX < rowX + 108
                    && mouseY >= rowY && mouseY < rowY + 19;
            int cost = this.menu.costs[slot];
            boolean hasOption = cost > 0 && this.menu.enchantClue[slot] != -1;

            graphics.blit(TEXTURES, rowX, rowY, 148, selected || hovered ? 237 : 199, 108, 19);
            graphics.blit(TEXTURES, rowX + 1, rowY + 1, 16 * slot, 223, 16, 16);

            String displayCost = hasOption ? Integer.toString(cost) : "";
            int textWidth = 86 - this.font.width(displayCost);
            FormattedText name = EnchantmentNames.getInstance().getRandomName(this.font, textWidth);
            int color = selected || hovered ? 0xFFFFFF00 : 0xFFB4E6A0;
            graphics.drawWordWrap(this.font, name, rowX + 20, rowY + 2, textWidth, color);
            graphics.drawString(this.font, displayCost, rowX + 106 - this.font.width(displayCost),
                    rowY + 7, color, false);
        }
    }
}
