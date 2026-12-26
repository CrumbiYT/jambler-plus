package jambler;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class Hud {
	static final int PANEL = 0xD01A0F2E, WHITE = 0xFFFFFFFF, GREY = 0xFFB8AFCB;

	static void draw(GuiGraphicsExtractor g, Font font) {
		int accent = State.accent();
		int x = State.config.statsX, y = State.config.statsY;
		g.fill(x, y, x + 150, y + 62, PANEL);
		g.text(font, "J+ JAMBLER PLUS", x + 5, y + 5, accent, true);
		g.text(font, "Session: " + State.money(State.profit), x + 5, y + 18, WHITE, true);
		g.text(font, "Host win streak: " + Math.max(0, State.streak), x + 5, y + 29, WHITE, true);
		g.text(font, Games.NAMES[Games.game] + (Games.busy() ? ": " + Games.player : ""), x + 5, y + 40, GREY, true);
		g.text(font, "Pot: " + State.money(Games.busy() ? Games.bet : 0) + "  Owed: " + State.owed.size(), x + 5, y + 51, GREY, true);

		long now = System.currentTimeMillis();
		if (State.auction) auction(g, font, now, accent);
		if (now < State.popupUntil) g.centeredText(font, State.popup, g.guiWidth() / 2, State.config.auctionY + 90, accent);
	}

	private static void auction(GuiGraphicsExtractor g, Font font, long now, int accent) {
		int w = 210, x = (g.guiWidth() - w) / 2, y = State.config.auctionY;
		boolean soon = now < State.startsAt, closing = now > State.endsAt;
		long left = soon ? State.startsAt - now : Math.max(0, State.endsAt - now);
		long secs = (left + 999) / 1000;
		g.fill(x, y, x + w, y + 82, PANEL);
		g.item(State.item, x + 8, y + 8);
		g.text(font, soon ? "STARTING SOON" : closing ? "CHECKING LATE BIDS" : "BID NOW", x + 32, y + 6, accent, true);
		g.text(font, State.quantity + "x " + State.item.getHoverName().getString(), x + 32, y + 17, WHITE, true);
		g.text(font, "Worth " + State.money(State.worth), x + 32, y + 28, GREY, true);
		g.centeredText(font, String.format("%d:%02d", secs / 60, secs % 60), x + w - 24, y + 17, WHITE);
		var top = State.topBid();
		g.text(font, "Top bid: " + (top == null ? "none yet" : State.money(top.getValue()) + " " + top.getKey()), x + 8, y + 45, accent, true);
		g.text(font, "Min bid: " + State.money(State.minBid), x + 8, y + 57, WHITE, true);
		float done = soon ? 0 : 1 - (float) left / (State.seconds * 1000L);
		g.fill(x + 8, y + 73, x + w - 8, y + 77, 0xFF44365E);
		g.fill(x + 8, y + 73, x + 8 + (int) ((w - 16) * Math.min(1, done)), y + 77, accent);
	}
}
