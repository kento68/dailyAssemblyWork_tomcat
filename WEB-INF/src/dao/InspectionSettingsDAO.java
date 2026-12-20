package dao;

import java.sql.Connection;
import java.sql.SQLException;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;

/** 初物・終物確認の必須設定をassembly_settingsへ永続化する。設定のない環境は必須とする。 */
public class InspectionSettingsDAO {
    private static final String KEY = "final_inspection_required";

    /** リクエスト処理時だけ接続を取得する。起動時のDB接続・スキーマ変更は行わない。 */
    private Connection open() throws NamingException, SQLException {
        DataSource source = (DataSource) new InitialContext().lookup("java:comp/env/jdbc/jsp");
        return util.DatabaseTransaction.open(source);
    }

    /** 設定行がなければ必須。想定外の保存値やDBエラーを任意として扱わない。 */
    public boolean isRequired() {
        try (Connection db = open();
                var statement = db.prepareStatement("SELECT setting_value FROM assembly_settings WHERE setting_key=?")) {
            statement.setString(1, KEY);
            try (var result = statement.executeQuery()) {
                if (!result.next()) return true;
                String value = result.getString(1);
                if ("required".equals(value)) return true;
                if ("optional".equals(value)) return false;
                throw new IllegalStateException("初物・終物確認の設定値が不正です。");
            }
        } catch (SQLException | NamingException e) {
            throw new IllegalStateException("初物・終物確認の設定を取得できませんでした。", e);
        }
    }

    /** 管理者Servletで権限・入力を確認した後、対象設定1件のみ登録または更新する。 */
    public void saveRequired(boolean required) {
        try (Connection db = open(); var statement = db.prepareStatement(
                "INSERT INTO assembly_settings(setting_key,setting_value) VALUES (?,?) "
                + "ON DUPLICATE KEY UPDATE setting_value=?")) {
            String value = required ? "required" : "optional";
            statement.setString(1, KEY);
            statement.setString(2, value);
            statement.setString(3, value);
            statement.executeUpdate();
        } catch (SQLException | NamingException e) {
            throw new IllegalStateException("初物・終物確認の設定を保存できませんでした。", e);
        }
    }
}
