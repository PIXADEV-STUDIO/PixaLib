package pl.pixadev.pixalib;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;

import org.bukkit.plugin.Plugin;

/**
 * A plugin with a data folder and files in its jar, for tests without a server.
 */
public final class FakePlugin {

	private static final AtomicInteger OPEN_RESOURCES = new AtomicInteger();

	private FakePlugin() {
	}

	/**
	 * How many files of the jar were opened and not closed yet.
	 */
	public static int openResources() {
		return OPEN_RESOURCES.get();
	}

	public static Plugin create(Path folder, Map<String, String> jar) {
		return (Plugin) Proxy.newProxyInstance(FakePlugin.class.getClassLoader(), new Class<?>[] { Plugin.class }, (proxy, method, arguments) -> switch (method.getName()) {
			case "getName" -> "Test";
			case "getLogger" -> Logger.getLogger("Test");
			case "getDataFolder" -> folder.toFile();
			case "getResource" -> jar.containsKey(arguments[0]) ? new Resource(jar.get(arguments[0])) : null;
			case "saveResource" -> {
				write(folder.resolve((String) arguments[0]), jar.get(arguments[0]));
				yield null;
			}
			default -> throw new UnsupportedOperationException(method.getName());
		});
	}

	public static void write(Path file, String text) {
		try {
			Files.createDirectories(file.getParent());
			Files.writeString(file, text);
		} catch (final IOException ex) {
			throw new UncheckedIOException(ex);
		}
	}

	private static final class Resource extends ByteArrayInputStream {

		private Resource(String text) {
			super(text.getBytes(StandardCharsets.UTF_8));
			OPEN_RESOURCES.incrementAndGet();
		}

		@Override
		public void close() {
			OPEN_RESOURCES.decrementAndGet();
		}
	}
}
