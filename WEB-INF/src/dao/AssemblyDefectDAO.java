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

import model.AssemblyDefectInfo;

/*
 * 組立不良情報のDAO。
 * baseworkinfo_id に紐づくA～O列の不良分類コード・不良数をDBへ登録/取得/削除する。
 */
public class AssemblyDefectDAO {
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
	
	/* 指定した組立日報IDに紐づく組立不良明細を、画面表示順で取得する。 */
	public synchronized List<AssemblyDefectInfo> findAll(int baseworkinfoId) {

	    List<AssemblyDefectInfo> assemblydefectinfolist = new ArrayList<>();

	    try {
	        this.getConnection();

	        ps = db.prepareStatement(
	                "SELECT * FROM assemblydefectinfo WHERE baseworkinfo_id=? ORDER BY id ASC"
	        );

	        ps.setInt(1, baseworkinfoId);
	        rs = ps.executeQuery();

	        while(rs.next()) {

	            int id = rs.getInt("id");
	            String columnlabel = rs.getString("columnlabel");

	            String defectclassificationcodeA1 = rs.getString("defectclassificationcodeA1");
	            int numberdefectsA1 = rs.getInt("numberdefectsA1");

	            String defectclassificationcodeA2 = rs.getString("defectclassificationcodeA2");
	            int numberdefectsA2 = rs.getInt("numberdefectsA2");

	            String defectclassificationcodeA3 = rs.getString("defectclassificationcodeA3");
	            int numberdefectsA3 = rs.getInt("numberdefectsA3");

	            String defectclassificationcodeB1 = rs.getString("defectclassificationcodeB1");
	            int numberdefectsB1 = rs.getInt("numberdefectsB1");

	            String defectclassificationcodeB2 = rs.getString("defectclassificationcodeB2");
	            int numberdefectsB2 = rs.getInt("numberdefectsB2");

	            String defectclassificationcodeB3 = rs.getString("defectclassificationcodeB3");
	            int numberdefectsB3 = rs.getInt("numberdefectsB3");

	            AssemblyDefectInfo assemblydefectinfo = new AssemblyDefectInfo(
	                    id,
	                    baseworkinfoId,
	                    columnlabel,
	                    defectclassificationcodeA1,
	                    numberdefectsA1,
	                    defectclassificationcodeA2,
	                    numberdefectsA2,
	                    defectclassificationcodeA3,
	                    numberdefectsA3,
	                    defectclassificationcodeB1,
	                    numberdefectsB1,
	                    defectclassificationcodeB2,
	                    numberdefectsB2,
	                    defectclassificationcodeB3,
	                    numberdefectsB3
	            );

	            assemblydefectinfolist.add(assemblydefectinfo);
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

	    return assemblydefectinfolist;
	}
	
	/* 画面の1行分の不良分類・不良数を登録する。 */
	public synchronized boolean insertOne(AssemblyDefectInfo assemblydefectinfo) {

        try {
            this.getConnection();

            ps = db.prepareStatement(
                    "INSERT INTO assemblydefectinfo(" +
                    "baseworkinfo_id,columnlabel," +
                    "defectclassificationcodeA1,numberdefectsA1," +
                    "defectclassificationcodeA2,numberdefectsA2," +
                    "defectclassificationcodeA3,numberdefectsA3," +
                    "defectclassificationcodeB1,numberdefectsB1," +
                    "defectclassificationcodeB2,numberdefectsB2," +
                    "defectclassificationcodeB3,numberdefectsB3" +
                    ") VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?)"
            );

            ps.setInt(1, assemblydefectinfo.getBaseworkinfoId());
            ps.setString(2, assemblydefectinfo.getColumnlabel());

            ps.setString(3, assemblydefectinfo.getDefectclassificationcodeA1());
            ps.setInt(4, assemblydefectinfo.getNumberdefectsA1());

            ps.setString(5, assemblydefectinfo.getDefectclassificationcodeA2());
            ps.setInt(6, assemblydefectinfo.getNumberdefectsA2());

            ps.setString(7, assemblydefectinfo.getDefectclassificationcodeA3());
            ps.setInt(8, assemblydefectinfo.getNumberdefectsA3());

            ps.setString(9, assemblydefectinfo.getDefectclassificationcodeB1());
            ps.setInt(10, assemblydefectinfo.getNumberdefectsB1());

            ps.setString(11, assemblydefectinfo.getDefectclassificationcodeB2());
            ps.setInt(12, assemblydefectinfo.getNumberdefectsB2());

            ps.setString(13, assemblydefectinfo.getDefectclassificationcodeB3());
            ps.setInt(14, assemblydefectinfo.getNumberdefectsB3());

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
	
	/* 明細IDを指定して1行分の組立不良情報を取得する。 */
	public synchronized AssemblyDefectInfo findOne(int id){

	    AssemblyDefectInfo assemblydefectinfo = null;

	    try{
	        this.getConnection();

	        ps = db.prepareStatement("SELECT * FROM assemblydefectinfo WHERE id=?");
	        ps.setInt(1, id);
	        rs = ps.executeQuery();

	        if(rs.next()){

	            int baseworkinfoId = rs.getInt("baseworkinfo_id");
	            String columnlabel = rs.getString("columnlabel");

	            String defectclassificationcodeA1 = rs.getString("defectclassificationcodeA1");
	            int numberdefectsA1 = rs.getInt("numberdefectsA1");

	            String defectclassificationcodeA2 = rs.getString("defectclassificationcodeA2");
	            int numberdefectsA2 = rs.getInt("numberdefectsA2");

	            String defectclassificationcodeA3 = rs.getString("defectclassificationcodeA3");
	            int numberdefectsA3 = rs.getInt("numberdefectsA3");

	            String defectclassificationcodeB1 = rs.getString("defectclassificationcodeB1");
	            int numberdefectsB1 = rs.getInt("numberdefectsB1");

	            String defectclassificationcodeB2 = rs.getString("defectclassificationcodeB2");
	            int numberdefectsB2 = rs.getInt("numberdefectsB2");

	            String defectclassificationcodeB3 = rs.getString("defectclassificationcodeB3");
	            int numberdefectsB3 = rs.getInt("numberdefectsB3");

	            assemblydefectinfo = new AssemblyDefectInfo(
	                    id,
	                    baseworkinfoId,
	                    columnlabel,
	                    defectclassificationcodeA1,
	                    numberdefectsA1,
	                    defectclassificationcodeA2,
	                    numberdefectsA2,
	                    defectclassificationcodeA3,
	                    numberdefectsA3,
	                    defectclassificationcodeB1,
	                    numberdefectsB1,
	                    defectclassificationcodeB2,
	                    numberdefectsB2,
	                    defectclassificationcodeB3,
	                    numberdefectsB3
	            );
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

	    return assemblydefectinfo;
	}
	
	/* 明細IDを指定して1行分の組立不良情報を更新する。 */
	public synchronized boolean updateOne(AssemblyDefectInfo assemblydefectinfo){

	    try{
	        this.getConnection();

	        ps = db.prepareStatement(
	                "UPDATE assemblydefectinfo SET " +
	                "baseworkinfo_id=?,columnlabel=?," +
	                "defectclassificationcodeA1=?,numberdefectsA1=?," +
	                "defectclassificationcodeA2=?,numberdefectsA2=?," +
	                "defectclassificationcodeA3=?,numberdefectsA3=?," +
	                "defectclassificationcodeB1=?,numberdefectsB1=?," +
	                "defectclassificationcodeB2=?,numberdefectsB2=?," +
	                "defectclassificationcodeB3=?,numberdefectsB3=? " +
	                "WHERE id=?"
	        );

	        ps.setInt(1, assemblydefectinfo.getBaseworkinfoId());
            ps.setString(2, assemblydefectinfo.getColumnlabel());

            ps.setString(3, assemblydefectinfo.getDefectclassificationcodeA1());
            ps.setInt(4, assemblydefectinfo.getNumberdefectsA1());

            ps.setString(5, assemblydefectinfo.getDefectclassificationcodeA2());
            ps.setInt(6, assemblydefectinfo.getNumberdefectsA2());

            ps.setString(7, assemblydefectinfo.getDefectclassificationcodeA3());
            ps.setInt(8, assemblydefectinfo.getNumberdefectsA3());

            ps.setString(9, assemblydefectinfo.getDefectclassificationcodeB1());
            ps.setInt(10, assemblydefectinfo.getNumberdefectsB1());

            ps.setString(11, assemblydefectinfo.getDefectclassificationcodeB2());
            ps.setInt(12, assemblydefectinfo.getNumberdefectsB2());

            ps.setString(13, assemblydefectinfo.getDefectclassificationcodeB3());
            ps.setInt(14, assemblydefectinfo.getNumberdefectsB3());

	        ps.setInt(15, assemblydefectinfo.getId());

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

	/* 組立日報更新時に、親IDに紐づく組立不良明細をまとめて削除する。 */
	public synchronized boolean deleteOne(int baseworkinfoId) {

        try {
            this.getConnection();

            ps = db.prepareStatement(
                    "DELETE FROM assemblydefectinfo WHERE baseworkinfo_id=?"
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
