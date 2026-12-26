package jambler;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;

/** Click to move: left click places the stats box, right click sets the auction overlay height. */
class HudEditScreen extends BaseScreen {
	HudEditScreen() {
		super("Move HUD");
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
		if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
			State.config.auctionY = (int) event.y();
		} else {
			State.config.statsX = (int) event.x();
			State.config.statsY = (int) event.y();
		}
		return true;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		g.centeredText(font, "Left click: move stats. Right click: move auction. Esc: save.", width / 2, height / 2, State.accent());
		Hud.draw(g, font);
		g.fill(width / 2 - 105, State.config.auctionY, width / 2 + 105, State.config.auctionY + 2, State.accent());
	}
}
