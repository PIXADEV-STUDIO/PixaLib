package pl.pixadev.pixalib.config;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import org.yaml.snakeyaml.DumperOptions.FlowStyle;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.error.Mark;
import org.yaml.snakeyaml.error.YAMLException;
import org.yaml.snakeyaml.nodes.MappingNode;
import org.yaml.snakeyaml.nodes.Node;
import org.yaml.snakeyaml.nodes.NodeTuple;
import org.yaml.snakeyaml.nodes.ScalarNode;
import org.yaml.snakeyaml.nodes.SequenceNode;
import org.yaml.snakeyaml.nodes.Tag;

/**
 * Adds the options a file lacks as lines copied from the default file. The lines that are already there stay as they are, which saving with
 * YamlConfiguration would not guarantee.
 */
final class YamlUpdate {

	private static final int INDENT = 2;
	private static final String MERGE_KEY = "<<";
	// The line breaks SnakeYAML counts, kept at the end of each line
	private static final Pattern AFTER_LINE_BREAK = Pattern.compile("(?<=[\\n\\u0085\\u2028\\u2029])|(?<=\\r)(?!\\n)");

	// A blank line after a text written with |+ would become a part of it
	private static final Pattern KEEPS_BLANK_LINES = Pattern.compile("[|>]\\d?\\+");

	private final Keys keys = new Keys();
	private final String file;
	private final String current;
	private final List<String> currentLines;
	private final List<String> defaultLines;
	private final Set<String> ownerSections;
	private final boolean keepsBlankLines;
	private final Map<Integer, List<Insert>> inserts = new HashMap<>();
	private final List<String> added = new ArrayList<>();
	private final List<String> unknown = new ArrayList<>();

	private YamlUpdate(String file, String current, String defaults, Set<String> ownerSections) {
		this.file = file;
		this.current = current;
		this.currentLines = List.of(AFTER_LINE_BREAK.split(current));
		this.defaultLines = List.of(AFTER_LINE_BREAK.split(defaults));
		this.ownerSections = ownerSections;
		this.keepsBlankLines = KEEPS_BLANK_LINES.matcher(current).find();
	}

	static YamlUpdate of(String file, String current, String defaults, Set<String> ownerSections) {
		final YamlUpdate update = new YamlUpdate(file, current, defaults, ownerSections);

		if (!(compose(file + " in the jar", defaults) instanceof MappingNode defaultRoot))
			throw new IllegalStateException(file + " in the jar has no options");

		final Node root = compose(file, current);

		if (root == null)
			update.addAll(defaultRoot, "", update.currentLines.size() - 1, 0);
		else if (root instanceof MappingNode mapping)
			update.compare(mapping, defaultRoot, "");
		else
			throw new IllegalStateException(file + " must consist of options such as 'Name: value'");

		return update;
	}

	/**
	 * Paths of the options that {@link #apply} adds.
	 */
	List<String> added() {
		return added;
	}

	/**
	 * Paths of the options that the default file does not have.
	 */
	List<String> unknown() {
		return unknown;
	}

	String apply() {
		if (added.isEmpty())
			return current;

		final String lineBreak = current.contains("\r\n") ? "\r\n" : "\n";
		final StringBuilder result = new StringBuilder();

		for (int line = 0; line < currentLines.size(); line++) {
			result.append(currentLines.get(line));

			if (!inserts.containsKey(line))
				continue;

			if (!currentLines.get(line).isEmpty() && currentLines.get(line).equals(withoutBreak(currentLines.get(line))))
				result.append(lineBreak);

			// Several sections can end on this line, the lines of the inner one come first
			inserts.get(line).stream().sorted(Comparator.comparingInt(Insert::indent).reversed())
					.forEach(insert -> insert.lines().forEach(text -> result.append(text).append(lineBreak)));
		}

		final String updated = result.toString();

		if (!of(file + " after the update", updated, String.join("", defaultLines), ownerSections).added.isEmpty())
			throw new IllegalStateException(file + " could not be updated, add these options yourself: " + String.join(", ", added));

		return updated;
	}

	private void compare(MappingNode mapping, MappingNode defaults, String path) {
		final Map<String, NodeTuple> present = new HashMap<>();

		for (final NodeTuple entry : mapping.getValue())
			present.put(key(entry), entry);

		final Set<String> inherited = new HashSet<>();
		collectInherited(mapping, inherited, new HashSet<>());

		final Set<String> known = new HashSet<>();
		final boolean empty = mapping.getValue().isEmpty();
		int after = empty ? -1 : lastLine(mapping.getValue().getLast());

		for (int i = 0; i < defaults.getValue().size(); i++) {
			final NodeTuple entry = defaults.getValue().get(i);
			final String key = key(entry);
			final String entryPath = path + key;
			known.add(key);

			if (present.containsKey(key)) {
				compareValue(present.get(key), entry, entryPath);
				after = lastLine(present.get(key));
				continue;
			}

			if (inherited.contains(key))
				continue;

			if (mapping.getFlowStyle() == FlowStyle.FLOW)
				throw new IllegalStateException(file + ": " + (path.isEmpty() ? "the file" : path.substring(0, path.length() - 1))
						+ " lacks " + key + " and is written in { }. Write its options in separate lines, so the missing ones can be added");

			add(defaults, i, entryPath, after, column(mapping.getValue().getFirst()));
		}

		for (final NodeTuple entry : mapping.getValue())
			if (!known.contains(key(entry)) && !isMerge(entry))
				unknown.add(path + key(entry));
	}

	/**
	 * Collects the keys that a section takes from others with {@code <<: *anchor}.
	 */
	private void collectInherited(MappingNode mapping, Set<String> inherited, Set<Node> visited) {
		if (!visited.add(mapping))
			return;

		for (final NodeTuple entry : mapping.getValue()) {
			if (!isMerge(entry))
				continue;

			final List<Node> sources = entry.getValueNode() instanceof SequenceNode sequence ? sequence.getValue() : List.of(entry.getValueNode());

			for (final Node source : sources)
				if (source instanceof MappingNode section) {
					section.getValue().forEach(other -> inherited.add(key(other)));
					collectInherited(section, inherited, visited);
				}
		}
	}

	private void compareValue(NodeTuple entry, NodeTuple defaultEntry, String path) {
		if (ownerSections.contains(path) || !(defaultEntry.getValueNode() instanceof MappingNode defaults) || defaults.getFlowStyle() == FlowStyle.FLOW)
			return;

		if (entry.getValueNode() instanceof MappingNode mapping) {
			if (!isAlias(entry))
				compare(mapping, defaults, path + ".");
		} else if (entry.getValueNode() instanceof ScalarNode scalar && scalar.getValue().isEmpty() && scalar.isPlain())
			addAll(defaults, path + ".", lastLine(entry), column(entry) + INDENT);
	}

	private void addAll(MappingNode defaults, String path, int after, int indent) {
		for (int i = 0; i < defaults.getValue().size(); i++)
			add(defaults, i, path + key(defaults.getValue().get(i)), after, indent);
	}

	private void add(MappingNode defaults, int index, String path, int after, int indent) {
		final NodeTuple entry = defaults.getValue().get(index);
		final int previousEnd = index == 0 ? -1 : lastLine(defaults.getValue().get(index - 1));
		final int keyLine = entry.getKeyNode().getStartMark().getLine();
		int from = keyLine;

		while (from - 1 > previousEnd && defaultLines.get(from - 1).stripLeading().startsWith("#"))
			from--;

		final List<String> lines = new ArrayList<>();

		if (!keepsBlankLines && from - 1 > previousEnd && defaultLines.get(from - 1).isBlank())
			lines.add("");

		withoutExamples(entry, path, from).forEach(line -> lines.add(indent(line, indent - column(entry))));

		inserts.computeIfAbsent(after, line -> new ArrayList<>()).add(new Insert(indent, lines));
		added.add(path);
	}

	/**
	 * The default lines of an option, with nothing inside the sections of the owner.
	 */
	private List<String> withoutExamples(NodeTuple entry, String path, int from) {
		final boolean isBlock = entry.getValueNode() instanceof MappingNode mapping && mapping.getFlowStyle() != FlowStyle.FLOW && !isAlias(entry);
		final int keyLine = entry.getKeyNode().getEndMark().getLine();
		final List<String> lines = new ArrayList<>();

		if (entry.getValueNode() instanceof MappingNode && ownerSections.contains(path)) {
			lines.addAll(defaultLines(from, keyLine));

			final String line = lines.removeLast();
			final int afterColon = line.indexOf(':', line.offsetByCodePoints(0, entry.getKeyNode().getEndMark().getColumn())) + 1;
			final int comment = line.indexOf(" #", afterColon);
			lines.add(line.substring(0, afterColon) + " {}" + (isBlock && comment >= 0 ? line.substring(comment) : ""));

			return lines;
		}

		if (!isBlock)
			return defaultLines(from, lastLine(entry));

		lines.addAll(defaultLines(from, keyLine));
		int next = keyLine + 1;

		for (final NodeTuple inner : ((MappingNode) entry.getValueNode()).getValue()) {
			lines.addAll(withoutExamples(inner, path + "." + key(inner), next));
			next = lastLine(inner) + 1;
		}

		return lines;
	}

	private List<String> defaultLines(int from, int to) {
		return defaultLines.subList(from, to + 1).stream().map(YamlUpdate::withoutBreak).toList();
	}

	private static String indent(String line, int change) {
		if (line.isBlank())
			return "";

		if (change >= 0)
			return " ".repeat(change) + line;

		final int spaces = line.length() - line.stripLeading().length();

		return line.substring(Math.min(-change, spaces));
	}

	private static String withoutBreak(String line) {
		int end = line.length();

		while (end > 0 && "\r\n\u0085\u2028\u2029".indexOf(line.charAt(end - 1)) >= 0)
			end--;

		return line.substring(0, end);
	}

	private String key(NodeTuple entry) {
		if (isMerge(entry))
			return MERGE_KEY;

		try {
			return keys.read(entry.getKeyNode());
		} catch (final RuntimeException ex) {
			throw new IllegalStateException(file + " has a name in line " + (entry.getKeyNode().getStartMark().getLine() + 1) + " that cannot be read: "
					+ ex.getMessage(), ex);
		}
	}

	// "<<" in quotes is an ordinary name
	private static boolean isMerge(NodeTuple entry) {
		return entry.getKeyNode().getTag().equals(Tag.MERGE);
	}

	private static int column(NodeTuple entry) {
		return entry.getKeyNode().getStartMark().getColumn();
	}

	// An alias is the node of its anchor, which stands earlier in the file
	private static boolean isAlias(NodeTuple entry) {
		return entry.getValueNode().getStartMark().getIndex() < entry.getKeyNode().getEndMark().getIndex();
	}

	private static int lastLine(NodeTuple entry) {
		return isAlias(entry) ? entry.getKeyNode().getEndMark().getLine() : lastLine(entry.getValueNode());
	}

	private static int lastLine(Node node) {
		if (node instanceof MappingNode mapping && mapping.getFlowStyle() != FlowStyle.FLOW)
			return lastLine(mapping.getValue().getLast());

		if (node instanceof SequenceNode sequence && sequence.getFlowStyle() != FlowStyle.FLOW) {
			final Node last = sequence.getValue().getLast();

			if (last.getStartMark().getIndex() >= sequence.getStartMark().getIndex())
				return lastLine(last);
		}

		// A text written with | or > ends at the start of the next line
		final Mark end = node.getEndMark();

		return end.getColumn() == 0 && end.getLine() > node.getStartMark().getLine() ? end.getLine() - 1 : end.getLine();
	}

	private static Node compose(String file, String text) {
		try {
			return new Yaml().compose(new StringReader(text));
		} catch (final YAMLException ex) {
			throw new IllegalStateException(file + " cannot be read: " + ex.getMessage(), ex);
		}
	}

	/**
	 * Reads keys like Bukkit does: yes is "true" and 0x10 is "16".
	 */
	private static final class Keys extends SafeConstructor {

		private Keys() {
			super(new LoaderOptions());
		}

		private String read(Node key) {
			return String.valueOf(constructObject(key));
		}
	}

	private record Insert(int indent, List<String> lines) {
	}
}
