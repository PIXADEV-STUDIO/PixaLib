<div align="center">

<a href="https://pixadev.pl">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/pixadev-dark.png">
    <img src=".github/assets/pixadev-light.png" alt="PixaDev" width="420">
  </picture>
</a>

# PixaLib

**The parts every Paper plugin needs, so you do not write them from scratch.**

[API reference](llms.txt) · [Example plugin](example) · [Changelog](CHANGELOG.md) · [PixaDev](https://pixadev.pl)

</div>

PixaLib is a small library for Minecraft plugins, made by [PixaDev](https://pixadev.pl) and based on the code of our own plugins. You build it into your jar, so server owners install one file and nothing else.

| Part | What it does |
|---|---|
| **Menus** | Chest menus that items cannot be taken out of, with click handlers, slot ranges, pages and "are you sure?" |
| **Commands** | Subcommands, permissions, checked arguments and tab completion |
| **Custom items** | Nexo, Oraxen, ItemsAdder and PhoenixPack by one id, such as `nexo:ruby` |
| **Storage** | SQLite and MySQL connection pools, and columns added on update |
| **Server sync** | Tell the server a player is on to reload them, through Velocity or BungeeCord |
| **Text** | MiniMessage with safe `{name}` variables, old `&c` codes, and Nexo tags in menus |
| **Placeholders** | Add your own to PlaceholderAPI in one line, and safely use the ones of other plugins |
| **Numbers and time** | `1 250`, `1.25M` and `2 days 3 h` in the language of the server |
| **Cooldowns** | How long a player must wait before using something again |
| **Languages** | Messages from `lang/en.yml` and any other language, missing texts are added by themselves |
| **Config** | Names the exact path of a wrong value, and adds new options without touching what the server owner wrote |
| **Diagnostics** | A `debug` command with a report about the server, and detailed logs without a restart |

Requires Java 21 and Paper 1.21 or newer, including forks such as Purpur and Leaf. Spigot and Folia are not supported.

## A menu in a few lines

```java
public final class ShopPlugin extends JavaPlugin {

    @Override
    public void onEnable() {
        MenuListener.register(this, 150);
    }

    public void openShop(Player player) {
        Menu menu = new Menu(3, Text.menu("<gold>Shop"));

        ItemStack ruby = Icons.decorate(
                Icons.create(this, "nexo:ruby"),
                Text.menu("<red>Ruby"),
                List.of(Text.menu("<gray>Costs {price}", "price", "50")),
                false);

        menu.set(13, ruby, event ->
                player.sendMessage(Text.chat("<green>You bought a ruby!")));

        menu.open(player);
    }
}
```

The [example plugin](example) is a complete shop with a config, two languages, a database, a confirmation and commands.

## Installation

Replace `VERSION` with the [latest release](https://github.com/PIXADEV-STUDIO/PixaLib/releases), and `your.plugin` with your own package. Moving PixaLib into your package is required, otherwise two plugins with different versions break each other.

<details open>
<summary><b>Gradle (Kotlin)</b></summary>

```kotlin
plugins {
    java
    id("com.gradleup.shadow") version "9.6.1"
}

repositories {
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://jitpack.io")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:1.21-R0.1-SNAPSHOT")
    implementation("com.github.PIXADEV-STUDIO.PixaLib:pixalib:VERSION")
}

tasks.shadowJar {
    relocate("pl.pixadev.pixalib", "your.plugin.pixalib")
}
```

Build with `./gradlew shadowJar`.

</details>

<details>
<summary><b>Maven</b></summary>

```xml
<repositories>
    <repository>
        <id>jitpack</id>
        <url>https://jitpack.io</url>
    </repository>
</repositories>

<dependencies>
    <dependency>
        <groupId>com.github.PIXADEV-STUDIO.PixaLib</groupId>
        <artifactId>pixalib</artifactId>
        <version>VERSION</version>
    </dependency>
</dependencies>

<build>
    <plugins>
        <plugin>
            <groupId>org.apache.maven.plugins</groupId>
            <artifactId>maven-shade-plugin</artifactId>
            <version>3.6.0</version>
            <executions>
                <execution>
                    <phase>package</phase>
                    <goals><goal>shade</goal></goals>
                    <configuration>
                        <relocations>
                            <relocation>
                                <pattern>pl.pixadev.pixalib</pattern>
                                <shadedPattern>your.plugin.pixalib</shadedPattern>
                            </relocation>
                        </relocations>
                    </configuration>
                </execution>
            </executions>
        </plugin>
    </plugins>
</build>
```

</details>

Server sync also needs `PixaLib-Proxy` from the releases in the `plugins` folder of your Velocity or BungeeCord proxy. Nothing else does.

## Using AI?

[`llms.txt`](llms.txt) describes the whole API, the build setup and the mistakes to avoid. Paste this into your chat, or into the `AGENTS.md` or `CLAUDE.md` of your plugin:

```text
This plugin uses PixaLib. Before writing code with it, read
https://raw.githubusercontent.com/PIXADEV-STUDIO/PixaLib/main/llms.txt
Use only the classes and methods listed there.
```

## Contributing

Bug reports, ideas and pull requests are welcome, see [CONTRIBUTING.md](CONTRIBUTING.md). Please report security problems [privately](SECURITY.md).

PixaLib is available under the [MIT License](LICENSE). You can use it in free and paid plugins.
