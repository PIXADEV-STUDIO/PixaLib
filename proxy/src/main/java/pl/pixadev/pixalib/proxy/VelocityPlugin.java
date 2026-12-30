package pl.pixadev.pixalib.proxy;

import org.slf4j.Logger;

import com.google.inject.Inject;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.PluginMessageEvent;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.ServerConnection;
import com.velocitypowered.api.proxy.messages.MinecraftChannelIdentifier;

public final class VelocityPlugin {

	private static final MinecraftChannelIdentifier CHANNEL = MinecraftChannelIdentifier.create(SyncMessage.NAMESPACE, SyncMessage.NAME);

	private final ProxyServer proxy;
	private final Logger logger;

	@Inject
	public VelocityPlugin(ProxyServer proxy, Logger logger) {
		this.proxy = proxy;
		this.logger = logger;
	}

	@Subscribe
	public void onInitialize(ProxyInitializeEvent event) {
		proxy.getChannelRegistrar().register(CHANNEL);
	}

	@Subscribe
	public void onPluginMessage(PluginMessageEvent event) {
		if (!CHANNEL.equals(event.getIdentifier()))
			return;

		// Before the source check, so a message forged by a game client never reaches a server
		event.setResult(PluginMessageEvent.ForwardResult.handled());

		if (!(event.getSource() instanceof ServerConnection))
			return;

		final byte[] message = event.getData();

		if (message.length < SyncMessage.TARGET_BYTES) {
			logger.warn("Ignoring a sync message of {} bytes, it is too short", message.length);
			return;
		}

		proxy.getPlayer(SyncMessage.target(message))
				.flatMap(Player::getCurrentServer)
				.ifPresent(server -> server.sendPluginMessage(CHANNEL, message));
	}
}
