package jambler;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

abstract class BaseScreen extends Screen {
	BaseScreen(String title) {
		super(Component.literal(title));
	}

	Button button(String label, int x, int y, int w, Runnable action) {
		return addRenderableWidget(Button.builder(Component.literal(label), b -> action.run()).bounds(x, y, w, 20).build());
	}

	EditBox box(String hint, String value, int x, int y, int w, Consumer<String> onChange) {
		EditBox b = new EditBox(font, x, y, w, 18, Component.literal(hint));
		b.setValue(value);
		b.setResponder(onChange);
		return addRenderableWidget(b);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		State.save();
		super.onClose();
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		g.fill(width / 2 - 205, 4, width / 2 + 205, height - 4, Hud.PANEL);
		g.centeredText(font, "J+  " + title.getString(), width / 2, 10, State.accent());
		super.extractRenderState(g, mouseX, mouseY, delta);
	}
}
