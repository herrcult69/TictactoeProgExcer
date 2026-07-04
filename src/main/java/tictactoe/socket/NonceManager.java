package tictactoe.socket;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Tracks used nonces via an H2 in-memory database.
 *
 * Each nonce is stored with its deadline.  Once the deadline passes,
 * the row is eligible for cleanup.  This prevents replay attacks:
 * if the same nonce appears twice, the second request is rejected.
 */
public final class NonceManager implements AutoCloseable {

    private final Connection conn;

    public NonceManager() {
        try {
            // In-memory H2 — data is lost on shutdown (exactly what we want for nonces)
            conn = DriverManager.getConnection("jdbc:h2:mem:nonces;DB_CLOSE_DELAY=-1");
            try (Statement stmt = conn.createStatement()) {
                stmt.execute(
                    "CREATE TABLE IF NOT EXISTS used_nonces (" +
                    "  nonce VARCHAR(64) PRIMARY KEY," +
                    "  deadline BIGINT NOT NULL" +
                    ")"
                );
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to initialise H2 nonce database", e);
        }
    }

    /**
     * Returns true if the nonce is already in the database (i.e. a replay).
     */
    public boolean isUsed(String nonce) throws SQLException {
        String sql = "SELECT 1 FROM used_nonces WHERE nonce = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nonce);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Store a nonce with its deadline (epoch millis).
     */
    public void store(String nonce, long deadline) throws SQLException {
        String sql = "INSERT INTO used_nonces (nonce, deadline) VALUES (?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nonce);
            ps.setLong(2, deadline);
            ps.executeUpdate();
        }
    }

    /**
     * Remove all nonces whose deadline has passed.
     * Call this before each verification to keep the table lean.
     */
    public void cleanExpired() throws SQLException {
        String sql = "DELETE FROM used_nonces WHERE deadline < ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, System.currentTimeMillis());
            ps.executeUpdate();
        }
    }

    @Override
    public void close() {
        try {
            if (conn != null && !conn.isClosed()) {
                conn.close();
            }
        } catch (SQLException ignored) {
            // closing
        }
    }
}