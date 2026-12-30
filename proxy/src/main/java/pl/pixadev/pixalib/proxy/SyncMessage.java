package pl.pixadev.pixalib.proxy;

import java.nio.ByteBuffer;
import java.util.UUID;

final class SyncMessage {

	static final String NAMESPACE = "pixalib";
	static final String NAME = "sync";
	static final int TARGET_BYTES = 16;

	private SyncMessage() {
	}

	/**
	 * Only the target player is read, the rest belongs to the plugins.
	 */
	static UUID target(byte[] message) {
		final ByteBuffer buffer = ByteBuffer.wrap(message);

		return new UUID(buffer.getLong(), buffer.getLong());
	}
}
