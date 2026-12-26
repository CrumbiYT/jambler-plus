package jambler;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

class AuctionScreen extends BaseScreen {
	private boolean inventory = false;
	private String search = "";
	private int page;

	AuctionScreen() {
		super("Auction");
	}

	@Override
	protected void init() {
		int x = width / 2 - 195, r = width / 2 + 5;
		button("Inventory", x, 24, 62, () -> tab(true));
		button("All items", x + 64, 24, 62, () -> tab(false));
		button("<", x + 130, 24, 20, () -> page = Math.max(0, page - 1));
		button(">", x + 152, 24, 20, () -> {
			if ((page + 1) * 40 < items().size()) page++;
		});
		box("Search", search, x, 48, 170, s -> {
			search = s;
			page = 0;
		});
		button("Use held item", x, 172, 84, () -> {
			if (!State.auction) State.item = minecraft.player.getMainHandItem().copy();
		});
		button("Clear", x + 88, 172, 84, () -> {
			if (!State.auction) State.item = ItemStack.EMPTY;
		});

		field("Quantity", Integer.toString(State.quantity), r, 36, v -> State.quantity = (int) Math.max(1, Math.min(v, 100000)));
		field("Worth", State.money(State.worth), r + 96, 36, v -> State.worth = v);
		field("Min bid", State.money(State.minBid), r, 70, v -> State.minBid = v);
		field("Stream delay (s)", Integer.toString(State.delay), r + 96, 70, v -> State.delay = (int) Math.min(v, 120));
		button("-30s", r, 104, 44, () -> time(-30));
		button("+30s", r + 142, 104, 44, () -> time(30));
		button("Start", r, 130, 60, () -> {
			State.startAuction();
			if (State.auction) onClose();
		});
		button("End", r + 63, 130, 60, () -> State.endAuction(false));
		button("Reset", r + 126, 130, 60, () -> State.endAuction(true));
		button("Customize", r, 154, 90, () -> minecraft.gui.setScreen(new HudEditScreen()));
		button("Done", r + 96, 154, 90, this::onClose);
	}

	private void field(String label, String value, int x, int y, java.util.function.LongConsumer set) {
		var b = box(label, value, x, y, 90, s -> {
			long v = State.parse(s);
			if (v >= 0 && !State.auction) set.accept(v);
		});
		b.setEditable(!State.auction);
	}

	private void time(int change) {
		if (!State.auction) State.seconds = Math.max(30, State.seconds + change);
	}

	private void tab(boolean inv) {
		inventory = inv;
		page = 0;
	}

	private List<ItemStack> items() {
		List<ItemStack> list = new ArrayList<>();
		if (inventory) {
			var inv = minecraft.player.getInventory();
			for (int i = 0; i < inv.getContainerSize(); i++) add(list, inv.getItem(i));
		} else {
			BuiltInRegistries.ITEM.forEach(item -> add(list, item.getDefaultInstance()));
		}
		return list;
	}

	private void add(List<ItemStack> list, ItemStack s) {
		if (!s.isEmpty() && s.getHoverName().getString().toLowerCase().contains(search.toLowerCase())) list.add(s);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
		int col = (int) Math.floor((event.x() - (width / 2 - 195)) / 21), row = (int) Math.floor((event.y() - 70) / 20);
		if (col >= 0 && col < 8 && row >= 0 && row < 5 && !State.auction) {
			var list = items();
			int i = page * 40 + row * 8 + col;
			if (i < list.size()) {
				State.item = list.get(i).copy();
				return true;
			}
		}
		return super.mouseClicked(event, doubled);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		super.extractRenderState(g, mouseX, mouseY, delta);
		int x = width / 2 - 195, r = width / 2 + 5;
		var list = items();
		for (int i = 0; i < 40 && page * 40 + i < list.size(); i++) {
			var stack = list.get(page * 40 + i);
			int sx = x + (i % 8) * 21, sy = 70 + (i / 8) * 20;
			g.item(stack, sx + 2, sy + 2);
			if (mouseX >= sx && mouseX < sx + 21 && mouseY >= sy && mouseY < sy + 20) {
				g.text(font, stack.getHoverName().getString(), x, 196, State.accent(), true);
			}
		}
		g.text(font, "Selected: " + (State.item.isEmpty() ? "none" : State.item.getHoverName().getString()), x, 208, Hud.WHITE, true);
		g.text(font, "Quantity", r, 26, Hud.GREY, true);
		g.text(font, "Worth", r + 96, 26, Hud.GREY, true);
		g.text(font, "Min bid", r, 60, Hud.GREY, true);
		g.text(font, "Stream delay (s)", r + 96, 60, Hud.GREY, true);
		g.centeredText(font, String.format("%d:%02d", State.seconds / 60, State.seconds % 60), r + 93, 110, Hud.WHITE);
		g.text(font, State.auction ? "Status: Running" : Games.busy() ? "Status: Finish the game first" : "Status: Ready", r, 180, State.accent(), true);
		g.text(font, "Top bidders", r, 194, State.accent(), true);
		var top = State.bids.entrySet().stream().sorted((a, b) -> Long.compare(b.getValue(), a.getValue())).limit(4).toList();
		for (int i = 0; i < top.size(); i++) {
			g.text(font, (i + 1) + ". " + top.get(i).getKey() + "  " + State.money(top.get(i).getValue()), r, 206 + i * 10, Hud.WHITE, true);
		}
	}
}
