package pl.pixadev.pixalib.menu;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Material;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;

import com.google.common.collect.ImmutableMultimap;

import net.kyori.adventure.text.Component;
import pl.pixadev.pixalib.item.CustomItems;

public final class Icons {

	private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

	private Icons() {
	}

	/**
	 * Creates an item from a material name or an id of {@link CustomItems}, e.g. "nexo:ruby". A custom item that does not exist becomes a barrier, with one
	 * warning in the log.
	 *
	 * @throws IllegalArgumentException when the material does not exist or is not an item
	 */
	public static ItemStack create(Plugin plugin, String icon) {
		if (!CustomItems.isCustom(icon))
			return new ItemStack(material(icon));

		final Optional<ItemStack> item = CustomItems.find(icon);

		if (item.isPresent()) {
			WARNED.remove(icon);
			return item.get();
		}

		if (WARNED.add(icon))
			plugin.getLogger().warning("Menu icon " + icon + " does not exist or its plugin has not loaded it, showing a barrier instead");

		return new ItemStack(Material.BARRIER);
	}

	/**
	 * Custom items that {@link #create} did not find the last time it was asked for them.
	 */
	public static List<String> missing() {
		return List.copyOf(WARNED);
	}

	/**
	 * Only for showing in a menu, the copy can lose the attributes of the original.
	 *
	 * @return a copy of the item with the name and lore, and without the vanilla details such as attributes
	 */
	public static ItemStack decorate(ItemStack item, Component name, List<Component> lore, boolean glow) {
		final ItemStack copy = item.clone();
		final ItemMeta meta = copy.getItemMeta();

		meta.displayName(name);
		meta.lore(lore);
		meta.addItemFlags(ItemFlag.values());

		// Before 1.21.5 the flag does not hide the default attributes of tools and armor
		if (!meta.hasAttributeModifiers())
			meta.setAttributeModifiers(ImmutableMultimap.of());

		if (glow)
			meta.setEnchantmentGlintOverride(true);

		copy.setItemMeta(meta);

		return copy;
	}

	private static Material material(String name) {
		final Material material = Material.matchMaterial(name);

		if (material == null || material.isAir() || !material.isItem())
			throw new IllegalArgumentException("'" + name + "' is not an item");

		return material;
	}
}
