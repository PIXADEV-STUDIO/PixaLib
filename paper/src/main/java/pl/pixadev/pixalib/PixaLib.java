package pl.pixadev.pixalib;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

public final class PixaLib {

	private PixaLib() {
	}

	/**
	 * @return the version of the PixaLib copy inside this plugin, e.g. "1.0.0"
	 */
	public static String version() {
		try (InputStream in = PixaLib.class.getResourceAsStream("version.txt")) {
			return new String(in.readAllBytes(), StandardCharsets.UTF_8);
		} catch (final IOException ex) {
			throw new UncheckedIOException(ex);
		}
	}
}
