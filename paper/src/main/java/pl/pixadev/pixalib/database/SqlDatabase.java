package pl.pixadev.pixalib.database;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.concurrent.TimeUnit;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import pl.pixadev.pixalib.debug.DebugLog;

/**
 * A SQLite or MySQL connection pool. Queries block, so run them outside the main thread.
 *
 * <p>HikariCP and the drivers are not part of PixaLib, add them to {@code libraries} in your plugin.yml.
 */
public final class SqlDatabase implements AutoCloseable {

	private static final int SQLITE_POOL_SIZE = 1;

	private final HikariDataSource dataSource;
	private final boolean sqlite;

	private SqlDatabase(HikariConfig config, boolean sqlite) {
		this.dataSource = new HikariDataSource(config);
		this.sqlite = sqlite;
	}

	/**
	 * The pool has one connection. Close it before asking for another one on the same thread, or the second call waits until it times out.
	 *
	 * @param name shown in the logs, e.g. "PixaWallet"
	 */
	public static SqlDatabase sqlite(String name, File file) throws IOException {
		Files.createDirectories(file.getAbsoluteFile().getParentFile().toPath());

		final HikariConfig config = config(name, "org.sqlite.JDBC", "jdbc:sqlite:" + file.getAbsolutePath());
		config.setMaximumPoolSize(SQLITE_POOL_SIZE);

		return new SqlDatabase(config, true);
	}

	/**
	 * @param name shown in the logs, e.g. "PixaWallet"
	 */
	public static SqlDatabase mysql(String name, MySqlLogin login) {
		final HikariConfig config = config(name, "com.mysql.cj.jdbc.Driver",
				"jdbc:mysql://" + login.host() + ":" + login.port() + "/" + login.database() + "?useSSL=" + login.useSsl() + "&characterEncoding=utf8");

		// MySQL 8 refuses a password login without SSL otherwise
		if (!login.useSsl())
			config.addDataSourceProperty("allowPublicKeyRetrieval", "true");

		config.setUsername(login.username());
		config.setPassword(login.password());
		config.setMaximumPoolSize(login.poolSize());

		return new SqlDatabase(config, false);
	}

	private static HikariConfig config(String name, String driver, String url) {
		final HikariConfig config = new HikariConfig();
		config.setPoolName(name + "-DB");
		config.setDriverClassName(driver);
		config.setJdbcUrl(url);

		return config;
	}

	/**
	 * Use it in a try-with-resources, closing it gives it back to the pool.
	 */
	public Connection connection() throws SQLException {
		final long start = System.nanoTime();
		final Connection connection = dataSource.getConnection();

		DebugLog.log(DebugLog.DATABASE, () -> "Connection after " + millisSince(start) + " ms for " + Thread.currentThread().getName());

		return connection;
	}

	/**
	 * How long the database takes to answer a small query. Blocks, so do not call it on the main thread.
	 */
	public long pingMillis() throws SQLException {
		final long start = System.nanoTime();

		try (Connection connection = connection(); Statement statement = connection.createStatement()) {
			statement.execute("SELECT 1");
		}

		return millisSince(start);
	}

	public boolean isSqlite() {
		return sqlite;
	}

	/**
	 * The type of a primary key column that numbers the rows by itself.
	 */
	public String autoIncrementKey() {
		return sqlite ? "INTEGER PRIMARY KEY AUTOINCREMENT" : "BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY";
	}

	/**
	 * Adds a column to a table created by an older version of your plugin. Does nothing when it already exists.
	 *
	 * <p>The names and the type go into the query as they are, never pass anything a player can write.
	 *
	 * @param definition e.g. "BIGINT NOT NULL DEFAULT 0"
	 */
	public void addColumnIfMissing(String table, String column, String definition) throws SQLException {
		try (Connection connection = connection(); Statement statement = connection.createStatement()) {
			if (hasColumn(statement, table, column))
				return;

			try {
				statement.executeUpdate("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
			} catch (final SQLException ex) {
				// Another server on the same database may have added it in the meantime
				if (!hasColumn(statement, table, column))
					throw ex;
			}
		}
	}

	private static long millisSince(long start) {
		return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
	}

	// Not DatabaseMetaData.getColumns: on MySQL it also finds tables of other databases
	private static boolean hasColumn(Statement statement, String table, String column) throws SQLException {
		try (ResultSet rows = statement.executeQuery("SELECT * FROM " + table + " WHERE 1 = 0")) {
			final ResultSetMetaData columns = rows.getMetaData();

			for (int i = 1; i <= columns.getColumnCount(); i++)
				if (columns.getColumnName(i).equalsIgnoreCase(column))
					return true;

			return false;
		}
	}

	@Override
	public void close() {
		dataSource.close();
	}
}
