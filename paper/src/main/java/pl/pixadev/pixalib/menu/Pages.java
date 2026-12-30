package pl.pixadev.pixalib.menu;

import java.util.Collection;
import java.util.List;
import java.util.function.IntFunction;

import org.bukkit.inventory.ItemStack;

/**
 * Shows a list in some slots of a {@link Menu}, page by page. Pages count from 1.
 *
 * <pre>{@code
 * final Pages<Offer> pages = new Pages<>(menu, config.slots("Slots", menu.size()), background, (slot, offer) -> menu.set(slot, icon(offer), event -> buy(offer)));
 * pages.previousButton(18, page -> previousIcon);
 * pages.nextButton(26, page -> nextIcon);
 * pages.show(offers);
 * menu.open(player);
 * }</pre>
 */
public final class Pages<T> {

	private final Menu menu;
	private final List<Integer> slots;
	private final ItemStack background;
	private final Drawer<T> drawer;
	private List<T> entries = List.of();
	private int page = 1;
	private Button previous;
	private Button next;

	/**
	 * @param slots      where the entries go, in this order
	 * @param background shown in slots without an entry and instead of a button that leads nowhere, {@link ItemStack#empty()} for nothing
	 * @param drawer     puts one entry in the menu with {@link Menu#set}
	 */
	public Pages(Menu menu, Collection<Integer> slots, ItemStack background, Drawer<T> drawer) {
		if (slots.isEmpty())
			throw new IllegalArgumentException("Pages need at least one slot");

		this.menu = menu;
		this.slots = List.copyOf(slots);
		this.background = background;
		this.drawer = drawer;
	}

	/**
	 * @param icon creates the button for the page it leads to
	 */
	public void previousButton(int slot, IntFunction<ItemStack> icon) {
		previous = new Button(slot, icon);
	}

	/**
	 * @param icon creates the button for the page it leads to
	 */
	public void nextButton(int slot, IntFunction<ItemStack> icon) {
		next = new Button(slot, icon);
	}

	/**
	 * Shows these entries. Stays on the same page, or goes to the last one when there are fewer now.
	 */
	public void show(List<T> newEntries) {
		entries = List.copyOf(newEntries);
		show(Math.min(page, count()));
	}

	/**
	 * @throws IllegalArgumentException when there is no such page
	 */
	public void show(int newPage) {
		if (newPage < 1 || newPage > count())
			throw new IllegalArgumentException("There is no page " + newPage + ", the last one is " + count());

		page = newPage;

		final int first = (page - 1) * slots.size();

		for (int i = 0; i < slots.size(); i++)
			if (first + i < entries.size())
				drawer.draw(slots.get(i), entries.get(first + i));
			else
				menu.set(slots.get(i), background);

		draw(previous, page - 1);
		draw(next, page + 1);
	}

	public int page() {
		return page;
	}

	/**
	 * At least 1, also without entries.
	 */
	public int count() {
		return Math.max(1, Math.ceilDiv(entries.size(), slots.size()));
	}

	private void draw(Button button, int target) {
		if (button == null)
			return;

		if (target < 1 || target > count())
			menu.set(button.slot, background);
		else
			menu.set(button.slot, button.icon.apply(target), event -> show(target));
	}

	private record Button(int slot, IntFunction<ItemStack> icon) {
	}

	@FunctionalInterface
	public interface Drawer<T> {

		void draw(int slot, T entry);
	}
}
