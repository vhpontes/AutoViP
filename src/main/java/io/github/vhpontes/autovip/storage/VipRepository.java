package io.github.vhpontes.autovip.storage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * All database access of the plugin. Every value that comes from a player
 * goes in as a statement parameter.
 *
 * <p>Plain JDBC, independent of the server API, so it can be tested on its own.
 */
public final class VipRepository {

    private static final String CODE_COLUMNS =
            "code, days, created_at, redeemed_by, redeemed_name, redeemed_at";
    private static final String VIP_COLUMNS = "uuid, name, expires_at, active";

    private final Database database;

    public VipRepository(Database database) {
        this.database = database;
    }

    public void createCodes(Collection<String> codes, int days, long now, String createdBy)
            throws SQLException {
        String sql = "INSERT INTO autovip_codes (code, days, created_at, created_by) VALUES (?, ?, ?, ?)";
        try (PreparedStatement insert = database.connection().prepareStatement(sql)) {
            for (String code : codes) {
                insert.setString(1, code);
                insert.setInt(2, days);
                insert.setLong(3, now);
                insert.setString(4, createdBy);
                insert.addBatch();
            }
            insert.executeBatch();
        }
    }

    public Optional<VipCode> findCode(String code) throws SQLException {
        String sql = "SELECT " + CODE_COLUMNS + " FROM autovip_codes WHERE code = ?";
        try (PreparedStatement select = database.connection().prepareStatement(sql)) {
            select.setString(1, code);
            try (ResultSet rs = select.executeQuery()) {
                return rs.next() ? Optional.of(readCode(rs)) : Optional.empty();
            }
        }
    }

    public List<VipCode> unusedCodes(int limit) throws SQLException {
        String sql = "SELECT " + CODE_COLUMNS + " FROM autovip_codes"
                + " WHERE redeemed_by IS NULL ORDER BY created_at, code LIMIT ?";
        try (PreparedStatement select = database.connection().prepareStatement(sql)) {
            select.setInt(1, limit);
            try (ResultSet rs = select.executeQuery()) {
                List<VipCode> codes = new ArrayList<>();
                while (rs.next()) {
                    codes.add(readCode(rs));
                }
                return codes;
            }
        }
    }

    public int countUnused() throws SQLException {
        String sql = "SELECT COUNT(*) FROM autovip_codes WHERE redeemed_by IS NULL";
        try (PreparedStatement select = database.connection().prepareStatement(sql);
             ResultSet rs = select.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    /**
     * Claims the code and grants or extends the player's VIP, in one transaction.
     * The claim is a single {@code UPDATE ... WHERE redeemed_by IS NULL}, so a code
     * can never be redeemed twice.
     */
    public RedeemOutcome redeem(String code, UUID player, String playerName, long now)
            throws SQLException {
        Connection connection = database.connection();
        boolean autoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);
        try {
            Optional<VipCode> found = findCode(code);
            if (found.isEmpty()) {
                connection.rollback();
                return RedeemOutcome.invalid();
            }
            VipCode vipCode = found.get();
            if (vipCode.redeemed()) {
                connection.rollback();
                return RedeemOutcome.used(vipCode.redeemedName());
            }

            String claimSql = "UPDATE autovip_codes SET redeemed_by = ?, redeemed_name = ?, redeemed_at = ?"
                    + " WHERE code = ? AND redeemed_by IS NULL";
            try (PreparedStatement claim = connection.prepareStatement(claimSql)) {
                claim.setString(1, player.toString());
                claim.setString(2, playerName);
                claim.setLong(3, now);
                claim.setString(4, code);
                if (claim.executeUpdate() != 1) {
                    connection.rollback();
                    return RedeemOutcome.used(null);
                }
            }

            Optional<VipRecord> current = findVip(player);
            boolean extended = current.isPresent()
                    && current.get().active()
                    && current.get().expiresAt() > now;
            long start = extended ? current.get().expiresAt() : now;
            long expiresAt = start + vipCode.days() * VipRecord.DAY_MILLIS;

            String saveSql = current.isPresent()
                    ? "UPDATE autovip_vips SET name = ?, expires_at = ?, active = 1 WHERE uuid = ?"
                    : "INSERT INTO autovip_vips (name, expires_at, active, uuid) VALUES (?, ?, 1, ?)";
            try (PreparedStatement save = connection.prepareStatement(saveSql)) {
                save.setString(1, playerName);
                save.setLong(2, expiresAt);
                save.setString(3, player.toString());
                save.executeUpdate();
            }

            connection.commit();
            return RedeemOutcome.granted(extended, vipCode.days(), expiresAt);
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(autoCommit);
        }
    }

    public Optional<VipRecord> findVip(UUID player) throws SQLException {
        String sql = "SELECT " + VIP_COLUMNS + " FROM autovip_vips WHERE uuid = ?";
        try (PreparedStatement select = database.connection().prepareStatement(sql)) {
            select.setString(1, player.toString());
            try (ResultSet rs = select.executeQuery()) {
                return rs.next() ? Optional.of(readVip(rs)) : Optional.empty();
            }
        }
    }

    /** Finds a VIP by player name, ignoring case; an active one wins over old records. */
    public Optional<VipRecord> findVipByName(String name) throws SQLException {
        String sql = "SELECT " + VIP_COLUMNS + " FROM autovip_vips WHERE LOWER(name) = LOWER(?)"
                + " ORDER BY active DESC, expires_at DESC LIMIT 1";
        try (PreparedStatement select = database.connection().prepareStatement(sql)) {
            select.setString(1, name);
            try (ResultSet rs = select.executeQuery()) {
                return rs.next() ? Optional.of(readVip(rs)) : Optional.empty();
            }
        }
    }

    /** Active VIPs whose end date has passed. */
    public List<VipRecord> expired(long now) throws SQLException {
        String sql = "SELECT " + VIP_COLUMNS + " FROM autovip_vips WHERE active = 1 AND expires_at <= ?";
        try (PreparedStatement select = database.connection().prepareStatement(sql)) {
            select.setLong(1, now);
            try (ResultSet rs = select.executeQuery()) {
                List<VipRecord> vips = new ArrayList<>();
                while (rs.next()) {
                    vips.add(readVip(rs));
                }
                return vips;
            }
        }
    }

    /**
     * Marks the VIP as ended.
     *
     * @return true if it was active and is now ended, false if it was already inactive.
     */
    public boolean end(UUID player, long endedAt) throws SQLException {
        String sql = "UPDATE autovip_vips SET active = 0, expires_at = ? WHERE uuid = ? AND active = 1";
        try (PreparedStatement update = database.connection().prepareStatement(sql)) {
            update.setLong(1, endedAt);
            update.setString(2, player.toString());
            return update.executeUpdate() == 1;
        }
    }

    private static VipCode readCode(ResultSet rs) throws SQLException {
        long redeemedAt = rs.getLong("redeemed_at");
        Long redeemedAtValue = rs.wasNull() ? null : redeemedAt;
        return new VipCode(
                rs.getString("code"),
                rs.getInt("days"),
                rs.getLong("created_at"),
                rs.getString("redeemed_by"),
                rs.getString("redeemed_name"),
                redeemedAtValue);
    }

    private static VipRecord readVip(ResultSet rs) throws SQLException {
        return new VipRecord(
                UUID.fromString(rs.getString("uuid")),
                rs.getString("name"),
                rs.getLong("expires_at"),
                rs.getInt("active") == 1);
    }
}
