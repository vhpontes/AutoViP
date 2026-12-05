# AutoViP

**VIP code plugin for Minecraft servers (Bukkit, 2012)**

AutoViP lets a Minecraft server sell or give away VIP access with one-time codes. A player types a code in the game and the plugin does the rest: it delivers the VIP rewards, moves the player into the VIP group and records who used the code and when. Players can check how many VIP days they have left, and admins can end a VIP when it expires.

It was written in 2012 for the mcforge.org server, where VIP codes were sold on the server's website and kept in a MySQL database shared by the site and the game.

## Features

- **One-time VIP codes** stored in MySQL. Each code works once and keeps a record of the player and the date it was used.
- **Configurable rewards**: items, money, XP and any server command, such as moving the player into the VIP permission group.
- **VIP status for players**: activation date, months bought and days left, with a warning when fewer than 5 days remain.
- **VIP end** with its own list of commands (for example, back to the default group) and an in-game mail inviting the player to renew.
- **Permission per command**, so players and admins see only what they should.

## How it works

1. The VIP codes are added to the `Codes` table, for example by the server's website after a purchase.
2. The player runs `/av use <code>` in the game.
3. AutoViP checks that the code exists and was not used, marks it as used and activates the VIP in the `Vips` table.
4. The plugin delivers the rewards set in `config.yml`, running each command from the server console.
5. At any time, the player runs `/av info` to see how long the VIP lasts.
6. When the VIP ends, an admin runs `/av endvip <player>` to run the end commands and mark the VIP as inactive.

## Commands

| Command | Permission | Default | What it does |
| :--- | :--- | :--- | :--- |
| `/av use <code>` | `autovip.av.use` | off | Redeems a VIP code |
| `/av check <code>` | `autovip.av.check` | off | Checks whether a code was already used |
| `/av info [player]` | `autovip.av.info` | everyone | Shows VIP status and days left |
| `/av list` | `autovip.av.list` | op | Lists the codes not yet used |
| `/av endvip <player>` | `autovip.av.endvip` | op | Ends a player's VIP |
| `/av reload` | `autovip.av.reload` | op | Reloads the configuration |

Permission groups: `autovip.av.user.*` (use, check, info), `autovip.av.admin.*` (all but reload) and `autovip.av.*` (everything).

## Configuration

The first time the server starts, AutoViP creates `plugins/AutoViP/config.yml`. Example:

```yaml
general:
  mysql:
    enabled: true
    host: localhost
    database: minecraft
    username: autovip
    password: change-me
  getViP:
    money: 1000          # money given on redemption (0 = none)
    xp: 50               # XP given on redemption (0 = none)
    message: Welcome to the VIP group!
  ViPgroup: Vip
  Defaultgroup: Default
  Items:                 # given with /give <player> <item>
    - diamond 5
  Commands:              # run on redemption; <player> and <group> are replaced
    - pex user <player> group set <group>
  EndCommands:           # run by /av endvip
    - pex user <player> group set <group>
```

## Database

AutoViP reads and updates two tables, which are created outside the plugin (at mcforge.org, by the website):

- **`Codes`**: `Code`, `Used`, `Player`, `Date`
- **`Vips`**: `Player`, `Code_used`, `Ativacao` (activation date), `Meses` (months), `Desativacao` (end date), `Ativo` (active)

## Requirements

- A Bukkit or CraftBukkit server from the Minecraft 1.4 era (2012)
- MySQL
- Essentials, for the `/eco`, `/exp` and `/mail` commands the plugin uses

## Project status

Historical project (version `0.25-dev`), kept as a reference. In December 2026 its database queries were changed to prepared statements and its commands to run from the console. It does not run on current Paper or Spigot servers without being updated.

## Credits

Includes a copy of PatPeter's SQLibrary in `src/lib/PatPeter/SQLibrary`.

## License

MIT. See [LICENSE](LICENSE).
