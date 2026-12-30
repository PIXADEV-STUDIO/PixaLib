package com.example.shop;

import java.io.File;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

import pl.pixadev.pixalib.database.SqlDatabase;

/**
 * How many times each player bought something. All queries run one after another on a thread of their own, so no method blocks the server except
 * {@link #close}, which waits until the last purchases are saved.
 */
final class Purchases implements AutoCloseable {

	private static final int LOADING = -1;

	private final ExecutorService queries = Executors.newSingleThreadExecutor();
	private final Map<UUID, Integer> loaded = new ConcurrentHashMap<>();
	private final SqlDatabase database;
	private final Logger logger;

	Purchases(File file, Logger logger) throws IOException, SQLException {
		this.logger = logger;
		database = SqlDatabase.sqlite("ExampleShop", file);

		try (Connection connection = database.connection(); Statement statement = connection.createStatement()) {
			statement.executeUpdate("CREATE TABLE IF NOT EXISTS purchases (player VARCHAR(36) PRIMARY KEY, amount INT NOT NULL)");
		}
	}

	void add(UUID player) {
		run(() -> {
			try (Connection connection = database.connection();
					PreparedStatement statement = connection.prepareStatement("INSERT INTO purchases VALUES (?, 1) ON CONFLICT(player) DO UPDATE SET amount = amount + 1")) {
				statement.setString(1, player.toString());
				statement.executeUpdate();
			}

			loaded.computeIfPresent(player, (id, amount) -> amount == LOADING ? LOADING : amount + 1);
		});
	}

	void load(UUID player) {
		loaded.put(player, LOADING);

		run(() -> {
			final int amount = read(player);

			// Does nothing when the player left in the meantime
			loaded.computeIfPresent(player, (id, loading) -> amount);
		});
	}

	void unload(UUID player) {
		loaded.remove(player);
	}

	/**
	 * @return null when the player is not loaded, any thread may ask
	 */
	Integer count(UUID player) {
		final Integer amount = loaded.get(player);

		return amount == null || amount == LOADING ? null : amount;
	}

	SqlDatabase database() {
		return database;
	}

	@Override
	public void close() {
		queries.shutdown();

		try {
			if (!queries.awaitTermination(10, TimeUnit.SECONDS))
				logger.severe("The last purchases were not saved, the database did not answer in time");
		} catch (final InterruptedException ex) {
			Thread.currentThread().interrupt();
		}

		database.close();
	}

	private int read(UUID player) throws SQLException {
		try (Connection connection = database.connection(); PreparedStatement statement = connection.prepareStatement("SELECT amount FROM purchases WHERE player = ?")) {
			statement.setString(1, player.toString());

			try (ResultSet rows = statement.executeQuery()) {
				return rows.next() ? rows.getInt("amount") : 0;
			}
		}
	}

	private void run(Query query) {
		queries.execute(() -> {
			try {
				query.run();
			} catch (final SQLException ex) {
				logger.log(Level.SEVERE, "The database does not answer", ex);
			}
		});
	}

	@FunctionalInterface
	private interface Query {

		void run() throws SQLException;
	}
}
