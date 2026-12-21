package reliquary.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import reliquary.Reliquary;
import reliquary.common.gui.MobCharmBeltMenu;
import reliquary.init.ModItems;

@SuppressWarnings("squid:MaximumInheritanceDepth")
public class MobCharmBeltScreen extends BaseScreen<MobCharmBeltMenu> {
	private static final Identifier BELT_TEX = Reliquary.getIdentifier("textures/gui/mob_charm_belt.png");
	private static final Identifier BELT_ITEM_TEX = Reliquary.getIdentifier("textures/item/mob_charm_belt.png");
	private static final int WIDTH = 175;
	private static final int HEIGHT = 221;

	private final ItemStack belt;
	private int laidOutCharmCount = -1;

	public MobCharmBeltScreen(MobCharmBeltMenu container, Inventory playerInventory, Component title) {
		super(container, playerInventory, title);
		belt = container.getBelt();
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor guiGraphics) {
		extractTransparentBackground(guiGraphics);
		int i = leftPos;
		int j = topPos;

		guiGraphics.blit(GuiPipeline.TEXTURED, BELT_TEX, i, j - 27, 0, 0, WIDTH, HEIGHT, 256, 256);

		int centerX = i + 88;
		int centerY = j + 40;

		updateMobCharmSlots(guiGraphics, centerX, centerY);

		guiGraphics.blit(GuiPipeline.TEXTURED, BELT_ITEM_TEX, centerX - 26, centerY - 26, 0, 0, 48, 48, 48, 48);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor guiGraphics) {
		// noop - to prevent name of inventory being rendered
	}

	private void updateMobCharmSlots(GuiGraphicsExtractor guiGraphics, int centerX, int centerY) {
		int slots = ModItems.MOB_CHARM_BELT.get().getCharmCount(belt);
		slots = Math.min(slots, menu.getCharmSlotCount() - 1);
		boolean layoutChanged = slots != laidOutCharmCount;

		double radius = 44.0;

		double increment = 2d * Math.PI / (slots + 1);
		double start = Math.PI / 2d;

		for (int i = 1; i <= slots; i++) {
			double angle = start + (i * increment);

			int offsetX = (int) Math.round(Math.cos(angle) * radius);
			int offsetY = (int) Math.round(Math.sin(angle) * radius);

			int x = centerX - offsetX - 8;
			int y = centerY - offsetY - 8;

			guiGraphics.blit(GuiPipeline.TEXTURED, BELT_TEX, x, y, 176, 0, 16, 16, 256, 256);

			if (layoutChanged) {
				menu.slots.get(i - 1).x = x - centerX + 88;
				menu.slots.get(i - 1).y = y - centerY + 40;
			}
		}

		if (!layoutChanged) {
			return;
		}

		menu.slots.get(slots).x = 80;
		menu.slots.get(slots).y = -12;

		for (int i = slots + 1; i < menu.getCharmSlotCount(); i++) {
			menu.slots.get(i).x = -999;
		}
		laidOutCharmCount = slots;
		updateSlotWidgets();
	}

}
