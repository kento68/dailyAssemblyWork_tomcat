package model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/*
 * 組立日報の親情報を表すモデル。
 * 基本情報、時間情報、点検情報、備考と、子テーブル一覧をまとめて保持する。
 */
public class BaseWorkInfo implements Serializable {

    // 許可値を一箇所にまとめ、Servletの入力検証とDBからの復元で区分の扱いをそろえる。
    // 空文字は未使用の組、breakは旧データの互換性維持に必要な値として残す。
    private static final java.util.Set<String> VALID_WORK_TYPES = java.util.Set.of(
            "", "work", "break", "rest", "lunch", "water", "sick", "other", "wait", "duty", "mold");

    private int id;
    private int flag; // ﾌﾗｸﾞ
    private String workinghours; // 昼夜勤区分。「日勤」（画面は昼勤）・「夜勤」・「終日」を保持する。
    private String status; // 状態

    private String arrangementnumber; // 手配番号
    private String workperformancedate; // 作業実績日
    private String workmannumber; // 作業担当者
    private String approver; // 承認者

    private int plannedquantity; // 生産予定数
    private int productionoutput; // 出来高数
    private String partnumber; // 品番
    private String productname; // 品名
    private String colornumber; // ｶﾗｰﾅﾝﾊﾞｰ
    
    private float targetworktime; // 目標作業時間

    private float setuptime; // 段取時間
    private java.sql.Time setupstarttime; // 段取開始時刻
    private java.sql.Time setupendtime; // 段取終了時刻

    private float worktime; // 作業区分がworkの時間帯だけの合計（時間単位、小数2桁）。休憩・待機・当番対応・成形応援は除外。
    // 各組の開始・終了・作業者を画面と同じ順に保持する。未使用の2～5組はSQL NULL。
    // 作業者は名前マスタの選択値を保持し、未使用・追加前のデータはNULLとする。
    private String worktype1 = ""; // 作業区分1（DB: worktype1）。work=作業、その他は休憩・待機等の区分コード。新規は空文字。
    private java.sql.Time workstarttime1; // 作業開始時刻1（DB: workstarttime）
    private java.sql.Time workendtime1; // 作業終了時刻1（DB: workendtime）
    private String workworker1; // 作業者1（DB: workworker1）。日報全体の担当者とは別に保持する。

    private String worktype2 = ""; // 作業区分2（DB: worktype2）。work=作業、その他は休憩・待機等の区分コード。新規は空文字。
    private java.sql.Time workstarttime2; // 作業開始時刻2（DB: workstarttime2）
    private java.sql.Time workendtime2; // 作業終了時刻2（DB: workendtime2）
    private String workworker2; // 作業者2（DB: workworker2）。日報全体の担当者とは別に保持する。

    private String worktype3 = ""; // 作業区分3（DB: worktype3）。work=作業、その他は休憩・待機等の区分コード。新規は空文字。
    private java.sql.Time workstarttime3; // 作業開始時刻3（DB: workstarttime3）
    private java.sql.Time workendtime3; // 作業終了時刻3（DB: workendtime3）
    private String workworker3; // 作業者3（DB: workworker3）。日報全体の担当者とは別に保持する。

    private String worktype4 = ""; // 作業区分4（DB: worktype4）。work=作業、その他は休憩・待機等の区分コード。新規は空文字。
    private java.sql.Time workstarttime4; // 作業開始時刻4（DB: workstarttime4）
    private java.sql.Time workendtime4; // 作業終了時刻4（DB: workendtime4）
    private String workworker4; // 作業者4（DB: workworker4）。日報全体の担当者とは別に保持する。

    private String worktype5 = ""; // 作業区分5（DB: worktype5）。work=作業、その他は休憩・待機等の区分コード。新規は空文字。
    private java.sql.Time workstarttime5; // 作業開始時刻5（DB: workstarttime5）
    private java.sql.Time workendtime5; // 作業終了時刻5（DB: workendtime5）
    private String workworker5; // 作業者5（DB: workworker5）。日報全体の担当者とは別に保持する。

    private float cleanuptime; // 片付け時間
    private java.sql.Time cleanupstarttime; // 片付け開始時刻
    private java.sql.Time cleanupendtime; // 片付け終了時刻

    private java.sql.Time firstlastinspectionstarttime1; // 初物・終物検査開始時刻1
    private java.sql.Time firstlastinspectionendtime1; // 初物・終物検査終了時刻1
    private float firstlastinspectiontime1; // 初物・終物検査時間1

    private java.sql.Time firstlastinspectionstarttime2; // 初物・終物検査開始時刻2
    private java.sql.Time firstlastinspectionendtime2; // 初物・終物検査終了時刻2
    private float firstlastinspectiontime2; // 初物・終物検査時間2

    private java.sql.Time firstlastinspectionstarttime3; // 初物・終物検査開始時刻3
    private java.sql.Time firstlastinspectionendtime3; // 初物・終物検査終了時刻3
    private float firstlastinspectiontime3; // 初物・終物検査時間3

    private float totaltime; // 合計時間

    private String startupinspection; // 始業点検
    private String inspector; // 点検者
    private String confirmstamp; // 確認印。DBの既存カラム appearanceconfirmation に対応する。

    private String remarks; // 備考

    // 日報単位の③検査時間必須設定（DB: finalinspectionrequired）。新規の既定値は任意。
    private boolean finalInspectionRequired = false;

    // 子テーブル用リスト
    private List<WorkPreparationInfo> workPreparationList = new ArrayList<>();
    private List<AssemblyDefectInfo> assemblyDefectList = new ArrayList<>();
    private List<WorkCompletionInfo> workCompletionList = new ArrayList<>();
    private List<FinalInspectionInfo> finalInspectionList = new ArrayList<>();

    public BaseWorkInfo() {
    }

    public BaseWorkInfo(
            int flag, String workinghours, String status, String arrangementnumber, String workperformancedate, String workmannumber, String approver,
            int plannedquantity, int productionoutput, String partnumber, String productname, String colornumber, float targetworktime,
            float setuptime, java.sql.Time setupstarttime, java.sql.Time setupendtime,
            float worktime, java.sql.Time workstarttime1, java.sql.Time workendtime1,
            float cleanuptime, java.sql.Time cleanupstarttime, java.sql.Time cleanupendtime,
            java.sql.Time firstlastinspectionstarttime1, java.sql.Time firstlastinspectionendtime1, float firstlastinspectiontime1,
            java.sql.Time firstlastinspectionstarttime2, java.sql.Time firstlastinspectionendtime2, float firstlastinspectiontime2,
            java.sql.Time firstlastinspectionstarttime3, java.sql.Time firstlastinspectionendtime3, float firstlastinspectiontime3,
            float totaltime, String startupinspection, String inspector, String remarks
    ) {
        this.flag = flag;
        this.workinghours = workinghours;
        this.status = status;
        this.arrangementnumber = arrangementnumber;
        this.workperformancedate = workperformancedate;
        this.workmannumber = workmannumber;
        this.approver = approver;

        this.plannedquantity = plannedquantity;
        this.productionoutput = productionoutput;
        this.partnumber = partnumber;
        this.productname = productname;
        this.colornumber = colornumber;
        this.targetworktime = targetworktime;

        this.setuptime = setuptime;
        this.setupstarttime = setupstarttime;
        this.setupendtime = setupendtime;

        this.worktime = worktime;
        this.workstarttime1 = workstarttime1;
        this.workendtime1 = workendtime1;

        this.cleanuptime = cleanuptime;
        this.cleanupstarttime = cleanupstarttime;
        this.cleanupendtime = cleanupendtime;

        this.firstlastinspectionstarttime1 = firstlastinspectionstarttime1;
        this.firstlastinspectionendtime1 = firstlastinspectionendtime1;
        this.firstlastinspectiontime1 = firstlastinspectiontime1;

        this.firstlastinspectionstarttime2 = firstlastinspectionstarttime2;
        this.firstlastinspectionendtime2 = firstlastinspectionendtime2;
        this.firstlastinspectiontime2 = firstlastinspectiontime2;

        this.firstlastinspectionstarttime3 = firstlastinspectionstarttime3;
        this.firstlastinspectionendtime3 = firstlastinspectionendtime3;
        this.firstlastinspectiontime3 = firstlastinspectiontime3;

        this.totaltime = totaltime;

        this.startupinspection = startupinspection;
        this.inspector = inspector;
        this.remarks = remarks;
    }

    public BaseWorkInfo(
            int id, int flag, String workinghours, String status, String arrangementnumber, String workperformancedate, String workmannumber, String approver,
            int plannedquantity, int productionoutput, String partnumber, String productname, String colornumber, float targetworktime,
            float setuptime, java.sql.Time setupstarttime, java.sql.Time setupendtime,
            float worktime, java.sql.Time workstarttime1, java.sql.Time workendtime1,
            float cleanuptime, java.sql.Time cleanupstarttime, java.sql.Time cleanupendtime,
            java.sql.Time firstlastinspectionstarttime1, java.sql.Time firstlastinspectionendtime1, float firstlastinspectiontime1,
            java.sql.Time firstlastinspectionstarttime2, java.sql.Time firstlastinspectionendtime2, float firstlastinspectiontime2,
            java.sql.Time firstlastinspectionstarttime3, java.sql.Time firstlastinspectionendtime3, float firstlastinspectiontime3,
            float totaltime, String startupinspection, String inspector, String remarks
    ) {
        this(flag, workinghours, status, arrangementnumber, workperformancedate, workmannumber, approver,
                plannedquantity, productionoutput, partnumber, productname, colornumber,targetworktime,
                setuptime, setupstarttime, setupendtime,
                worktime, workstarttime1, workendtime1,
                cleanuptime, cleanupstarttime, cleanupendtime,
                firstlastinspectionstarttime1, firstlastinspectionendtime1, firstlastinspectiontime1,
                firstlastinspectionstarttime2, firstlastinspectionendtime2, firstlastinspectiontime2,
                firstlastinspectionstarttime3, firstlastinspectionendtime3, firstlastinspectiontime3,
                totaltime,startupinspection, inspector, remarks);

        this.id = id;
    }

	public int getId() {
		return id;
	}

	public void setId(int id) {
		this.id = id;
	}

	public int getFlag() {
		return flag;
	}

	public void setFlag(int flag) {
		this.flag = flag;
	}

	public String getWorkinghours() {
		return workinghours;
	}

	public void setWorkinghours(String workinghours) {
		this.workinghours = workinghours;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public String getArrangementnumber() {
		return arrangementnumber;
	}

	public void setArrangementnumber(String arrangementnumber) {
		this.arrangementnumber = arrangementnumber;
	}

	public String getWorkperformancedate() {
		return workperformancedate;
	}

	public void setWorkperformancedate(String workperformancedate) {
		this.workperformancedate = workperformancedate;
	}

	public String getWorkmannumber() {
		return workmannumber;
	}

	public void setWorkmannumber(String workmannumber) {
		this.workmannumber = workmannumber;
	}

	public String getApprover() {
		return approver;
	}

	public void setApprover(String approver) {
		this.approver = approver;
	}

	public int getPlannedquantity() {
		return plannedquantity;
	}

	public void setPlannedquantity(int plannedquantity) {
		this.plannedquantity = plannedquantity;
	}

	public int getProductionoutput() {
		return productionoutput;
	}

	public void setProductionoutput(int productionoutput) {
		this.productionoutput = productionoutput;
	}

	public String getPartnumber() {
		return partnumber;
	}

	public void setPartnumber(String partnumber) {
		this.partnumber = partnumber;
	}

	public String getProductname() {
		return productname;
	}

	public void setProductname(String productname) {
		this.productname = productname;
	}
	
    public String getColornumber() {
		return colornumber;
	}

	public void setColornumber(String colornumber) {
		this.colornumber = colornumber;
	}
	public float getTargetworktime() {
		return targetworktime;
	}

	public void setTargetworktime(float targetworktime) {
		this.targetworktime = targetworktime;
	}

	public float getSetuptime() {
		return setuptime;
	}

	public void setSetuptime(float setuptime) {
		this.setuptime = setuptime;
	}

	public java.sql.Time getSetupstarttime() {
		return setupstarttime;
	}

	public void setSetupstarttime(java.sql.Time setupstarttime) {
		this.setupstarttime = setupstarttime;
	}

	public java.sql.Time getSetupendtime() {
		return setupendtime;
	}

	public void setSetupendtime(java.sql.Time setupendtime) {
		this.setupendtime = setupendtime;
	}

	public float getWorktime() {
		return worktime;
	}

	public void setWorktime(float worktime) {
		this.worktime = worktime;
	}

    /** 保存時に決定した③検査時間の必須設定を返す。更新時には変更しない。 */
    public boolean isFinalInspectionRequired() { return finalInspectionRequired; }

    /** 新規作成時の管理者設定、またはDBから取得した設定を保持する。 */
    public void setFinalInspectionRequired(boolean value) { finalInspectionRequired = value; }

    /** 組番号1～5の作業・休憩・待機等の区分を返す。未選択は空文字のまま扱う。 */
    public String getWorkType(int period) {
        String value;
        switch (period) {
            case 1: value = worktype1; break;
            case 2: value = worktype2; break;
            case 3: value = worktype3; break;
            case 4: value = worktype4; break;
            case 5: value = worktype5; break;
            default: throw new IllegalArgumentException("作業時間の組番号は1～5です。");
        }
        return value == null ? "" : value;
    }

    /**
     * DBのVARCHAR(5)に収まる区分コードを検証する。breakは過去の休憩記録の読み込み・再保存用。
     * rest=定時休憩、lunch=昼食休憩、water=トイレ・水分補給、sick=体調不良、
     * other=その他休憩、wait=作業待機、duty=当番対応、mold=成形応援。時間合計へ加算するのはworkのみ。
     */
    public static boolean isValidWorkType(String value) {
        return value != null && VALID_WORK_TYPES.contains(value);
    }

    /** 検証済み区分を指定組へ設定する。空欄は未選択、不正な区分は例外として保存を止める。 */
    public void setWorkType(int period, String value) {
        if (value == null) value = "";
        if (!isValidWorkType(value)) {
            throw new IllegalArgumentException("作業区分を選択肢から選んでください。");
        }
        switch (period) {
            case 1: worktype1 = value; break;
            case 2: worktype2 = value; break;
            case 3: worktype3 = value; break;
            case 4: worktype4 = value; break;
            case 5: worktype5 = value; break;
            default: throw new IllegalArgumentException("作業時間の組番号は1～5です。");
        }
    }

    // 各getter/setterは同じ組番号の入力欄とDBカラムに対応する。
    /** 作業1の開始時刻を返す。未入力はnull。 */
    public java.sql.Time getWorkstarttime1() {
        return workstarttime1;
    }

    /** 正規化・検証済みの作業1の開始時刻を設定する。未入力はnullで保持する。 */
    public void setWorkstarttime1(java.sql.Time workstarttime1) {
        this.workstarttime1 = workstarttime1;
    }

    /** 作業1の終了時刻を返す。未入力はnull。 */
    public java.sql.Time getWorkendtime1() {
        return workendtime1;
    }

    /** 正規化・検証済みの作業1の終了時刻を設定する。未入力はnullで保持する。 */
    public void setWorkendtime1(java.sql.Time workendtime1) {
        this.workendtime1 = workendtime1;
    }

    /** 作業2の開始時刻を返す。未入力はnull。 */
    public java.sql.Time getWorkstarttime2() {
        return workstarttime2;
    }

    /** 正規化・検証済みの作業2の開始時刻を設定する。未入力はnullで保持する。 */
    public void setWorkstarttime2(java.sql.Time workstarttime2) {
        this.workstarttime2 = workstarttime2;
    }

    /** 作業2の終了時刻を返す。未入力はnull。 */
    public java.sql.Time getWorkendtime2() {
        return workendtime2;
    }

    /** 正規化・検証済みの作業2の終了時刻を設定する。未入力はnullで保持する。 */
    public void setWorkendtime2(java.sql.Time workendtime2) {
        this.workendtime2 = workendtime2;
    }

    /** 作業3の開始時刻を返す。未入力はnull。 */
    public java.sql.Time getWorkstarttime3() {
        return workstarttime3;
    }

    /** 正規化・検証済みの作業3の開始時刻を設定する。未入力はnullで保持する。 */
    public void setWorkstarttime3(java.sql.Time workstarttime3) {
        this.workstarttime3 = workstarttime3;
    }

    /** 作業3の終了時刻を返す。未入力はnull。 */
    public java.sql.Time getWorkendtime3() {
        return workendtime3;
    }

    /** 正規化・検証済みの作業3の終了時刻を設定する。未入力はnullで保持する。 */
    public void setWorkendtime3(java.sql.Time workendtime3) {
        this.workendtime3 = workendtime3;
    }

    /** 作業4の開始時刻を返す。未入力はnull。 */
    public java.sql.Time getWorkstarttime4() {
        return workstarttime4;
    }

    /** 正規化・検証済みの作業4の開始時刻を設定する。未入力はnullで保持する。 */
    public void setWorkstarttime4(java.sql.Time workstarttime4) {
        this.workstarttime4 = workstarttime4;
    }

    /** 作業4の終了時刻を返す。未入力はnull。 */
    public java.sql.Time getWorkendtime4() {
        return workendtime4;
    }

    /** 正規化・検証済みの作業4の終了時刻を設定する。未入力はnullで保持する。 */
    public void setWorkendtime4(java.sql.Time workendtime4) {
        this.workendtime4 = workendtime4;
    }

    /** 作業5の開始時刻を返す。未入力はnull。 */
    public java.sql.Time getWorkstarttime5() {
        return workstarttime5;
    }

    /** 正規化・検証済みの作業5の開始時刻を設定する。未入力はnullで保持する。 */
    public void setWorkstarttime5(java.sql.Time workstarttime5) {
        this.workstarttime5 = workstarttime5;
    }

    /** 作業5の終了時刻を返す。未入力はnull。 */
    public java.sql.Time getWorkendtime5() {
        return workendtime5;
    }

    /** 正規化・検証済みの作業5の終了時刻を設定する。未入力はnullで保持する。 */
    public void setWorkendtime5(java.sql.Time workendtime5) {
        this.workendtime5 = workendtime5;
    }

    /** 画面上の組番号（1～5）から時刻を取得する。1組目も番号付きフィールドを使用する。 */
    public java.sql.Time getWorkStartTime(int period) {
        switch (period) {
            case 1: return workstarttime1;
            case 2: return workstarttime2;
            case 3: return workstarttime3;
            case 4: return workstarttime4;
            case 5: return workstarttime5;
            default: throw new IllegalArgumentException("作業時間の組番号は1～5です。");
        }
    }

    /** 画面上の組番号（1～5）から時刻を取得する。1組目も番号付きフィールドを使用する。 */
    public java.sql.Time getWorkEndTime(int period) {
        switch (period) {
            case 1: return workendtime1;
            case 2: return workendtime2;
            case 3: return workendtime3;
            case 4: return workendtime4;
            case 5: return workendtime5;
            default: throw new IllegalArgumentException("作業時間の組番号は1～5です。");
        }
    }

    /** 作業1～5の作業者を取得する。日報全体の作業担当者とは別に保持する。 */
    public String getWorkWorker(int period) {
        switch (period) {
            case 1: return workworker1;
            case 2: return workworker2;
            case 3: return workworker3;
            case 4: return workworker4;
            case 5: return workworker5;
            default: throw new IllegalArgumentException("作業時間の組番号は1～5です。");
        }
    }

    /** 検証・正規化済みの作業者名を設定する。未選択はNULLで保持する。 */
    public void setWorkWorker(int period, String worker) {
        switch (period) {
            case 1: workworker1 = worker; break;
            case 2: workworker2 = worker; break;
            case 3: workworker3 = worker; break;
            case 4: workworker4 = worker; break;
            case 5: workworker5 = worker; break;
            default: throw new IllegalArgumentException("作業時間の組番号は1～5です。");
        }
    }

	public float getCleanuptime() {
		return cleanuptime;
	}

	public void setCleanuptime(float cleanuptime) {
		this.cleanuptime = cleanuptime;
	}

	public java.sql.Time getCleanupstarttime() {
		return cleanupstarttime;
	}

	public void setCleanupstarttime(java.sql.Time cleanupstarttime) {
		this.cleanupstarttime = cleanupstarttime;
	}

	public java.sql.Time getCleanupendtime() {
		return cleanupendtime;
	}

	public void setCleanupendtime(java.sql.Time cleanupendtime) {
		this.cleanupendtime = cleanupendtime;
	}

	public java.sql.Time getFirstlastinspectionstarttime1() {
		return firstlastinspectionstarttime1;
	}

	public void setFirstlastinspectionstarttime1(java.sql.Time firstlastinspectionstarttime1) {
		this.firstlastinspectionstarttime1 = firstlastinspectionstarttime1;
	}

	public java.sql.Time getFirstlastinspectionendtime1() {
		return firstlastinspectionendtime1;
	}

	public void setFirstlastinspectionendtime1(java.sql.Time firstlastinspectionendtime1) {
		this.firstlastinspectionendtime1 = firstlastinspectionendtime1;
	}

	public float getFirstlastinspectiontime1() {
		return firstlastinspectiontime1;
	}

	public void setFirstlastinspectiontime1(float firstlastinspectiontime1) {
		this.firstlastinspectiontime1 = firstlastinspectiontime1;
	}

	public java.sql.Time getFirstlastinspectionstarttime2() {
		return firstlastinspectionstarttime2;
	}

	public void setFirstlastinspectionstarttime2(java.sql.Time firstlastinspectionstarttime2) {
		this.firstlastinspectionstarttime2 = firstlastinspectionstarttime2;
	}

	public java.sql.Time getFirstlastinspectionendtime2() {
		return firstlastinspectionendtime2;
	}

	public void setFirstlastinspectionendtime2(java.sql.Time firstlastinspectionendtime2) {
		this.firstlastinspectionendtime2 = firstlastinspectionendtime2;
	}

	public float getFirstlastinspectiontime2() {
		return firstlastinspectiontime2;
	}

	public void setFirstlastinspectiontime2(float firstlastinspectiontime2) {
		this.firstlastinspectiontime2 = firstlastinspectiontime2;
	}

	public java.sql.Time getFirstlastinspectionstarttime3() {
		return firstlastinspectionstarttime3;
	}

	public void setFirstlastinspectionstarttime3(java.sql.Time firstlastinspectionstarttime3) {
		this.firstlastinspectionstarttime3 = firstlastinspectionstarttime3;
	}

	public java.sql.Time getFirstlastinspectionendtime3() {
		return firstlastinspectionendtime3;
	}

	public void setFirstlastinspectionendtime3(java.sql.Time firstlastinspectionendtime3) {
		this.firstlastinspectionendtime3 = firstlastinspectionendtime3;
	}

	public float getFirstlastinspectiontime3() {
		return firstlastinspectiontime3;
	}

	public void setFirstlastinspectiontime3(float firstlastinspectiontime3) {
		this.firstlastinspectiontime3 = firstlastinspectiontime3;
	}

	public float getTotaltime() {
		return totaltime;
	}

	public void setTotaltime(float totaltime) {
		this.totaltime = totaltime;
	}

	public String getStartupinspection() {
		return startupinspection;
	}

	public void setStartupinspection(String startupinspection) {
		this.startupinspection = startupinspection;
	}

	public String getInspector() {
		return inspector;
	}

	public void setInspector(String inspector) {
		this.inspector = inspector;
	}

	public String getConfirmstamp() {
		return confirmstamp;
	}

	public void setConfirmstamp(String confirmstamp) {
		this.confirmstamp = confirmstamp;
	}

	public String getRemarks() {
		return remarks;
	}

	public void setRemarks(String remarks) {
		this.remarks = remarks;
	}

	public List<WorkPreparationInfo> getWorkPreparationList() {
		return workPreparationList;
	}

	public void setWorkPreparationList(List<WorkPreparationInfo> workPreparationList) {
		this.workPreparationList = workPreparationList;
	}

	public List<AssemblyDefectInfo> getAssemblyDefectList() {
		return assemblyDefectList;
	}

	public void setAssemblyDefectList(List<AssemblyDefectInfo> assemblyDefectList) {
		this.assemblyDefectList = assemblyDefectList;
	}

	public List<WorkCompletionInfo> getWorkCompletionList() {
		return workCompletionList;
	}

	public void setWorkCompletionList(List<WorkCompletionInfo> workCompletionList) {
		this.workCompletionList = workCompletionList;
	}

	public List<FinalInspectionInfo> getFinalInspectionList() {
		return finalInspectionList;
	}

	public void setFinalInspectionList(List<FinalInspectionInfo> finalInspectionList) {
		this.finalInspectionList = finalInspectionList;
	}
    


}
