package pl.pixadev.pixalib.proxy;

import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.connection.Server;
import net.md_5.bungee.api.event.PluginMessageEvent;
import net.md_5.bungee.api.plugin.Listener;
import net.md_5.bungee.api.plugin.Plugin;
import net.md_5.bungee.event.EventHandler;

public final class BungeePlugin extends Plugin implements Listener {

	private static final String CHANNEL = SyncMessage.NAMESPACE + ":" + SyncMessage.NAME;

	@Override
	public void onEnable() {
		getProxy().registerChannel(CHANNEL);
		getProxy().getPluginManager().registerListener(this, this);
	}

	@EventHandler
	public void onPluginMessage(PluginMessageEvent event) {
		if (!CHANNEL.equals(event.getTag()))
			return;

		// Before the sender check, so a message forged by a game client never reaches a server
		event.setCancelled(true);

		if (!(event.getSender() instanceof Server))
			return;

		final byte[] message = event.getData();

		if (message.length < SyncMessage.TARGET_BYTES) {
			getLogger().warning("Ignoring a sync message of " + message.length + " bytes, it is too short");
			return;
		}

		final ProxiedPlayer player = getProxy().getPlayer(SyncMessage.target(message));

		if (player != null && player.getServer() != null)
			player.getServer().sendData(CHANNEL, message);
	}
}
