package util;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;

import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;

/**
 * 日報の親子明細・構成部品グループを同一トランザクションで保存する。
 * 途中失敗時は全件を戻し、既存DAOのfinallyによるcloseでは保存中の接続を閉じない。
 * 接続はリクエストを処理するスレッド内だけで共有し、終了時に必ずThreadLocalを解除する。
 */
public final class DatabaseTransaction implements AutoCloseable {
    private static final ThreadLocal<DatabaseTransaction> CURRENT = new ThreadLocal<>();
    private final Connection connection;
    private final Connection borrowed;
    private final boolean originalAutoCommit;
    private boolean committed;

    private DatabaseTransaction(Connection connection) throws SQLException {
        this.connection = connection;
        this.originalAutoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);
        // DAOは従来どおりリソースを解放する。実接続の解放はこのクラスのcloseが担当する。
        this.borrowed = (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(),
                new Class<?>[] { Connection.class }, (proxy, method, args) -> {
                    if (method.getName().equals("close")) return null;
                    try {
                        return method.invoke(connection, args);
                    } catch (InvocationTargetException e) {
                        throw e.getCause();
                    }
                });
    }

    /** 入力検証完了後、最初のINSERT/UPDATE/DELETEの直前に開始する。 */
    public static DatabaseTransaction begin() throws NamingException, SQLException {
        if (CURRENT.get() != null) throw new IllegalStateException("トランザクションの入れ子はできません。");
        DataSource source = (DataSource) new InitialContext().lookup("java:comp/env/jdbc/jsp");
        Connection connection = source.getConnection();
        try {
            DatabaseTransaction transaction = new DatabaseTransaction(connection);
            CURRENT.set(transaction);
            return transaction;
        } catch (SQLException | RuntimeException e) {
            try { connection.close(); } catch (SQLException closeError) { e.addSuppressed(closeError); }
            throw e;
        }
    }

    /** 保存中は同じjdbc/jsp接続を返し、通常の検索時は呼び出しごとに接続を取得する。 */
    public static Connection open(DataSource source) throws SQLException {
        DatabaseTransaction current = CURRENT.get();
        return current == null ? source.getConnection() : current.borrowed;
    }

    /** 期待した1件の保存に失敗した場合、成功扱いで次の明細へ進ませない。 */
    public static void requireSaved(boolean saved) {
        if (!saved) throw new IllegalStateException("保存対象が更新・削除されたか、DB保存に失敗しました。");
    }

    /** すべての明細を保存できた時点だけで確定する。 */
    public void commit() throws SQLException {
        connection.commit();
        committed = true;
    }

    /** 未確定ならロールバックする。プールへ返す前に接続状態を戻す。 */
    @Override
    public void close() throws SQLException {
        CURRENT.remove();
        try {
            if (!committed) connection.rollback();
            // rollback自体が失敗した場合は自動コミットへ戻さず、実接続を閉じて未確定値を残さない。
            connection.setAutoCommit(originalAutoCommit);
        } finally {
            connection.close();
        }
    }
}
