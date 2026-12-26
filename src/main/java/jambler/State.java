package jambler;

import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class State {
	public static class Config {
		public boolean hud = true, sounds = true;
		public long minBet = 100_000, maxBet = 10_000_000;
		public int color = 0;
		public int auctionY = 6, statsX = 6, statsY = 40;
		/** Change this if DonutSMP words its payment message differently. */
		public String payPattern = "^(\\.?\\w{1,16}) paid you \\$([\\d.,]+)([KMBT]?)";
	}

	public record Owed(String name, long amount, String why) {}

	public static Config config = new Config();
	static final int[] COLORS = {0xFFFFC933, 0xFF55E0FF, 0xFFC77DFF, 0xFF6CFF8A};
	public static final List<Owed> owed = new ArrayList<>();
	public static final List<String> history = new ArrayList<>();
	public static long profit;
	public static int streak;
	public static String popup = "";
	public static long popupUntil;

	// auction
	public static ItemStack item = ItemStack.EMPTY;
	public static int quantity = 1, seconds = 60, delay = 5;
	public static long minBid = 1_000_000, worth = 0;
	public static long startsAt, endsAt;
	public static boolean auction;
	public static final Map<String, Long> bids = new LinkedHashMap<>();

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("jamblerplus.json");
	}

	static void load() {
		try {
			if (Files.exists(file())) config = new GsonBuilder().create().fromJson(Files.readString(file()), Config.class);
			else save();
		} catch (Exception e) {
			config = new Config();
		}
	}

	static void save() {
		try {
			Files.writeString(file(), new GsonBuilder().setPrettyPrinting().create().toJson(config));
		} catch (Exception e) {
			log("Could not save settings");
		}
	}

	static int accent() {
		return COLORS[Math.floorMod(config.color, COLORS.length)];
	}

	static void log(String line) {
		history.add(0, line);
		if (history.size() > 50) history.remove(history.size() - 1);
	}

	/** Accepts 500k, 1.5m, 2b or plain numbers. Returns -1 if unreadable. */
	static long parse(String s) {
		try {
			s = s.trim().replace(",", "").replace("$", "").toUpperCase();
			long mult = 1;
			int unit = s.isEmpty() ? -1 : "KMBT".indexOf(s.charAt(s.length() - 1));
			if (unit >= 0) {
				mult = (long) Math.pow(1000, unit + 1);
				s = s.substring(0, s.length() - 1);
			}
			double v = Double.parseDouble(s) * mult;
			return v >= 0 ? Math.round(v) : -1;
		} catch (NumberFormatException e) {
			return -1;
		}
	}

	static String money(long v) {
		String sign = v < 0 ? "-" : "";
		double a = Math.abs((double) v);
		String[] units = {"", "K", "M", "B", "T"};
		int i = 0;
		while (a >= 1000 && i < 4) {
			a /= 1000;
			i++;
		}
		String n = String.format(java.util.Locale.ROOT, "%.2f", a).replaceAll("\\.?0+$", "");
		return sign + "$" + n + units[i];
	}

	static void onMessage(String text) {
		Matcher m;
		try {
			m = Pattern.compile(config.payPattern).matcher(text);
			if (!m.find()) return;
		} catch (RuntimeException e) {
			return;
		}
		String name = m.group(1);
		long amount = parse(m.group(2) + m.group(3));
		if (amount <= 0) return;
		profit += amount;
		popup = name + " paid " + money(amount);
		popupUntil = System.currentTimeMillis() + 4000;
		if (config.sounds) {
			Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.EXPERIENCE_ORB_PICKUP), 1.0F, 1.0F));
		}
		log(popup);
		long now = System.currentTimeMillis();
		if (auction) {
			// Stream delay: late payments still count for that many seconds.
			if (now >= startsAt && now <= endsAt + delay * 1000L) bids.merge(name, amount, Long::sum);
			else owed.add(new Owed(name, amount, "refund: outside auction"));
		} else {
			Games.onPayment(name, amount);
		}
	}

	static Map.Entry<String, Long> topBid() {
		return bids.entrySet().stream().max(Map.Entry.comparingByValue()).orElse(null);
	}

	static void startAuction() {
		if (item.isEmpty() || auction || Games.busy()) return;
		bids.clear();
		startsAt = System.currentTimeMillis() + delay * 1000L;
		endsAt = startsAt + seconds * 1000L;
		auction = true;
	}

	/** Ends the auction. The winner is the highest total at or above the minimum bid; everyone else is refunded. */
	static void endAuction(boolean cancel) {
		if (!auction) return;
		auction = false;
		var top = topBid();
		boolean sold = !cancel && top != null && top.getValue() >= minBid;
		bids.forEach((name, total) -> {
			if (!sold || !name.equals(top.getKey())) owed.add(new Owed(name, total, "refund: auction"));
		});
		popup = sold ? top.getKey() + " won " + item.getHoverName().getString() + " for " + money(top.getValue()) : "Auction ended with no winner";
		popupUntil = System.currentTimeMillis() + 8000;
		log(popup);
		bids.clear();
	}

	static void tick() {
		if (auction && System.currentTimeMillis() > endsAt + delay * 1000L) endAuction(false);
	}

	/** Sends /pay. Only ever called after the host clicks Confirm. */
	static void pay(Owed o) {
		var player = Minecraft.getInstance().player;
		if (player == null || !owed.remove(o)) return;
		player.connection.sendCommand("pay " + o.name() + " " + o.amount());
		profit -= o.amount();
		log("Paid " + o.name() + " " + money(o.amount()));
	}
}
