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

import model.WorkCompletionInfo;

/*
 * 作業終了後の数量確認情報のDAO。
 * A～O列ごとの良品数・不良数・残数・補充数量・数量確認・作業確認を扱う。
 */
public class WorkCompletionDAO {
    // DAO内の接続・結果セットを共有するため公開操作を同期し、並行アクセスによる取り違えを防ぐ。
	private Connection db;
	private PreparedStatement ps;
	private ResultSet rs;


/* JNDIのDataSourceからDB接続を取得する。 */
private void getConnection() throws NamingException, SQLException{
			Context context=new InitialContext();
			DataSource ds = (DataSource) context.lookup("java:comp/env/jdbc/jsp");
			this.db=util.DatabaseTransaction.open(ds);
	}
	/* DB関連リソースを閉じる共通処理。 */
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
	
	/* 指定した組立日報IDに紐づく数量確認明細を、画面表示順で取得する。 */
	public synchronized List<WorkCompletionInfo> findAll(int baseworkinfoId) {

	    List<WorkCompletionInfo> workcompletioninfolist = new ArrayList<>();

	    try {
	        this.getConnection();

	        ps = db.prepareStatement(
	                "SELECT * FROM workcompletioninfo WHERE baseworkinfo_id=? ORDER BY id ASC"
	        );

	        ps.setInt(1, baseworkinfoId);
	        rs = ps.executeQuery();

	        while(rs.next()) {

	            int id = rs.getInt("id");
	            String columnlabel = rs.getString("columnlabel");

	            int goodquantity = rs.getInt("goodquantity");
	            int defectivequantity = rs.getInt("defectivequantity");
	            int remainingquantity = rs.getInt("remainingquantity");
	            int total = rs.getInt("total");

	            String quantityconfirmation = rs.getString("quantityconfirmation");
	            String workconfirmation = rs.getString("workconfirmation");

	            WorkCompletionInfo workcompletioninfo = new WorkCompletionInfo(
	                    id,
	                    baseworkinfoId,
	                    columnlabel,
	                    goodquantity,
	                    defectivequantity,
	                    remainingquantity,
	                    total,
	                    quantityconfirmation,
	                    workconfirmation
	            );
                // 旧レコードは追加カラムの初期値0として復元する。
                workcompletioninfo.setReplenishmentquantity(rs.getInt("replenishmentquantity"));

	            workcompletioninfolist.add(workcompletioninfo);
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

	    return workcompletioninfolist;
	}
	
	/* 画面の1行分の良品数・不良数・残数・補充数量・確認結果を登録する。 */
	public synchronized boolean insertOne(WorkCompletionInfo workcompletioninfo) {

        try {
            this.getConnection();

            ps = db.prepareStatement(
                    "INSERT INTO workcompletioninfo(" +
                    "baseworkinfo_id,columnlabel," +
                    "goodquantity,defectivequantity,remainingquantity,total," +
                    "quantityconfirmation,workconfirmation,replenishmentquantity" +
                    ") VALUES(?,?,?,?,?,?,?,?,?)"
            );

            ps.setInt(1, workcompletioninfo.getBaseworkinfoId());
            ps.setString(2, workcompletioninfo.getColumnlabel());

            ps.setInt(3, workcompletioninfo.getGoodquantity());
            ps.setInt(4, workcompletioninfo.getDefectivequantity());
            ps.setInt(5, workcompletioninfo.getRemainingquantity());
            ps.setInt(6, workcompletioninfo.getTotal());

            ps.setString(7, workcompletioninfo.getQuantityconfirmation());
            ps.setString(8, workcompletioninfo.getWorkconfirmation());
            ps.setInt(9, workcompletioninfo.getReplenishmentquantity());

            int result = ps.executeUpdate();

            if(result != 1){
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
	
	/* 明細IDを指定して1行分の数量確認情報を取得する。 */
	public synchronized WorkCompletionInfo findOne(int id){

	    WorkCompletionInfo workcompletioninfo = null;

	    try{
	        this.getConnection();

	        ps = db.prepareStatement("SELECT * FROM workcompletioninfo WHERE id=?");
	        ps.setInt(1, id);
	        rs = ps.executeQuery();

	        if(rs.next()){

	            int baseworkinfoId = rs.getInt("baseworkinfo_id");
	            String columnlabel = rs.getString("columnlabel");

	            int goodquantity = rs.getInt("goodquantity");
	            int defectivequantity = rs.getInt("defectivequantity");
	            int remainingquantity = rs.getInt("remainingquantity");
	            int total = rs.getInt("total");

	            String quantityconfirmation = rs.getString("quantityconfirmation");
	            String workconfirmation = rs.getString("workconfirmation");

	            workcompletioninfo = new WorkCompletionInfo(
	                    id,
	                    baseworkinfoId,
	                    columnlabel,
	                    goodquantity,
	                    defectivequantity,
	                    remainingquantity,
	                    total,
	                    quantityconfirmation,
	                    workconfirmation
	            );
                // 旧レコードは追加カラムの初期値0として復元する。
                workcompletioninfo.setReplenishmentquantity(rs.getInt("replenishmentquantity"));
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

	    return workcompletioninfo;
	}
	
	/* 明細IDを指定して1行分の数量確認情報を更新する。 */
	public synchronized boolean updateOne(WorkCompletionInfo workcompletioninfo){

	    try{
	        this.getConnection();

	        ps = db.prepareStatement(
	                "UPDATE workcompletioninfo SET " +
	                "baseworkinfo_id=?,columnlabel=?," +
	                "goodquantity=?,defectivequantity=?,remainingquantity=?,total=?," +
	                "quantityconfirmation=?,workconfirmation=?,replenishmentquantity=? " +
	                "WHERE id=?"
	        );

	        ps.setInt(1, workcompletioninfo.getBaseworkinfoId());
	        ps.setString(2, workcompletioninfo.getColumnlabel());

	        ps.setInt(3, workcompletioninfo.getGoodquantity());
	        ps.setInt(4, workcompletioninfo.getDefectivequantity());
	        ps.setInt(5, workcompletioninfo.getRemainingquantity());
	        ps.setInt(6, workcompletioninfo.getTotal());

	        ps.setString(7, workcompletioninfo.getQuantityconfirmation());
	        ps.setString(8, workcompletioninfo.getWorkconfirmation());

	        ps.setInt(9, workcompletioninfo.getReplenishmentquantity());
	        ps.setInt(10, workcompletioninfo.getId());

	        int result = ps.executeUpdate();

	        if(result != 1){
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

    /* 組立日報更新時に、親IDに紐づく数量確認明細をまとめて削除する。 */
    public synchronized boolean deleteOne(int baseworkinfoId) {

        try {
            this.getConnection();

            ps = db.prepareStatement(
                    "DELETE FROM workcompletioninfo WHERE baseworkinfo_id=?"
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
