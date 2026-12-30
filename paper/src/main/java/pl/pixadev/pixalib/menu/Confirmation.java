package pl.pixadev.pixalib.menu;

import java.util.Collection;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Asks "are you sure?" in a {@link Menu}. The menu closes with the first answer and exactly one of the handlers runs a tick later, so it may open another
 * menu. Closing the menu means no. Nothing runs when the player left the server or died, or when another inventory replaced the menu.
 *
 * <pre>{@code
 * final Menu menu = new Menu(3, Text.menu("Buy for {price}?", "price", price));
 * menu.set(13, offerIcon);
 * new Confirmation(menu).yes(List.of(11), yesIcon, buyer -> buy(buyer, offer)).no(List.of(15), noIcon, this::openShop).open(player);
 * }</pre>
 *
 * Time passes before the answer, so check the money and the offer again in the yes handler.
 */
public final class Confirmation {

	// The second click of a double click in the previous menu must not answer
	private static final long IGNORED_NANOS = TimeUnit.MILLISECONDS.toNanos(500);

	private final Menu menu;
	private Consumer<Player> yes;
	private Consumer<Player> no;
	private boolean confirmed;
	private long openedAt;

	/**
	 * @param menu its close handler is replaced
	 */
	public Confirmation(Menu menu) {
		this.menu = menu;
	}

	public Confirmation yes(Collection<Integer> slots, ItemStack icon, Consumer<Player> handler) {
		yes = handler;
		answer(slots, icon, true);

		return this;
	}

	public Confirmation no(Collection<Integer> slots, ItemStack icon, Consumer<Player> handler) {
		no = handler;
		answer(slots, icon, false);

		return this;
	}

	/**
	 * @throws IllegalStateException when yes or no is missing
	 */
	public void open(Player player) {
		if (yes == null || no == null)
			throw new IllegalStateException("A confirmation needs both yes and no");

		confirmed = false;
		openedAt = System.nanoTime();

		menu.onClose(closer -> {
			if (closer.isOnline() && !closer.isDead())
				(confirmed ? yes : no).accept(closer);
		});
		menu.open(player);
	}

	private void answer(Collection<Integer> slots, ItemStack icon, boolean answer) {
		if (slots.isEmpty())
			throw new IllegalArgumentException("An answer needs at least one slot");

		for (final int slot : slots)
			menu.set(slot, icon, event -> {
				if (System.nanoTime() - openedAt < IGNORED_NANOS)
					return;

				confirmed = answer;
				event.getWhoClicked().closeInventory();
			});
	}
}
