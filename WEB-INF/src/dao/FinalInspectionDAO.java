package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;

import model.FinalInspectionInfo;

/*
 * 初物・終物確認情報のDAO。
 * 製品外観・組立仕様・梱包仕様の確認結果、作業者、確認者をDBへ登録/取得/削除する。
 */
public class FinalInspectionDAO {
    // DAO内の接続・結果セットを共有するため公開操作を同期し、並行アクセスによる取り違えを防ぐ。

    private Connection db;
    private PreparedStatement ps;
    private ResultSet rs;

    /*
     * ==================================================
     * DB接続
     * ==================================================
     */
    /* JNDIのDataSourceからDB接続を取得する。 */
    private void getConnection() throws NamingException, SQLException {
        Context context = new InitialContext();
        DataSource ds = (DataSource) context.lookup("java:comp/env/jdbc/jsp");
        this.db = util.DatabaseTransaction.open(ds);
    }

    /*
     * ==================================================
     * DB切断
     * ==================================================
     */
    /* ResultSet、PreparedStatement、Connectionを必ず閉じる共通処理。 */
    private void disconnect() {
        // 例外時もResultSet・Statement・Connectionをそれぞれ解放する。保存中の実接続はTransactionが管理する。
        for (AutoCloseable resource : new AutoCloseable[] { rs, ps, db }) {
            if (resource == null) continue;
            try { resource.close(); } catch (Exception e) { e.printStackTrace(); }
        }
        rs = null;
        ps = null;
        db = null;
    }

    /*
     * ==================================================
     * 共通：ResultSet → FinalInspectionInfo 変換
     * ==================================================
     */
    /* SELECT結果をFinalInspectionInfoへ詰め替える。列対応を1か所に集約する。 */
    private FinalInspectionInfo mapResultSetToFinalInspectionInfo(ResultSet rs) throws SQLException {

        return new FinalInspectionInfo(
                rs.getInt("id"),
                rs.getInt("baseworkinfo_id"),

                rs.getString("productappearance_initial_check"),
                rs.getString("productappearance_initial_worker"),
                rs.getString("productappearance_initial_checker"),
                rs.getString("productappearance_final_check"),
                rs.getString("productappearance_final_worker"),
                rs.getString("productappearance_final_checker"),

                rs.getString("assemblyspecification_initial_check"),
                rs.getString("assemblyspecification_initial_worker"),
                rs.getString("assemblyspecification_initial_checker"),
                rs.getString("assemblyspecification_final_check"),
                rs.getString("assemblyspecification_final_worker"),
                rs.getString("assemblyspecification_final_checker"),

                rs.getString("packingspecification_initial_check"),
                rs.getString("packingspecification_initial_worker"),
                rs.getString("packingspecification_initial_checker"),
                rs.getString("packingspecification_final_check"),
                rs.getString("packingspecification_final_worker"),
                rs.getString("packingspecification_final_checker")
        );
    }

    /*
     * ==================================================
     * 一覧取得
     * baseworkinfo_id に紐づく初物・終物確認情報を取得
     * ==================================================
     */
    /* 指定した組立日報IDに紐づく初物・終物確認情報を取得する。 */
    public synchronized List<FinalInspectionInfo> findAll(int baseworkinfoId) {

        List<FinalInspectionInfo> finalinspectioninfolist = new ArrayList<>();

        try {
            this.getConnection();

            ps = db.prepareStatement(
                    "SELECT * FROM finalinspectioninfo " +
                    "WHERE baseworkinfo_id = ? " +
                    "ORDER BY id ASC"
            );

            ps.setInt(1, baseworkinfoId);
            rs = ps.executeQuery();

            while (rs.next()) {
                FinalInspectionInfo finalinspectioninfo = mapResultSetToFinalInspectionInfo(rs);
                finalinspectioninfolist.add(finalinspectioninfo);
            }

        } catch (SQLException e) {
            // 取得失敗を0件、保存失敗を成功と扱わず、上位のエラー処理・ロールバックへ渡す。
            throw new IllegalStateException("DB処理に失敗しました。", e);
        } catch (NamingException e) {
            // 取得失敗を0件、保存失敗を成功と扱わず、上位のエラー処理・ロールバックへ渡す。
            throw new IllegalStateException("DB処理に失敗しました。", e);
        } finally {
            this.disconnect();
        }

        return finalinspectioninfolist;
    }

    /*
     * ==================================================
     * 1件取得
     * id 指定で初物・終物確認情報を取得
     * ==================================================
     */
    /* 明細IDを指定して初物・終物確認情報を1件取得する。 */
    public synchronized FinalInspectionInfo findOne(int id) {

        FinalInspectionInfo finalinspectioninfo = null;

        try {
            this.getConnection();

            ps = db.prepareStatement(
                    "SELECT * FROM finalinspectioninfo WHERE id = ?"
            );

            ps.setInt(1, id);
            rs = ps.executeQuery();

            if (rs.next()) {
                finalinspectioninfo = mapResultSetToFinalInspectionInfo(rs);
            }

        } catch (SQLException e) {
            // 取得失敗を0件、保存失敗を成功と扱わず、上位のエラー処理・ロールバックへ渡す。
            throw new IllegalStateException("DB処理に失敗しました。", e);
        } catch (NamingException e) {
            // 取得失敗を0件、保存失敗を成功と扱わず、上位のエラー処理・ロールバックへ渡す。
            throw new IllegalStateException("DB処理に失敗しました。", e);
        } finally {
            this.disconnect();
        }

        return finalinspectioninfo;
    }

    /*
     * ==================================================
     * 新規登録
     * 初物・終物確認情報を登録
     * ==================================================
     */
    /* 初物・終物確認の各項目を1レコードにまとめて登録する。 */
    public synchronized boolean insertOne(FinalInspectionInfo finalinspectioninfo) {

        try {
            this.getConnection();

            ps = db.prepareStatement(
                    "INSERT INTO finalinspectioninfo (" +
                    "baseworkinfo_id, " +

                    "productappearance_initial_check, " +
                    "productappearance_initial_worker, " +
                    "productappearance_initial_checker, " +
                    "productappearance_final_check, " +
                    "productappearance_final_worker, " +
                    "productappearance_final_checker, " +

                    "assemblyspecification_initial_check, " +
                    "assemblyspecification_initial_worker, " +
                    "assemblyspecification_initial_checker, " +
                    "assemblyspecification_final_check, " +
                    "assemblyspecification_final_worker, " +
                    "assemblyspecification_final_checker, " +

                    "packingspecification_initial_check, " +
                    "packingspecification_initial_worker, " +
                    "packingspecification_initial_checker, " +
                    "packingspecification_final_check, " +
                    "packingspecification_final_worker, " +
                    "packingspecification_final_checker" +
                    ") VALUES (" +
                    "?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?" +
                    ")"
            );

            /* SQLの列順とsetter順を合わせるため、indexを進めながら値を設定する。 */
            int index = 1;

            ps.setInt(index++, finalinspectioninfo.getBaseworkinfoId());

            ps.setString(index++, finalinspectioninfo.getProductappearanceInitialCheck());
            ps.setString(index++, finalinspectioninfo.getProductappearanceInitialWorker());
            ps.setString(index++, finalinspectioninfo.getProductappearanceInitialChecker());
            ps.setString(index++, finalinspectioninfo.getProductappearanceFinalCheck());
            ps.setString(index++, finalinspectioninfo.getProductappearanceFinalWorker());
            ps.setString(index++, finalinspectioninfo.getProductappearanceFinalChecker());

            ps.setString(index++, finalinspectioninfo.getAssemblyspecificationInitialCheck());
            ps.setString(index++, finalinspectioninfo.getAssemblyspecificationInitialWorker());
            ps.setString(index++, finalinspectioninfo.getAssemblyspecificationInitialChecker());
            ps.setString(index++, finalinspectioninfo.getAssemblyspecificationFinalCheck());
            ps.setString(index++, finalinspectioninfo.getAssemblyspecificationFinalWorker());
            ps.setString(index++, finalinspectioninfo.getAssemblyspecificationFinalChecker());

            ps.setString(index++, finalinspectioninfo.getPackingspecificationInitialCheck());
            ps.setString(index++, finalinspectioninfo.getPackingspecificationInitialWorker());
            ps.setString(index++, finalinspectioninfo.getPackingspecificationInitialChecker());
            ps.setString(index++, finalinspectioninfo.getPackingspecificationFinalCheck());
            ps.setString(index++, finalinspectioninfo.getPackingspecificationFinalWorker());
            ps.setString(index++, finalinspectioninfo.getPackingspecificationFinalChecker());

            int result = ps.executeUpdate();

            if (result != 1) {
                return false;
            }

        } catch (SQLException e) {
            // 取得失敗を0件、保存失敗を成功と扱わず、上位のエラー処理・ロールバックへ渡す。
            throw new IllegalStateException("DB処理に失敗しました。", e);
        } catch (NamingException e) {
            // 取得失敗を0件、保存失敗を成功と扱わず、上位のエラー処理・ロールバックへ渡す。
            throw new IllegalStateException("DB処理に失敗しました。", e);
        } finally {
            this.disconnect();
        }

        return true;
    }

    /*
     * ==================================================
     * 更新
     * id 指定で初物・終物確認情報を更新
     * ==================================================
     */
    /* 明細IDを指定して初物・終物確認情報を更新する。 */
    public synchronized boolean updateOne(FinalInspectionInfo finalinspectioninfo) {

        try {
            this.getConnection();

            ps = db.prepareStatement(
                    "UPDATE finalinspectioninfo SET " +

                    "baseworkinfo_id = ?, " +

                    "productappearance_initial_check = ?, " +
                    "productappearance_initial_worker = ?, " +
                    "productappearance_initial_checker = ?, " +
                    "productappearance_final_check = ?, " +
                    "productappearance_final_worker = ?, " +
                    "productappearance_final_checker = ?, " +

                    "assemblyspecification_initial_check = ?, " +
                    "assemblyspecification_initial_worker = ?, " +
                    "assemblyspecification_initial_checker = ?, " +
                    "assemblyspecification_final_check = ?, " +
                    "assemblyspecification_final_worker = ?, " +
                    "assemblyspecification_final_checker = ?, " +

                    "packingspecification_initial_check = ?, " +
                    "packingspecification_initial_worker = ?, " +
                    "packingspecification_initial_checker = ?, " +
                    "packingspecification_final_check = ?, " +
                    "packingspecification_final_worker = ?, " +
                    "packingspecification_final_checker = ? " +

                    "WHERE id = ?"
            );

            /* INSERTと同じ順番で値を設定し、最後に更新対象IDを渡す。 */
            int index = 1;

            ps.setInt(index++, finalinspectioninfo.getBaseworkinfoId());

            ps.setString(index++, finalinspectioninfo.getProductappearanceInitialCheck());
            ps.setString(index++, finalinspectioninfo.getProductappearanceInitialWorker());
            ps.setString(index++, finalinspectioninfo.getProductappearanceInitialChecker());
            ps.setString(index++, finalinspectioninfo.getProductappearanceFinalCheck());
            ps.setString(index++, finalinspectioninfo.getProductappearanceFinalWorker());
            ps.setString(index++, finalinspectioninfo.getProductappearanceFinalChecker());

            ps.setString(index++, finalinspectioninfo.getAssemblyspecificationInitialCheck());
            ps.setString(index++, finalinspectioninfo.getAssemblyspecificationInitialWorker());
            ps.setString(index++, finalinspectioninfo.getAssemblyspecificationInitialChecker());
            ps.setString(index++, finalinspectioninfo.getAssemblyspecificationFinalCheck());
            ps.setString(index++, finalinspectioninfo.getAssemblyspecificationFinalWorker());
            ps.setString(index++, finalinspectioninfo.getAssemblyspecificationFinalChecker());

            ps.setString(index++, finalinspectioninfo.getPackingspecificationInitialCheck());
            ps.setString(index++, finalinspectioninfo.getPackingspecificationInitialWorker());
            ps.setString(index++, finalinspectioninfo.getPackingspecificationInitialChecker());
            ps.setString(index++, finalinspectioninfo.getPackingspecificationFinalCheck());
            ps.setString(index++, finalinspectioninfo.getPackingspecificationFinalWorker());
            ps.setString(index++, finalinspectioninfo.getPackingspecificationFinalChecker());

            ps.setInt(index++, finalinspectioninfo.getId());

            int result = ps.executeUpdate();

            if (result != 1) {
                return false;
            }

        } catch (SQLException e) {
            // 取得失敗を0件、保存失敗を成功と扱わず、上位のエラー処理・ロールバックへ渡す。
            throw new IllegalStateException("DB処理に失敗しました。", e);
        } catch (NamingException e) {
            // 取得失敗を0件、保存失敗を成功と扱わず、上位のエラー処理・ロールバックへ渡す。
            throw new IllegalStateException("DB処理に失敗しました。", e);
        } finally {
            this.disconnect();
        }

        return true;
    }

    /*
     * ==================================================
     * 削除
     * baseworkinfo_id に紐づく初物・終物確認情報を削除
     * ==================================================
     */
    /* 組立日報更新時に、親IDに紐づく初物・終物確認情報をまとめて削除する。 */
    public synchronized boolean deleteOne(int baseworkinfoId) {

        try {
            this.getConnection();

            ps = db.prepareStatement(
                    "DELETE FROM finalinspectioninfo WHERE baseworkinfo_id = ?"
            );

            ps.setInt(1, baseworkinfoId);
            ps.executeUpdate();

        } catch (SQLException e) {
            // 取得失敗を0件、保存失敗を成功と扱わず、上位のエラー処理・ロールバックへ渡す。
            throw new IllegalStateException("DB処理に失敗しました。", e);
        } catch (NamingException e) {
            // 取得失敗を0件、保存失敗を成功と扱わず、上位のエラー処理・ロールバックへ渡す。
            throw new IllegalStateException("DB処理に失敗しました。", e);
        } finally {
            this.disconnect();
        }

        return true;
    }
}
