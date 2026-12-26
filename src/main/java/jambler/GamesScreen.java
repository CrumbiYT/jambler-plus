package jambler;

import net.minecraft.client.gui.GuiGraphicsExtractor;

class GamesScreen extends BaseScreen {
	private int confirm = -1;
	private int lastOwed;

	GamesScreen() {
		super("Games");
	}

	@Override
	protected void init() {
		int x = width / 2 - 195;
		lastOwed = State.owed.size();
		for (int i = 0; i < 3; i++) {
			int n = i;
			button(Games.NAMES[i], x + i * 92, 24, 88, () -> {
				if (!Games.busy()) Games.game = n;
			});
		}
		button("Play", x, 82, 60, () -> act(Games::play));
		button("Hit", x + 64, 82, 60, () -> act(Games::hit));
		button("Stand", x + 128, 82, 60, () -> act(Games::stand));
		button("Refund", x + 192, 82, 60, () -> act(() -> {
			if (Games.busy() && Games.hand.isEmpty()) {
				State.owed.add(new State.Owed(Games.player, Games.bet, "refund: cancelled"));
				Games.player = "";
				Games.status = "Waiting for a payment";
			}
		}));
		box("Min bet", State.money(State.config.minBet), x, 106, 90, s -> {
			long v = State.parse(s);
			if (v >= 0) State.config.minBet = v;
		});
		box("Max bet", State.money(State.config.maxBet), x + 94, 106, 90, s -> {
			long v = State.parse(s);
			if (v >= 0) State.config.maxBet = v;
		});
		button("Color", x + 192, 105, 44, () -> State.config.color++);
		button(State.config.sounds ? "Sound on" : "Sound off", x + 240, 105, 60, () -> {
			State.config.sounds = !State.config.sounds;
			rebuildWidgets();
		});
		button("Move HUD", x + 304, 105, 70, () -> minecraft.gui.setScreen(new HudEditScreen()));

		for (int i = 0; i < Math.min(3, State.owed.size()); i++) {
			int n = i;
			var o = State.owed.get(i);
			button(confirm == i ? "Confirm" : "Pay", x + 320, 142 + i * 22, 70, () -> {
				if (confirm == n) {
					State.pay(o);
					confirm = -1;
				} else confirm = n;
				rebuildWidgets();
			});
		}
	}

	private void act(Runnable r) {
		r.run();
		rebuildWidgets();
	}

	@Override
	public void tick() {
		if (lastOwed != State.owed.size()) {
			confirm = -1;
			rebuildWidgets();
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		super.extractRenderState(g, mouseX, mouseY, delta);
		int x = width / 2 - 195;
		g.text(font, Games.RULES[Games.game], x, 48, Hud.GREY, true);
		g.text(font, Games.busy() ? Games.player + " bet " + State.money(Games.bet) + " - " + Games.status : Games.status, x, 59, Hud.WHITE, true);
		if (!Games.hand.isEmpty()) g.text(font, "Player " + Games.hand + " = " + Games.total(Games.hand) + "   Dealer " + Games.dealer + " = " + Games.total(Games.dealer), x, 70, State.accent(), true);
		g.text(font, "Payouts waiting: " + State.owed.size(), x, 130, State.accent(), true);
		for (int i = 0; i < Math.min(3, State.owed.size()); i++) {
			var o = State.owed.get(i);
			g.text(font, o.name() + "  " + State.money(o.amount()) + "  (" + o.why() + ")", x, 148 + i * 22, Hud.WHITE, true);
		}
		g.text(font, "History", x, 212, State.accent(), true);
		for (int i = 0; i < Math.min(State.history.size(), Math.max(0, (height - 230) / 10)); i++) {
			g.text(font, State.history.get(i), x, 224 + i * 10, Hud.GREY, true);
		}
	}
}
