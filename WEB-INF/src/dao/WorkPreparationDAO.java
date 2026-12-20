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

import model.WorkPreparationInfo;

/*
 * 作業前準備情報のDAO。
 * A～O列ごとの構成品番・構成品名・員数・払出数・確認欄をDBとやり取りする。
 */
public class WorkPreparationDAO {
    // DAO内の接続・結果セットを共有するため公開操作を同期し、並行アクセスによる取り違えを防ぐ。
	private Connection db;
	private PreparedStatement ps;
	private ResultSet rs;


/* JNDIのDataSourceからDB接続を取得する。Tomcat9のcontext.xml設定を前提にする。 */
private void getConnection() throws NamingException, SQLException{
			Context context=new InitialContext();
			DataSource ds = (DataSource) context.lookup("java:comp/env/jdbc/jsp");
			this.db=util.DatabaseTransaction.open(ds);
	}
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
	
	/* 指定した組立日報IDに紐づく作業準備明細を、画面表示順で取得する。 */
	public synchronized List<WorkPreparationInfo> findAll(int baseworkinfoId) {

	    List<WorkPreparationInfo> workpreparationinfolist = new ArrayList<>();

	    try {
	        this.getConnection();

	        ps = db.prepareStatement(
	                "SELECT * FROM workpreparationinfo WHERE baseworkinfo_id=? ORDER BY id ASC"
	        );

	        ps.setInt(1, baseworkinfoId);
	        rs = ps.executeQuery();

	        while(rs.next()) {

	            int id = rs.getInt("id");
	            String columnlabel = rs.getString("columnlabel");

	            String componentpartnumber = rs.getString("componentpartnumber");
	            String componentproductname = rs.getString("componentproductname");
	            int quantity = rs.getInt("quantity");
	            int requiredissuequantity = rs.getInt("requiredissuequantity");
	            String lotno = rs.getString("lotno");
	            int issuedquantity = rs.getInt("issuedquantity");
	            String requiredissuequantityconfirmation = rs.getString("requiredissuequantityconfirmation");

	            WorkPreparationInfo workpreparationinfo = new WorkPreparationInfo(
	                    id,
	                    baseworkinfoId,
	                    columnlabel,
	                    componentpartnumber,
	                    componentproductname,
	                    quantity,
	                    requiredissuequantity,
	                    lotno,
	                    issuedquantity,
	                    requiredissuequantityconfirmation
	            );

	            workpreparationinfolist.add(workpreparationinfo);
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

	    return workpreparationinfolist;
	}
	
	/* 画面の1行分の作業準備明細を登録する。 */
	public synchronized boolean insertOne(WorkPreparationInfo workpreparationinfo) {

        try {
            this.getConnection();

            ps = db.prepareStatement(
                    "INSERT INTO workpreparationinfo(" +
                    "baseworkinfo_id,columnlabel,componentpartnumber,componentproductname,quantity,requiredissuequantity,lotno,issuedquantity,requiredissuequantityconfirmation" +
                    ") VALUES(?,?,?,?,?,?,?,?,?)"
            );

            ps.setInt(1, workpreparationinfo.getBaseworkinfoId());
            ps.setString(2, workpreparationinfo.getColumnlabel());
            ps.setString(3, workpreparationinfo.getComponentpartnumber());
            ps.setString(4, workpreparationinfo.getComponentproductname());
            ps.setInt(5, workpreparationinfo.getQuantity());
            ps.setInt(6, workpreparationinfo.getRequiredissuequantity());
            ps.setString(7, workpreparationinfo.getLotno());
            ps.setInt(8, workpreparationinfo.getIssuedquantity());
            ps.setString(9, workpreparationinfo.getRequiredissuequantityconfirmation());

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
	
	/* 明細IDを指定して1行分の作業準備情報を取得する。 */
	public synchronized WorkPreparationInfo findOne(int id){

	    WorkPreparationInfo workpreparationinfo = null;

	    try{
	        this.getConnection();

	        ps = db.prepareStatement("SELECT * FROM workpreparationinfo WHERE id=?");
	        ps.setInt(1, id);
	        rs = ps.executeQuery();

	        if(rs.next()){

	            int baseworkinfoId = rs.getInt("baseworkinfo_id");
	            String columnlabel = rs.getString("columnlabel");
	            String componentpartnumber = rs.getString("componentpartnumber");
	            String componentproductname = rs.getString("componentproductname");

	            int quantity = rs.getInt("quantity");
	            int requiredissuequantity = rs.getInt("requiredissuequantity");
	            String lotno = rs.getString("lotno");
	            int issuedquantity = rs.getInt("issuedquantity");
	            String requiredissuequantityconfirmation = rs.getString("requiredissuequantityconfirmation");

	            workpreparationinfo = new WorkPreparationInfo(
	                    id,
	                    baseworkinfoId,
	                    columnlabel,
	                    componentpartnumber,
	                    componentproductname,
	                    quantity,
	                    requiredissuequantity,
	                    lotno,
	                    issuedquantity,
	                    requiredissuequantityconfirmation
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

	    return workpreparationinfo;
	}
	
	/* 明細IDを指定して1行分の作業準備情報を更新する。 */
	public synchronized boolean updateOne(WorkPreparationInfo workpreparationinfo){

	    try{
	        this.getConnection();

	        ps = db.prepareStatement(
	                "UPDATE workpreparationinfo SET " +
	                "baseworkinfo_id=?,columnlabel=?,componentpartnumber=?,componentproductname=?,quantity=?,requiredissuequantity=?,lotno=?,issuedquantity=?,requiredissuequantityconfirmation=? " +
	                "WHERE id=?"
	        );

	        ps.setInt(1, workpreparationinfo.getBaseworkinfoId());
            ps.setString(2, workpreparationinfo.getColumnlabel());
            ps.setString(3, workpreparationinfo.getComponentpartnumber());
            ps.setString(4, workpreparationinfo.getComponentproductname());
            ps.setInt(5, workpreparationinfo.getQuantity());
            ps.setInt(6, workpreparationinfo.getRequiredissuequantity());
            ps.setString(7, workpreparationinfo.getLotno());
            ps.setInt(8, workpreparationinfo.getIssuedquantity());
            ps.setString(9, workpreparationinfo.getRequiredissuequantityconfirmation());

	        ps.setInt(10, workpreparationinfo.getId());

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
	
	/* 組立日報更新時に、親IDに紐づく作業準備明細をまとめて削除する。 */
	public synchronized boolean deleteOne(int baseworkinfoId) {

        try {
            this.getConnection();

            ps = db.prepareStatement(
                    "DELETE FROM workpreparationinfo WHERE baseworkinfo_id=?"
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
