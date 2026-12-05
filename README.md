# AutoViP

**VIP access with one-time codes, for Paper servers**

[![Build](https://github.com/vhpontes/AutoViP/actions/workflows/build.yml/badge.svg)](https://github.com/vhpontes/AutoViP/actions/workflows/build.yml)
![Paper 1.21](https://img.shields.io/badge/Paper-1.21-blue)
![Java 21](https://img.shields.io/badge/Java-21-orange)
![License MIT](https://img.shields.io/badge/license-MIT-green)

AutoViP lets a Minecraft server sell or give away VIP access with codes. An admin creates codes in the game, each worth a number of days. A player redeems one with `/av use` and gets the VIP group and the rewards right away. When the days run out, AutoViP ends the VIP on its own.

## Features

- **One-time codes** in the format `XXXX-XXXX-XXXX`, created in the game. Click a code in chat to copy it.
- **Any length**: each code is worth a number of days, and a new code adds its days to an active VIP.
- **Automatic expiry**: every few minutes the plugin ends the VIPs whose date has passed and runs your end commands.
- **Rewards on redeem**: XP, items and any console command, such as a LuckPerms group or money from an economy plugin.
- **Reminder on join** when the VIP ends within a set number of days.
- **SQLite with no setup**, or MySQL for networks and shared databases.
- **Editable messages** in [MiniMessage](https://docs.advntr.dev/minimessage/format) format.
- **Safe by design**: database work runs off the main thread, every query is parameterized, and commands run from the console without giving players OP.

## Requirements

- Paper 1.21 and Java 21
- Optional: [LuckPerms](https://luckperms.net/) (used by the default group commands) and an economy plugin such as EssentialsX, if you give money

## Installation

1. Download `AutoViP-2.0.0.jar` from the latest successful run of the [Build workflow](https://github.com/vhpontes/AutoViP/actions/workflows/build.yml) (section *Artifacts*).
2. Put it in the server's `plugins` folder and start the server.
3. Edit `plugins/AutoViP/config.yml`, mainly the reward commands, and run `/av reload`.

## Quick start

```text
/av create 30 5             admin: five codes worth 30 days each
/av use ABCD-EFGH-JKLM      player: redeems a code
/av info                    player: VIP end date and days left
```

## Commands

| Command | What it does | Permission |
| :--- | :--- | :--- |
| `/av use <code>` | Redeem a code | `autovip.use` |
| `/av check <code>` | See whether a code is valid or who used it | `autovip.check` |
| `/av info [player]` | VIP end date and days left | `autovip.info` (`autovip.info.others` for other players) |
| `/av create <days> [amount]` | Create up to 100 codes at once | `autovip.admin` |
| `/av list` | List unused codes | `autovip.admin` |
| `/av end <player>` | End a VIP now | `autovip.admin` |
| `/av reload` | Reload `config.yml` | `autovip.admin` |

`/autovip` works as well as `/av`. Players have `use`, `check` and `info` by default; `autovip.admin` and `autovip.info.others` are for operators.

## Configuration

`plugins/AutoViP/config.yml` is created on the first start. The part most servers change is the rewards:

```yaml
rewards:
  on-redeem:
    xp: 0
    items:
      - DIAMOND:5
    commands:                     # run from the console; {player} and {uuid} are replaced
      - "lp user {player} parent add vip"
      - "eco give {player} 1000"
  on-expire:
    commands:
      - "lp user {player} parent remove vip"
```

The same file sets the storage (`sqlite` or `mysql`), how often expired VIPs are checked, how many days before the end players are reminded, the date format and every message. A change of storage takes effect after a restart.

## Building

```bash
mvn package
```

The plugin is written to `target/AutoViP-2.0.0.jar`. The tests cover redeeming, extending, expiring and ending VIPs against a real SQLite database.

## History

AutoViP started in 2012 as a Bukkit plugin for the mcforge.org server, where VIP codes were sold on the server's website. Version 2.0 (2026) is a rewrite for current Paper servers that keeps the same idea and works on its own, without the website. The original code is in the [`legacy-2012`](https://github.com/vhpontes/AutoViP/tree/legacy-2012) branch.

## License

MIT. See [LICENSE](LICENSE).
