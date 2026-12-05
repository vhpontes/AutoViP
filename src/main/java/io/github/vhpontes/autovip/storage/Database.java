package io.github.vhpontes.autovip.storage;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Holds the JDBC connection and creates the tables.
 *
 * <p>Not thread-safe: the plugin uses it from a single database thread.
 */
public final class Database implements AutoCloseable {

    static final String CREATE_CODES = """
            CREATE TABLE IF NOT EXISTS autovip_codes (
                code VARCHAR(32) NOT NULL PRIMARY KEY,
                days INT NOT NULL,
                created_at BIGINT NOT NULL,
                created_by VARCHAR(36),
                redeemed_by VARCHAR(36),
                redeemed_name VARCHAR(16),
                redeemed_at BIGINT
            )""";

    static final String CREATE_VIPS = """
            CREATE TABLE IF NOT EXISTS autovip_vips (
                uuid VARCHAR(36) NOT NULL PRIMARY KEY,
                name VARCHAR(16) NOT NULL,
                expires_at BIGINT NOT NULL,
                active INT NOT NULL
            )""";

    private final String url;
    private final String user;
    private final String password;
    private Connection connection;

    private Database(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    public static Database sqlite(File file) {
        return new Database("jdbc:sqlite:" + file.getAbsolutePath(), null, null);
    }

    public static Database mysql(String host, int port, String database,
                                 String user, String password, String parameters) {
        String url = "jdbc:mysql://" + host + ":" + port + "/" + database
                + (parameters == null ? "" : parameters);
        return new Database(url, user, password);
    }

    /** Uses a JDBC URL directly, for example {@code jdbc:sqlite::memory:} in tests. */
    public static Database of(String url) {
        return new Database(url, null, null);
    }

    /** Returns the open connection, reconnecting if it was closed or dropped. */
    public Connection connection() throws SQLException {
        if (connection == null || connection.isClosed() || !connection.isValid(2)) {
            loadDriver();
            connection = user == null
                    ? DriverManager.getConnection(url)
                    : DriverManager.getConnection(url, user, password);
        }
        return connection;
    }

    /** Paper ships the SQLite and MySQL drivers; loading the class registers it. */
    private void loadDriver() {
        String[] candidates = url.startsWith("jdbc:mysql:")
                ? new String[] {"com.mysql.cj.jdbc.Driver", "com.mysql.jdbc.Driver"}
                : new String[] {"org.sqlite.JDBC"};
        for (String driver : candidates) {
            try {
                Class.forName(driver);
                return;
            } catch (ClassNotFoundException ignored) {
                // try the next name; DriverManager reports a missing driver
            }
        }
    }

    public void createTables() throws SQLException {
        try (Statement statement = connection().createStatement()) {
            statement.executeUpdate(CREATE_CODES);
            statement.executeUpdate(CREATE_VIPS);
        }
    }

    @Override
    public void close() {
        if (connection == null) {
            return;
        }
        try {
            connection.close();
        } catch (SQLException ignored) {
            // closing on shutdown; nothing else to do
        }
        connection = null;
    }
}
