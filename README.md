# AutoViP — Bukkit plugin (2012)

AutoViP is a Minecraft server plugin for the Bukkit API, written in 2012 for the mcforge.org server. It grants VIP status through **redeemable VIP codes** kept in a MySQL database.

## How it works

When a player runs `/av use <code>` with a valid, unused code, the plugin:

- gives the items listed in `general.Items`;
- runs the commands listed in `general.Commands`, replacing `<player>` and `<group>`, for example to move the player into the VIP group (`general.ViPgroup`);
- gives money (`eco give`) and XP (`exp give`) if `general.getViP.money` or `general.getViP.xp` is above zero;
- records the code as used, with player and date, in the `Codes` table, and activates the VIP in the `Vips` table.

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
- `general.mysql.enabled`, `host`, `database`, `username`, `password`
- `general.getViP.money`, `general.getViP.xp`, `general.getViP.message`
- `general.ViPgroup`, `general.Defaultgroup`
- `general.Items`, `general.Commands`, `general.EndCommands`

## Status

Historical project, version `0.25-dev`, no longer maintained.

- The code as published does not compile: it imports `org.mcforge.vhpontes.utils.DatabaseUtils`, a class that is not in the repository.
- SQL queries are built by string concatenation, which allows SQL injection.
- To run the configured commands, the plugin makes the player an operator (OP) for a moment.
- One `UPDATE Vips` statement in `UseCommand` is missing a comma.

## Credits

Includes a copy of PatPeter's SQLibrary in `src/lib/PatPeter/SQLibrary`.

## License

MIT. See [LICENSE](LICENSE).
