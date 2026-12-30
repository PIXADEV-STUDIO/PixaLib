package com.example.shop;

import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Level;

import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import pl.pixadev.pixalib.command.Argument;
import pl.pixadev.pixalib.command.CommandTree;
import pl.pixadev.pixalib.cooldown.Cooldowns;
import pl.pixadev.pixalib.debug.DebugReport;
import pl.pixadev.pixalib.item.CustomItems;
import pl.pixadev.pixalib.menu.Icons;
import pl.pixadev.pixalib.menu.MenuListener;
import pl.pixadev.pixalib.text.Placeholders;

public final class ExampleShop extends JavaPlugin implements Listener {

	private static final String BUY = "buy";

	private final Cooldowns cooldowns = new Cooldowns();
	private ShopSettings settings;
	private Purchases purchases;

	@Override
	public void onEnable() {
		settings = ShopSettings.load(this);

		try {
			purchases = new Purchases(new File(getDataFolder(), "purchases.db"));
		} catch (final IOException | SQLException ex) {
			throw new IllegalStateException("The database cannot be opened", ex);
		}

		MenuListener.register(this, 150);
		Placeholders.register(this, "exampleshop", this::placeholder);
		getServer().getPluginManager().registerEvents(this, this);
		getServer().getOnlinePlayers().forEach(player -> load(player.getUniqueId()));

		final CommandTree command = new CommandTree("exampleshop", List.of("eshop"))
				.on("", "exampleshop.use", call -> new ShopMenu(this, settings, this::buy).open(call.player()))
				.on("total", "exampleshop.admin", call -> showTotal(call.sender(), call.player("player")), Argument.player("player"))
				.on("reload", "exampleshop.admin", call -> reload(call.sender()));

		new DebugReport(this)
				.database(() -> purchases.database())
				.line("Offers", () -> String.valueOf(settings.offers().size()))
				.addTo(command, "exampleshop.admin");
		command.register(this, () -> settings.messages());
	}

	@Override
	public void onDisable() {
		if (purchases != null)
			purchases.close();
	}

	@EventHandler
	public void onJoin(PlayerJoinEvent event) {
		load(event.getPlayer().getUniqueId());
	}

	@EventHandler
	public void onQuit(PlayerQuitEvent event) {
		purchases.unload(event.getPlayer().getUniqueId());
	}

	private void buy(Player player, Offer offer) {
		final UUID id = player.getUniqueId();
		final String price = settings.formats().number(offer.price());

		// Not Icons.create for custom items, it returns a barrier when the item does not exist
		final Optional<ItemStack> item = CustomItems.isCustom(offer.item()) ? CustomItems.find(offer.item()) : Optional.of(Icons.create(this, offer.item()));

		if (item.isEmpty()) {
			settings.messages().send(player, "Unavailable", "name", offer.name());
			return;
		}

		if (!player.getInventory().containsAtLeast(new ItemStack(Material.EMERALD), offer.price())) {
			settings.messages().send(player, "Too-Expensive", "price", price);
			return;
		}

		if (!cooldowns.start(id, BUY, settings.waitTime())) {
			settings.messages().send(player, "Wait", "time", settings.formats().time(cooldowns.left(id, BUY)));
			return;
		}

		item.get().setAmount(offer.amount());

		player.getInventory().removeItem(new ItemStack(Material.EMERALD, offer.price()));
		player.getInventory().addItem(item.get()).values().forEach(left -> player.getWorld().dropItem(player.getLocation(), left));
		settings.messages().send(player, "Bought", "name", offer.name(), "price", price);

		runDatabaseTask(() -> purchases.add(id));
	}

	private void showTotal(CommandSender sender, Player player) {
		final Integer count = purchases.count(player.getUniqueId());

		settings.messages().send(sender, "Total", "player", player.getName(), "count", count == null ? "?" : settings.formats().number(count));
	}

	private void reload(CommandSender sender) {
		try {
			settings = ShopSettings.load(this);
			settings.messages().send(sender, "Reloaded");
		} catch (final IllegalStateException | IllegalArgumentException ex) {
			getLogger().severe(ex.getMessage());
			settings.messages().send(sender, "Reload-Failed");
		}
	}

	// %exampleshop_total%
	private String placeholder(OfflinePlayer player, String name) {
		if (player == null || !name.equals("total"))
			return null;

		final Integer count = purchases.count(player.getUniqueId());

		return count == null ? "" : String.valueOf(count);
	}

	private void load(UUID player) {
		runDatabaseTask(() -> purchases.load(player));
	}

	private void runDatabaseTask(DatabaseTask task) {
		getServer().getScheduler().runTaskAsynchronously(this, () -> {
			try {
				task.run();
			} catch (final SQLException ex) {
				getLogger().log(Level.SEVERE, "The database does not answer", ex);
			}
		});
	}

	@FunctionalInterface
	private interface DatabaseTask {

		void run() throws SQLException;
	}
}
