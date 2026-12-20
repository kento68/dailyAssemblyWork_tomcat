package dao;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.Charset;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;

import model.AssemblyDefectInfo;
import model.BaseWorkInfo;
import model.FinalInspectionInfo;
import model.WorkCompletionInfo;
import model.WorkPreparationInfo;

/*
 * 組立日報の親情報DAO。
 * 日報一覧/詳細の取得、登録更新、削除、CSV出力をここに集約する。
 * Javaのworkstarttime1/workendtime1は、既存DB列workstarttime/workendtimeへ対応付ける。
 */
public class BaseWorkDAO {
    // DAO内の接続・結果セットを共有するため公開操作を同期し、並行アクセスによる取り違えを防ぐ。
	private Connection db;
	private PreparedStatement ps;
	private ResultSet rs;

    // ------------------------------------------------------------
    // 処理概要：組立日報一覧で空白行扱いになるレコードを除外する共通条件
    // 目的　　：IDや状態だけ存在し、一覧表示に必要な実データが全て空の行を画面に表示しない
    // 注意点　：既存データは削除せず、SELECT時の表示対象からのみ除外する
    // ------------------------------------------------------------
    private static final String NOT_EMPTY_LIST_ROW_CONDITION =
            "NOT (" +
            "COALESCE(TRIM(arrangementnumber), '') = '' " +
            "AND workperformancedate IS NULL " +
            "AND COALESCE(TRIM(workmannumber), '') = '' " +
            "AND COALESCE(TRIM(partnumber), '') = '' " +
            "AND COALESCE(TRIM(productname), '') = '' " +
            "AND COALESCE(TRIM(colornumber), '') = '' " +
            "AND COALESCE(TRIM(remarks), '') = ''" +
            ")";


// JNDI経由でTomcat管理のDB接続を取得する。
private void getConnection() throws NamingException, SQLException{
			Context context=new InitialContext();
			DataSource ds = (DataSource) context.lookup("java:comp/env/jdbc/jsp");
			this.db=util.DatabaseTransaction.open(ds);
	}
	// DB操作後のリソース解放。各メソッドのfinallyから呼ぶ。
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


    /** 任意時刻2～5と各組の作業者を組順に読み込む。1組目の時刻はコンストラクターで設定済み。旧レコードのNULLは維持する。 */
    private void readAdditionalWorkTimes(ResultSet result, BaseWorkInfo info) throws SQLException {
        // ③検査時間の必須条件は一覧・検索・編集のすべてで日報自身の保存値を復元する。
        info.setFinalInspectionRequired(result.getBoolean("finalinspectionrequired"));
        info.setWorkType(1, result.getString("worktype1"));
        info.setWorkWorker(1, result.getString("workworker1"));
        info.setWorkType(2, result.getString("worktype2"));
        info.setWorkstarttime2(result.getTime("workstarttime2"));
        info.setWorkendtime2(result.getTime("workendtime2"));
        info.setWorkWorker(2, result.getString("workworker2"));
        info.setWorkType(3, result.getString("worktype3"));
        info.setWorkstarttime3(result.getTime("workstarttime3"));
        info.setWorkendtime3(result.getTime("workendtime3"));
        info.setWorkWorker(3, result.getString("workworker3"));
        info.setWorkType(4, result.getString("worktype4"));
        info.setWorkstarttime4(result.getTime("workstarttime4"));
        info.setWorkendtime4(result.getTime("workendtime4"));
        info.setWorkWorker(4, result.getString("workworker4"));
        info.setWorkType(5, result.getString("worktype5"));
        info.setWorkstarttime5(result.getTime("workstarttime5"));
        info.setWorkendtime5(result.getTime("workendtime5"));
        info.setWorkWorker(5, result.getString("workworker5"));
        // 旧版は未使用組にもworkを保存していたため、記録が全くない組だけ未選択として表示する。
        // 時刻または担当者が残る履歴と、休憩の指定は維持する。
        for (int period = 1; period <= 5; period++) {
            if ("work".equals(info.getWorkType(period)) && info.getWorkStartTime(period) == null
                    && info.getWorkEndTime(period) == null
                    && (info.getWorkWorker(period) == null || info.getWorkWorker(period).trim().isEmpty())) {
                info.setWorkType(period, "");
            }
        }
    }

    /**
     * INSERT/UPDATEの18～37番へ、各組の区分・開始・終了・作業者を1～5の順で設定する。
     * 未使用の時刻・作業者はSQL NULL。1組目のDB列workstarttime/workendtimeは維持する。
     */
    private void bindWorkTimes(PreparedStatement statement, BaseWorkInfo info) throws SQLException {
        for (int period = 1; period <= 5; period++) {
            int index = 18 + (period - 1) * 4;
            statement.setString(index, info.getWorkType(period));
            statement.setTime(index + 1, info.getWorkStartTime(period));
            statement.setTime(index + 2, info.getWorkEndTime(period));
            statement.setString(index + 3, info.getWorkWorker(period));
        }
    }

	// 日付未入力の一時保存でも登録できるよう、空文字はSQL NULLとして扱う。
	private void setDateStringOrNull(PreparedStatement ps, int index, String value) throws SQLException {
		if (value == null || value.trim().equals("")) {
			ps.setNull(index, Types.DATE);
			return;
		}

		ps.setString(index, value.trim());
	}

	// ------------------------------------------------------------
	// 処理概要：一覧表示用の検索対象カラムを定義する
	// 目的　　：検索件数取得と検索一覧取得で同じLIKE条件を使い、条件ずれを防止する
	// 注意点　：日付は画面表示と同じ yyyy/MM/dd 形式へ変換して検索対象にする
	// ------------------------------------------------------------
	private String[] getSearchColumns() {
		return new String[] {
				"status",
				"workinghours",
				"arrangementnumber",
				"DATE_FORMAT(workperformancedate, '%Y/%m/%d')",
				"workmannumber",
				"partnumber",
				"colornumber",
				"productname",
				"remarks"
		};
	}

	// ------------------------------------------------------------
	// 処理概要：ResultSetの現在行をBaseWorkInfoへ変換する
	// 目的　　：全件取得、検索取得、ページング取得で同じModel詰め替え処理を使用する
	// 注意点　：作業実績日は一覧画面表示に合わせて yyyy/MM/dd 形式へ変換する
	// ------------------------------------------------------------
	private BaseWorkInfo createBaseWorkInfo(ResultSet rs, DateFormat dateFormat) throws SQLException {
		int id = rs.getInt("id");
		int flag = rs.getInt("flag");
		String workinghours = rs.getString("workinghours");
		String status = rs.getString("status");
		String arrangementnumber = rs.getString("arrangementnumber");

		String workperformancedate = "";
		if (rs.getDate("workperformancedate") != null) {
			workperformancedate = dateFormat.format(rs.getDate("workperformancedate"));
		}

		String workmannumber = rs.getString("workmannumber");
		String approver = rs.getString("approver");
		int plannedquantity = rs.getInt("plannedquantity");
		int productionoutput = rs.getInt("productionoutput");
		String partnumber = rs.getString("partnumber");
		String productname = rs.getString("productname");
		String colornumber = rs.getString("colornumber");
		float targetworktime = rs.getFloat("targetworktime");
		float setuptime = rs.getFloat("setuptime");
		java.sql.Time setupstarttime = rs.getTime("setupstarttime");
		java.sql.Time setupendtime = rs.getTime("setupendtime");
		float worktime = rs.getFloat("worktime");
		java.sql.Time workstarttime1 = rs.getTime("workstarttime");
		java.sql.Time workendtime1 = rs.getTime("workendtime");
		float cleanuptime = rs.getFloat("cleanuptime");
		java.sql.Time cleanupstarttime = rs.getTime("cleanupstarttime");
		java.sql.Time cleanupendtime = rs.getTime("cleanupendtime");
		java.sql.Time firstlastinspectionstarttime1 = rs.getTime("firstlastinspectionstarttime1");
		java.sql.Time firstlastinspectionendtime1 = rs.getTime("firstlastinspectionendtime1");
		float firstlastinspectiontime1 = rs.getFloat("firstlastinspectiontime1");
		java.sql.Time firstlastinspectionstarttime2 = rs.getTime("firstlastinspectionstarttime2");
		java.sql.Time firstlastinspectionendtime2 = rs.getTime("firstlastinspectionendtime2");
		float firstlastinspectiontime2 = rs.getFloat("firstlastinspectiontime2");
		java.sql.Time firstlastinspectionstarttime3 = rs.getTime("firstlastinspectionstarttime3");
		java.sql.Time firstlastinspectionendtime3 = rs.getTime("firstlastinspectionendtime3");
		float firstlastinspectiontime3 = rs.getFloat("firstlastinspectiontime3");
		float totaltime = rs.getFloat("totaltime");
		String startupinspection = rs.getString("startupinspection");
		String inspector = rs.getString("inspector");
		String confirmstamp = rs.getString("appearanceconfirmation");
		String remarks = rs.getString("remarks");

		BaseWorkInfo baseworkinfo = new BaseWorkInfo(
				id, flag, workinghours, status, arrangementnumber, workperformancedate, workmannumber, approver,
				plannedquantity, productionoutput, partnumber, productname, colornumber, targetworktime,
				setuptime, setupstarttime, setupendtime,
				worktime, workstarttime1, workendtime1,
				cleanuptime, cleanupstarttime, cleanupendtime,
				firstlastinspectionstarttime1, firstlastinspectionendtime1, firstlastinspectiontime1,
				firstlastinspectionstarttime2, firstlastinspectionendtime2, firstlastinspectiontime2,
				firstlastinspectionstarttime3, firstlastinspectionendtime3, firstlastinspectiontime3,
				totaltime, startupinspection, inspector, remarks
		);
		baseworkinfo.setConfirmstamp(confirmstamp);
            readAdditionalWorkTimes(rs, baseworkinfo);

		return baseworkinfo;
	}

	// ------------------------------------------------------------
	// 処理概要：組立日報一覧の表示対象件数を取得する
	// 目的　　：ページ数表示とページ移動制御に使用する
	// 注意点　：空白行扱いのレコードは一覧表示と同じ条件で除外する
	// ------------------------------------------------------------
	public synchronized int countAll() {
		int count = 0;

		try {
			this.getConnection();

			ps = db.prepareStatement(
					"SELECT COUNT(*) FROM baseworkinfo WHERE " + NOT_EMPTY_LIST_ROW_CONDITION
			);
			rs = ps.executeQuery();

			if (rs.next()) {
				count = rs.getInt(1);
			}

		} catch (SQLException | NamingException e) {
            // 取得失敗を0件、保存失敗を成功と扱わず、上位のエラー処理・ロールバックへ渡す。
            throw new IllegalStateException("DB処理に失敗しました。", e);
        } finally {
			this.disconnect();
		}

		return count;
	}

	// ------------------------------------------------------------
	// 処理概要：組立日報一覧を指定ページ分だけ取得する
	// 目的　　：初期表示25件、50件/100件切替時も全件取得せず画面負荷を抑える
	// 注意点　：ORDER BY id DESC は既存一覧の新しい順表示を維持する
	// ------------------------------------------------------------
	public synchronized List<BaseWorkInfo> findPage(int limit, int offset) {
		List<BaseWorkInfo> baseworkinfoList = new ArrayList<>();
		DateFormat dateFormat = new SimpleDateFormat("yyyy/MM/dd");

		try {
			this.getConnection();

			ps = db.prepareStatement(
					"SELECT * FROM baseworkinfo " +
					"WHERE " + NOT_EMPTY_LIST_ROW_CONDITION + " " +
					"ORDER BY id DESC LIMIT ? OFFSET ?"
			);
			ps.setInt(1, limit);
			ps.setInt(2, offset);
			rs = ps.executeQuery();

			while (rs.next()) {
				baseworkinfoList.add(createBaseWorkInfo(rs, dateFormat));
			}

		} catch (SQLException | NamingException e) {
            // 取得失敗を0件、保存失敗を成功と扱わず、上位のエラー処理・ロールバックへ渡す。
            throw new IllegalStateException("DB処理に失敗しました。", e);
        } finally {
			this.disconnect();
		}

		return baseworkinfoList;
	}

	// ------------------------------------------------------------
	// 処理概要：検索条件に一致する組立日報件数を取得する
	// 目的　　：検索中もページ数と全件数を正しく表示する
	// 注意点　：LIKE条件はsearchPageと同じカラム定義を使用する
	// ------------------------------------------------------------
	public synchronized int countSearch(String search) {
		int count = 0;

		try {
			this.getConnection();

			String[] columns = getSearchColumns();
			StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM baseworkinfo WHERE ");
			sql.append(NOT_EMPTY_LIST_ROW_CONDITION);
			sql.append(" AND (");
			sql.append(String.join(" LIKE ? OR ", columns)).append(" LIKE ?");
			sql.append(")");

			ps = db.prepareStatement(sql.toString());

			String pattern = "%" + search + "%";
			for (int i = 1; i <= columns.length; i++) {
				ps.setString(i, pattern);
			}

			rs = ps.executeQuery();
			if (rs.next()) {
				count = rs.getInt(1);
			}

		} catch (SQLException | NamingException e) {
            // 取得失敗を0件、保存失敗を成功と扱わず、上位のエラー処理・ロールバックへ渡す。
            throw new IllegalStateException("DB処理に失敗しました。", e);
        } finally {
			this.disconnect();
		}

		return count;
	}

	// ------------------------------------------------------------
	// 処理概要：検索条件に一致する組立日報を指定ページ分だけ取得する
	// 目的　　：検索中でも表示件数とページ番号を維持し、一覧表示の負荷を抑える
	// 注意点　：検索条件のLIKE対象は既存searchOneと同じ項目を使用する
	// ------------------------------------------------------------
	public synchronized List<BaseWorkInfo> searchPage(String search, int limit, int offset) {
		List<BaseWorkInfo> baseworkinfoList = new ArrayList<>();
		DateFormat dateFormat = new SimpleDateFormat("yyyy/MM/dd");

		try {
			this.getConnection();

			String[] columns = getSearchColumns();
			StringBuilder sql = new StringBuilder("SELECT * FROM baseworkinfo WHERE ");
			sql.append(NOT_EMPTY_LIST_ROW_CONDITION);
			sql.append(" AND (");
			sql.append(String.join(" LIKE ? OR ", columns)).append(" LIKE ?");
			sql.append(") ORDER BY id DESC LIMIT ? OFFSET ?");

			ps = db.prepareStatement(sql.toString());

			String pattern = "%" + search + "%";
			for (int i = 1; i <= columns.length; i++) {
				ps.setString(i, pattern);
			}
			ps.setInt(columns.length + 1, limit);
			ps.setInt(columns.length + 2, offset);

			rs = ps.executeQuery();

			while (rs.next()) {
				baseworkinfoList.add(createBaseWorkInfo(rs, dateFormat));
			}

		} catch (SQLException | NamingException e) {
            // 取得失敗を0件、保存失敗を成功と扱わず、上位のエラー処理・ロールバックへ渡す。
            throw new IllegalStateException("DB処理に失敗しました。", e);
        } finally {
			this.disconnect();
		}

		return baseworkinfoList;
	}
    
	// 組立日報を新しい順で全件取得する。一覧画面の基本データになる。
	public synchronized List<BaseWorkInfo> findAll(){

	    List<BaseWorkInfo> baseworkinfoList = new ArrayList<>();

	    try {
	        this.getConnection();

	        ps = db.prepareStatement(
                    "SELECT * FROM baseworkinfo " +
                    "WHERE " + NOT_EMPTY_LIST_ROW_CONDITION + " " +
                    "ORDER BY id DESC"
            );
	        rs = ps.executeQuery();

	        while(rs.next()){

	            int id = rs.getInt("id");
	            int flag = rs.getInt("flag");
	            String workinghours = rs.getString("workinghours");
	            String status = rs.getString("status");
	            String arrangementnumber = rs.getString("arrangementnumber");

	            String workperformancedate = "";
	            if(rs.getDate("workperformancedate") != null){
	                DateFormat dateFormat = new SimpleDateFormat("yyyy/MM/dd");
	                workperformancedate = dateFormat.format(rs.getDate("workperformancedate"));
	            }

	            String workmannumber = rs.getString("workmannumber");
	            String approver = rs.getString("approver");

	            int plannedquantity = rs.getInt("plannedquantity");
	            int productionoutput = rs.getInt("productionoutput");
	            String partnumber = rs.getString("partnumber");
	            String productname = rs.getString("productname");
	            String colornumber = rs.getString("colornumber");

	            float targetworktime = rs.getFloat("targetworktime");

	            float setuptime = rs.getFloat("setuptime");
	            java.sql.Time setupstarttime = rs.getTime("setupstarttime");
	            java.sql.Time setupendtime = rs.getTime("setupendtime");

	            float worktime = rs.getFloat("worktime");
	            java.sql.Time workstarttime1 = rs.getTime("workstarttime");
	            java.sql.Time workendtime1 = rs.getTime("workendtime");

	            float cleanuptime = rs.getFloat("cleanuptime");
	            java.sql.Time cleanupstarttime = rs.getTime("cleanupstarttime");
	            java.sql.Time cleanupendtime = rs.getTime("cleanupendtime");

	            java.sql.Time firstlastinspectionstarttime1 = rs.getTime("firstlastinspectionstarttime1");
	            java.sql.Time firstlastinspectionendtime1 = rs.getTime("firstlastinspectionendtime1");
	            float firstlastinspectiontime1 = rs.getFloat("firstlastinspectiontime1");

	            java.sql.Time firstlastinspectionstarttime2 = rs.getTime("firstlastinspectionstarttime2");
	            java.sql.Time firstlastinspectionendtime2 = rs.getTime("firstlastinspectionendtime2");
	            float firstlastinspectiontime2 = rs.getFloat("firstlastinspectiontime2");

	            java.sql.Time firstlastinspectionstarttime3 = rs.getTime("firstlastinspectionstarttime3");
	            java.sql.Time firstlastinspectionendtime3 = rs.getTime("firstlastinspectionendtime3");
	            float firstlastinspectiontime3 = rs.getFloat("firstlastinspectiontime3");

	            float totaltime = rs.getFloat("totaltime");

	            String startupinspection = rs.getString("startupinspection");
	            String inspector = rs.getString("inspector");
	            
	            String confirmstamp = rs.getString("appearanceconfirmation");
	            String remarks = rs.getString("remarks");

	            BaseWorkInfo baseworkinfo = new BaseWorkInfo(
	                    id,flag,workinghours,status,arrangementnumber,workperformancedate,workmannumber,approver,
	                    plannedquantity,productionoutput,partnumber,productname,colornumber,targetworktime,
	                    setuptime,setupstarttime,setupendtime,
	                    worktime,workstarttime1,workendtime1,
	                    cleanuptime,cleanupstarttime,cleanupendtime,
	                    firstlastinspectionstarttime1,firstlastinspectionendtime1,firstlastinspectiontime1,
	                    firstlastinspectionstarttime2,firstlastinspectionendtime2,firstlastinspectiontime2,
	                    firstlastinspectionstarttime3,firstlastinspectionendtime3,firstlastinspectiontime3,
	                    totaltime,startupinspection,inspector,remarks
	            );
	            baseworkinfo.setConfirmstamp(confirmstamp);
            readAdditionalWorkTimes(rs, baseworkinfo);

	            baseworkinfoList.add(baseworkinfo);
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

	    return baseworkinfoList;
	}
	
	// 組立日報の親テーブルを登録する。登録後、採番IDをBaseWorkInfoへ戻す。
	public synchronized boolean insertOne(BaseWorkInfo baseworkinfo){

	    try {
	        this.getConnection();

	        ps = db.prepareStatement(
	                "INSERT INTO baseworkinfo(" +
	                "flag,workinghours,status,arrangementnumber,workperformancedate,workmannumber,approver," +
	                "plannedquantity,productionoutput,partnumber,productname,colornumber,targetworktime," +
	                "setuptime,setupstarttime,setupendtime," +
	                "worktime,worktype1,workstarttime,workendtime,workworker1," +
	                "worktype2,workstarttime2,workendtime2,workworker2," +
	                "worktype3,workstarttime3,workendtime3,workworker3," +
	                "worktype4,workstarttime4,workendtime4,workworker4," +
	                "worktype5,workstarttime5,workendtime5,workworker5," +
	                "cleanuptime,cleanupstarttime,cleanupendtime," +
	                "firstlastinspectionstarttime1,firstlastinspectionendtime1,firstlastinspectiontime1," +
	                "firstlastinspectionstarttime2,firstlastinspectionendtime2,firstlastinspectiontime2," +
	                "firstlastinspectionstarttime3,firstlastinspectionendtime3,firstlastinspectiontime3," +
	                "totaltime,startupinspection,inspector,appearanceconfirmation,remarks,finalinspectionrequired" +
	                ") VALUES (" +
	                "?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?," +
	                "?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?," +
	                "?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
	                Statement.RETURN_GENERATED_KEYS
	        );

	        ps.setInt(1, baseworkinfo.getFlag());
	        ps.setString(2, baseworkinfo.getWorkinghours());
	        ps.setString(3, baseworkinfo.getStatus());
	        ps.setString(4, baseworkinfo.getArrangementnumber());
	        setDateStringOrNull(ps, 5, baseworkinfo.getWorkperformancedate());
	        ps.setString(6, baseworkinfo.getWorkmannumber());
	        ps.setString(7, baseworkinfo.getApprover());

	        ps.setInt(8, baseworkinfo.getPlannedquantity());
	        ps.setInt(9, baseworkinfo.getProductionoutput());
	        ps.setString(10, baseworkinfo.getPartnumber());
	        ps.setString(11, baseworkinfo.getProductname());
	        ps.setString(12, baseworkinfo.getColornumber());
	        ps.setFloat(13, baseworkinfo.getTargetworktime());

	        ps.setFloat(14, baseworkinfo.getSetuptime());
	        ps.setTime(15, baseworkinfo.getSetupstarttime());
	        ps.setTime(16, baseworkinfo.getSetupendtime());

	        ps.setFloat(17, baseworkinfo.getWorktime());
	        bindWorkTimes(ps, baseworkinfo);

	        ps.setFloat(38, baseworkinfo.getCleanuptime());
	        ps.setTime(39, baseworkinfo.getCleanupstarttime());
	        ps.setTime(40, baseworkinfo.getCleanupendtime());

	        ps.setTime(41, baseworkinfo.getFirstlastinspectionstarttime1());
	        ps.setTime(42, baseworkinfo.getFirstlastinspectionendtime1());
	        ps.setFloat(43, baseworkinfo.getFirstlastinspectiontime1());

	        ps.setTime(44, baseworkinfo.getFirstlastinspectionstarttime2());
	        ps.setTime(45, baseworkinfo.getFirstlastinspectionendtime2());
	        ps.setFloat(46, baseworkinfo.getFirstlastinspectiontime2());

	        ps.setTime(47, baseworkinfo.getFirstlastinspectionstarttime3());
	        ps.setTime(48, baseworkinfo.getFirstlastinspectionendtime3());
	        ps.setFloat(49, baseworkinfo.getFirstlastinspectiontime3());

	        ps.setFloat(50, baseworkinfo.getTotaltime());

	        ps.setString(51, baseworkinfo.getStartupinspection());
	        ps.setString(52, baseworkinfo.getInspector());
	        ps.setString(53, baseworkinfo.getConfirmstamp());

	        ps.setString(54, baseworkinfo.getRemarks());
            // 新規作成時だけ保存する。UPDATEのSET句には含めず、保存後の設定変更を防ぐ。
            ps.setBoolean(55, baseworkinfo.isFinalInspectionRequired());

	        int result = ps.executeUpdate();

	        if(result != 1){
	            return false;
	        }

	        try(ResultSet rs = ps.getGeneratedKeys()){
	            if(rs.next()){
	                int generatedId = rs.getInt(1);
	                baseworkinfo.setId(generatedId);
	                System.out.println("baseworkinfo の生成ID: " + generatedId);
	            }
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
	
	// ID指定で組立日報の親情報を1件取得する。更新画面とCSV単件出力で使用する。
	public synchronized BaseWorkInfo findOne(int id){

	    BaseWorkInfo baseworkinfo = null;

	    try{
	        this.getConnection();

	        ps = db.prepareStatement("SELECT * FROM baseworkinfo WHERE id=?");
	        ps.setInt(1, id);
	        rs = ps.executeQuery();

	        if(rs.next()){

	            int flag = rs.getInt("flag");
	            String workinghours = rs.getString("workinghours");
	            String status = rs.getString("status");
	            String arrangementnumber = rs.getString("arrangementnumber");

	            DateFormat dateFormat = new SimpleDateFormat("yyyy/MM/dd");
	            String workperformancedate = "";
	            if(rs.getDate("workperformancedate") != null){
	                workperformancedate = dateFormat.format(rs.getDate("workperformancedate"));
	            }

	            String workmannumber = rs.getString("workmannumber");
	            String approver = rs.getString("approver");

	            int plannedquantity = rs.getInt("plannedquantity");
	            int productionoutput = rs.getInt("productionoutput");
	            String partnumber = rs.getString("partnumber");
	            String productname = rs.getString("productname");
	            String colornumber = rs.getString("colornumber");

	            float targetworktime = rs.getFloat("targetworktime");

	            float setuptime = rs.getFloat("setuptime");
	            java.sql.Time setupstarttime = rs.getTime("setupstarttime");
	            java.sql.Time setupendtime = rs.getTime("setupendtime");

	            float worktime = rs.getFloat("worktime");
	            java.sql.Time workstarttime1 = rs.getTime("workstarttime");
	            java.sql.Time workendtime1 = rs.getTime("workendtime");

	            float cleanuptime = rs.getFloat("cleanuptime");
	            java.sql.Time cleanupstarttime = rs.getTime("cleanupstarttime");
	            java.sql.Time cleanupendtime = rs.getTime("cleanupendtime");

	            java.sql.Time firstlastinspectionstarttime1 = rs.getTime("firstlastinspectionstarttime1");
	            java.sql.Time firstlastinspectionendtime1 = rs.getTime("firstlastinspectionendtime1");
	            float firstlastinspectiontime1 = rs.getFloat("firstlastinspectiontime1");

	            java.sql.Time firstlastinspectionstarttime2 = rs.getTime("firstlastinspectionstarttime2");
	            java.sql.Time firstlastinspectionendtime2 = rs.getTime("firstlastinspectionendtime2");
	            float firstlastinspectiontime2 = rs.getFloat("firstlastinspectiontime2");

	            java.sql.Time firstlastinspectionstarttime3 = rs.getTime("firstlastinspectionstarttime3");
	            java.sql.Time firstlastinspectionendtime3 = rs.getTime("firstlastinspectionendtime3");
	            float firstlastinspectiontime3 = rs.getFloat("firstlastinspectiontime3");

	            float totaltime = rs.getFloat("totaltime");

	            String startupinspection = rs.getString("startupinspection");
	            String inspector = rs.getString("inspector");

	            String confirmstamp = rs.getString("appearanceconfirmation");
	            String remarks = rs.getString("remarks");

	            baseworkinfo = new BaseWorkInfo(
	                    id,flag,workinghours,status,arrangementnumber,workperformancedate,workmannumber,approver,
	                    plannedquantity,productionoutput,partnumber,productname,colornumber,targetworktime,
	                    setuptime,setupstarttime,setupendtime,
	                    worktime,workstarttime1,workendtime1,
	                    cleanuptime,cleanupstarttime,cleanupendtime,
	                    firstlastinspectionstarttime1,firstlastinspectionendtime1,firstlastinspectiontime1,
	                    firstlastinspectionstarttime2,firstlastinspectionendtime2,firstlastinspectiontime2,
	                    firstlastinspectionstarttime3,firstlastinspectionendtime3,firstlastinspectiontime3,
	                    totaltime,startupinspection,inspector,remarks
	            );
	            baseworkinfo.setConfirmstamp(confirmstamp);
            readAdditionalWorkTimes(rs, baseworkinfo);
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

	    return baseworkinfo;
	}
	
	// 組立日報の親情報を更新する。子テーブルはServlet側で削除後に再登録する。
	public synchronized boolean updateOne(BaseWorkInfo baseworkinfo){

	    try{
	        this.getConnection();

	        ps = db.prepareStatement(
	                "UPDATE baseworkinfo SET " +
	                "flag=?,workinghours=?,status=?,arrangementnumber=?,workperformancedate=?,workmannumber=?,approver=?," +
	                "plannedquantity=?,productionoutput=?,partnumber=?,productname=?,colornumber=?,targetworktime=?," +
	                "setuptime=?,setupstarttime=?,setupendtime=?," +
	                "worktime=?,worktype1=?,workstarttime=?,workendtime=?,workworker1=?," +
	                "worktype2=?,workstarttime2=?,workendtime2=?,workworker2=?," +
	                "worktype3=?,workstarttime3=?,workendtime3=?,workworker3=?," +
	                "worktype4=?,workstarttime4=?,workendtime4=?,workworker4=?," +
	                "worktype5=?,workstarttime5=?,workendtime5=?,workworker5=?," +
	                "cleanuptime=?,cleanupstarttime=?,cleanupendtime=?," +
	                "firstlastinspectionstarttime1=?,firstlastinspectionendtime1=?,firstlastinspectiontime1=?," +
	                "firstlastinspectionstarttime2=?,firstlastinspectionendtime2=?,firstlastinspectiontime2=?," +
	                "firstlastinspectionstarttime3=?,firstlastinspectionendtime3=?,firstlastinspectiontime3=?," +
	                "totaltime=?,startupinspection=?,inspector=?,appearanceconfirmation=?,remarks=? " +
	                "WHERE id=?"
	        );

	        ps.setInt(1, baseworkinfo.getFlag());
	        ps.setString(2, baseworkinfo.getWorkinghours());
	        ps.setString(3, baseworkinfo.getStatus());
	        ps.setString(4, baseworkinfo.getArrangementnumber());
	        setDateStringOrNull(ps, 5, baseworkinfo.getWorkperformancedate());
	        ps.setString(6, baseworkinfo.getWorkmannumber());
	        ps.setString(7, baseworkinfo.getApprover());

	        ps.setInt(8, baseworkinfo.getPlannedquantity());
	        ps.setInt(9, baseworkinfo.getProductionoutput());
	        ps.setString(10, baseworkinfo.getPartnumber());
	        ps.setString(11, baseworkinfo.getProductname());
	        ps.setString(12, baseworkinfo.getColornumber());
	        ps.setFloat(13, baseworkinfo.getTargetworktime());

	        ps.setFloat(14, baseworkinfo.getSetuptime());
	        ps.setTime(15, baseworkinfo.getSetupstarttime());
	        ps.setTime(16, baseworkinfo.getSetupendtime());

	        ps.setFloat(17, baseworkinfo.getWorktime());
	        bindWorkTimes(ps, baseworkinfo);

	        ps.setFloat(38, baseworkinfo.getCleanuptime());
	        ps.setTime(39, baseworkinfo.getCleanupstarttime());
	        ps.setTime(40, baseworkinfo.getCleanupendtime());

	        ps.setTime(41, baseworkinfo.getFirstlastinspectionstarttime1());
	        ps.setTime(42, baseworkinfo.getFirstlastinspectionendtime1());
	        ps.setFloat(43, baseworkinfo.getFirstlastinspectiontime1());

	        ps.setTime(44, baseworkinfo.getFirstlastinspectionstarttime2());
	        ps.setTime(45, baseworkinfo.getFirstlastinspectionendtime2());
	        ps.setFloat(46, baseworkinfo.getFirstlastinspectiontime2());

	        ps.setTime(47, baseworkinfo.getFirstlastinspectionstarttime3());
	        ps.setTime(48, baseworkinfo.getFirstlastinspectionendtime3());
	        ps.setFloat(49, baseworkinfo.getFirstlastinspectiontime3());

	        ps.setFloat(50, baseworkinfo.getTotaltime());

	        ps.setString(51, baseworkinfo.getStartupinspection());
	        ps.setString(52, baseworkinfo.getInspector());
	        ps.setString(53, baseworkinfo.getConfirmstamp());

	        ps.setString(54, baseworkinfo.getRemarks());

	        ps.setInt(55, baseworkinfo.getId());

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
	
	// 一覧画面のキーワード検索。状態、手配番号、日付、担当者、品番、備考などを横断検索する。
	public synchronized List<BaseWorkInfo> searchOne(String search) {

	    List<BaseWorkInfo> baseworkinfoList = new ArrayList<>();
	    DateFormat dateFormat = new SimpleDateFormat("yyyy/MM/dd");

	    try {
	        this.getConnection();

	        String[] columns = {
	                "status",
	                "workinghours",
	                "arrangementnumber",
	                "DATE_FORMAT(workperformancedate, '%Y/%m/%d')",
	                "workmannumber",
	                "partnumber",
	                "colornumber",
	                "productname",
	                "remarks"
	        };

	        StringBuilder sql = new StringBuilder("SELECT * FROM baseworkinfo WHERE ");
	        sql.append(NOT_EMPTY_LIST_ROW_CONDITION);
	        sql.append(" AND (");
	        sql.append(String.join(" LIKE ? OR ", columns)).append(" LIKE ?");
	        sql.append(")");

	        ps = db.prepareStatement(sql.toString());

	        String pattern = "%" + search + "%";
	        for (int i = 1; i <= columns.length; i++) {
	            ps.setString(i, pattern);
	        }

	        rs = ps.executeQuery();

	        while(rs.next()){

	            int id = rs.getInt("id");
	            int flag = rs.getInt("flag");
	            String workinghours = rs.getString("workinghours");
	            String status = rs.getString("status");
	            String arrangementnumber = rs.getString("arrangementnumber");

	            String workperformancedate = "";
	            if(rs.getDate("workperformancedate") != null){
	                workperformancedate = dateFormat.format(rs.getDate("workperformancedate"));
	            }

	            String workmannumber = rs.getString("workmannumber");
	            String approver = rs.getString("approver");

	            int plannedquantity = rs.getInt("plannedquantity");
	            int productionoutput = rs.getInt("productionoutput");
	            String partnumber = rs.getString("partnumber");
	            String productname = rs.getString("productname");
	            String colornumber = rs.getString("colornumber");

	            float targetworktime = rs.getFloat("targetworktime");

	            float setuptime = rs.getFloat("setuptime");
	            java.sql.Time setupstarttime = rs.getTime("setupstarttime");
	            java.sql.Time setupendtime = rs.getTime("setupendtime");

	            float worktime = rs.getFloat("worktime");
	            java.sql.Time workstarttime1 = rs.getTime("workstarttime");
	            java.sql.Time workendtime1 = rs.getTime("workendtime");

	            float cleanuptime = rs.getFloat("cleanuptime");
	            java.sql.Time cleanupstarttime = rs.getTime("cleanupstarttime");
	            java.sql.Time cleanupendtime = rs.getTime("cleanupendtime");

	            java.sql.Time firstlastinspectionstarttime1 = rs.getTime("firstlastinspectionstarttime1");
	            java.sql.Time firstlastinspectionendtime1 = rs.getTime("firstlastinspectionendtime1");
	            float firstlastinspectiontime1 = rs.getFloat("firstlastinspectiontime1");

	            java.sql.Time firstlastinspectionstarttime2 = rs.getTime("firstlastinspectionstarttime2");
	            java.sql.Time firstlastinspectionendtime2 = rs.getTime("firstlastinspectionendtime2");
	            float firstlastinspectiontime2 = rs.getFloat("firstlastinspectiontime2");

	            java.sql.Time firstlastinspectionstarttime3 = rs.getTime("firstlastinspectionstarttime3");
	            java.sql.Time firstlastinspectionendtime3 = rs.getTime("firstlastinspectionendtime3");
	            float firstlastinspectiontime3 = rs.getFloat("firstlastinspectiontime3");

	            float totaltime = rs.getFloat("totaltime");

	            String startupinspection = rs.getString("startupinspection");
	            String inspector = rs.getString("inspector");

	            String confirmstamp = rs.getString("appearanceconfirmation");
	            String remarks = rs.getString("remarks");

	            BaseWorkInfo baseworkinfo = new BaseWorkInfo(
	                    id,flag,workinghours,status,arrangementnumber,workperformancedate,workmannumber,approver,
	                    plannedquantity,productionoutput,partnumber,productname,colornumber,targetworktime,
	                    setuptime,setupstarttime,setupendtime,
	                    worktime,workstarttime1,workendtime1,
	                    cleanuptime,cleanupstarttime,cleanupendtime,
	                    firstlastinspectionstarttime1,firstlastinspectionendtime1,firstlastinspectiontime1,
	                    firstlastinspectionstarttime2,firstlastinspectionendtime2,firstlastinspectiontime2,
	                    firstlastinspectionstarttime3,firstlastinspectionendtime3,firstlastinspectiontime3,
	                    totaltime,startupinspection,inspector,remarks
	            );
	            baseworkinfo.setConfirmstamp(confirmstamp);
            readAdditionalWorkTimes(rs, baseworkinfo);

	            baseworkinfoList.add(baseworkinfo);
	        }

	    } catch (SQLException | NamingException e) {
            // 取得失敗を0件、保存失敗を成功と扱わず、上位のエラー処理・ロールバックへ渡す。
            throw new IllegalStateException("DB処理に失敗しました。", e);
        } finally {
	        this.disconnect();
	    }

	    return baseworkinfoList;
	}

	// 組立日報1件をCSV出力する。状態が承認以外の場合は出力しない。
	public synchronized void downloadOne(int id) throws IOException {
		BaseWorkInfo baseworkinfo = findOne(id);

		if (baseworkinfo != null && isCsvOutputAllowed(baseworkinfo)) {
			writeBaseWorkCsv(baseworkinfo);
		}
	}

	// 選択された日報を1件ずつ別CSVで出力する。AS_日付_手配番号_日勤夜勤区分を基本名とし、重複時は連番を付ける。
	public synchronized void downloadSelected(String[] selectedIds) throws IOException {
		if (selectedIds != null) {
			for (String idStr : selectedIds) {
				try {
					BaseWorkInfo baseworkinfo = findOne(Integer.parseInt(idStr));
					if (baseworkinfo != null && isCsvOutputAllowed(baseworkinfo)) {
						writeBaseWorkCsv(baseworkinfo);
					}
				} catch (NumberFormatException e) {
					e.printStackTrace();
				}
			}
		}
	}

	// 親情報とA～O明細をCSVへ書き出す。
	// A～Oは横展開せず、1つのCSV内で明細行として出力する。
	private void writeBaseWorkCsv(BaseWorkInfo baseworkinfo) throws IOException {
		String fileName = generateFileName(baseworkinfo);

		String filePath = "/var/samba/Data_Transfer/DailyAssemblyWork_tomcat/Download_Files/"+ fileName;

		//<!-- UM425QA-KIR915W -->
		//<!-- DESKTOP-KBUH9GC -->
		//<!-- String filePath = "."+ fileName; -->

		//<!-- Raspberry Pi(127.0.0.1 ) -->
		//<!-- Raspberry Pi(127.0.0.1 ) -->
		//<!-- Raspberry Pi(127.0.0.1 ) -->
		//<!-- String filePath = "/var/samba/Data_Transfer/DailyAssemblyWork_tomcat/Download_Files/"+ fileName; -->

		try (PrintWriter csvWriter = createUniqueCsvWriter(Path.of(filePath))) {
			writeCsvRow(csvWriter, createBaseWorkCsvHeaderV2());

			for (List<String> row : createBaseWorkCsvRows(baseworkinfo)) {
				writeCsvRow(csvWriter, row);
			}
			// PrintWriterが保持する書き込みエラーを確認し、保存失敗を呼び出し元へ通知する。
			if (csvWriter.checkError()) {
				throw new IOException("日報CSVの書き込みに失敗しました。");
			}
		}
	}

	// ------------------------------------------------------------
	// 処理概要：既存の日報CSVを上書きせず、新しいファイルの書き込み先を開く
	// 目的　　：同じ作業日・手配番号・勤務区分の実績をすべて保存する
	// 引数　　：従来の保存先と基本ファイル名（.csv）
	// 戻り値　：Shift-JISのライター。呼び出し元で必ずクローズする
	// ------------------------------------------------------------
	private PrintWriter createUniqueCsvWriter(Path originalPath) throws IOException {
		// 呼び出し元が生成した.csv名を使用する。親フォルダは変えず、重複時だけ拡張子の前に連番を付ける。
		String fileName = originalPath.getFileName().toString();
		String baseName = fileName.substring(0, fileName.length() - ".csv".length());
		Path candidate = originalPath;
		for (long sequence = 1; ; sequence++) {
			try {
				// 存在確認と新規作成を一度に行い、別リクエストとの同時出力でも上書きを防ぐ。
				return new PrintWriter(Files.newBufferedWriter(candidate, Charset.forName("Shift-JIS"),
						StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE));
			} catch (FileAlreadyExistsException e) {
				// 同名の場合だけ末尾に_1、_2…を付けて再試行する。他の保存エラーは呼び出し元へ返す。
				candidate = originalPath.resolveSibling(baseName + "_" + sequence + ".csv");
			}
		}
	}

	// ------------------------------------------------------------
	// 処理概要：組立日報CSVのヘッダーを作成する
	// 目的　　：dailyMoldingWork側の取込仕様に合わせ、親情報＋明細A～Oを行分けで出力する
	// 注意点　：品番・品名は製品行の構成品番・構成品名列に出力し、列構成自体は変更しない
	// ------------------------------------------------------------
	private List<String> createBaseWorkCsvHeaderV2() {
		List<String> header = new ArrayList<>();

		header.add("フラグ");
		header.add("手配番号");
		header.add("作業実績日");
		header.add("作業担当者");
		header.add("日勤夜勤区分");
		header.add("良品数");
		header.add("合計不良数");
		header.add("作業工数");
        header.add("機械時間");
        header.add("機械コード");
		header.add("構成品番");
		header.add("構成品名");
		header.add("備考");

		// 1～6は不良分類の枠数であり、構成部品の区分A～Oの列数とは独立したCSV仕様。
		for (int i = 1; i <= 6; i++) {
			header.add("A不良分類コード" + i);
			header.add("A不良数" + i);
			header.add("B不良分類コード" + i);
			header.add("B不良数" + i);
		}

		return header;
	}

	// ------------------------------------------------------------
	// 処理概要：組立日報CSVの製品行と構成部品の明細行を作成する
	// 目的　　：先頭の製品行に良品数・作業工数・備考をまとめ、その後にA～Oを1明細1行で出力する
	// 注意点　：既存のA～F明細は維持し、G～Oは保存されている明細だけ追加する
	// ------------------------------------------------------------
	private List<List<String>> createBaseWorkCsvRows(BaseWorkInfo baseworkinfo) {
		List<List<String>> rows = new ArrayList<>();

		Map<String, AssemblyDefectInfo> defectMap =
				toDefectMap(new AssemblyDefectDAO().findAll(baseworkinfo.getId()));
		Map<String, WorkCompletionInfo> completionMap =
				toCompletionMap(new WorkCompletionDAO().findAll(baseworkinfo.getId()));
		Map<String, WorkPreparationInfo> preparationMap =
				toPreparationMap(new WorkPreparationDAO().findAll(baseworkinfo.getId()));

		String workerPin = findWorkerPinByName(baseworkinfo.getWorkmannumber());

		// ヘッダー直後に製品を1行追加し、構成部品とは分けて親日報の実績を出力する。
		rows.add(createBaseWorkCsvProductRow(baseworkinfo, workerPin));

		for (String label : new String[] {"A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K", "L", "M", "N", "O"}) {
            // 不良分類コード1～6というCSV列構成は変えず、追加した構成部品を行として出力する。
            if (label.compareTo("G") >= 0 && !preparationMap.containsKey(label)
                    && !completionMap.containsKey(label) && !defectMap.containsKey(label)) {
                continue;
            }
			AssemblyDefectInfo defectInfo = defectMap.get(label);
			List<String[]> originalDefectPairs = createOriginalDefectPairs(defectInfo);

			WorkCompletionInfo completionInfo = completionMap.get(label);
			WorkPreparationInfo preparationInfo = preparationMap.get(label);
			List<String> row = new ArrayList<>();

			// 共通列：各明細行の先頭に親日報情報を必ず出力する
			row.add(value(baseworkinfo.getFlag()));
			row.add(value(baseworkinfo.getArrangementnumber()));
			row.add(toCsvDateValue(baseworkinfo.getWorkperformancedate()));
			row.add(value(workerPin));
			row.add(value(baseworkinfo.getWorkinghours()));

			// 良品数・作業工数は製品行で出力済みのため、構成部品行はすべて0として重複取込を防ぐ。
			row.add("0");
			row.add(value(completionInfo == null ? totalDefectQuantity(originalDefectPairs) : completionInfo.getDefectivequantity()));
			row.add("0");
	        // 機械時間・機械コードは組付け日報側に対応項目がないため空欄で出力する。
	        row.add("");
	        row.add("");
			// 構成品番・構成品名は作業前準備のA～O明細から取得する。
			row.add(value(preparationInfo == null ? null : preparationInfo.getComponentpartnumber()));
			row.add(value(preparationInfo == null ? null : preparationInfo.getComponentproductname()));
			// 日報全体の備考は製品行だけに出力し、構成部品行には繰り返さない。
			row.add("");

			// ヘッダーに合わせ、枠ごとに原不良(A)・加工不良(B)の順でコード・数量を出力する。
			// A・Bともに枠4～6は現行DBに保持元がないため空欄。
			for (String[] pair : originalDefectPairs) {
				row.add(pair[0]);
				row.add(pair[1]);
			}

			rows.add(row);
		}

		return rows;
	}

	// ------------------------------------------------------------
	// 処理概要：ヘッダー直後に出力する製品本体の行を作成する
	// 目的　　：従来の先頭明細に出していた良品数・作業工数と、日報の備考を製品に集約する
	// 引数　　：baseworkinfoは親日報、workerPinは作業担当者名から取得したPIN
	// 戻り値　：既存ヘッダーと同じ列順・列数の製品行。不良情報は構成部品行だけに出力する
	// ------------------------------------------------------------
	private List<String> createBaseWorkCsvProductRow(BaseWorkInfo baseworkinfo, String workerPin) {
		List<String> row = new ArrayList<>();
		row.add(value(baseworkinfo.getFlag()));
		row.add(value(baseworkinfo.getArrangementnumber()));
		row.add(toCsvDateValue(baseworkinfo.getWorkperformancedate()));
		row.add(value(workerPin));
		row.add(value(baseworkinfo.getWorkinghours()));
		row.add(value(baseworkinfo.getProductionoutput()));
		// 構成部品の不良を製品行に重複計上しないため、合計不良数は0にする。
		row.add("0");
		row.add(value(baseworkinfo.getTotaltime()));
		// 機械時間・機械コードは対応項目がないため、従来どおり空欄にする。
		row.add("");
		row.add("");
		row.add(value(baseworkinfo.getPartnumber()));
		row.add(value(baseworkinfo.getProductname()));
		// 未入力の備考はvalueで空欄にし、文字列nullを出力しない。
		row.add(value(baseworkinfo.getRemarks()));
		// 製品行にはA・Bの不良分類コード・不良数を入れず、既存の6枠24列を空欄で確保する。
		for (int i = 1; i <= 6; i++) {
			row.add("");
			row.add("");
			row.add("");
			row.add("");
		}
		return row;
	}

	// CSVヘッダーを作成する。A～F列の子情報は同じ列セットを繰り返す。
	private List<String> createBaseWorkCsvHeader() {
		List<String> header = new ArrayList<>();

		header.add("フラグ");
		header.add("日勤夜勤区分");
		header.add("状態");
		header.add("手配番号");
		header.add("作業実績日");
		header.add("作業担当者");
		header.add("承認者");
		header.add("生産予定数");
		header.add("出来高数");
		header.add("品番");
		header.add("品名");
		header.add("カラー");
		header.add("目標作業時間");
		header.add("段取時間");
		header.add("段取開始時刻");
		header.add("段取終了時刻");
		header.add("作業時間");
		header.add("作業開始時刻");
		header.add("作業終了時刻");
		header.add("片付け時間");
		header.add("片付け開始時刻");
		header.add("片付け終了時刻");
		header.add("初物終物検査開始時刻1");
		header.add("初物終物検査終了時刻1");
		header.add("初物終物検査時間1");
		header.add("初物終物検査開始時刻2");
		header.add("初物終物検査終了時刻2");
		header.add("初物終物検査時間2");
		header.add("初物終物検査開始時刻3");
		header.add("初物終物検査終了時刻3");
		header.add("初物終物検査時間3");
		header.add("合計時間");
		header.add("始業点検");
		header.add("点検者");

		for (String label : new String[] {"A", "B", "C", "D", "E", "F"}) {
			header.add(label + "構成品番");
			header.add(label + "構成品名");
			header.add(label + "員数");
			header.add(label + "必要払出数");
			header.add(label + "ロットNo");
			header.add(label + "払出数");
			header.add(label + "払出確認");
			header.add(label + "不良分類A1");
			header.add(label + "不良数A1");
			header.add(label + "不良分類A2");
			header.add(label + "不良数A2");
			header.add(label + "不良分類A3");
			header.add(label + "不良数A3");
			header.add(label + "不良分類B1");
			header.add(label + "不良数B1");
			header.add(label + "不良分類B2");
			header.add(label + "不良数B2");
			header.add(label + "不良分類B3");
			header.add(label + "不良数B3");
			header.add(label + "良品数");
			header.add(label + "不良数");
			header.add(label + "残数");
			header.add(label + "補充数量");
			header.add(label + "合計");
			header.add(label + "数量確認");
			header.add(label + "作業確認");
		}

		header.add("製品外観初物確認");
		header.add("製品外観初物作業者");
		header.add("製品外観初物確認者");
		header.add("製品外観終物確認");
		header.add("製品外観終物作業者");
		header.add("製品外観終物確認者");
		header.add("組立仕様初物確認");
		header.add("組立仕様初物作業者");
		header.add("組立仕様初物確認者");
		header.add("組立仕様終物確認");
		header.add("組立仕様終物作業者");
		header.add("組立仕様終物確認者");
		header.add("梱包仕様初物確認");
		header.add("梱包仕様初物作業者");
		header.add("梱包仕様初物確認者");
		header.add("梱包仕様終物確認");
		header.add("梱包仕様終物作業者");
		header.add("梱包仕様終物確認者");
		header.add("備考");

		return header;
	}

	// 組立日報1件分のCSV行を作成する。子テーブルはA～Fラベルで横展開する。
	private List<String> createBaseWorkCsvRow(BaseWorkInfo baseworkinfo) {
		List<String> row = new ArrayList<>();

		row.add(value(baseworkinfo.getFlag()));
		row.add(value(baseworkinfo.getWorkinghours()));
		row.add(value(baseworkinfo.getStatus()));
		row.add(value(baseworkinfo.getArrangementnumber()));
		row.add(value(baseworkinfo.getWorkperformancedate()));
		row.add(value(baseworkinfo.getWorkmannumber()));
		row.add(value(baseworkinfo.getApprover()));
		row.add(value(baseworkinfo.getPlannedquantity()));
		row.add(value(baseworkinfo.getProductionoutput()));
		row.add(value(baseworkinfo.getPartnumber()));
		row.add(value(baseworkinfo.getProductname()));
		row.add(value(baseworkinfo.getColornumber()));
		row.add(value(baseworkinfo.getTargetworktime()));
		row.add(value(baseworkinfo.getSetuptime()));
		row.add(value(baseworkinfo.getSetupstarttime()));
		row.add(value(baseworkinfo.getSetupendtime()));
		row.add(value(baseworkinfo.getWorktime()));
		row.add(value(baseworkinfo.getWorkstarttime1()));
		row.add(value(baseworkinfo.getWorkendtime1()));
		row.add(value(baseworkinfo.getCleanuptime()));
		row.add(value(baseworkinfo.getCleanupstarttime()));
		row.add(value(baseworkinfo.getCleanupendtime()));
		row.add(value(baseworkinfo.getFirstlastinspectionstarttime1()));
		row.add(value(baseworkinfo.getFirstlastinspectionendtime1()));
		row.add(value(baseworkinfo.getFirstlastinspectiontime1()));
		row.add(value(baseworkinfo.getFirstlastinspectionstarttime2()));
		row.add(value(baseworkinfo.getFirstlastinspectionendtime2()));
		row.add(value(baseworkinfo.getFirstlastinspectiontime2()));
		row.add(value(baseworkinfo.getFirstlastinspectionstarttime3()));
		row.add(value(baseworkinfo.getFirstlastinspectionendtime3()));
		row.add(value(baseworkinfo.getFirstlastinspectiontime3()));
		row.add(value(baseworkinfo.getTotaltime()));
		row.add(value(baseworkinfo.getStartupinspection()));
		row.add(value(baseworkinfo.getInspector()));

		// A～Fの列名で子テーブルを引けるようMap化する。
		Map<String, WorkPreparationInfo> preparationMap = toPreparationMap(new WorkPreparationDAO().findAll(baseworkinfo.getId()));
		Map<String, AssemblyDefectInfo> defectMap = toDefectMap(new AssemblyDefectDAO().findAll(baseworkinfo.getId()));
		Map<String, WorkCompletionInfo> completionMap = toCompletionMap(new WorkCompletionDAO().findAll(baseworkinfo.getId()));
		FinalInspectionInfo finalInspectionInfo = firstFinalInspection(new FinalInspectionDAO().findAll(baseworkinfo.getId()));

		for (String label : new String[] {"A", "B", "C", "D", "E", "F"}) {
			WorkPreparationInfo preparationInfo = preparationMap.get(label);
			AssemblyDefectInfo defectInfo = defectMap.get(label);
			WorkCompletionInfo completionInfo = completionMap.get(label);

			addPreparationColumns(row, preparationInfo);
			addDefectColumns(row, defectInfo);
			addCompletionColumns(row, completionInfo);
		}

		addFinalInspectionColumns(row, finalInspectionInfo);
		row.add(value(baseworkinfo.getRemarks()));

		return row;
	}

	// 作業前準備をcolumnlabelで参照できるMapへ変換する。A～Oの飛び飛びの区分もラベルで対応する。
	private Map<String, WorkPreparationInfo> toPreparationMap(List<WorkPreparationInfo> list) {
		Map<String, WorkPreparationInfo> map = new HashMap<>();
		for (WorkPreparationInfo info : list) {
			map.put(info.getColumnlabel(), info);
		}
		return map;
	}

	// 組立不良をcolumnlabelで参照できるMapへ変換する。構成部品の区分A～Oをキーにする。
	private Map<String, AssemblyDefectInfo> toDefectMap(List<AssemblyDefectInfo> list) {
		Map<String, AssemblyDefectInfo> map = new HashMap<>();
		for (AssemblyDefectInfo info : list) {
			map.put(info.getColumnlabel(), info);
		}
		return map;
	}

	// 作業終了後数量確認をcolumnlabelで参照できるMapへ変換する。構成部品の区分A～Oをキーにする。
	private Map<String, WorkCompletionInfo> toCompletionMap(List<WorkCompletionInfo> list) {
		Map<String, WorkCompletionInfo> map = new HashMap<>();
		for (WorkCompletionInfo info : list) {
			map.put(info.getColumnlabel(), info);
		}
		return map;
	}

	// 初物・終物確認は親IDにつき1件想定のため、先頭要素だけ使用する。
	private FinalInspectionInfo firstFinalInspection(List<FinalInspectionInfo> list) {
		if (list == null || list.isEmpty()) {
			return null;
		}
		return list.get(0);
	}

	// 作業前準備のA～F列セットをCSV行へ追加する。
	private void addPreparationColumns(List<String> row, WorkPreparationInfo info) {
		row.add(value(info == null ? null : info.getComponentpartnumber()));
		row.add(value(info == null ? null : info.getComponentproductname()));
		row.add(value(info == null ? null : info.getQuantity()));
		row.add(value(info == null ? null : info.getRequiredissuequantity()));
		row.add(value(info == null ? null : info.getLotno()));
		row.add(value(info == null ? null : info.getIssuedquantity()));
		row.add(value(info == null ? null : info.getRequiredissuequantityconfirmation()));
	}

	// 組立不良のA～F列セットをCSV行へ追加する。
	private void addDefectColumns(List<String> row, AssemblyDefectInfo info) {
		row.add(value(info == null ? null : info.getDefectclassificationcodeA1()));
		row.add(value(info == null ? null : info.getNumberdefectsA1()));
		row.add(value(info == null ? null : info.getDefectclassificationcodeA2()));
		row.add(value(info == null ? null : info.getNumberdefectsA2()));
		row.add(value(info == null ? null : info.getDefectclassificationcodeA3()));
		row.add(value(info == null ? null : info.getNumberdefectsA3()));
		row.add(value(info == null ? null : info.getDefectclassificationcodeB1()));
		row.add(value(info == null ? null : info.getNumberdefectsB1()));
		row.add(value(info == null ? null : info.getDefectclassificationcodeB2()));
		row.add(value(info == null ? null : info.getNumberdefectsB2()));
		row.add(value(info == null ? null : info.getDefectclassificationcodeB3()));
		row.add(value(info == null ? null : info.getNumberdefectsB3()));
	}

	// 作業終了後数量確認のA～F列セットをCSV行へ追加する。
	private void addCompletionColumns(List<String> row, WorkCompletionInfo info) {
		row.add(value(info == null ? null : info.getGoodquantity()));
		row.add(value(info == null ? null : info.getDefectivequantity()));
		row.add(value(info == null ? null : info.getRemainingquantity()));
		row.add(value(info == null ? null : info.getReplenishmentquantity()));
		row.add(value(info == null ? null : info.getTotal()));
		row.add(value(info == null ? null : info.getQuantityconfirmation()));
		row.add(value(info == null ? null : info.getWorkconfirmation()));
	}

	// 初物・終物確認の列セットをCSV行へ追加する。
	private void addFinalInspectionColumns(List<String> row, FinalInspectionInfo info) {
		row.add(value(info == null ? null : info.getProductappearanceInitialCheck()));
		row.add(value(info == null ? null : info.getProductappearanceInitialWorker()));
		row.add(value(info == null ? null : info.getProductappearanceInitialChecker()));
		row.add(value(info == null ? null : info.getProductappearanceFinalCheck()));
		row.add(value(info == null ? null : info.getProductappearanceFinalWorker()));
		row.add(value(info == null ? null : info.getProductappearanceFinalChecker()));
		row.add(value(info == null ? null : info.getAssemblyspecificationInitialCheck()));
		row.add(value(info == null ? null : info.getAssemblyspecificationInitialWorker()));
		row.add(value(info == null ? null : info.getAssemblyspecificationInitialChecker()));
		row.add(value(info == null ? null : info.getAssemblyspecificationFinalCheck()));
		row.add(value(info == null ? null : info.getAssemblyspecificationFinalWorker()));
		row.add(value(info == null ? null : info.getAssemblyspecificationFinalChecker()));
		row.add(value(info == null ? null : info.getPackingspecificationInitialCheck()));
		row.add(value(info == null ? null : info.getPackingspecificationInitialWorker()));
		row.add(value(info == null ? null : info.getPackingspecificationInitialChecker()));
		row.add(value(info == null ? null : info.getPackingspecificationFinalCheck()));
		row.add(value(info == null ? null : info.getPackingspecificationFinalWorker()));
		row.add(value(info == null ? null : info.getPackingspecificationFinalChecker()));
	}

	// ------------------------------------------------------------
	// 処理概要：1区分の明細に紐づく不良分類コード・不良数をCSV用配列へ変換する
	// 目的　　：画面表示用の名称付きコードを、取込先仕様の数字コードだけに統一する
	// 注意点　：コードが未入力の場合は、対応する不良数も空欄として出力する
	// ------------------------------------------------------------
	private List<String[]> createOriginalDefectPairs(AssemblyDefectInfo info) {
		List<String[]> pairs = new ArrayList<>();

		if (info == null) {
			addBlankDefectPairs(pairs, 12);
			return pairs;
		}

		// 原不良(A)：画面のA1～A3をCSVの不良分類コード1～3へ出力する
		// 加工不良(B)：画面のB1～B3をCSVの不良分類コード1～3へ出力する
		addDefectPair(pairs, info.getDefectclassificationcodeA1(), info.getNumberdefectsA1());
		addDefectPair(pairs, info.getDefectclassificationcodeB1(), info.getNumberdefectsB1());
		addDefectPair(pairs, info.getDefectclassificationcodeA2(), info.getNumberdefectsA2());
		addDefectPair(pairs, info.getDefectclassificationcodeB2(), info.getNumberdefectsB2());
		addDefectPair(pairs, info.getDefectclassificationcodeA3(), info.getNumberdefectsA3());
		addDefectPair(pairs, info.getDefectclassificationcodeB3(), info.getNumberdefectsB3());

		// 原不良(A)：CSV列4～6は現行DBに保持元がないため空欄で出力する
		// 加工不良(B)：CSV列4～6は現行DBに保持元がないため空欄で出力する
		addBlankDefectPairs(pairs, 6);
		return pairs;
	}

	private List<String[]> createDefectPairs(AssemblyDefectInfo info) {
		List<String[]> pairs = new ArrayList<>();

		if (info == null) {
			for (int i = 0; i < 6; i++) {
				pairs.add(new String[] {"", ""});
			}
			return pairs;
		}

		addDefectPair(pairs, info.getDefectclassificationcodeA1(), info.getNumberdefectsA1());
		addDefectPair(pairs, info.getDefectclassificationcodeA2(), info.getNumberdefectsA2());
		addDefectPair(pairs, info.getDefectclassificationcodeA3(), info.getNumberdefectsA3());
		addDefectPair(pairs, info.getDefectclassificationcodeB1(), info.getNumberdefectsB1());
		addDefectPair(pairs, info.getDefectclassificationcodeB2(), info.getNumberdefectsB2());
		addDefectPair(pairs, info.getDefectclassificationcodeB3(), info.getNumberdefectsB3());

		return pairs;
	}

	// 保持元がないCSV列はコード・数量とも空欄でそろえる
	private void addBlankDefectPairs(List<String[]> pairs, int count) {
		for (int i = 0; i < count; i++) {
			pairs.add(new String[] {"", ""});
		}
	}

	// 不良分類コードが未入力の場合、不良数だけ残って取込先で誤判定されないよう不良数も空欄にする
	private void addDefectPair(List<String[]> pairs, String code, int quantity) {
		String codeNumber = toDefectCodeNumber(code);

		if (codeNumber.equals("")) {
			pairs.add(new String[] {"", ""});
			return;
		}

		pairs.add(new String[] {codeNumber, value(quantity)});
	}

	// 名称付き不良分類コードから、先頭の数字コード部分だけを抜き出す
	private String toDefectCodeNumber(String code) {
		if (code == null) {
			return "";
		}

		String normalized = code.trim();
		if (normalized.equals("")) {
			return "";
		}

		int halfColonIndex = normalized.indexOf(":");
		int fullColonIndex = normalized.indexOf("：");
		int delimiterIndex = -1;

		if (halfColonIndex >= 0 && fullColonIndex >= 0) {
			delimiterIndex = Math.min(halfColonIndex, fullColonIndex);
		} else if (halfColonIndex >= 0) {
			delimiterIndex = halfColonIndex;
		} else if (fullColonIndex >= 0) {
			delimiterIndex = fullColonIndex;
		}

		if (delimiterIndex >= 0) {
			normalized = normalized.substring(0, delimiterIndex).trim();
		}

		return normalized.replaceAll("[^0-9]", "");
	}

	// 1区分の明細の不良分類コード1～6に1つでも入力があるか判定する
	private boolean hasAnyDefectCode(List<String[]> defectPairs) {
		for (String[] pair : defectPairs) {
			if (pair[0] != null && !pair[0].equals("")) {
				return true;
			}
		}

		return false;
	}

	// 完了情報がない場合の保険として、不良分類コードがある不良数だけを合計する
	private int totalDefectQuantity(List<String[]> defectPairs) {
		int total = 0;

		for (String[] pair : defectPairs) {
			if (pair[0] == null || pair[0].equals("") || pair[1] == null || pair[1].equals("")) {
				continue;
			}

			try {
				total += Integer.parseInt(pair[1]);
			} catch (NumberFormatException e) {
				System.out.println("DEBUG : CSV不良数の数値変換をスキップしました。value=" + pair[1]);
			}
		}

		return total;
	}

	// 作業実績日はCSV取込側の見やすさに合わせ、yyyy/MM/dd形式へ寄せる
	private String toCsvDateValue(String value) {
		if (value == null) {
			return "";
		}

		return value.trim().replace("-", "/");
	}

	// ------------------------------------------------------------
	// 処理概要：作業担当者名からuser_master.usersのPINを取得する
	// 目的　　：CSV仕様で作業担当者を名前ではなくPINとして出力するため
	// 注意点　：DB定義は変更せず、取得できない場合は既存値を出してCSV出力自体は止めない
	// ------------------------------------------------------------
	private String findWorkerPinByName(String workerName) {
		if (workerName == null || workerName.trim().equals("")) {
			return "";
		}

		String normalizedWorkerName = workerName.trim();

		try {
			this.getConnection();

			ps = db.prepareStatement(
					"SELECT TRIM(pin) AS pin FROM user_master.users " +
					"WHERE TRIM(name) = ? ORDER BY id ASC LIMIT 1"
			);
			ps.setString(1, normalizedWorkerName);
			rs = ps.executeQuery();

			if (rs.next()) {
				String pin = rs.getString("pin");
				if (pin != null && !pin.trim().equals("")) {
					return pin.trim();
				}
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

		return normalizedWorkerName;
	}

	// CSV 1行分を書き込む。各値のエスケープはtoCsvValueへ集約する。
	private void writeCsvRow(PrintWriter csvWriter, List<String> columns) {
		for (int i = 0; i < columns.size(); i++) {
			if (i > 0) {
				csvWriter.print(",");
			}
			csvWriter.print(toCsvValue(columns.get(i)));
		}
		csvWriter.println();
	}

	private String value(Object value) {
		if (value == null) {
			return "";
		}
		return String.valueOf(value);
	}

	// CSV出力可能条件。承認済み以外の一時保存/未承認日報は出力しない。
	private boolean isCsvOutputAllowed(BaseWorkInfo baseworkinfo) {
		return baseworkinfo != null && "承認".equals(baseworkinfo.getStatus());
	}

	// ファイル名に使えない記号を置換する。手配番号などに安全に使う。
	private String toFileNamePart(String value) {
		if (value == null || value.trim().equals("")) {
			return "";
		}
		return value.trim().replaceAll("[\\\\/:*?\"<>|]", "-");
	}

	// CSVの基本名をAS_yyMMdd_手配番号_日勤夜勤区分.csv形式で作成する。重複時の連番は保存時に付ける。
	private String generateFileName(BaseWorkInfo baseworkinfo) {
		return "AS_"
				+ toDateFileNamePart(baseworkinfo.getWorkperformancedate())
				+ "_"
				+ toFileNamePart(baseworkinfo.getArrangementnumber())
				+ "_"
				+ toWorkingHoursFileNamePart(baseworkinfo.getWorkinghours())
				+ ".csv";
	}

	// 日付文字列から数字だけを抜き出し、dailyMoldingWorkと同じyyMMdd形式へ寄せる。
	private String toDateFileNamePart(String value) {
		if (value == null || value.trim().equals("")) {
			return "";
		}
		String digits = value.trim().replaceAll("[^0-9]", "");

		if (digits.length() >= 8) {
			return digits.substring(2, 8);
		}

		return digits;
	}

	// dailyMoldingWorkと同じく、CSVファイル名の日勤夜勤区分は英字表記へ変換する。
	private String toWorkingHoursFileNamePart(String workinghours) {
		if ("日勤".equals(workinghours)) {
			return "Dayshift";
		}

		if ("夜勤".equals(workinghours)) {
			return "Nightshift";
		}
		
		if ("終日".equals(workinghours)) {
			return "Allshift";
		}

		return toFileNamePart(workinghours);
	}

	// CSV値の基本エスケープ。nullは空文字として扱う。
	private String toCsvValue(String value) {
		if (value == null) {
			return "";
		}
		String escaped = value.replace("\"", "\"\"");
		if (escaped.contains(",") || escaped.contains("\"") || escaped.contains("\r") || escaped.contains("\n")) {
			return "\"" + escaped + "\"";
		}

		return escaped;
	}

	// 組立日報の親テーブルを1件削除する。子テーブル削除はServlet側で先に行う。
	public synchronized boolean deleteOne(int id){

		try{
			this.getConnection();
			ps=db.prepareStatement("DELETE FROM baseworkinfo WHERE id=?");
			ps.setInt(1, id);
			int result=ps.executeUpdate();
			if(result != 1){
				return false;
			}
		}catch (SQLException e) {
            // 取得失敗を0件、保存失敗を成功と扱わず、上位のエラー処理・ロールバックへ渡す。
            throw new IllegalStateException("DB処理に失敗しました。", e);
        } catch (NamingException e) {
            // 取得失敗を0件、保存失敗を成功と扱わず、上位のエラー処理・ロールバックへ渡す。
            throw new IllegalStateException("DB処理に失敗しました。", e);
        }finally{
			this.disconnect();
		}
		return true;
	}
	
}
