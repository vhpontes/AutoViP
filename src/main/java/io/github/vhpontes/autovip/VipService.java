package io.github.vhpontes.autovip;

import static io.github.vhpontes.autovip.Messages.value;

import java.sql.SQLException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.logging.Level;

import io.github.vhpontes.autovip.storage.Database;
import io.github.vhpontes.autovip.storage.RedeemOutcome;
import io.github.vhpontes.autovip.storage.VipCode;
import io.github.vhpontes.autovip.storage.VipRecord;
import io.github.vhpontes.autovip.storage.VipRepository;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * What the commands do. Database work runs on one background thread, so the
 * server never waits for the database; results come back to the server thread.
 */
final class VipService {

    private static final int LIST_LIMIT = 20;

    private final AutoVipPlugin plugin;
    private final Database database;
    private final VipRepository repository;
    private final Rewards rewards;
    private final CodeGenerator generator = new CodeGenerator();
    private final ExecutorService executor = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "AutoViP-Database");
        thread.setDaemon(true);
        return thread;
    });

    VipService(AutoVipPlugin plugin, Database database) {
        this.plugin = plugin;
        this.database = database;
        this.repository = new VipRepository(database);
        this.rewards = new Rewards(plugin.getLogger());
    }

    CompletableFuture<Void> start() {
        return async(() -> {
            database.createTables();
            return null;
        });
    }

    void shutdown() {
        executor.submit(database::close);
        executor.shutdown();
        try {
            if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                plugin.getLogger().warning("Database tasks did not finish in 5 seconds.");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    void redeem(Player player, String typedCode) {
        String code = CodeGenerator.normalize(typedCode);
        UUID playerId = player.getUniqueId();
        String playerName = player.getName();
        long now = System.currentTimeMillis();
        run(() -> repository.redeem(code, playerId, playerName, now), player, outcome -> {
            Messages messages = plugin.messages();
            switch (outcome.status()) {
                case INVALID -> messages.send(player, "invalid-code", value("code", code));
                case USED -> messages.send(player, "code-used", value("code", code),
                        value("player", outcome.usedBy() == null ? "?" : outcome.usedBy()));
                case REDEEMED, EXTENDED -> {
                    if (player.isOnline()) {
                        rewards.onRedeem(player, plugin.settings());
                    }
                    messages.send(player, outcome.status() == RedeemOutcome.Status.EXTENDED ? "extended" : "redeemed",
                            value("days", outcome.days()), value("date", formatDate(outcome.expiresAt())));
                }
            }
        });
    }

    void check(CommandSender sender, String typedCode) {
        String code = CodeGenerator.normalize(typedCode);
        run(() -> repository.findCode(code), sender, found -> {
            Messages messages = plugin.messages();
            if (found.isEmpty()) {
                messages.send(sender, "invalid-code", value("code", code));
            } else if (found.get().redeemed()) {
                messages.send(sender, "code-used", value("code", code), value("player", found.get().redeemedName()));
            } else {
                messages.send(sender, "code-free", value("code", code), value("days", found.get().days()));
            }
        });
    }

    /** Shows the VIP status of the sender, or of {@code playerName} when given. */
    void info(CommandSender sender, String playerName) {
        long now = System.currentTimeMillis();
        if (playerName == null) {
            Player player = (Player) sender;
            UUID playerId = player.getUniqueId();
            run(() -> repository.findVip(playerId), sender,
                    vip -> showInfo(sender, player.getName(), vip, now));
        } else {
            run(() -> repository.findVipByName(playerName), sender,
                    vip -> showInfo(sender, vip.map(VipRecord::name).orElse(playerName), vip, now));
        }
    }

    private void showInfo(CommandSender sender, String name, Optional<VipRecord> vip, long now) {
        if (vip.isPresent() && vip.get().daysLeft(now) > 0) {
            plugin.messages().send(sender, "info-active", value("player", name),
                    value("date", formatDate(vip.get().expiresAt())), value("days", vip.get().daysLeft(now)));
        } else {
            plugin.messages().send(sender, "info-none", value("player", name));
        }
    }

    void create(CommandSender sender, int days, int count) {
        Set<String> codes = generator.next(count);
        String createdBy = sender instanceof Player player ? player.getUniqueId().toString() : "console";
        long now = System.currentTimeMillis();
        run(() -> {
            repository.createCodes(codes, days, now, createdBy);
            return codes;
        }, sender, created -> {
            plugin.messages().send(sender, "codes-created", value("count", created.size()), value("days", days));
            created.forEach(code -> sender.sendMessage(copyable(code)));
        });
    }

    void list(CommandSender sender) {
        run(() -> new UnusedCodes(repository.countUnused(), repository.unusedCodes(LIST_LIMIT)), sender, result -> {
            if (result.total() == 0) {
                plugin.messages().send(sender, "codes-none");
                return;
            }
            plugin.messages().send(sender, "codes-header", value("count", result.total()));
            for (VipCode code : result.codes()) {
                sender.sendMessage(copyable(code.code())
                        .append(Component.text(" (" + code.days() + "d)", NamedTextColor.GRAY)));
            }
        });
    }

    void end(CommandSender sender, String playerName) {
        long now = System.currentTimeMillis();
        run(() -> {
            Optional<VipRecord> vip = repository.findVipByName(playerName);
            if (vip.isPresent() && repository.end(vip.get().uuid(), now)) {
                return vip;
            }
            return Optional.<VipRecord>empty();
        }, sender, ended -> {
            if (ended.isEmpty()) {
                plugin.messages().send(sender, "info-none", value("player", playerName));
                return;
            }
            expire(ended.get());
            plugin.messages().send(sender, "ended", value("player", ended.get().name()));
        });
    }

    /** Ends every VIP whose date has passed. Called by a repeating task. */
    void checkExpired() {
        long now = System.currentTimeMillis();
        run(() -> {
            List<VipRecord> ended = new ArrayList<>();
            for (VipRecord vip : repository.expired(now)) {
                if (repository.end(vip.uuid(), vip.expiresAt())) {
                    ended.add(vip);
                }
            }
            return ended;
        }, null, ended -> ended.forEach(this::expire));
    }

    /** Reminds a player who joins that the VIP is about to end. */
    void remindOnJoin(Player player) {
        int warnDays = plugin.settings().warnDays();
        if (warnDays == 0) {
            return;
        }
        UUID playerId = player.getUniqueId();
        long now = System.currentTimeMillis();
        run(() -> repository.findVip(playerId), null, vip -> {
            if (vip.isEmpty() || !player.isOnline()) {
                return;
            }
            long daysLeft = vip.get().daysLeft(now);
            if (daysLeft > 0 && daysLeft <= warnDays) {
                plugin.messages().send(player, "ending-soon", value("days", daysLeft),
                        value("date", formatDate(vip.get().expiresAt())));
            }
        });
    }

    private void expire(VipRecord vip) {
        rewards.onExpire(vip.name(), vip.uuid(), plugin.settings());
        Player online = Bukkit.getPlayer(vip.uuid());
        if (online != null) {
            plugin.messages().send(online, "expired");
        }
    }

    private String formatDate(long epochMillis) {
        return DateTimeFormatter.ofPattern(plugin.settings().dateFormat())
                .withZone(ZoneId.systemDefault())
                .format(Instant.ofEpochMilli(epochMillis));
    }

    private static Component copyable(String code) {
        return Component.text(code, NamedTextColor.YELLOW)
                .clickEvent(ClickEvent.copyToClipboard(code))
                .hoverEvent(HoverEvent.showText(Component.text("Click to copy")));
    }

    /**
     * Runs {@code call} on the database thread and hands the result to
     * {@code then} on the server thread. On error, logs it and tells {@code sender}.
     */
    private <T> void run(SqlCall<T> call, CommandSender sender, Consumer<T> then) {
        async(call).whenComplete((result, error) -> onServerThread(() -> {
            if (error != null) {
                Throwable cause = error instanceof CompletionException && error.getCause() != null
                        ? error.getCause() : error;
                plugin.getLogger().log(Level.SEVERE, "Database error", cause);
                if (sender != null) {
                    plugin.messages().send(sender, "error");
                }
                return;
            }
            then.accept(result);
        }));
    }

    private <T> CompletableFuture<T> async(SqlCall<T> call) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return call.run();
            } catch (SQLException e) {
                throw new CompletionException(e);
            }
        }, executor);
    }

    private void onServerThread(Runnable task) {
        if (plugin.isEnabled()) {
            Bukkit.getScheduler().runTask(plugin, task);
        }
    }

    @FunctionalInterface
    private interface SqlCall<T> {
        T run() throws SQLException;
    }

    private record UnusedCodes(int total, List<VipCode> codes) {
    }
}
