# Working on PixaLib

For people and AI agents that change the library itself. To use PixaLib in a plugin, read [llms.txt](llms.txt) instead.

- `paper/` is the library, `proxy/` is one jar for Velocity and BungeeCord. Build with `mvn verify` on Java 21, it also runs the unit tests.
- `example/` is a shop plugin that shows how to use the library, `server-test/` checks what needs a real server. GitHub runs both on Paper 1.21 and on the newest version, in pull requests to `main` and when the Build workflow is started by hand. A fixed bug gets a test in one of them.
- The library must run on Paper 1.21 and on the newest version. Use only API that exists in 1.21. The proxy targets Java 17.
- Many copies of PixaLib run on one server, each relocated into another plugin. Do not rely on shared static state or class names between plugins, and do not read resources by absolute path.
- Do not break public classes, methods, the `pixalib:sync` message format or yml formats before the next major version. The proxy and the servers are updated at different times.
- Nexo, Oraxen, ItemsAdder, PhoenixPack and PlaceholderAPI are optional. Touch their classes only inside `item/*Hook`, `text/NexoTags` and `text/PlaceholderHook`, after checking that the plugin is enabled.
- Do not copy code from libraries whose license does not allow it in an MIT project, for example anything under GPL.
- Wrong input throws an exception that says what is wrong and where. No silent default values.
- Tabs, `final` classes and variables, early returns. Comments only for reasons that the code does not show. Javadoc on public API must say which thread to use when it matters.
- A change of the public API also changes `llms.txt` and `CHANGELOG.md`.
- Commit titles are short, in English and say what changes, e.g. `Close open menus when the plugin is disabled`. One change per commit.
