package pl.pixadev.pixalib.sync;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.UUID;
import java.util.logging.Level;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.messaging.PluginMessageListener;

import pl.pixadev.pixalib.debug.DebugLog;

/**
 * Tells the server a player is on that something about them changed. Needs PixaLib-Proxy on the proxy.
 *
 * <p>Use it as a signal to reload the player from the shared database. Do not trust the payload with values: a server without the proxy plugin
 * in front of it can receive forged messages from game clients.
 */
public final class PlayerSync implements AutoCloseable {

	public static final String CHANNEL = "pixalib:sync";
	public static final int MAX_PAYLOAD = 30_000;

	private final Plugin plugin;
	private final String topic;
	private final Handler handler;
	private final PluginMessageListener listener = this::onMessage;

	private PlayerSync(Plugin plugin, String topic, Handler handler) {
		this.plugin = plugin;
		this.topic = topic;
		this.handler = handler;
	}

	/**
	 * @param topic identifies the messages of one feature, must be the same on every server, e.g. "pixawallet:balance"
	 */
	public static PlayerSync register(Plugin plugin, String topic, Handler handler) {
		final PlayerSync sync = new PlayerSync(plugin, topic, handler);

		Bukkit.getMessenger().registerOutgoingPluginChannel(plugin, CHANNEL);
		Bukkit.getMessenger().registerIncomingPluginChannel(plugin, CHANNEL, sync.listener);

		return sync;
	}

	/**
	 * Main thread only. When the player is on this server the handler runs right away.
	 *
	 * @return false when nothing was sent, because no player on this server can carry the message to the proxy. True does not mean that it arrived.
	 */
	public boolean send(UUID target, byte[] payload) {
		if (!Bukkit.isPrimaryThread())
			throw new IllegalStateException("PlayerSync.send must be called on the main thread");

		if (payload.length > MAX_PAYLOAD)
			throw new IllegalArgumentException("Payload has " + payload.length + " bytes, the limit is " + MAX_PAYLOAD);

		final Player local = Bukkit.getPlayer(target);

		if (local != null) {
			DebugLog.log(DebugLog.SYNC, () -> topic + " for " + local.getName() + " stays on this server");
			handler.receive(local, payload);
			return true;
		}

		for (final Player carrier : Bukkit.getOnlinePlayers())
			if (carrier.getListeningPluginChannels().contains(CHANNEL)) {
				DebugLog.log(DebugLog.SYNC, () -> topic + " for " + target + " sent through " + carrier.getName());
				carrier.sendPluginMessage(plugin, CHANNEL, encode(target, payload));
				return true;
			}

		DebugLog.log(DebugLog.SYNC, () -> topic + " for " + target + " not sent, " + describe());
		return false;
	}

	/**
	 * Whether messages can reach the proxy right now, in words for a report. Main thread only.
	 */
	public static String describe() {
		if (Bukkit.getOnlinePlayers().isEmpty())
			return "unknown until a player joins";

		return Bukkit.getOnlinePlayers().stream().anyMatch(player -> player.getListeningPluginChannels().contains(CHANNEL))
				? "PixaLib-Proxy answers" : "no PixaLib-Proxy on the proxy";
	}

	@Override
	public void close() {
		Bukkit.getMessenger().unregisterIncomingPluginChannel(plugin, CHANNEL, listener);
	}

	// PixaLib-Proxy reads the target from the first 16 bytes
	private byte[] encode(UUID target, byte[] payload) {
		final ByteArrayOutputStream bytes = new ByteArrayOutputStream();

		try (DataOutputStream out = new DataOutputStream(bytes)) {
			out.writeLong(target.getMostSignificantBits());
			out.writeLong(target.getLeastSignificantBits());
			out.writeUTF(topic);
			out.write(payload);
		} catch (final IOException ex) {
			throw new IllegalStateException(ex);
		}

		return bytes.toByteArray();
	}

	private void onMessage(String channel, Player carrier, byte[] message) {
		final UUID target;
		final byte[] payload;

		try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(message))) {
			target = new UUID(in.readLong(), in.readLong());

			if (!topic.equals(in.readUTF()))
				return;

			payload = in.readAllBytes();
		} catch (final IOException ex) {
			// Not a warning: without the proxy plugin any game client could fill the log
			plugin.getLogger().log(Level.FINE, "Ignoring an invalid PixaLib sync message", ex);
			return;
		}

		final Player player = Bukkit.getPlayer(target);

		DebugLog.log(DebugLog.SYNC, () -> topic + " received for " + (player == null ? target + ", who is not here" : player.getName()));

		if (player != null)
			handler.receive(player, payload);
	}

	@FunctionalInterface
	public interface Handler {

		void receive(Player player, byte[] payload);
	}
}
