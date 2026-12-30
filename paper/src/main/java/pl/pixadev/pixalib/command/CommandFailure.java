package pl.pixadev.pixalib.command;

/**
 * Ends a command with a message to the sender.
 */
final class CommandFailure extends RuntimeException {

	private static final long serialVersionUID = 1L;

	private final String key;
	private final String[] variables;

	CommandFailure(String key, String... variables) {
		super(key, null, false, false);
		this.key = key;
		this.variables = variables;
	}

	String key() {
		return key;
	}

	String[] variables() {
		return variables;
	}
}
