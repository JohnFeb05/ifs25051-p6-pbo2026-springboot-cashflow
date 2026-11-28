package org.delcom.ifs25051springbootcashflow.support;

import javax.sql.DataSource;
import java.io.PrintWriter;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * DataSource sederhana untuk tes: H2 in-memory (mode PostgreSQL) dan DataSource yang selalu gagal.
 */
public final class TestDataSources {

    private TestDataSources() {
    }

    /** Database H2 in-memory baru dan terisolasi untuk setiap pemanggilan. */
    public static DataSource h2() {
        String url = "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1";
        return new SimpleDataSource(url, true);
    }

    /** DataSource yang selalu melempar SQLException (untuk menguji jalur error repository). */
    public static DataSource broken() {
        return new SimpleDataSource("jdbc:h2:mem:tidak-dipakai", false);
    }

    /** Membungkus DataSource sehingga getGeneratedKeys() selalu mengembalikan hasil kosong. */
    public static DataSource noGeneratedKeys(DataSource base) {
        return wrap(base, true, false);
    }

    /** Membungkus DataSource sehingga Connection.close() selalu melempar SQLException. */
    public static DataSource failingClose(DataSource base) {
        return wrap(base, false, true);
    }

    private static DataSource wrap(DataSource base, boolean emptyKeys, boolean failClose) {
        return (DataSource) Proxy.newProxyInstance(
                TestDataSources.class.getClassLoader(),
                new Class<?>[]{DataSource.class},
                (proxy, method, args) -> {
                    Object result = call(base, method, args);
                    if (result instanceof Connection connection && method.getName().equals("getConnection")) {
                        return wrapConnection(connection, emptyKeys, failClose);
                    }
                    return result;
                });
    }

    private static Connection wrapConnection(Connection connection, boolean emptyKeys, boolean failClose) {
        return (Connection) Proxy.newProxyInstance(
                TestDataSources.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, args) -> {
                    Object result = call(connection, method, args);
                    if (failClose && method.getName().equals("close")) {
                        throw new SQLException("gagal menutup koneksi");
                    }
                    if (emptyKeys && result instanceof PreparedStatement statement
                            && method.getName().equals("prepareStatement")) {
                        return wrapStatement(statement, connection);
                    }
                    return result;
                });
    }

    private static PreparedStatement wrapStatement(PreparedStatement statement, Connection connection) {
        return (PreparedStatement) Proxy.newProxyInstance(
                TestDataSources.class.getClassLoader(),
                new Class<?>[]{PreparedStatement.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("getGeneratedKeys")) {
                        return connection.createStatement().executeQuery("SELECT 1 WHERE 1 = 0");
                    }
                    return call(statement, method, args);
                });
    }

    private static Object call(Object target, Method method, Object[] args) throws Throwable {
        try {
            return method.invoke(target, args);
        } catch (InvocationTargetException ex) {
            throw ex.getCause();
        }
    }

    private static final class SimpleDataSource implements DataSource {
        private final String url;
        private final boolean working;

        private SimpleDataSource(String url, boolean working) {
            this.url = url;
            this.working = working;
        }

        @Override
        public Connection getConnection() throws SQLException {
            if (!working) {
                throw new SQLException("koneksi sengaja gagal");
            }
            return DriverManager.getConnection(url, "sa", "");
        }

        @Override
        public Connection getConnection(String username, String password) throws SQLException {
            return getConnection();
        }

        @Override
        public PrintWriter getLogWriter() {
            return null;
        }

        @Override
        public void setLogWriter(PrintWriter out) {
        }

        @Override
        public void setLoginTimeout(int seconds) {
        }

        @Override
        public int getLoginTimeout() {
            return 0;
        }

        @Override
        public Logger getParentLogger() throws SQLFeatureNotSupportedException {
            throw new SQLFeatureNotSupportedException();
        }

        @Override
        public <T> T unwrap(Class<T> iface) throws SQLException {
            throw new SQLException("tidak didukung");
        }

        @Override
        public boolean isWrapperFor(Class<?> iface) {
            return false;
        }
    }
}
