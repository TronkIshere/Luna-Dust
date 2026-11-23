import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class Worker {
    public static void main(String[] args) throws SQLException {
        apply(args[0], args[1], args[2], Integer.parseInt(args[3]), args[4]);
    }

    static void apply(String url, String user, String secret, int key, String fault)
            throws SQLException {
        try (Connection db = DriverManager.getConnection(url, user, secret)) {
            db.setAutoCommit(false);
            try (var claim = db.prepareStatement(
                    "insert into commands values (?) on conflict do nothing")) {
                claim.setInt(1, key);
                if (claim.executeUpdate() == 1) {
                    insert(db, "insert into effects values (?, 1)", key);
                    if (fault.equals("mid")) {
                        Runtime.getRuntime().halt(21);
                    }
                    insert(db, "insert into receipts values (?)", key);
                }
            }
            db.commit();
            if (fault.equals("after")) {
                Runtime.getRuntime().halt(22);
            }
        }
    }

    private static void insert(Connection db, String sql, int key) throws SQLException {
        try (var statement = db.prepareStatement(sql)) {
            statement.setInt(1, key);
            statement.executeUpdate();
        }
    }
}
