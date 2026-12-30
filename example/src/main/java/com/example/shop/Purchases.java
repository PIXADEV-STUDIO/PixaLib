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

import pl.pixadev.pixalib.database.SqlDatabase;

/**
 * How many times each player bought something. The methods that throw SQLException wait for the database, so call them outside the main thread.
 */
final class Purchases implements AutoCloseable {

	private final Map<UUID, Integer> loaded = new ConcurrentHashMap<>();
	private final SqlDatabase database;

	Purchases(File file) throws IOException, SQLException {
		database = SqlDatabase.sqlite("ExampleShop", file);

		try (Connection connection = database.connection(); Statement statement = connection.createStatement()) {
			statement.executeUpdate("CREATE TABLE IF NOT EXISTS purchases (player VARCHAR(36) PRIMARY KEY, amount INT NOT NULL)");
		}
	}

	void add(UUID player) throws SQLException {
		try (Connection connection = database.connection();
				PreparedStatement statement = connection.prepareStatement("INSERT INTO purchases VALUES (?, 1) ON CONFLICT(player) DO UPDATE SET amount = amount + 1")) {
			statement.setString(1, player.toString());
			statement.executeUpdate();
		}

		loaded.computeIfPresent(player, (id, amount) -> amount + 1);
	}

	void load(UUID player) throws SQLException {
		try (Connection connection = database.connection(); PreparedStatement statement = connection.prepareStatement("SELECT amount FROM purchases WHERE player = ?")) {
			statement.setString(1, player.toString());

			try (ResultSet rows = statement.executeQuery()) {
				loaded.put(player, rows.next() ? rows.getInt("amount") : 0);
			}
		}
	}

	void unload(UUID player) {
		loaded.remove(player);
	}

	/**
	 * @return null when the player is not loaded, any thread may ask
	 */
	Integer count(UUID player) {
		return loaded.get(player);
	}

	SqlDatabase database() {
		return database;
	}

	@Override
	public void close() {
		database.close();
	}
}
