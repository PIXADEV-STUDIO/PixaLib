package pl.pixadev.pixalib.database;

public record MySqlLogin(String host, int port, String database, String username, String password, boolean useSsl, int poolSize) {

	/**
	 * Without the password, so it cannot end up in a log.
	 */
	@Override
	public String toString() {
		return username + "@" + host + ":" + port + "/" + database;
	}
}
