package jambler;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public class JamblerPlus implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		State.load();
		var category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("jamblerplus", "main"));
		var games = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.jamblerplus.games", InputConstants.KEY_J, category));
		var auction = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.jamblerplus.auction", InputConstants.KEY_U, category));
		var hud = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.jamblerplus.hud", InputConstants.KEY_H, category));

		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (games.consumeClick()) mc.gui.setScreen(new GamesScreen());
			while (auction.consumeClick()) mc.gui.setScreen(new AuctionScreen());
			while (hud.consumeClick()) State.config.hud = !State.config.hud;
			State.tick();
		});
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (!overlay) State.onMessage(message.getString());
		});
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("jamblerplus", "hud"), graphics -> {
			if (State.config.hud) Hud.draw(graphics, Minecraft.getInstance().font);
		});
	}
}
