package reliquary.client.gui.components;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import reliquary.Reliquary;

public class XPBarPane extends Component {
	private static final Identifier XP_BAR = Reliquary.getIdentifier("textures/gui/xp_bar.png");
	private float xpRatio;

	public void setXpRatio(float xpRatio) {
		this.xpRatio = xpRatio;
	}

	@Override
	public int getHeightInternal() {
		return 74;
	}

	@Override
	public int getWidthInternal() {
		return 11;
	}

	@Override
	public int getPadding() {
		return 2;
	}

	@Override
	public void renderInternal(GuiGraphicsExtractor guiGraphics, int x, int y) {
		guiGraphics.blit(GuiPipeline.TEXTURED, XP_BAR, x, y, 0, 0, 11, 74, 22, 74);

		if (xpRatio > 0) {
			int filledHeight = (int) (xpRatio * 74);
			guiGraphics.blit(GuiPipeline.TEXTURED, XP_BAR, x, y + (74 - filledHeight), 11, 74 - filledHeight, 11, filledHeight, 22, 74);
		}
	}
}
