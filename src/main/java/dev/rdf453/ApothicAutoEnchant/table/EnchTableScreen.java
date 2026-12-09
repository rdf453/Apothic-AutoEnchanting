package dev.rdf453.ApothicAutoEnchant.table;






import dev.shadowsoffire.apothic_enchanting.table.ApothEnchantmentScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.inventory.EnchantmentNames;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;



public class EnchTableScreen extends ApothEnchantmentScreen {
	
	private EnchantMenu autoMenu() {
		return (EnchantMenu) this.menu;
	}

	private int costSet = -1;
	private int controlX;
	private int controlY;
	private int controlWidth;
	private StringWidget levelLabel;

	private record XpButton(int column, int row, String label, int id, int color) {}

	private Button activation;

	private static final int CONTROL_WIDTH = 208;
	private static final int CONTROL_GAP = 8;
	private static final int BUTTON_GAP = 8;
	private static final int BUTTON_HEIGHT = 20;
	private static final XpButton[] XP_BUTTONS = new XpButton[] {
		new XpButton(0, 0, "+ALL", 6, 0x4CFC12),
		new XpButton(0, 1, "+10LV", 7, 0x4CFC12),
		new XpButton(1, 0, "-10LV", 8, 0xFC444A),
		new XpButton(1, 1, "-ALL", 9, 0xFC444A)
	};

	public EnchTableScreen(EnchantmentMenu menu, Inventory inv, Component title){
		super(menu,inv,title);
	}

	
	//버튼 추가는 여기서
	@Override
	protected void init() {
		super.init();
		int guiLeft = (this.width - this.imageWidth) / 2;
		this.controlWidth = Math.max(100, Math.min(CONTROL_WIDTH, guiLeft - CONTROL_GAP - 4));
		this.controlX = Math.max(4, guiLeft - this.controlWidth - CONTROL_GAP);
		this.controlY = (this.height - this.imageHeight) / 2;
		int buttonWidth = (this.controlWidth - BUTTON_GAP) / 2;

		for (XpButton data : XP_BUTTONS) {
			Button btn = Button.builder(
				Component.literal(data.label()).withColor(data.color()),
				button -> this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, data.id()))
				.bounds(
					this.controlX + data.column() * (buttonWidth + BUTTON_GAP),
					this.controlY + data.row() * (BUTTON_HEIGHT + 4),
					buttonWidth,
					BUTTON_HEIGHT)
				.build();
			this.addRenderableWidget(btn);
		}

		levelLabel = new StringWidget(xpLevelMessage(), this.font);
		levelLabel.setWidth(70);
		levelLabel.setHeight(20);
		levelLabel.setX(centeredXpLabelX());
		levelLabel.setY(this.controlY + 43);
		this.addRenderableWidget(levelLabel);

		int activationWidth = Math.min(120, this.controlWidth);
		activation = Button.builder(
			activationMessage(),
			button -> this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 10))
			.bounds(
				this.controlX + (this.controlWidth - activationWidth) / 2,
				this.controlY + 72,
				activationWidth,
				BUTTON_HEIGHT)
			.build();
		this.addRenderableWidget(activation);
	}

	private Component activationMessage() {
		boolean enabled = autoMenu().getDisplayedActivation();
		return Component.literal(enabled ? "ON" : "OFF")
			.withColor(enabled ? 0x4CFC12 : 0xFC444A);
	}

	private Component xpLevelMessage() {
		return Component.literal(Integer.toString(autoMenu().getDisplayedXpLevel()))
			.withColor(0x4CFC12);
	}

	private int centeredXpLabelX() {
		return this.controlX + (this.controlWidth - this.font.width(xpLevelMessage())) / 2;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		int xo = (this.width - this.imageWidth) / 2;
		int yo = (this.height - this.imageHeight) / 2;

		for (int i = 0; i < 3; i++) {
			double x = event.x() - (xo + 60);
			double y = event.y() - (yo + 14 + 19 * i);
			if (x >= 0 && y >= 0 && x < 108 && y < 19) {
				int buttonId = costSet == i ? -1 : i + 3;
				this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, buttonId);
				return true;
			}
		}

		return super.mouseClicked(event , doubleClick);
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
		this.eterna = approach(previousEterna, autoMenu().getDisplayedEterna());
		this.quanta = approach(previousQuanta, autoMenu().getDisplayedQuanta());
		this.arcana = approach(previousArcana, autoMenu().getDisplayedArcana());
	}

	private static float approach(float current, float target) {
		float difference = target - current;
		float step = Math.max(0.16F, Math.abs(difference) * 0.1F);
		return current + Math.copySign(Math.min(Math.abs(difference), step), difference);
	}

	// Copyright notice for derived work:
	// This file includes modified code from Apothic Enchanting.
	// Original work: Apothic Enchanting
	// Original author: Shadows_of_Fire
	// License of original work: MIT
	// Changes in this file: adapted and modified for this project by rdf453
	@Override
	public void extractBackground(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTicks){
		super.extractBackground(gfx, mouseX, mouseY, partialTicks);
		costSet = autoMenu().getCostSetter();
		activation.setMessage(activationMessage());
		levelLabel.setMessage(xpLevelMessage());
		levelLabel.setX(centeredXpLabelX());

		int xCenter = (this.width - this.imageWidth) / 2;
		int yCenter = (this.height - this.imageHeight) / 2;
		EnchantmentNames.getInstance().initSeed(this.menu.getEnchantmentSeed());

		for (int slot = 0; slot < 3; slot++) {
			int rowY = yCenter + 14 + 19 * slot;
			int rowX = xCenter + 60;
			boolean selected = costSet == slot;
			boolean hovered = mouseX >= rowX && mouseX < rowX + 108
					&& mouseY >= rowY && mouseY < rowY + 19;
			int cost = this.menu.costs[slot];
			boolean hasEnchantOption = cost > 0 && this.menu.enchantClue[slot] != -1;

			gfx.blit(RenderPipelines.GUI_TEXTURED, TEXTURES, rowX, rowY,
					148, selected || hovered ? 237 : 199, 108, 19, 256, 256);
			gfx.blit(RenderPipelines.GUI_TEXTURED, TEXTURES, rowX + 1, rowY + 1,
					16 * slot, 223, 16, 16, 256, 256);

			String displayCost = hasEnchantOption ? Integer.toString(cost) : "";
			int textWidth = 86 - this.font.width(displayCost);
			FormattedText name = EnchantmentNames.getInstance().getRandomName(this.font, textWidth);
			int color = selected || hovered ? 0xFFFFFF00 : 0xFFB4E6A0;
			gfx.textWithWordWrap(this.font, name, rowX + 20, rowY + 2, textWidth, color, false);
			gfx.text(this.font, displayCost, rowX + 106 - this.font.width(displayCost),
					rowY + 7, color);
		}
	}

		//메뉴-스크린 연결 및 등록
	public static void registerScreens(RegisterMenuScreensEvent event) {
		event.register(EnchantMenu.AUTO_ENCHANT_MENU.get(),EnchTableScreen::new);
	}	
}
//#4cfc12
//#16777088
//#FC444A
