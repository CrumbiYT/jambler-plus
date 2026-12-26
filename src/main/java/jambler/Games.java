package jambler;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;

/** All results come from SecureRandom. There is deliberately no way to force an outcome. */
public class Games {
	static final String[] NAMES = {"Blackjack", "Paper", "Arrow"};
	static final String[] RULES = {
			"Closest to 21 wins 2x. Dealer stands on 17. Tie = money back.",
			"Both draw 1-100. Higher wins 2x. Tie = money back. Even odds.",
			"Arrow lands 1-20. 11 or more wins 2x. 10/20 = 50% chance."};
	private static final SecureRandom RANDOM = new SecureRandom();
	static int game = 0;
	static String player = "", status = "Waiting for a payment";
	static long bet;
	static final List<Integer> hand = new ArrayList<>(), dealer = new ArrayList<>();

	static boolean busy() {
		return !player.isEmpty();
	}

	static void onPayment(String name, long amount) {
		if (busy() || amount < State.config.minBet || amount > State.config.maxBet) {
			State.owed.add(new State.Owed(name, amount, busy() ? "refund: game busy" : "refund: outside limits"));
			return;
		}
		player = name;
		bet = amount;
		hand.clear();
		dealer.clear();
		status = "Press Play";
	}

	private static int card() {
		return Math.min(RANDOM.nextInt(13) + 1, 10);
	}

	static int total(List<Integer> cards) {
		int sum = cards.stream().mapToInt(Integer::intValue).sum();
		return cards.contains(1) && sum + 10 <= 21 ? sum + 10 : sum;
	}

	static void play() {
		if (!busy()) return;
		if (game == 0) {
			if (!hand.isEmpty()) return;
			hand.add(card());
			hand.add(card());
			dealer.add(card());
			status = "Hit or Stand";
			if (total(hand) == 21) stand();
		} else if (game == 1) {
			int a = RANDOM.nextInt(100) + 1, b = RANDOM.nextInt(100) + 1;
			finish(Integer.compare(a, b), "drew " + a + " vs " + b);
		} else {
			int n = RANDOM.nextInt(20) + 1;
			finish(n >= 11 ? 1 : -1, "arrow hit " + n);
		}
	}

	static void hit() {
		if (game != 0 || hand.isEmpty() || !busy()) return;
		hand.add(card());
		if (total(hand) > 21) finish(-1, "bust with " + total(hand));
		else if (total(hand) == 21) stand();
	}

	static void stand() {
		if (game != 0 || hand.isEmpty() || !busy()) return;
		while (total(dealer) < 17) dealer.add(card());
		int you = total(hand), them = total(dealer);
		finish(them > 21 ? 1 : Integer.compare(you, them), you + " vs " + them);
	}

	private static void finish(int result, String detail) {
		String outcome = result > 0 ? "WINS" : result < 0 ? "loses" : "ties";
		status = player + " " + outcome + " (" + detail + ")";
		if (result > 0) State.owed.add(new State.Owed(player, bet * 2, "win: " + NAMES[game]));
		if (result == 0) State.owed.add(new State.Owed(player, bet, "tie: " + NAMES[game]));
		if (result != 0) State.streak = result < 0 ? Math.max(0, State.streak) + 1 : Math.min(0, State.streak) - 1;
		State.log(NAMES[game] + ": " + status + ", bet " + State.money(bet));
		State.popup = status;
		State.popupUntil = System.currentTimeMillis() + 6000;
		player = "";
	}
}
