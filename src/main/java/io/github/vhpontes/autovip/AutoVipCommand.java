package io.github.vhpontes.autovip;

import static io.github.vhpontes.autovip.Messages.value;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

/** Handles /autovip (alias /av) and its tab completion. */
final class AutoVipCommand implements TabExecutor {

    private static final String ADMIN = "autovip.admin";
    private static final int MAX_DAYS = 3650;
    private static final int MAX_CODES = 100;

    private final AutoVipPlugin plugin;

    AutoVipCommand(AutoVipPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            help(sender, label);
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "use" -> use(sender, label, args);
            case "check" -> check(sender, label, args);
            case "info" -> info(sender, label, args);
            case "create" -> create(sender, label, args);
            case "list" -> {
                if (allowed(sender, ADMIN)) {
                    plugin.service().list(sender);
                }
            }
            case "end" -> end(sender, label, args);
            case "reload" -> {
                if (allowed(sender, ADMIN)) {
                    plugin.reload();
                    plugin.messages().send(sender, "reloaded");
                }
            }
            default -> help(sender, label);
        }
        return true;
    }

    private void use(CommandSender sender, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "players-only");
            return;
        }
        if (!allowed(sender, "autovip.use")) {
            return;
        }
        if (args.length != 2) {
            usage(sender, "/" + label + " use <code>");
            return;
        }
        plugin.service().redeem(player, args[1]);
    }

    private void check(CommandSender sender, String label, String[] args) {
        if (!allowed(sender, "autovip.check")) {
            return;
        }
        if (args.length != 2) {
            usage(sender, "/" + label + " check <code>");
            return;
        }
        plugin.service().check(sender, args[1]);
    }

    private void info(CommandSender sender, String label, String[] args) {
        if (!allowed(sender, "autovip.info")) {
            return;
        }
        if (args.length == 1) {
            if (!(sender instanceof Player)) {
                usage(sender, "/" + label + " info <player>");
                return;
            }
            plugin.service().info(sender, null);
            return;
        }
        boolean self = sender instanceof Player player && player.getName().equalsIgnoreCase(args[1]);
        if (!self && !allowed(sender, "autovip.info.others")) {
            return;
        }
        plugin.service().info(sender, args[1]);
    }

    private void create(CommandSender sender, String label, String[] args) {
        if (!allowed(sender, ADMIN)) {
            return;
        }
        String usage = "/" + label + " create <days> [amount]";
        if (args.length < 2 || args.length > 3) {
            usage(sender, usage);
            return;
        }
        Integer days = parse(args[1], 1, MAX_DAYS);
        Integer count = args.length == 3 ? parse(args[2], 1, MAX_CODES) : Integer.valueOf(1);
        if (days == null || count == null) {
            usage(sender, usage + "  (days 1-" + MAX_DAYS + ", amount 1-" + MAX_CODES + ")");
            return;
        }
        plugin.service().create(sender, days, count);
    }

    private void end(CommandSender sender, String label, String[] args) {
        if (!allowed(sender, ADMIN)) {
            return;
        }
        if (args.length != 2) {
            usage(sender, "/" + label + " end <player>");
            return;
        }
        plugin.service().end(sender, args[1]);
    }

    private void help(CommandSender sender, String label) {
        sender.sendMessage(Component.text("AutoViP " + plugin.getPluginMeta().getVersion(), NamedTextColor.GOLD));
        line(sender, label, "use <code>", "Redeem a VIP code", "autovip.use");
        line(sender, label, "check <code>", "Check a code", "autovip.check");
        line(sender, label, "info [player]", "VIP status and days left", "autovip.info");
        line(sender, label, "create <days> [amount]", "Create codes", ADMIN);
        line(sender, label, "list", "List unused codes", ADMIN);
        line(sender, label, "end <player>", "End a VIP now", ADMIN);
        line(sender, label, "reload", "Reload config.yml", ADMIN);
    }

    private static void line(CommandSender sender, String label, String syntax, String description, String permission) {
        if (sender.hasPermission(permission)) {
            sender.sendMessage(Component.text("/" + label + " " + syntax, NamedTextColor.YELLOW)
                    .append(Component.text(" - " + description, NamedTextColor.GRAY)));
        }
    }

    private boolean allowed(CommandSender sender, String permission) {
        if (sender.hasPermission(permission)) {
            return true;
        }
        plugin.messages().send(sender, "no-permission");
        return false;
    }

    private void usage(CommandSender sender, String usage) {
        plugin.messages().send(sender, "usage", value("usage", usage));
    }

    private static Integer parse(String text, int min, int max) {
        try {
            int value = Integer.parseInt(text);
            return value >= min && value <= max ? value : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> options = new ArrayList<>();
        if (args.length == 1) {
            addIf(options, sender, "use", "autovip.use");
            addIf(options, sender, "check", "autovip.check");
            addIf(options, sender, "info", "autovip.info");
            for (String sub : List.of("create", "list", "end", "reload")) {
                addIf(options, sender, sub, ADMIN);
            }
        } else if (args.length == 2 && (args[0].equalsIgnoreCase("info") || args[0].equalsIgnoreCase("end"))) {
            Bukkit.getOnlinePlayers().forEach(player -> options.add(player.getName()));
        }
        String typed = args[args.length - 1].toLowerCase(Locale.ROOT);
        options.removeIf(option -> !option.toLowerCase(Locale.ROOT).startsWith(typed));
        return options;
    }

    private static void addIf(List<String> options, CommandSender sender, String option, String permission) {
        if (sender.hasPermission(permission)) {
            options.add(option);
        }
    }
}
