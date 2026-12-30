package pl.pixadev.pixalib.command;

import java.util.List;

final class CommandTexts {

	static final String NO_PERMISSION = "Command.No-Permission";
	static final String PLAYERS_ONLY = "Command.Players-Only";
	static final String USAGE = "Command.Usage";
	static final String UNKNOWN_PLAYER = "Command.Unknown-Player";
	static final String WRONG_NUMBER = "Command.Wrong-Number";
	static final String UNKNOWN_OPTION = "Command.Unknown-Option";

	static final List<String> ALL = List.of(NO_PERMISSION, PLAYERS_ONLY, USAGE, UNKNOWN_PLAYER, WRONG_NUMBER, UNKNOWN_OPTION);

	private CommandTexts() {
	}
}
