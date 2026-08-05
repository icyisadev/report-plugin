# ReportsPlugin (by Icy) — v1.0

## Building
Requires Java 8+ and Maven, with internet access for dependency resolution
(spigot-api, H2, MySQL connector, JDA).

```
mvn clean package
```

The final jar is written to `target/ReportsPlugin-1.0.jar`. Drop it into your server's
`plugins/` folder.

## Compatibility
- Compiled against Spigot API 1.13.2. A `MaterialCompat` layer falls back to legacy
  material ids + durability values for anything older, so the plugin will still *load*
  on pre-1.13 servers.
- Hex chat colours (`&#RRGGBB`) are converted to the vanilla `§x§R§R§G§G§B§B` sequence,
  which clients have only rendered since **1.16**. On older clients the codes simply won't
  render as colour — there is no client-side way around this.
- **Recommended / tested target: 1.20.8+.** True feature-identical support across 1.8→latest
  in a single jar isn't realistically possible (see above).

## Storage
`storage-method` in config.yml supports, in this build:
- `yaml` — reports.yml, human-editable
- `h2` — embedded file database (default)
- `mysql` — remote database using the `data:` block

`postgresql`, `mongodb`, `sqlite`, `json`, `hocon`, and `toml` are recognised in the config
comments but **not implemented in this jar** — selecting one will log a console warning and
automatically fall back to `yaml` so the server never fails to start. Each is a self-contained
`StorageProvider` implementation (see `storage/StorageProvider.java`) if you want to add one.

## Discord integration
When `discord-integration: true`, the plugin logs in with JDA using `bot-token`, then prints:
```
Discord Integration: &aconnected
&fHello &b<bot-name>&f!
```
or `Discord Integration: &cbroken` on failure. The `channel` id is where the bot listens —
`DiscordManager#onMessageReceived` is wired up and ready, but the actual "link command"
behaviour wasn't spec'd beyond "where users will type it", so that handler is left as a
clearly marked extension point for you to fill in.

## Config files
All four are generated in `plugins/ReportsPlugin/` on first run and take priority over
anything hardcoded:
- `config.yml` — prefix, messages, cooldown, storage, discord
- `staffgui.yml` — reports GUI title/head name/lore templates
- `confirmgui.yml` — confirm-delete GUI title, slots, names, lore
- `reports.yml` — data file when `storage-method: yaml`

## Permissions
- `reports.admin` (default: op) — required for `/reports` and `/staffreports`
- `reports.reload` (default: op) — required for `/reports reload` / `/staffreports reload`

## Anti-dupe
Both GUIs are backed by dedicated `InventoryHolder` classes. `InventoryClickEvent` and
`InventoryDragEvent` are unconditionally cancelled whenever the open inventory is one of
these holders — including clicks in the player's own inventory while the GUI is open — so
nothing can be taken, shift-clicked, or dragged out.
