package db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

// ---------------------------------------------------------------------
// Database.java - small JDBC helper (Data Access infrastructure layer).
// Every SQL statement in the project goes through query()/execute()
// with "?" parameters, so user input is never added directly into the
// SQL text (this prevents SQL injection).
// A "Row" is a HashMap: column name -> value (as text).
// ---------------------------------------------------------------------
public class Database {

    private static Connection connection = null;

    // Opens the connection. Throws RuntimeException if it fails.
    public static void connect(String url, String user, String password) {
        disconnect();
        try {
            DriverManager.setLoginTimeout(5);
            connection = DriverManager.getConnection(url, user, password);
        } catch (SQLException e) {
            connection = null;
            throw new RuntimeException("Connection to SQL Server failed:\n" + e.getMessage());
        }
    }

    public static void disconnect() {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException e) {
                // nothing to do
            }
            connection = null;
        }
    }

    public static boolean isConnected() {
        return connection != null;
    }

    // SELECT (or INSERT ... OUTPUT) -> list of rows
    public static List<HashMap<String, String>> query(String sql, String... params) {
        checkConnected();
        List<HashMap<String, String>> rows = new ArrayList<HashMap<String, String>>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            setParams(ps, params);
            boolean hasResultSet = ps.execute();
            if (!hasResultSet) {
                return rows;
            }
            try (ResultSet rs = ps.getResultSet()) {
                ResultSetMetaData meta = rs.getMetaData();
                int columnCount = meta.getColumnCount();
                while (rs.next()) {
                    HashMap<String, String> row = new HashMap<String, String>();
                    for (int c = 1; c <= columnCount; c++) {
                        String value = rs.getString(c);
                        if (value == null) {
                            value = "";      // NULL becomes empty text
                        }
                        row.put(meta.getColumnLabel(c), value);
                    }
                    rows.add(row);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e.getMessage());
        }
        return rows;
    }

    // INSERT / UPDATE / DELETE -> number of affected rows
    public static int execute(String sql, String... params) {
        checkConnected();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            setParams(ps, params);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e.getMessage());
        }
    }

    // Object-typed helpers supporting byte[] (for salted hashes) and NULLs safely.
    public static List<HashMap<String, Object>> queryRaw(String sql, Object... params) {
        checkConnected();
        List<HashMap<String, Object>> rows = new ArrayList<HashMap<String, Object>>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            setObjectParams(ps, params);
            if (!ps.execute()) {
                return rows;
            }
            try (ResultSet rs = ps.getResultSet()) {
                ResultSetMetaData meta = rs.getMetaData();
                int columnCount = meta.getColumnCount();
                while (rs.next()) {
                    HashMap<String, Object> row = new HashMap<String, Object>();
                    for (int c = 1; c <= columnCount; c++) {
                        row.put(meta.getColumnLabel(c), rs.getObject(c));
                    }
                    rows.add(row);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e.getMessage());
        }
        return rows;
    }

    public static List<HashMap<String, String>> queryObj(String sql, Object... params) {
        checkConnected();
        List<HashMap<String, String>> rows = new ArrayList<HashMap<String, String>>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            setObjectParams(ps, params);
            if (!ps.execute()) {
                return rows;
            }
            try (ResultSet rs = ps.getResultSet()) {
                ResultSetMetaData meta = rs.getMetaData();
                int columnCount = meta.getColumnCount();
                while (rs.next()) {
                    HashMap<String, String> row = new HashMap<String, String>();
                    for (int c = 1; c <= columnCount; c++) {
                        String value = rs.getString(c);
                        if (value == null) {
                            value = "";
                        }
                        row.put(meta.getColumnLabel(c), value);
                    }
                    rows.add(row);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e.getMessage());
        }
        return rows;
    }

    public static int executeObj(String sql, Object... params) {
        checkConnected();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            setObjectParams(ps, params);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e.getMessage());
        }
    }

    // ---- transactions ----
    // Usage:  beginTransaction(); ... commit();   (call rollback() on error)
    public static void beginTransaction() {
        checkConnected();
        try {
            connection.setAutoCommit(false);
        } catch (SQLException e) {
            throw new RuntimeException(e.getMessage());
        }
    }

    public static void commit() {
        checkConnected();
        try {
            connection.commit();
            connection.setAutoCommit(true);
        } catch (SQLException e) {
            throw new RuntimeException("Commit failed:\n" + e.getMessage());
        }
    }

    public static void rollback() {
        if (connection == null) {
            return;
        }
        try {
            connection.rollback();
            connection.setAutoCommit(true);
        } catch (SQLException e) {
            // nothing to do
        }
    }

    // ---- small helpers ----
    private static void checkConnected() {
        if (connection == null) {
            throw new RuntimeException("Database is not connected.");
        }
    }

    private static void setParams(PreparedStatement ps, String[] params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            ps.setString(i + 1, params[i]);
        }
    }

    private static void setObjectParams(PreparedStatement ps, Object[] params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            Object v = params[i];
            if (v == null) {
                ps.setNull(i + 1, java.sql.Types.VARCHAR);
            } else if (v instanceof byte[]) {
                ps.setBytes(i + 1, (byte[]) v);
            } else if (v instanceof Integer) {
                ps.setInt(i + 1, ((Integer) v).intValue());
            } else if (v instanceof Double) {
                ps.setDouble(i + 1, ((Double) v).doubleValue());
            } else if (v instanceof Boolean) {
                ps.setBoolean(i + 1, ((Boolean) v).booleanValue());
            } else {
                ps.setString(i + 1, String.valueOf(v));
            }
        }
    }

    // ---- read values out of a Row ----
    public static String toStr(HashMap<String, String> row, String key) {
        String value = row.get(key);
        return value == null ? "" : value;
    }

    public static int toInt(HashMap<String, String> row, String key) {
        String value = row.get(key);
        if (value == null || value.isEmpty()) {
            return 0;
        }
        return Integer.parseInt(value);
    }

    public static double toDouble(HashMap<String, String> row, String key) {
        String value = row.get(key);
        if (value == null || value.isEmpty()) {
            return 0.0;
        }
        return Double.parseDouble(value);
    }
}
