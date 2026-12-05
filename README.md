# AutoViP — Bukkit plugin (2012)

AutoViP is a Minecraft server plugin for the Bukkit API, written in 2012 for the mcforge.org server. It grants VIP status through **redeemable VIP codes** kept in a MySQL database.

## How it works

When a player runs `/av use <code>` with a valid, unused code, the plugin:

- gives the items listed in `general.Items`;
- runs the commands listed in `general.Commands` as the server console, replacing `<player>` and `<group>`, for example to move the player into the VIP group (`general.ViPgroup`);
- gives money (`eco give`) and XP (`exp give`) if `general.getViP.money` or `general.getViP.xp` is above zero;
- before giving anything, marks the code as used (player and date) in the `Codes` table with a single `UPDATE`, so a code cannot be redeemed twice, and activates the VIP in the `Vips` table.

An admin ends a VIP with `/av endvip <player>`. The plugin runs the commands in `general.EndCommands`, which move the player back to `general.Defaultgroup`, marks the VIP as inactive and sends the player an in-game mail asking them to renew.

## Commands

| Command | Permission | Default | What it does |
| :--- | :--- | :--- | :--- |
| `/av use <code>` | `autovip.av.use` | off | Redeems a VIP code |
| `/av check <code>` | `autovip.av.check` | off | Checks whether a code is valid |
| `/av info [player]` | `autovip.av.info` | everyone | Shows a player's VIP status |
| `/av list` | `autovip.av.list` | op | Lists the available codes |
| `/av endvip <player>` | `autovip.av.endvip` | op | Ends a player's VIP |
| `/av reload` | `autovip.av.reload` | op | Reloads the configuration |

## Configuration

On first run the plugin creates `plugins/AutoViP/config.yml` with these keys:

- `general.plugin.language` (`en` or `pt-BR`)
- `general.mysql.enabled`, `host`, `database`, `username`, `password` (and optionally `port`, default `3306`)
- `general.getViP.money`, `general.getViP.xp`, `general.getViP.message`
- `general.ViPgroup`, `general.Defaultgroup`
- `general.Items`, `general.Commands`, `general.EndCommands`

## Status

Historical project, version `0.25-dev`, no longer maintained. Requires Java 8 or later.

Fixed in December 2026:

- Every query that receives player input uses prepared statements, so SQL injection is no longer possible.
- Configured commands run as the server console, so the player is never made an operator (OP).
- A code is claimed in a single `UPDATE` before any reward is given, so it cannot be redeemed twice.
- `DatabaseUtils`, which was missing from the repository, was rewritten, and the code compiles again.

Still open:

- Not tested on a real server.
- On current Bukkit, Spigot and Paper versions the plugin will not load as is: `ConfigFileUtils` and the command classes extend `JavaPlugin` and are created with `new`, and those versions allow only one `JavaPlugin` instance per plugin.

## Credits

Includes a copy of PatPeter's SQLibrary in `src/lib/PatPeter/SQLibrary`.

## License

MIT. See [LICENSE](LICENSE).
