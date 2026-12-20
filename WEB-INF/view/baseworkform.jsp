<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8" import="model.*,java.util.*"%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>

<%@ page import="java.util.List" %>
<%@ page import="java.util.ArrayList" %>

<%@ page import="model.BaseWorkInfo" %>
<%@ page import="model.WorkPreparationInfo" %>
<%@ page import="model.AssemblyDefectInfo" %>
<%@ page import="model.WorkCompletionInfo" %>
<%@ page import="model.FinalInspectionInfo" %>
<%@ page import="model.UserInfo" %>

<%-- 
    組立日報入力画面。
    基本情報、作業前準備、組立不良、数量確認、初物終物確認を1画面で入力する。
--%>
<%!
	private String escapeHtml(String value) {
	    if (value == null) {
	        return "";
	    }
	    return value
	            .replace("&", "&amp;")
	            .replace("\"", "&quot;")
	            .replace("<", "&lt;")
	            .replace(">", "&gt;");
	}

	private String userOptions(List<UserInfo> userinfolist, String selectedValue) {
	    StringBuilder options = new StringBuilder();
	    options.append("<option value=\"\">選択してください</option>");

	    if (userinfolist == null) {
	        return options.toString();
	    }

	    String selected = selectedValue == null ? "" : selectedValue;

	    for (UserInfo userinfo : userinfolist) {
	        String name = userinfo.getName() == null ? "" : userinfo.getName();
	        if (name.trim().equals("")) {
	            continue;
	        }
	        options.append("<option value=\"")
	                .append(escapeHtml(name))
	                .append("\"");

	        if (name.equals(selected)) {
	            options.append(" selected");
	        }

	        options.append(">")
	                .append(escapeHtml(name))
	                .append("</option>");
	    }

	    return options.toString();
	}

    // 作業時間ごとの作業者も既存の名前マスタを使う。保存済みでマスタから消えた名前は履歴として復元する。
    private String workWorkerOptions(List<UserInfo> users, String selectedValue) {
        List<UserInfo> normalizedUsers = new ArrayList<UserInfo>();
        Set<String> names = new HashSet<String>();
        String selected = util.FormValueNormalizer.normalize(selectedValue);
        if (users != null) for (UserInfo user : users) {
            if (user == null) continue;
            String name = util.FormValueNormalizer.normalize(user.getName());
            if (name.isEmpty() || !names.add(name)) continue;
            UserInfo item = new UserInfo();
            item.setName(name);
            normalizedUsers.add(item);
        }
        if (!selected.isEmpty() && !names.contains(selected)) {
            UserInfo saved = new UserInfo();
            saved.setName(selected);
            normalizedUsers.add(saved);
        }
        // optionのHTMLエスケープは既存の共通処理に委ね、名前を安全に表示する。
        return userOptions(normalizedUsers, selected);
    }

	private String stampUserOptions(List<UserInfo> userinfolist, String selectedValue) {
	    StringBuilder options = new StringBuilder();
	    options.append("<option value=\"\">選択</option>");

	    if (userinfolist == null) {
	        return options.toString();
	    }

	    String selected = selectedValue == null ? "" : selectedValue;

	    for (UserInfo userinfo : userinfolist) {
	        String name = userinfo.getName() == null ? "" : userinfo.getName();
	        if (name.trim().equals("")) {
	            continue;
	        }
	        options.append("<option value=\"")
	                .append(escapeHtml(name))
	                .append("\"");

	        if (name.equals(selected)) {
	            options.append(" selected");
	        }

	        options.append(">")
	                .append(escapeHtml(name))
	                .append("</option>");
	    }

	    return options.toString();
	}

	// ------------------------------------------------------------
	// 処理概要：承認印の選択肢をログイン者本人のみに制限する
	// 目的　　：ログイン者以外の承認者を選択できないようにし、不正な承認登録を防止する
	// 注意点　：サーバー側でも同じ制御を行い、画面改ざんや直接POSTにも対応する
	// ------------------------------------------------------------
	private String approverStampOptions(User loginUser, String selectedValue) {
	    StringBuilder options = new StringBuilder();
	    options.append("<option value=\"\">選択</option>");

	    String loginUserName = loginUser == null || loginUser.getName() == null
	            ? "" : loginUser.getName().trim();
	    String authority = loginUser == null || loginUser.getAuthority() == null
	            ? "" : loginUser.getAuthority().trim();
	    String selected = selectedValue == null ? "" : selectedValue;

	    if (!"管理者".equals(authority) && !"承認者".equals(authority)) {
	        if (!selected.equals("")) {
	            options.append("<option value=\"")
	                    .append(escapeHtml(selected))
	                    .append("\" selected>")
	                    .append(escapeHtml(selected))
	                    .append("</option>");
	        }
	        return options.toString();
	    }

	    if (!loginUserName.equals("")) {
	        options.append("<option value=\"")
	                .append(escapeHtml(loginUserName))
	                .append("\"");

	        if (loginUserName.equals(selected)) {
	            options.append(" selected");
	        }

	        options.append(">")
	                .append(escapeHtml(loginUserName))
	                .append("</option>");
	    }

	    return options.toString();
	}
%>

<%
	List<BaseWorkInfo> list = (List<BaseWorkInfo>)request.getAttribute("list");
	BaseWorkInfo baseworkinfo = (BaseWorkInfo)request.getAttribute("baseworkinfo");

	// 子テーブルリスト取得
	List<WorkPreparationInfo> workpreparationinfolist =
	    (List<WorkPreparationInfo>)request.getAttribute("workpreparationinfolist");

	List<AssemblyDefectInfo> assemblydefectinfolist =
	    (List<AssemblyDefectInfo>)request.getAttribute("assemblydefectinfolist");

	List<WorkCompletionInfo> workcompletioninfolist =
	    (List<WorkCompletionInfo>)request.getAttribute("workcompletioninfolist");

	List<FinalInspectionInfo> finalinspectioninfolist =
	    (List<FinalInspectionInfo>)request.getAttribute("finalinspectioninfolist");

	List<UserInfo> userinfolist =
	    (List<UserInfo>)request.getAttribute("userinfolist");

	// null対策
	if(list == null){
	    list = new ArrayList<BaseWorkInfo>();
	}

	if(workpreparationinfolist == null){
	    workpreparationinfolist = new ArrayList<WorkPreparationInfo>();
	}

	if(assemblydefectinfolist == null){
	    assemblydefectinfolist = new ArrayList<AssemblyDefectInfo>();
	}

	if(workcompletioninfolist == null){
	    workcompletioninfolist = new ArrayList<WorkCompletionInfo>();
	}

	if(finalinspectioninfolist == null){
	    finalinspectioninfolist = new ArrayList<FinalInspectionInfo>();
	}

	if(userinfolist == null){
	    userinfolist = new ArrayList<UserInfo>();
	}
	
	// ==================================================
	// 作業前準備：workpreparationinfo
	// A～O の複数行
	// ==================================================
	String[] preparationLabels = {"A","B","C","D","E","F","G","H","I","J","K","L","M","N","O"};
	
	String[] componentpartnumberValue = {"","","","","","","","","","","","","","",""};
	String[] componentproductnameValue = {"","","","","","","","","","","","","","",""};
	String[] quantityValue = {"","","","","","","","","","","","","","",""};
	String[] requiredissuequantityValue = {"","","","","","","","","","","","","","",""};
	String[] lotnoValue = {"","","","","","","","","","","","","","",""};
	String[] issuedquantityValue = {"","","","","","","","","","","","","","",""};
	String[] requiredissuequantityconfirmationValue = {"","","","","","","","","","","","","","",""};

	if(workpreparationinfolist != null){
	    for(WorkPreparationInfo w : workpreparationinfolist){
            // 構成品番がない旧明細は表示対象外とし、保存済みの0や確認文字を未使用列へ戻さない。
            if (w.getComponentpartnumber() == null || w.getComponentpartnumber().trim().isEmpty()) {
                continue;
            }
	        for(int i = 0; i < preparationLabels.length; i++){
	            if(preparationLabels[i].equals(w.getColumnlabel())){

	                componentpartnumberValue[i] =
	                    w.getComponentpartnumber() == null ? "" : w.getComponentpartnumber();

	                componentproductnameValue[i] =
	                    w.getComponentproductname() == null ? "" : w.getComponentproductname();

	                quantityValue[i] =
	                    String.valueOf(w.getQuantity());

	                requiredissuequantityValue[i] =
	                    String.valueOf(w.getRequiredissuequantity());

	                lotnoValue[i] =
	                    w.getLotno() == null ? "" : w.getLotno();

	                issuedquantityValue[i] =
	                    String.valueOf(w.getIssuedquantity());

	                requiredissuequantityconfirmationValue[i] =
	                    w.getRequiredissuequantityconfirmation() == null ? "" : w.getRequiredissuequantityconfirmation();
	            }
	        }
	    }
	}


	// ==================================================
	// 組立不良：assemblydefectinfo
	// A～O の複数行
	// ==================================================

	// A～O
	String[] defectLabels = {"A","B","C","D","E","F","G","H","I","J","K","L","M","N","O"};

	// 原不良 A-1～A-3
	String[] defectclassificationcodeA1Value = {"","","","","","","","","","","","","","",""};
	String[] numberdefectsA1Value = {"","","","","","","","","","","","","","",""};

	String[] defectclassificationcodeA2Value = {"","","","","","","","","","","","","","",""};
	String[] numberdefectsA2Value = {"","","","","","","","","","","","","","",""};

	String[] defectclassificationcodeA3Value = {"","","","","","","","","","","","","","",""};
	String[] numberdefectsA3Value = {"","","","","","","","","","","","","","",""};

	// 加工不良 B-1～B-3
	String[] defectclassificationcodeB1Value = {"","","","","","","","","","","","","","",""};
	String[] numberdefectsB1Value = {"","","","","","","","","","","","","","",""};

	String[] defectclassificationcodeB2Value = {"","","","","","","","","","","","","","",""};
	String[] numberdefectsB2Value = {"","","","","","","","","","","","","","",""};

	String[] defectclassificationcodeB3Value = {"","","","","","","","","","","","","","",""};
	String[] numberdefectsB3Value = {"","","","","","","","","","","","","","",""};
	

	// DBから取得した assemblydefectinfolist を A～O に振り分ける
	if(assemblydefectinfolist != null){

	    for(AssemblyDefectInfo d : assemblydefectinfolist){

	        for(int i = 0; i < defectLabels.length; i++){

	            if(defectLabels[i].equals(d.getColumnlabel()) && !componentpartnumberValue[i].trim().isEmpty()){

	                // 原不良 A-1
	                defectclassificationcodeA1Value[i] =
	                    d.getDefectclassificationcodeA1() == null ? "" : d.getDefectclassificationcodeA1();

	                if(defectclassificationcodeA1Value[i].equals("")){
	                    numberdefectsA1Value[i] = "";
	                }else{
	                    numberdefectsA1Value[i] = String.valueOf(d.getNumberdefectsA1());
	                }

	                // 原不良 A-2
	                defectclassificationcodeA2Value[i] =
	                    d.getDefectclassificationcodeA2() == null ? "" : d.getDefectclassificationcodeA2();

	                if(defectclassificationcodeA2Value[i].equals("")){
	                    numberdefectsA2Value[i] = "";
	                }else{
	                    numberdefectsA2Value[i] = String.valueOf(d.getNumberdefectsA2());
	                }

	                // 原不良 A-3
	                defectclassificationcodeA3Value[i] =
	                    d.getDefectclassificationcodeA3() == null ? "" : d.getDefectclassificationcodeA3();

	                if(defectclassificationcodeA3Value[i].equals("")){
	                    numberdefectsA3Value[i] = "";
	                }else{
	                    numberdefectsA3Value[i] = String.valueOf(d.getNumberdefectsA3());
	                }

	                // 加工不良 B-1
	                defectclassificationcodeB1Value[i] =
	                    d.getDefectclassificationcodeB1() == null ? "" : d.getDefectclassificationcodeB1();

	                if(defectclassificationcodeB1Value[i].equals("")){
	                    numberdefectsB1Value[i] = "";
	                }else{
	                    numberdefectsB1Value[i] = String.valueOf(d.getNumberdefectsB1());
	                }

	                // 加工不良 B-2
	                defectclassificationcodeB2Value[i] =
	                    d.getDefectclassificationcodeB2() == null ? "" : d.getDefectclassificationcodeB2();

	                if(defectclassificationcodeB2Value[i].equals("")){
	                    numberdefectsB2Value[i] = "";
	                }else{
	                    numberdefectsB2Value[i] = String.valueOf(d.getNumberdefectsB2());
	                }

	                // 加工不良 B-3
	                defectclassificationcodeB3Value[i] =
	                    d.getDefectclassificationcodeB3() == null ? "" : d.getDefectclassificationcodeB3();

	                if(defectclassificationcodeB3Value[i].equals("")){
	                    numberdefectsB3Value[i] = "";
	                }else{
	                    numberdefectsB3Value[i] = String.valueOf(d.getNumberdefectsB3());
	                }
	            }
	        }
	    }
	}
	
	// ==================================================
	// 作業終了後：workcompletioninfo
	// A～O の複数行
	// ==================================================
	String[] completionLabels = {"A","B","C","D","E","F","G","H","I","J","K","L","M","N","O"};

	String[] goodquantityValue = {"","","","","","","","","","","","","","",""};
	String[] defectivequantityValue = {"","","","","","","","","","","","","","",""};
	String[] remainingquantityValue = {"","","","","","","","","","","","","","",""};
	// 補充数量は保存済み値を復元し、新規列は空欄で表示する。
	String[] replenishmentquantityValue = {"","","","","","","","","","","","","","",""};
	String[] totalValue = {"","","","","","","","","","","","","","",""};
	String[] quantityconfirmationValue = {"","","","","","","","","","","","","","",""};
	String[] workconfirmationValue = {"","","","","","","","","","","","","","",""};

	if(workcompletioninfolist != null){
	    for(WorkCompletionInfo w : workcompletioninfolist){
	        for(int i = 0; i < completionLabels.length; i++){
	            if(completionLabels[i].equals(w.getColumnlabel()) && !componentpartnumberValue[i].trim().isEmpty()){
	                goodquantityValue[i] = String.valueOf(w.getGoodquantity());
	                defectivequantityValue[i] = String.valueOf(w.getDefectivequantity());
	                remainingquantityValue[i] = String.valueOf(w.getRemainingquantity());
	                replenishmentquantityValue[i] = w.getReplenishmentquantity() == 0 ? "" : String.valueOf(w.getReplenishmentquantity());
	                totalValue[i] = String.valueOf(w.getTotal());
	                quantityconfirmationValue[i] = w.getQuantityconfirmation();
	                workconfirmationValue[i] = w.getWorkconfirmation();
	            }
	        }
	    }
	}

	// ==================================================
	// 初物・終物確認：finalinspectioninfo
	// 1親IDにつき1レコード想定
	// ==================================================
	FinalInspectionInfo finalinspectioninfo = null;

	if (finalinspectioninfolist != null && finalinspectioninfolist.size() > 0) {
	    finalinspectioninfo = finalinspectioninfolist.get(0);
	}


	// ==================================================
	// ① 製品外観
	// ==================================================
	String productappearanceInitialCheck =
	        finalinspectioninfo == null ? "" : finalinspectioninfo.getProductappearanceInitialCheck();

	String productappearanceInitialWorker =
	        finalinspectioninfo == null ? "" : finalinspectioninfo.getProductappearanceInitialWorker();

	String productappearanceInitialChecker =
	        finalinspectioninfo == null ? "" : finalinspectioninfo.getProductappearanceInitialChecker();

	String productappearanceFinalCheck =
	        finalinspectioninfo == null ? "" : finalinspectioninfo.getProductappearanceFinalCheck();

	String productappearanceFinalWorker =
	        finalinspectioninfo == null ? "" : finalinspectioninfo.getProductappearanceFinalWorker();

	String productappearanceFinalChecker =
	        finalinspectioninfo == null ? "" : finalinspectioninfo.getProductappearanceFinalChecker();


	// ==================================================
	// ② 組立仕様
	// ==================================================
	String assemblyspecificationInitialCheck =
	        finalinspectioninfo == null ? "" : finalinspectioninfo.getAssemblyspecificationInitialCheck();

	String assemblyspecificationInitialWorker =
	        finalinspectioninfo == null ? "" : finalinspectioninfo.getAssemblyspecificationInitialWorker();

	String assemblyspecificationInitialChecker =
	        finalinspectioninfo == null ? "" : finalinspectioninfo.getAssemblyspecificationInitialChecker();

	String assemblyspecificationFinalCheck =
	        finalinspectioninfo == null ? "" : finalinspectioninfo.getAssemblyspecificationFinalCheck();

	String assemblyspecificationFinalWorker =
	        finalinspectioninfo == null ? "" : finalinspectioninfo.getAssemblyspecificationFinalWorker();

	String assemblyspecificationFinalChecker =
	        finalinspectioninfo == null ? "" : finalinspectioninfo.getAssemblyspecificationFinalChecker();


	// ==================================================
	// ③ 梱包仕様
	// ==================================================
	String packingspecificationInitialCheck =
	        finalinspectioninfo == null ? "" : finalinspectioninfo.getPackingspecificationInitialCheck();

	String packingspecificationInitialWorker =
	        finalinspectioninfo == null ? "" : finalinspectioninfo.getPackingspecificationInitialWorker();

	String packingspecificationInitialChecker =
	        finalinspectioninfo == null ? "" : finalinspectioninfo.getPackingspecificationInitialChecker();

	String packingspecificationFinalCheck =
	        finalinspectioninfo == null ? "" : finalinspectioninfo.getPackingspecificationFinalCheck();

	String packingspecificationFinalWorker =
	        finalinspectioninfo == null ? "" : finalinspectioninfo.getPackingspecificationFinalWorker();

	String packingspecificationFinalChecker =
	        finalinspectioninfo == null ? "" : finalinspectioninfo.getPackingspecificationFinalChecker();

	// ==================================================
	// 不良分類コード選択肢
	// ==================================================
	String[][] defectOptions = {
	    {"1001","1001:異物(黒･混入･ｱｸﾘﾙ･樹脂ｶｽ)"},
	    {"1002","1002:ｼｮｰﾄ"},
	    {"1003","1003:ﾃｶﾘ"},
	    {"1004","1004:ｷｬﾋﾞﾄﾗﾚ"},
	    {"1005","1005:ｷｽﾞ"},
	    {"1006","1006:ｳｴﾙﾄﾞ"},
	    {"1007","1007:ﾊﾞﾘ"},
	    {"1008","1008:ﾜﾚ"},
	    {"1009","1009:ﾋｹ"},
	    {"1010","1010:強制廃棄"},
	    {"1011","1011:ﾌﾗｯｼｭ"},
	    {"1012","1012:ｷﾎｳ､ｴｱ"},
	    {"1013","1013:ｺﾞﾑ流れ"},
	    {"1014","1014:ｺﾞﾑ付着"},
	    {"1015","1015:ﾔｹ"},
	    {"1016","1016:欠け"},
	    {"1017","1017:その他"},
	    {"1019","1019:油汚れ･油ｸﾓﾘ表面･裏面"},
	    {"1020","1020:ｹﾞｰﾄ凹凸"},
	    {"1021","1021:ｶﾞｽｸﾓﾘ"},
	    {"1022","1022:ﾑﾗ"},
	    {"1023","1023:白化"},
	    {"1024","1024:剥離"},
	    {"1025","1025:糸引き"},
	    {"1026","1026:ﾍｺﾐ"},
	    {"1027","1027:異物(毛)"},
	    {"1028","1028:予備に本体材料付着"},
	    {"1029","1029:異物(予備ﾊﾞﾘ､ｶｽ)"},
	    {"1030","1030:変形"},
	    {"1031","1031:ｱｸ"},
	    {"1032","1032:寸法不良"},
	    {"1033","1033:ｱﾊﾞﾀ"},
	    {"1034","1034:端子変形"},
	    {"1035","1035:界面不良"},
	    {"1036","1036:ﾛｸﾛ不良"},
	    {"1037","1037:一次成形不良"},
	    {"1038","1038:汚れ"},
	    {"1039","1039:仕上げﾐｽ"},
	    {"1040","1040:ﾌｨﾙﾑ貼りﾐｽ"},
	    {"1041","1041:ﾛｯｸｱｳﾄ"},
	    {"1042","1042:ｼﾙﾊﾞｰ"},
	    {"1043","1043:捨てｼｮｯﾄ"},
	    {"1044","1044:ｺﾝﾍﾞｱ落下"},
	    {"1045","1045:BH後不良"},
	    {"1046","1046:凸加工不良"},
	    {"1047","1047:検査ｻﾝﾌﾟﾙ破棄"},
	    {"1048","1048:溶着不良(浮き･段差)"},
	    {"1049","1049:ｶｼﾞﾘ"},
	    {"1050","1050:1次ｼｮｰﾄ"},
	    {"1051","1051:2次ｼｮｰﾄ"},
	    {"1052","1052:1次ﾊﾞﾘ"},
	    {"1053","1053:2次ﾊﾞﾘ"},
	    {"1054","1054:ｹﾞｰﾄ詰まり"},
	    {"1055","1055:二次付着"},
	    {"1056","1056:刻印不良"},
	    {"1057","1057:駄肉"},
	    {"1058","1058:塗装外注先不良"},
	    {"1059","1059:塗装品検査不良"},
	    {"1060","1060:二次剥がれ"},
	    {"1061","1061:打痕"},
	    {"1062","1062:異物(金属)"},
	    {"1063","1063:ｺｰﾙﾄﾞｽﾗｸﾞ"}
	};

	// 親テーブル：baseworkinfo
	String id = "";
	if(baseworkinfo != null && baseworkinfo.getId() > 0){
	    id = String.valueOf(baseworkinfo.getId());
	}

	String flag = baseworkinfo == null ? "" : String.valueOf(baseworkinfo.getFlag());
	String workinghours = baseworkinfo == null ? "" : baseworkinfo.getWorkinghours();
	String status = baseworkinfo == null ? "" : baseworkinfo.getStatus();
	String arrangementnumber = baseworkinfo == null ? "" : baseworkinfo.getArrangementnumber();
	
	String workperformancedate =
	        baseworkinfo == null ? "" : baseworkinfo.getWorkperformancedate();

	if(workperformancedate == null){
	    workperformancedate = "";
	}

	/* yyyy/MM/dd → yyyy-MM-dd に変換 */
	workperformancedate = workperformancedate.replace("/", "-");

	/* yyyy-MM-dd HH:mm:ss 対策 */
	if(workperformancedate.length() >= 10){
	    workperformancedate = workperformancedate.substring(0, 10);
	}
	
	String workmannumber = baseworkinfo == null ? "" : baseworkinfo.getWorkmannumber();
	String approver = baseworkinfo == null ? "" : baseworkinfo.getApprover();
	String confirmstamp = baseworkinfo == null ? "" : baseworkinfo.getConfirmstamp();

	String plannedquantity = baseworkinfo == null ? "" : String.valueOf(baseworkinfo.getPlannedquantity());
	String productionoutput = baseworkinfo == null ? "" : String.valueOf(baseworkinfo.getProductionoutput());
	String partnumber = baseworkinfo == null ? "" : baseworkinfo.getPartnumber();
	String productname = baseworkinfo == null ? "" : baseworkinfo.getProductname();
	String colornumber = baseworkinfo == null ? "" : baseworkinfo.getColornumber();

    // 予定残分は新規日報として表示し、品番等の識別情報と予定数だけを引き継ぐ。
    // 元の日報モデルをbaseworkinfoへ入れないため、日時・出来高・確認欄は未入力になる。
    BaseWorkInfo carryoverSource = (BaseWorkInfo) request.getAttribute("carryoverSource");
    if (carryoverSource != null) {
        arrangementnumber = carryoverSource.getArrangementnumber();
        plannedquantity = String.valueOf(util.ProductionCarryoverSupport.remaining(carryoverSource));
        partnumber = carryoverSource.getPartnumber();
        productname = carryoverSource.getProductname();
        colornumber = carryoverSource.getColornumber();
    }

    // 選択の復元用値はJSONで渡し、NULL・空文字・文字列「null」を区別する。
    // 保存済み日報ではNULLが空文字へ変換済みの場合があるため、JS側で候補の曖昧さを確認する。
    String returnedProductSelection = (String) request.getAttribute("returnedProductSelection");
    String returnedColorSelection = (String) request.getAttribute("returnedColorSelection");
    String productSelection = returnedProductSelection != null ? returnedProductSelection
            : util.ComponentSelectionValue.encode(productname);
    String colorSelection = returnedColorSelection != null ? returnedColorSelection
            : util.ComponentSelectionValue.encode(colornumber);
    boolean restoreComponentSelection = baseworkinfo != null || carryoverSource != null;
    boolean legacyComponentSelection = returnedProductSelection == null;
	String targetworktime = baseworkinfo == null ? "" : String.valueOf(baseworkinfo.getTargetworktime());

	String setuptime = baseworkinfo == null ? "" : String.valueOf(baseworkinfo.getSetuptime());
	String setupstarttime = baseworkinfo == null || baseworkinfo.getSetupstarttime() == null ? "" : baseworkinfo.getSetupstarttime().toString().substring(0,5);
	String setupendtime = baseworkinfo == null || baseworkinfo.getSetupendtime() == null ? "" : baseworkinfo.getSetupendtime().toString().substring(0,5);

	// 日報単位の設定を復元する。新規作成時の差し戻しではサーバー検証済みの選択を保持する。
    Object returnedInspectionRequired = request.getAttribute("finalInspectionRequired");
    boolean finalInspectionRequired = returnedInspectionRequired instanceof Boolean
            ? (Boolean) returnedInspectionRequired : baseworkinfo != null && baseworkinfo.isFinalInspectionRequired();
	String worktime = baseworkinfo == null ? "" : String.valueOf(baseworkinfo.getWorktime());

	String cleanuptime = baseworkinfo == null ? "" : String.valueOf(baseworkinfo.getCleanuptime());
	String cleanupstarttime = baseworkinfo == null || baseworkinfo.getCleanupstarttime() == null ? "" : baseworkinfo.getCleanupstarttime().toString().substring(0,5);
	String cleanupendtime = baseworkinfo == null || baseworkinfo.getCleanupendtime() == null ? "" : baseworkinfo.getCleanupendtime().toString().substring(0,5);

	String firstlastinspectionstarttime1 = baseworkinfo == null || baseworkinfo.getFirstlastinspectionstarttime1() == null ? "" : baseworkinfo.getFirstlastinspectionstarttime1().toString().substring(0,5);
	String firstlastinspectionendtime1 = baseworkinfo == null || baseworkinfo.getFirstlastinspectionendtime1() == null ? "" : baseworkinfo.getFirstlastinspectionendtime1().toString().substring(0,5);
	String firstlastinspectiontime1 = baseworkinfo == null ? "" : String.valueOf(baseworkinfo.getFirstlastinspectiontime1());

	String firstlastinspectionstarttime2 = baseworkinfo == null || baseworkinfo.getFirstlastinspectionstarttime2() == null ? "" : baseworkinfo.getFirstlastinspectionstarttime2().toString().substring(0,5);
	String firstlastinspectionendtime2 = baseworkinfo == null || baseworkinfo.getFirstlastinspectionendtime2() == null ? "" : baseworkinfo.getFirstlastinspectionendtime2().toString().substring(0,5);
	String firstlastinspectiontime2 = baseworkinfo == null ? "" : String.valueOf(baseworkinfo.getFirstlastinspectiontime2());

	String firstlastinspectionstarttime3 = baseworkinfo == null || baseworkinfo.getFirstlastinspectionstarttime3() == null ? "" : baseworkinfo.getFirstlastinspectionstarttime3().toString().substring(0,5);
	String firstlastinspectionendtime3 = baseworkinfo == null || baseworkinfo.getFirstlastinspectionendtime3() == null ? "" : baseworkinfo.getFirstlastinspectionendtime3().toString().substring(0,5);
	String firstlastinspectiontime3 = baseworkinfo == null ? "" : String.valueOf(baseworkinfo.getFirstlastinspectiontime3());

	String totaltime = baseworkinfo == null ? "" : String.valueOf(baseworkinfo.getTotaltime());

	String startupinspection = baseworkinfo == null ? "" : baseworkinfo.getStartupinspection();
	String inspector = baseworkinfo == null ? "" : baseworkinfo.getInspector();
	String remarks = baseworkinfo == null ? "" : baseworkinfo.getRemarks();
    if (carryoverSource != null) remarks = util.ProductionCarryoverSupport.remarks(carryoverSource);

	String err = (String)request.getAttribute("err");
	String msg = (String)request.getAttribute("msg");

	// セッションスコープからユーザー情報を取得
	User loginUser = (User) session.getAttribute("loginUser");

	// 検索キーワードを取得
	String searchKeyword = request.getParameter("searchKeyword");
%>

<!DOCTYPE html>
<html lang="ja">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1, shrink-to-fit=no">

<!-- Bootstrap Icons（アイコンフォント）をCDNから読み込み -->
<!-- Bootstrap 4.0.0-beta のCSSをCDNから読み込み -->
<!-- アプリケーション固有のスタイルシート を読み込み（JSPのコンテキストパスを使用） -->
<link href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.3/font/bootstrap-icons.css" rel="stylesheet">
<link rel="stylesheet" href="https://maxcdn.bootstrapcdn.com/bootstrap/4.0.0-beta/css/bootstrap.min.css" integrity="sha384-/Y6pD6FV/Vv2HJnA6t+vslU6fwYXjCFtcEpHbNJ0lyAFsXTsjBbfaDjzALeQsN6M" crossorigin="anonymous">
<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath}/css/app-common.css?v=20260708_tablet_form_row">
<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath}/css/form-common.css?v=20261112_components15">

<title>DailyAssemblyWork</title>
</head>
<body>

<div class="container-fluid" style="margin-top:20px;">

<% if(err !=null){%>
<div class="alert alert-danger d-flex align-items-start" role="alert">
  <i class="bi bi-info-circle-fill custom-alert-icon"></i>　　
  <div class="custom-alert-text">
  <%= util.ViewValue.html(err) %>
  </div>
</div>
<% } %>
<% if(msg != null) { %>
<div class="alert alert-success d-flex align-items-start" role="alert">
  <i class="bi bi-info-circle-fill custom-alert-icon"></i>　　
  <div class="custom-alert-text">
  <%= util.ViewValue.html(msg) %>
  </div>
</div>
<% } %>

<form id="Form" action="<%= util.ViewValue.html(request.getContextPath()) %>/BaseWorkForm" method="post" onsubmit="return false;">
<%-- 品名・カラーのselect値はJSON形式。Servletで実値へ戻してから検証・登録する。 --%>
<input type="hidden" name="componentSelectionFormat" value="json-v1">

<div id="required-message-area" class="alert alert-danger form-required-message" role="alert">
  <i class="bi bi-info-circle-fill custom-alert-icon"></i>
  <div class="custom-alert-text">未記入の項目があります。必須項目を確認してください。</div>
</div>

<header>
	<ul> 
	    <!-- loginUser分岐処理 -->
    	<% if(loginUser != null) {%>
    	<li class="contact"><c:out value="${loginUser.name}"/>:ﾛｸﾞｲﾝ中</li>
    	<% } else { %>
    	<li class="contact"><c:out value="localuser"/>:ﾛｸﾞｲﾝ中</li>
    	<% } %>
        <!-- 翻訳ボタン：作業者権限でも閲覧する組立日報入力画面のみ、日本語/ベトナム語の表示を切り替える -->
        <li>
            <button type="button" class="btn btn-primary custom-btn" id="toggle-language-btn">
                <i class="bi bi-translate"></i>
                <span class="translation-label">Dịch văn bản</span>
            </button>
        </li>
	</ul>
</header>

<!-- ==================================================
     画面タイトル
================================================== -->
<h4 class="list-page-title">
    組立け日報 新規入力ﾌｫｰﾑ
</h4>

<!-- ==================================================
   右上固定ハンコ枠
================================================== -->

<!-- ==================================================
     ハンコ枠
================================================== -->
<div class="stamp-area">
    <div class="stamp-box">
        <div class="stamp-title">確認</div>
        <div class="stamp-body">
            <!-- 確認ハンコはDBの既存カラム appearanceconfirmation へ保存する。承認者とは同期しない。 -->
            <select class="stamp-select-input" id="confirmstamp" name="confirmstamp" onchange="changeStampSelect(this)">
                <%= stampUserOptions(userinfolist, confirmstamp) %>
            </select>
            <!-- selectは透明に近く重ね、赤丸内の折り返し表示はこのdivで行う。 -->
            <div class="stamp-display" id="confirmstamp_display"></div>
        </div>
    </div>

    <div class="stamp-box">
        <div class="stamp-title">承認</div>
        <div class="stamp-body">
            <!-- 承認ハンコは状態判定とDB保存に使う。既存カラム approver へ値を渡す。 -->
            <select class="stamp-select-input" id="approverstamp" name="approverstamp" onchange="changeStampSelect(this)">
                <%= approverStampOptions(loginUser, approver) %>
            </select>
            <div class="stamp-display" id="approverstamp_display"></div>
            <!-- DB保存用hidden。画面上の承認ハンコ選択値をJSでここへ同期する。 -->
            <input type="hidden" id="approver" name="approver" value="<%= util.ViewValue.html(approver) %>">
        </div>
    </div>
</div>

<!-- ==================================================
     ① 基本情報
================================================== -->
<fieldset class="form-frame">
  <legend>① 基本情報</legend>

  <div class="frame-note">
    作業日・担当者・手配番号・品番など、日報の基本情報を入力します。
  </div>

  <!--
      flagは一覧画面の更新/削除/CSVボタン制御に使用する。
      新規作成時は業務仕様に合わせて2を保存し、更新時はDBに保存済みの値を維持する。
  -->
  <input type="hidden" class="form-control" id="flag" name="flag" value="<%= flag == null || flag.equals("") ? "2" : flag %>">
  <input type="hidden" class="form-control" id="status" name="status" value="<%=status == null || status.equals("") ? "未完了" : status%>">

  <div class="form-row">
    <div class="form-group col-sm-6">
      <label for="workperformancedate" class="required-label" id="workperformancedate_label"><b>作業実績日　:</b></label>
      <input type="date" class="form-control" id="workperformancedate" name="workperformancedate" value="<%= util.ViewValue.html(workperformancedate) %>" required>
    </div>

    <div class="form-group col-sm-6">
      <label for="workmannumber" class="required-label" id="workmannumber_label"><b>作業担当者　:</b></label>
      <%-- changeFormは定義されている環境だけ呼ぶ。計算・必須制御は既存のイベントリスナーで実行する。 --%>
      <select class="form-control" id="workmannumber" name="workmannumber" required onchange="if (typeof changeForm === 'function') changeForm();">
        <%= userOptions(userinfolist, workmannumber) %>
      </select>
    </div>
  </div>

  <div class="form-row">
    <div class="form-group col-sm-12 shift-work-group">
      <p class="shift-work-title" id="workinghours_label">
        <b>昼夜勤区分:</b>
        <span class="shift-required-text">【必須】</span>
      </p>

      <div class="shift-radio-panel">
        <!-- 昼夜勤区分：昼勤の保存値「日勤」を維持し、「夜勤」「終日」を含む3択で登録・復元する。 -->
        <!-- ラジオボタン標準の排他選択で値を送信するため、未定義のchangeFormは呼び出さない。 -->
        <label class="shift-radio-inline">
          <input type="radio" name="workinghours" id="radio1a" value="日勤" <%= "日勤".equals(workinghours) ? "checked" : "" %> required>
          <span id="radio1a_label">昼勤</span>
        </label>

        <label class="shift-radio-inline">
          <input type="radio" name="workinghours" id="radio1b" value="夜勤" <%= "夜勤".equals(workinghours) ? "checked" : "" %> required>
          <span id="radio1b_label">夜勤</span>
        </label>

        <label class="shift-radio-inline">
          <input type="radio" name="workinghours" id="radio1c" value="終日" <%= "終日".equals(workinghours) ? "checked" : "" %> required>
          <span id="radio1c_label">終日</span>
        </label>
      </div>
    </div>
  </div>

  <div class="form-row">
    <div class="form-group col-sm-6">
      <label for="arrangementnumber" class="required-label" id="arrangementnumber_label"><b>手配番号　　:</b></label>
      <%-- 手配番号だけ半角数字6桁に制限する。登録・更新時はJavaScriptでも桁数を確認する。 --%>
      <input type="text" class="form-control" id="arrangementnumber" name="arrangementnumber" value="<%= util.ViewValue.html(arrangementnumber) %>" placeholder="手配番号を入力してください" maxlength="6" inputmode="numeric" pattern="[0-9]{6}" required>
    </div>
  </div>

  <div class="form-row">
  	<div class="form-group col-sm-6">
    	<label for="partnumber" class="required-label" id="partnumber_label">
      	<b>品番:</b>
    	</label>

    	<select id="partnumber" name="partnumber" class="form-control" required>
      	<option value="" id="partnumber_comment">品番を選択してください</option>

      	<%
        	List<ProductComponentInfo> partnumberList =
            	(List<ProductComponentInfo>) request.getAttribute("partnumberList");

        	if (partnumberList != null && !partnumberList.isEmpty()) {
            	for (ProductComponentInfo productcomponentinfo : partnumberList) {
      	%>
              	<option value="<%= util.ViewValue.html(productcomponentinfo.getPartnumber()) %>"
                	<%= productcomponentinfo.getPartnumber().equals(partnumber) ? "selected" : "" %>>
                	<%= util.ViewValue.html(productcomponentinfo.getPartnumber()) %>
              	</option>
      	<%
            	}
        	}
      	%>
    	</select>
  	</div>

    <div class="form-group col-sm-6">
    	<label for="productname" class="required-label" id="productname_label">
        	<b>品名:</b>
    	</label>

    	<select id="productname" name="productname" class="form-control" required>
    		<option value="">品名を選択してください</option>
		</select>

		<input type="hidden" id="selectedProductname" value="<c:out value='<%= productSelection %>'/>"
               data-restore="<%= util.ViewValue.html(restoreComponentSelection) %>" data-legacy="<%= util.ViewValue.html(legacyComponentSelection) %>">
   </div>
    
    <div class="form-group col-sm-6">
    	<label for="colornumber" class="required-label" id="colornumber_label">
        	<b>ｶﾗｰﾅﾝﾊﾞｰ:</b>
    	</label>
    	
    	<select id="colornumber" name="colornumber" class="form-control" required>
    		<option value="">ｶﾗｰﾅﾝﾊﾞｰを選択してください</option>
		</select>

		<input type="hidden" id="selectedColornumber" value="<c:out value='<%= colorSelection %>'/>"
               data-restore="<%= util.ViewValue.html(restoreComponentSelection) %>">
	</div>
  </div>

  <div class="form-row">
    <div class="form-group col-sm-6">
      <label for="plannedquantity" class="required-label" id="plannedquantity_label"><b>生産予定数　:</b></label>
      <input type="number" class="form-control" id="plannedquantity" name="plannedquantity" value="<%= util.ViewValue.html(plannedquantity) %>" placeholder="生産予定数を入力してください" required>
    </div>

    <div class="form-group col-sm-6">
      <label for="productionoutput" class="required-label" id="productionoutput_label"><b>出来高数（完成良品数）:</b></label>
      <input type="number" class="form-control" id="productionoutput" name="productionoutput" value="<%= util.ViewValue.html(productionoutput) %>" placeholder="出来高数を入力してください" required>
    </div>
  </div>

  <div class="form-row">
    <div class="form-group col-sm-6">
      <%-- 生産予定残は部品残数とは別。DBへ送らず、予定と出来高から算出する。 --%>
      <label for="plannedremaining"><b>生産予定残（自動計算）:</b></label>
      <input type="number" class="form-control" id="plannedremaining" readonly>
      <small>生産予定数－出来高数。保存後、一覧の「残数分を新規作成」から次回分を入力できます。</small>
    </div>
    <div class="form-group col-sm-6">
      <label for="targetworktime" class="required-label" id="targetworktime_label"><b>目標作業時間:</b></label>
      <input type="number" step="0.01" class="form-control" id="targetworktime" name="targetworktime" value="<%= util.ViewValue.html(targetworktime) %>" placeholder="目標作業時間を入力してください" required>
    </div>
  </div>
</fieldset>


<!-- ==================================================
     ② 始業点検
================================================== -->
<fieldset class="form-frame">
  <legend>② 始業点検</legend>

  <div class="frame-note">
    作業開始前の始業点検結果と点検者を入力します。
  </div>

  <!-- 点検内容 -->
  <div class="inspection-note-box">
    <div class="inspection-note-title">点検内容</div>
    <div class="inspection-note-text">
      始業点検　治具：汚れ、破損等が無き事
    </div>
  </div>

  <div class="form-row">

    <!-- 始業点検：〇 / ✕ 判定 -->
    <div class="form-group col-sm-4">
      <p class="required-label" id="startupinspection_label"><b>始業点検:</b></p>

      <div class="judgement-area">

        <label class="judgement-label ok">
          <input type="radio" name="startupinspection" id="startupinspection_ok" value="〇" <%= "〇".equals(startupinspection) ? "checked" : "" %> required>
          <span>〇</span>
        </label>

        <label class="judgement-label ng">
          <input type="radio" name="startupinspection" id="startupinspection_ng" value="✕" <%= "✕".equals(startupinspection) ? "checked" : "" %> required>
          <span>✕</span>
        </label>

      </div>
    </div>

    <!-- 点検者：ハンコ枠 -->
    <div class="form-group col-sm-4">
      <p class="required-label" id="inspector_label"><b>点検者:</b></p>

      <div class="mini-stamp-box">
        <div class="mini-stamp-title">点検</div>

        <div class="mini-stamp-body">
          <select class="mini-stamp-select-input" id="inspector" name="inspector" required onchange="changeStampSelect(this)">
            <%= stampUserOptions(userinfolist, inspector) %>
          </select>
          <div class="mini-stamp-display" id="inspector_display"></div>
        </div>
      </div>
    </div>

  </div>

</fieldset>

<!-- ==================================================
     ③ 作業時間
================================================== -->
<fieldset class="form-frame">
  <legend>③ 作業時間</legend>

  <div class="frame-note">
    段取・作業・片付け・初物終物検査の開始時刻と終了時刻を入力します。時間数は自動計算項目です。
  </div>

  <h4 class="sub-section-title">段取時間</h4>

  <div class="form-row">
    <div class="form-group col-sm-6">
      <label for="setuptime" class="required-label" id="setuptime_label"><b>段取時間　　:</b></label>
      <input type="number" step="0.01" class="form-control" id="setuptime" name="setuptime" value="<%= util.ViewValue.html(setuptime) %>" readonly required>
    </div>
  </div>

  <div class="form-row">
    <div class="form-group col-sm-6">
      <label for="setupstarttime" class="required-label" id="setupstarttime_label"><b>段取開始時刻:</b></label>
      <input type="time" class="form-control" id="setupstarttime" name="setupstarttime" value="<%= util.ViewValue.html(setupstarttime) %>" required>
    </div>

    <div class="form-group col-sm-6">
      <label for="setupendtime" class="required-label" id="setupendtime_label"><b>段取終了時刻:</b></label>
      <input type="time" class="form-control" id="setupendtime" name="setupendtime" value="<%= util.ViewValue.html(setupendtime) %>" required>
    </div>
  </div>

  <h4 class="sub-section-title">作業時間</h4>
  <p class="frame-note">終了時刻が開始時刻より早い場合は翌日として計算します（例：21:30～01:15＝3時間45分）。同時刻は入力できません。</p>
  <p class="frame-note">「作業」以外の時間帯は、作業時間（合計）と総合計に加算しません。</p>

  <div class="form-row">
    <div class="form-group col-sm-6">
      <label for="worktime" id="worktime_label"><b>作業時間（合計）:</b></label>
      <input type="number" step="0.01" class="form-control" id="worktime" name="worktime" value="<%= util.ViewValue.html(worktime) %>" readonly>
    </div>
  </div>

  <%-- 各組の区分・開始・終了・作業者を番号順で同じ行に表示し、担当と作業時間の対応を明確にする。 --%>
  <%-- ID/nameは1～5の番号付きに統一し、Servletのparameterと対応させる。未使用組は区分を含め空欄、使用する組だけ開始・終了・作業者を必須にする。 --%>
  <% for (int period = 1; period <= 5; period++) {
       String suffix = String.valueOf(period);
       String periodType = baseworkinfo == null ? "" : baseworkinfo.getWorkType(period);
       java.sql.Time periodStart = baseworkinfo == null ? null : baseworkinfo.getWorkStartTime(period);
       java.sql.Time periodEnd = baseworkinfo == null ? null : baseworkinfo.getWorkEndTime(period);
       String periodWorker = baseworkinfo == null ? "" : baseworkinfo.getWorkWorker(period);
  %>
  <div class="form-row work-period-row" data-period="<%= period %>">
    <%-- 新規は未選択。作業・休憩・待機等のどの区分を選んでも、その組の開始・終了・作業者を必須にする。 --%>
    <div class="form-group col-sm-3">
      <label for="worktype<%= period %>" id="worktype<%= period %>_label"><b>作業区分<%= period %>:</b></label>
      <select class="form-control" id="worktype<%= period %>" name="worktype<%= period %>">
        <option value="" <%= periodType.isEmpty() ? "selected" : "" %>>選択してください</option>
        <option value="work" <%= "work".equals(periodType) ? "selected" : "" %>>作業</option>
        <%-- 旧休憩は履歴の意味を変えずに再保存するため、該当する既存行だけに表示する。 --%>
        <% if ("break".equals(periodType)) { %>
        <option value="break" selected>休憩（旧データ）</option>
        <% } %>
        <option value="rest" <%= "rest".equals(periodType) ? "selected" : "" %>>定時休憩</option>
        <option value="lunch" <%= "lunch".equals(periodType) ? "selected" : "" %>>昼食休憩</option>
        <option value="water" <%= "water".equals(periodType) ? "selected" : "" %>>トイレ・水分補給</option>
        <option value="sick" <%= "sick".equals(periodType) ? "selected" : "" %>>体調不良</option>
        <option value="other" <%= "other".equals(periodType) ? "selected" : "" %>>その他休憩</option>
        <option value="wait" <%= "wait".equals(periodType) ? "selected" : "" %>>作業待機</option>
        <option value="duty" <%= "duty".equals(periodType) ? "selected" : "" %>>当番対応</option>
        <%-- 成形応援は時刻・作業者を保存するが、作業時間・総合計には含めない。 --%>
        <option value="mold" <%= "mold".equals(periodType) ? "selected" : "" %>>成形応援</option>
      </select>
    </div>
    <%-- 個別時間の表示は省き、DBへ保存する開始・終了から作業時間（合計）だけを再計算する。 --%>
    <div class="form-group col-sm-3">
      <label for="workstarttime<%= suffix %>" id="workstarttime<%= suffix %>_label"><b>作業開始時刻<%= period %>:</b></label>
      <input type="time" class="form-control" id="workstarttime<%= suffix %>" name="workstarttime<%= suffix %>" value="<%= util.ViewValue.html(periodStart == null ? "" : periodStart.toString().substring(0, 5)) %>" <%= !periodType.isEmpty() ? "required" : "" %>>
    </div>
    <div class="form-group col-sm-3">
      <label for="workendtime<%= suffix %>" id="workendtime<%= suffix %>_label"><b>作業終了時刻<%= period %>:</b></label>
      <input type="time" class="form-control" id="workendtime<%= suffix %>" name="workendtime<%= suffix %>" value="<%= util.ViewValue.html(periodEnd == null ? "" : periodEnd.toString().substring(0, 5)) %>" <%= !periodType.isEmpty() ? "required" : "" %>>
    </div>
    <div class="form-group col-sm-3">
      <label for="workworker<%= period %>" id="workworker<%= period %>_label"><b>作業者<%= period %>:</b></label>
      <select class="form-control" id="workworker<%= period %>" name="workworker<%= period %>" <%= !periodType.isEmpty() ? "required" : "" %>>
        <%= workWorkerOptions(userinfolist, periodWorker) %>
      </select>
    </div>
  </div>
  <% } %>

  <h4 class="sub-section-title">片付け時間</h4>

  <div class="form-row">
    <div class="form-group col-sm-6">
      <label for="cleanuptime" class="required-label" id="cleanuptime_label"><b>片付け時間　:</b></label>
      <input type="number" step="0.01" class="form-control" id="cleanuptime" name="cleanuptime" value="<%= util.ViewValue.html(cleanuptime) %>" readonly required>
    </div>
  </div>

  <div class="form-row">
    <div class="form-group col-sm-6">
      <label for="cleanupstarttime" class="required-label" id="cleanupstarttime_label"><b>片付開始時刻:</b></label>
      <input type="time" class="form-control" id="cleanupstarttime" name="cleanupstarttime" value="<%= util.ViewValue.html(cleanupstarttime) %>" required>
    </div>

    <div class="form-group col-sm-6">
      <label for="cleanupendtime" class="required-label" id="cleanupendtime_label"><b>片付終了時刻:</b></label>
      <input type="time" class="form-control" id="cleanupendtime" name="cleanupendtime" value="<%= util.ViewValue.html(cleanupendtime) %>" required>
    </div>
  </div>

  <h4 class="sub-section-title">初物・終物検査時間</h4>

  <%-- この設定は③の検査時間だけに適用する。⑦の確認欄は従来どおり必須。 --%>
    <%-- 必須は共通CSSの赤字・太字、任意は同じ括弧表記の灰色・太字で状態を示す。 --%>
    <strong id="inspectionRequirementStatus" class="<%= finalInspectionRequired ? "required-label" : "optional-label" %>">入力設定：</strong>
  <%-- この日報の設定だけを送信する。管理者でも保存済み日報の設定は切り替えられない。 --%>
  <% if (id.isEmpty() && loginUser != null && "管理者".equals(loginUser.getAuthority())) { %>
  <div class="form-group">
    <label for="inspectionRequirement"><b>初物・終物検査時間の入力設定（この日報）</b></label>
    <select class="form-control" id="inspectionRequirement" name="inspectionRequirement" required onchange="updateInspectionTimeRequired();">
      <option value="required" <%= finalInspectionRequired ? "selected" : "" %>>必須</option>
      <option value="optional" <%= !finalInspectionRequired ? "selected" : "" %>>任意</option>
    </select>
    <p>新規作成時に管理者のみ設定できます。一時保存後も設定は変更できません。未設定は任意です。</p>
  </div>
  <% } %>


  <div class="form-row">
    <div class="form-group col-sm-6">
      <label for="firstlastinspectiontime1" class="<%= finalInspectionRequired ? "required-label" : "" %>" id="firstlastinspectiontime1_label"><b>初物・終物検査時間1:　　</b></label>
      <input type="number" step="0.01" class="form-control" id="firstlastinspectiontime1" name="firstlastinspectiontime1" value="<%= util.ViewValue.html(firstlastinspectiontime1) %>" readonly <%= finalInspectionRequired ? "required" : "" %>>
    </div>
  </div>

  <div class="form-row">
    <div class="form-group col-sm-6">
      <label for="firstlastinspectionstarttime1" class="<%= finalInspectionRequired ? "required-label" : "" %>" id="firstlastinspectionstarttime1_label"><b>初物 開始時刻1:</b></label>
      <input type="time" class="form-control" id="firstlastinspectionstarttime1" name="firstlastinspectionstarttime1" value="<%= util.ViewValue.html(firstlastinspectionstarttime1) %>" <%= finalInspectionRequired ? "required" : "" %>>
    </div>

    <div class="form-group col-sm-6">
      <label for="firstlastinspectionendtime1" class="<%= finalInspectionRequired ? "required-label" : "" %>" id="firstlastinspectionendtime1_label"><b>初物 終了時刻1:</b></label>
      <input type="time" class="form-control" id="firstlastinspectionendtime1" name="firstlastinspectionendtime1" value="<%= util.ViewValue.html(firstlastinspectionendtime1) %>" <%= finalInspectionRequired ? "required" : "" %>>
    </div>
  </div>

  <div class="form-row">
    <div class="form-group col-sm-6">
      <label for="firstlastinspectiontime2" id="firstlastinspectiontime2_label"><b>初物・終物検査時間2:　　</b></label>
      <input type="number" step="0.01" class="form-control" id="firstlastinspectiontime2" name="firstlastinspectiontime2" value="<%= util.ViewValue.html(firstlastinspectiontime2) %>" readonly>
    </div>
  </div>

  <div class="form-row">
    <div class="form-group col-sm-6">
      <label for="firstlastinspectionstarttime2" id="firstlastinspectionstarttime2_label"><b>初物 開始時刻2:</b></label>
      <input type="time" class="form-control" id="firstlastinspectionstarttime2" name="firstlastinspectionstarttime2" value="<%= util.ViewValue.html(firstlastinspectionstarttime2) %>">
    </div>

    <div class="form-group col-sm-6">
      <label for="firstlastinspectionendtime2" id="firstlastinspectionendtime2_label"><b>初物 終了時刻2:</b></label>
      <input type="time" class="form-control" id="firstlastinspectionendtime2" name="firstlastinspectionendtime2" value="<%= util.ViewValue.html(firstlastinspectionendtime2) %>">
    </div>
  </div>

  <div class="form-row">
    <div class="form-group col-sm-6">
      <label for="firstlastinspectiontime3" id="firstlastinspectiontime3_label"><b>初物・終物検査時間3:　　</b></label>
      <input type="number" step="0.01" class="form-control" id="firstlastinspectiontime3" name="firstlastinspectiontime3" value="<%= util.ViewValue.html(firstlastinspectiontime3) %>" readonly>
    </div>
  </div>

  <div class="form-row">
    <div class="form-group col-sm-6">
      <label for="firstlastinspectionstarttime3" id="firstlastinspectionstarttime3_label"><b>初物 開始時刻3:</b></label>
      <input type="time" class="form-control" id="firstlastinspectionstarttime3" name="firstlastinspectionstarttime3" value="<%= util.ViewValue.html(firstlastinspectionstarttime3) %>">
    </div>

    <div class="form-group col-sm-6">
      <label for="firstlastinspectionendtime3" id="firstlastinspectionendtime3_label"><b>初物 終了時刻3:</b></label>
      <input type="time" class="form-control" id="firstlastinspectionendtime3" name="firstlastinspectionendtime3" value="<%= util.ViewValue.html(firstlastinspectionendtime3) %>">
    </div>
  </div>

  <h4 class="sub-section-title">合計時間</h4>

  <div class="form-row">
    <div class="form-group col-sm-6">
      <label for="totaltime" class="required-label" id="totaltime_label"><b>合計時間:</b></label>
      <input type="text" class="form-control" id="totaltime" name="totaltime" value="<%= util.ViewValue.html(totaltime) %>" readonly>
    </div>
  </div>
</fieldset>

<!-- ==================================================
     ④ 作業前準備
================================================== -->
<fieldset class="form-frame">
  <legend>④ 作業前準備</legend>

  <div class="frame-note">
    A～Oごとの構成部品・員数・払出必要数・ロットNo・実際払出数・確認欄を入力します。
  </div>

  <div class="preparation-table-wrap">
    <table class="preparation-table">

      <colgroup>
        <col class="col-side">
        <col class="col-group">
        <col class="col-row-title">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-timing">
      </colgroup>

      <!-- ==================================================
           見出し行：項目／区分・A～O・記入タイミング
      ================================================== -->
      <tr class="preparation-header-row">
        <th class="preparation-side-title-header"></th>
        <th class="preparation-item-header" colspan="2">項目／区分</th>
        <th class="preparation-col-header">A</th>
        <th class="preparation-col-header">B</th>
        <th class="preparation-col-header">C</th>
        <th class="preparation-col-header">D</th>
        <th class="preparation-col-header">E</th>
        <th class="preparation-col-header">F</th>
        <th class="preparation-col-header">G</th>
        <th class="preparation-col-header">H</th>
        <th class="preparation-col-header">I</th>
        <th class="preparation-col-header">J</th>
        <th class="preparation-col-header">K</th>
        <th class="preparation-col-header">L</th>
        <th class="preparation-col-header">M</th>
        <th class="preparation-col-header">N</th>
        <th class="preparation-col-header">O</th>
        <th class="preparation-timing-header">記入タイミング</th>
      </tr>

      <!-- ==================================================
           1行目：部品名
           ※ 構成品番・構成品名を1セル内にまとめる
      ================================================== -->
      <tr class="auto-input-row">
        <th class="side-title" rowspan="6">作業前準備</th>

        <th class="row-title auto-input-title" colspan="2">
          部品名<br>
          <span class="auto-input-label">自動入力</span>
        </th>

        <%
        for(int i = 0; i < preparationLabels.length; i++){
        %>
          <td class="auto-input-cell component-cell">
            <input type="hidden" name="preparationcolumnlabel"
                   value="<%= util.ViewValue.html(preparationLabels[i]) %>">

            <input type="text" class="form-control table-input auto-input-field compact-input"
                   name="componentpartnumber" value="<%= util.ViewValue.html(componentpartnumberValue[i]) %>" placeholder="構成品番" readonly>

            <input type="text" class="form-control table-input auto-input-field compact-input"
                   name="componentproductname" value="<%= util.ViewValue.html(componentproductnameValue[i]) %>" placeholder="構成品名" readonly>
          </td>
        <%
        }
        %>

        <td class="timing-cell auto-input-timing" rowspan="2">
          品番・品名・カラーナンバー選択後に自動入力<br>
          <span>※構成品番・構成品名・員数を自動反映</span>
        </td>
      </tr>

      <!-- ==================================================
           2行目：業務G / 員数
           ※ 自動入力項目
      ================================================== -->
      <tr class="auto-input-row">
        <th class="group-category" rowspan="2">業務G</th>

        <th class="row-title auto-input-title">
          員数<br>
          <span class="auto-input-label">自動入力</span>
        </th>

        <%
        for(int i = 0; i < preparationLabels.length; i++){
        %>
          <td class="auto-input-cell">
            <input type="text" class="form-control table-input auto-input-field"
                   name="quantity" value="<%= util.ViewValue.html(quantityValue[i]) %>" placeholder="員数" readonly>
          </td>
        <%
        }
        %>
      </tr>

      <!-- ==================================================
           3行目：業務G / 払出必要数
           ※ 生産予定数 × 員数で自動計算
      ================================================== -->
      <tr class="required-issue-row">
        <th class="row-title required-issue-title">
          払出必要数<br>
          <span>自動計算</span>
        </th>

        <%
        for(int i = 0; i < preparationLabels.length; i++){
        %>
          <td class="required-issue-cell">
            <input type="number" class="form-control table-input required-issue-input"
                   name="requiredissuequantity" value="<%= util.ViewValue.html(requiredissuequantityValue[i]) %>" placeholder="自動計算" readonly>
          </td>
        <%
        }
        %>

        <td class="timing-cell required-issue-timing">
          生産予定数 × 員数で自動計算
        </td>
      </tr>

      <!-- ==================================================
     4行目：作業者 / ロットNo
================================================== -->
<tr>
  <th class="group-category" rowspan="2">作業者</th>

  <th class="row-title">
    ロットNo
  </th>

  <%
  for(int i = 0; i < preparationLabels.length; i++){
  %>
    <td>
      <%-- ロットNoは入力欄を離れた時と保存前に月・日をゼロ埋めし、YY.MM.DDへ統一する。 --%>
      <input type="text" class="form-control table-input lotno-input"
             name="lotno" value="<%= util.ViewValue.html(lotnoValue[i]) %>" placeholder="例：25.01.01"
             inputmode="numeric" maxlength="8" pattern="\d{2}\.\d{2}\.\d{2}">
    </td>
  <%
  }
  %>

  <td class="timing-cell">
    ASSY前に現品票を確認して記入<br>
    <span>※例：25.01.01</span>
  </td>
</tr>

      <!-- ==================================================
           5行目：作業者 / 実際払出数
           ※ 後工程の数量計算に使用する重要項目
      ================================================== -->
      <tr class="issued-quantity-row">
        <th class="row-title issued-quantity-title">
          ①実際払出数<br>
          <span>計算使用</span>
        </th>

        <%
        for(int i = 0; i < preparationLabels.length; i++){
        %>
          <td class="issued-quantity-cell">
            <input type="number" class="form-control table-input issued-quantity-input"
                   name="issuedquantity" value="<%= util.ViewValue.html(issuedquantityValue[i]) %>" placeholder="払出数">
          </td>
        <%
        }
        %>

        <td class="timing-cell issued-quantity-timing">
          補充を含む払出総数を記入<br>
          <span>※補充時は追加分を含めて更新</span>
        </td>
      </tr>

      <!-- ==================================================
           6行目：確認者印 / 確認欄
      ================================================== -->
      <tr>
        <th class="group-category stamp-category">確認者</th>

        <th class="row-title">
          確認欄
        </th>

        <%
        for(int i = 0; i < preparationLabels.length; i++){
        %>
          <td>
            <select class="form-control table-input"
                    name="requiredissuequantityconfirmation">
              <option value=""></option>
              <option value="確認"
                <%= "確認".equals(requiredissuequantityconfirmationValue[i]) ? "selected" : "" %>>
                確認
              </option>
            </select>
          </td>
        <%
        }
        %>

        <td class="timing-cell">
          確認し問題なければ　確認　を選択してください
        </td>
      </tr>

    </table>
  </div>
</fieldset>

<!-- ==================================================
     ⑤ 組立不良
================================================== -->
<fieldset class="form-frame">
  <legend>⑤ 組立不良</legend>

  <div class="frame-note">
    A〜Oごとの良品使用数・不良数・残数・補充数量・数量確認・作業確認を入力します。
  </div>

  <div class="preparation-table-wrap">

    <table class="assembly-defect-table">

      <colgroup>
        <col class="col-side">
        <col class="col-group">
        <col class="col-row-title">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-timing">
      </colgroup>

      <!-- =========================
           見出し行
      ========================== -->
      <tr class="assembly-header-row">
        <th class="assembly-side-title-header"></th>
        <th class="assembly-item-header" colspan="2">項目／区分</th>
        <th class="assembly-col-header">A</th>
        <th class="assembly-col-header">B</th>
        <th class="assembly-col-header">C</th>
        <th class="assembly-col-header">D</th>
        <th class="assembly-col-header">E</th>
        <th class="assembly-col-header">F</th>
        <th class="assembly-col-header">G</th>
        <th class="assembly-col-header">H</th>
        <th class="assembly-col-header">I</th>
        <th class="assembly-col-header">J</th>
        <th class="assembly-col-header">K</th>
        <th class="assembly-col-header">L</th>
        <th class="assembly-col-header">M</th>
        <th class="assembly-col-header">N</th>
        <th class="assembly-col-header">O</th>
        <th class="assembly-timing-header">記入タイミング</th>
      </tr>

      <!-- =========================
           原不良（A）
      ========================== -->
      <tr class="defect-code-row">
        <th class="assembly-side-title" rowspan="12">組立作業</th>

        <th class="defect-type-title" rowspan="6">
          原不良<br>（A）
        </th>

        <th class="defect-label-title">
          不良コード1
        </th>

        <td class="defect-code-cell" colspan="15">
          <select class="form-control table-input code-select"
                  name="defectclassificationcodeA1"
                  onchange="if (typeof changeForm === 'function') changeForm();">
            <option value=""></option>
            <%
            // 共通不良コードは最初の使用列から復元し、A列が未使用の場合にも対応する。
            for(int j = 0; j < defectOptions.length; j++){
                String optionValue = defectOptions[j][0];
                String optionText = defectOptions[j][1];
            %>
              <option value="<%= util.ViewValue.html(optionValue) %>"
                <%= optionValue.equals(Arrays.stream(defectclassificationcodeA1Value).filter(v -> !v.isEmpty()).findFirst().orElse("")) ? "selected" : "" %>>
                <%= util.ViewValue.html(optionText) %>
              </option>
            <%
            }
            %>
          </select>
        </td>

        <td class="defect-note-cell defect-note-a" rowspan="6">
          <div class="note-main">部材そのものの不良</div>
          <div class="note-sub">受入部品・構成部品に起因する不良を入力</div>
        </td>
      </tr>

      <tr class="defect-count-row">
        <th class="defect-label-title defect-count-title">
          不良数1<br>
          <span>計算使用</span>
        </th>

        <%
        for(int i = 0; i < defectLabels.length; i++){
        %>
          <td class="defect-count-cell">
            <input type="hidden"
                   name="defectcolumnlabel"
                   value="<%= util.ViewValue.html(defectLabels[i]) %>">

            <input type="number"
                   step="1.0"
                   class="form-control table-input defect-count-input"
                   name="numberdefectsA1"
                   value="<%= util.ViewValue.html(numberdefectsA1Value[i]) %>"
                   placeholder="<%= util.ViewValue.html(defectLabels[i]) %>数"
                   oninput="validateInput(this)"
                   onchange="if (typeof changeForm === 'function') changeForm();">
          </td>
        <%
        }
        %>
      </tr>

      <tr class="defect-code-row">
        <th class="defect-label-title">
          不良コード2
        </th>

        <td class="defect-code-cell" colspan="15">
          <select class="form-control table-input code-select"
                  name="defectclassificationcodeA2"
                  onchange="if (typeof changeForm === 'function') changeForm();">
            <option value=""></option>
            <%
            for(int j = 0; j < defectOptions.length; j++){
                String optionValue = defectOptions[j][0];
                String optionText = defectOptions[j][1];
            %>
              <option value="<%= util.ViewValue.html(optionValue) %>"
                <%= optionValue.equals(Arrays.stream(defectclassificationcodeA2Value).filter(v -> !v.isEmpty()).findFirst().orElse("")) ? "selected" : "" %>>
                <%= util.ViewValue.html(optionText) %>
              </option>
            <%
            }
            %>
          </select>
        </td>
      </tr>

      <tr class="defect-count-row">
        <th class="defect-label-title defect-count-title">
          不良数2<br>
          <span>計算使用</span>
        </th>
        
        <%
        for(int i = 0; i < defectLabels.length; i++){
        %>
          <td class="defect-count-cell">
            <input type="number"
                   step="1.0"
                   class="form-control table-input defect-count-input"
                   name="numberdefectsA2"
                   value="<%= util.ViewValue.html(numberdefectsA2Value[i]) %>"
                   placeholder="<%= util.ViewValue.html(defectLabels[i]) %>数"
                   oninput="validateInput(this)"
                   onchange="if (typeof changeForm === 'function') changeForm();">
          </td>
        <%
        }
        %>
      </tr>

      <tr class="defect-code-row">
        <th class="defect-label-title">
          不良コード3
        </th>

        <td class="defect-code-cell" colspan="15">
          <select class="form-control table-input code-select"
                  name="defectclassificationcodeA3"
                  onchange="if (typeof changeForm === 'function') changeForm();">
            <option value=""></option>
            <%
            for(int j = 0; j < defectOptions.length; j++){
                String optionValue = defectOptions[j][0];
                String optionText = defectOptions[j][1];
            %>
              <option value="<%= util.ViewValue.html(optionValue) %>"
                <%= optionValue.equals(Arrays.stream(defectclassificationcodeA3Value).filter(v -> !v.isEmpty()).findFirst().orElse("")) ? "selected" : "" %>>
                <%= util.ViewValue.html(optionText) %>
              </option>
            <%
            }
            %>
          </select>
        </td>
      </tr>

      <tr class="defect-count-row">
        <th class="defect-label-title defect-count-title">
          不良数3<br>
          <span>計算使用</span>
        </th>

        <%
        for(int i = 0; i < defectLabels.length; i++){
        %>
          <td class="defect-count-cell">
            <input type="number"
                   step="1.0"
                   class="form-control table-input defect-count-input"
                   name="numberdefectsA3"
                   value="<%= util.ViewValue.html(numberdefectsA3Value[i]) %>"
                   placeholder="<%= util.ViewValue.html(defectLabels[i]) %>数"
                   oninput="validateInput(this)"
                   onchange="if (typeof changeForm === 'function') changeForm();">
          </td>
        <%
        }
        %>
      </tr>

      <!-- =========================
           加工不良（B）
      ========================== -->
      <tr class="defect-code-row defect-section-border-top">
        <th class="defect-type-title" rowspan="6">
          加工不良<br>（B）
        </th>

        <th class="defect-label-title">
          不良コード1
        </th>

        <td class="defect-code-cell" colspan="15">
          <select class="form-control table-input code-select"
                  name="defectclassificationcodeB1"
                  onchange="if (typeof changeForm === 'function') changeForm();">
            <option value=""></option>
            <%
            for(int j = 0; j < defectOptions.length; j++){
                String optionValue = defectOptions[j][0];
                String optionText = defectOptions[j][1];
            %>
              <option value="<%= util.ViewValue.html(optionValue) %>"
                <%= optionValue.equals(Arrays.stream(defectclassificationcodeB1Value).filter(v -> !v.isEmpty()).findFirst().orElse("")) ? "selected" : "" %>>
                <%= util.ViewValue.html(optionText) %>
              </option>
            <%
            }
            %>
          </select>
        </td>

        <td class="defect-note-cell defect-note-b" rowspan="6">
          <div class="note-main">ASSY作業ミスによる不良</div>
          <div class="note-sub">組立作業中に発生した不良を入力</div>
        </td>
      </tr>

      <tr class="defect-count-row">
        <th class="defect-label-title defect-count-title">
          不良数1<br>
          <span>計算使用</span>
        </th>

        <%
        for(int i = 0; i < defectLabels.length; i++){
        %>
          <td class="defect-count-cell">
            <input type="number"
                   step="1.0"
                   class="form-control table-input defect-count-input"
                   name="numberdefectsB1"
                   value="<%= util.ViewValue.html(numberdefectsB1Value[i]) %>"
                   placeholder="<%= util.ViewValue.html(defectLabels[i]) %>数"
                   oninput="validateInput(this)"
                   onchange="if (typeof changeForm === 'function') changeForm();">
          </td>
        <%
        }
        %>
      </tr>

      <tr class="defect-code-row">
        <th class="defect-label-title">
          不良コード2
        </th>

        <td class="defect-code-cell" colspan="15">
          <select class="form-control table-input code-select"
                  name="defectclassificationcodeB2"
                  onchange="if (typeof changeForm === 'function') changeForm();">
            <option value=""></option>
            <%
            for(int j = 0; j < defectOptions.length; j++){
                String optionValue = defectOptions[j][0];
                String optionText = defectOptions[j][1];
            %>
              <option value="<%= util.ViewValue.html(optionValue) %>"
                <%= optionValue.equals(Arrays.stream(defectclassificationcodeB2Value).filter(v -> !v.isEmpty()).findFirst().orElse("")) ? "selected" : "" %>>
                <%= util.ViewValue.html(optionText) %>
              </option>
            <%
            }
            %>
          </select>
        </td>
      </tr>

      <tr class="defect-count-row">
        <th class="defect-label-title defect-count-title">
          不良数2<br>
          <span>計算使用</span>
        </th>

        <%
        for(int i = 0; i < defectLabels.length; i++){
        %>
          <td class="defect-count-cell">
            <input type="number"
                   step="1.0"
                   class="form-control table-input defect-count-input"
                   name="numberdefectsB2"
                   value="<%= util.ViewValue.html(numberdefectsB2Value[i]) %>"
                   placeholder="<%= util.ViewValue.html(defectLabels[i]) %>数"
                   oninput="validateInput(this)"
                   onchange="if (typeof changeForm === 'function') changeForm();">
          </td>
        <%
        }
        %>
      </tr>

      <tr class="defect-code-row">
        <th class="defect-label-title">
          不良コード3
        </th>

        <td class="defect-code-cell" colspan="15">
          <select class="form-control table-input code-select"
                  name="defectclassificationcodeB3"
                  onchange="if (typeof changeForm === 'function') changeForm();">
            <option value=""></option>
            <%
            for(int j = 0; j < defectOptions.length; j++){
                String optionValue = defectOptions[j][0];
                String optionText = defectOptions[j][1];
            %>
              <option value="<%= util.ViewValue.html(optionValue) %>"
                <%= optionValue.equals(Arrays.stream(defectclassificationcodeB3Value).filter(v -> !v.isEmpty()).findFirst().orElse("")) ? "selected" : "" %>>
                <%= util.ViewValue.html(optionText) %>
              </option>
            <%
            }
            %>
          </select>
        </td>
      </tr>

      <tr class="defect-count-row">
        <th class="defect-label-title defect-count-title">
          不良数3<br>
          <span>計算使用</span>
        </th>

        <%
        for(int i = 0; i < defectLabels.length; i++){
        %>
          <td class="defect-count-cell">
            <input type="number"
                   step="1.0"
                   class="form-control table-input defect-count-input"
                   name="numberdefectsB3"
                   value="<%= util.ViewValue.html(numberdefectsB3Value[i]) %>"
                   placeholder="<%= util.ViewValue.html(defectLabels[i]) %>数"
                   oninput="validateInput(this)"
                   onchange="if (typeof changeForm === 'function') changeForm();">
          </td>
        <%
        }
        %>
      </tr>

    </table>

  </div>
</fieldset>

<!-- ==================================================
     ⑥ 作業終了後 数量確認
================================================== -->
<fieldset class="form-frame">
  <legend>⑥ 作業終了後 数量確認</legend>

  <div class="frame-note">
    A～Oごとの良品使用数・不良数・残数・補充数量・数量確認・作業確認を入力します。
  </div>

  <div class="preparation-table-wrap">

    <table class="workcompletion-table">

      <colgroup>
        <col class="col-side">
        <col class="col-group">
        <col class="col-row-title">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-item">
        <col class="col-timing">
      </colgroup>

      <!-- ==================================================
           見出し行
           ※ ここでは業務Gを出さず、区分を上段に出す
      ================================================== -->
      <tr>
        <th class="completion-side-title" rowspan="8">作業終了後</th>
        <th class="completion-row-title completion-item-title" colspan="2">
        	項目／区分
        </th>

        <%
        for(int i = 0; i < completionLabels.length; i++){
        %>
          <th class="completion-column-label">
            <%= util.ViewValue.html(completionLabels[i]) %>
            <input type="hidden" name="completioncolumnlabel" value="<%= util.ViewValue.html(completionLabels[i]) %>">
          </th>
        <%
        }
        %>

        <th class="completion-timing-title">記入タイミング</th>
      </tr>

      <!-- ==================================================
           ② 良品使用数：業務G入力
      ================================================== -->
      <tr class="completion-good-row">
        <th class="completion-group-title">業務G</th>

        <th class="completion-row-title completion-good-title">
          ② 良品使用数<br>
          <span>自動入力</span>
        </th>

        <%
        for(int i = 0; i < completionLabels.length; i++){
        %>
          <td class="completion-good-cell">
            <input type="number" step="1.0" class="form-control table-input completion-good-input" name="goodquantity" value="<%= util.ViewValue.html(goodquantityValue[i]) %>" placeholder="<%= util.ViewValue.html(completionLabels[i]) %>数" oninput="validateInput(this)" onchange="if (typeof changeForm === 'function') changeForm();" readonly>
          </td>
        <%
        }
        %>

        <td class="completion-timing-cell completion-good-timing">
          出来高数 × 員数で自動計算
        </td>
      </tr>

      <!-- ==================================================
           ③ 不良数：集計使用
      ================================================== -->
      <tr class="completion-defect-row">
        <th class="completion-group-title" rowspan="5">作業者</th>

        <th class="completion-row-title completion-defect-title">
          ③ 不良数<br>
          <span>自動計算</span>
        </th>

        <%
        for(int i = 0; i < completionLabels.length; i++){
        %>
          <td class="completion-defect-cell">
            <input type="number" step="1.0" class="form-control table-input completion-defect-input" name="defectivequantity" value="<%= util.ViewValue.html(defectivequantityValue[i]) %>" placeholder="<%= util.ViewValue.html(completionLabels[i]) %>不良" oninput="validateInput(this)" onchange="if (typeof changeForm === 'function') changeForm();" readonly>
          </td>
        <%
        }
        %>

        <td class="completion-timing-cell completion-defect-timing">
          不具合発生時に記入<br>
          <span class="timing-blue">※原不良(A)＋加工不良(B)</span>
        </td>
      </tr>

      <!-- ==================================================
           ④ 残数：現物確認用（数量確認の計算には含めない）
      ================================================== -->
      <tr class="completion-remaining-row">
        <th class="completion-row-title completion-remaining-title">
          ④ 残数<br>
          <span>計算使用</span>
        </th>

        <%
        for(int i = 0; i < completionLabels.length; i++){
        %>
          <td class="completion-remaining-cell">
            <input type="number" step="1.0" class="form-control table-input completion-remaining-input" name="remainingquantity" value="<%= util.ViewValue.html(remainingquantityValue[i]) %>" placeholder="<%= util.ViewValue.html(completionLabels[i]) %>残" oninput="validateInput(this)" onchange="if (typeof changeForm === 'function') changeForm();">
          </td>
        <%
        }
        %>

        <td class="completion-timing-cell completion-remaining-timing">
          作業終了後に現物確認して記入
        </td>
      </tr>

      <%-- 補充数量は区分ごとに不良数が1以上のときだけ入力可能。空欄は0として記録する。
           readonlyで入力不可にしても配列位置を維持し、A～Oの保存先がずれないようにする。
           changeFormは定義されている環境だけ呼び出し、既存の未定義エラーを持ち込まない。 --%>
      <tr class="completion-replenishment-row">
        <th class="completion-row-title completion-replenishment-title">
          ⑤ 補充数量<br>
          <span>計算使用</span>
        </th>
        <% for(int i = 0; i < completionLabels.length; i++){ %>
          <td class="completion-replenishment-cell">
            <input type="number" min="0" step="1" class="form-control table-input completion-replenishment-input" name="replenishmentquantity" value="<%= util.ViewValue.html(replenishmentquantityValue[i]) %>" placeholder="<%= util.ViewValue.html(completionLabels[i]) %>補充" oninput="validateInput(this)" onchange="if (typeof changeForm === 'function') changeForm();" readonly>
          </td>
        <% } %>
        <td class="completion-timing-cell completion-replenishment-timing">
          補充した数量を記入（任意）<br>
          未入力は0。①払出総数に含む内訳
        </td>
      </tr>

      <!-- ==================================================
           ⑥ 数量確認：照合使用
      ================================================== -->
      <tr class="completion-total-row">
        <th class="completion-row-title completion-total-title">
          ⑥ 数量確認<br>
          <span>自動計算</span>
        </th>

        <%
        for(int i = 0; i < completionLabels.length; i++){
        %>
          <td class="completion-total-cell">
            <input type="number" step="1.0" class="form-control table-input completion-total-input" name="total" value="<%= util.ViewValue.html(totalValue[i]) %>" placeholder="<%= util.ViewValue.html(completionLabels[i]) %>合計" oninput="validateInput(this)" onchange="if (typeof changeForm === 'function') changeForm();" readonly>
          </td>
        <%
        }
        %>

        <td class="completion-timing-cell completion-total-timing">
          ②良品使用数<br>
          ＝⑥数量確認
        </td>
      </tr>

<!-- ==================================================
     整合確認：①実際払出数と⑥数量確認＋③不良数＋④残数を比較
================================================== -->
<tr class="completion-check-row">
  <th class="completion-row-title completion-check-title">
    整合確認<br>
    <span>自動判定</span>
  </th>

  <%
  for(int i = 0; i < completionLabels.length; i++){
  %>
    <td class="completion-check-cell">
      <input type="text" class="form-control table-input completion-check-input"
             name="consistencyconfirmation" value="" placeholder="自動判定" readonly>
    </td>
  <%
  }
  %>

  <td class="completion-timing-cell completion-check-timing">
    ①実際払出数（補充を含む総数）<br>
    と ⑥数量確認＋③不良数＋④残数 を比較<br>
    一致：OK ／ 不一致：NG
  </td>
</tr>

      <!-- ==================================================
           確認欄
      ================================================== -->
      <tr>
        <th class="completion-group-title">確認者<br>印</th>
        <th class="completion-row-title">確認欄</th>

        <%
        for(int i = 0; i < completionLabels.length; i++){
        %>
          <td class="completion-check-cell">
            <select class="form-control table-input" name="workconfirmation" onchange="if (typeof changeForm === 'function') changeForm();">
              <option value=""></option>
              <option value="確認" <%= "確認".equals(workconfirmationValue[i]) ? "selected" : "" %>>確認</option>
            </select>
          </td>
        <%
        }
        %>

        <td class="completion-timing-cell">
          確認者が現物を確認し、①と⑥＋③＋④が同じか確認してチェック
        </td>
      </tr>

    </table>

  </div>

</fieldset>

<!-- ==================================================
     ⑦ 初物・終物確認・備考・承認
================================================== -->
<fieldset class="form-frame">
  <legend>⑦ 初物・終物確認・備考・承認</legend>

  <div class="frame-note">
    製品外観・組立仕様・梱包仕様について、初物確認・終物確認・作業者・確認者を入力します。
  </div>

  <div class="final-inspection-table-wrap">

    <table class="final-inspection-table">

      <colgroup>
        <col class="col-check-no">
        <col class="col-check-item">
        <col class="col-check-content">
        <col class="col-check-method">

        <col class="col-check-result">
        <col class="col-check-worker">
        <col class="col-check-checker">

        <col class="col-check-result">
        <col class="col-check-worker">
        <col class="col-check-checker">
      </colgroup>

      <!-- ==================================================
           見出し行
      ================================================== -->
      <tr class="final-inspection-header-row">
        <th rowspan="2">No</th>
        <th rowspan="2">確認項目</th>
        <th rowspan="2">確認内容</th>
        <th rowspan="2">確認方法</th>
        <th class="inspection-main-header" colspan="3">初物確認</th>
        <th class="inspection-main-header" colspan="3">終物確認</th>
      </tr>

      <tr class="final-inspection-header-row">
        <th>確認</th>
        <th>作業者</th>
        <th>確認者</th>
        <th>確認</th>
        <th>作業者</th>
        <th>確認者</th>
      </tr>

      <!-- ==================================================
           ① 製品外観
      ================================================== -->
      <tr>
        <th class="inspection-no">①</th>
        <th class="inspection-item">製品外観</th>
        <td class="inspection-content">キズ・汚れ・無き事</td>
        <td class="inspection-method">目視</td>

        <td class="inspection-check-cell">
          <select class="form-control table-input" name="productappearanceInitialCheck" required onchange="updateFinalInspectionRequired();">
            <option value=""></option>
            <option value="確認" <%= "確認".equals(productappearanceInitialCheck) ? "selected" : "" %>>確認</option>
          </select>
        </td>

        <td>
          <select class="form-control table-input" name="productappearanceInitialWorker" required onchange="updateFinalInspectionRequired();">
            <%= userOptions(userinfolist, productappearanceInitialWorker) %>
          </select>
        </td>

        <td>
          <select class="form-control table-input" name="productappearanceInitialChecker" required onchange="updateFinalInspectionRequired();">
            <%= userOptions(userinfolist, productappearanceInitialChecker) %>
          </select>
        </td>

        <td class="inspection-check-cell">
          <select class="form-control table-input" name="productappearanceFinalCheck" required onchange="updateFinalInspectionRequired();">
            <option value=""></option>
            <option value="確認" <%= "確認".equals(productappearanceFinalCheck) ? "selected" : "" %>>確認</option>
          </select>
        </td>

        <td>
          <select class="form-control table-input" name="productappearanceFinalWorker" required onchange="updateFinalInspectionRequired();">
            <%= userOptions(userinfolist, productappearanceFinalWorker) %>
          </select>
        </td>

        <td>
          <select class="form-control table-input" name="productappearanceFinalChecker" required onchange="updateFinalInspectionRequired();">
            <%= userOptions(userinfolist, productappearanceFinalChecker) %>
          </select>
        </td>
      </tr>

      <!-- ==================================================
           ② 組立仕様
      ================================================== -->
      <tr>
        <th class="inspection-no">②</th>
        <th class="inspection-item">組立仕様</th>
        <td class="inspection-content">作業手順書通りであること</td>
        <td class="inspection-method">目視</td>

        <td class="inspection-check-cell">
          <select class="form-control table-input" name="assemblyspecificationInitialCheck" required onchange="updateFinalInspectionRequired();">
            <option value=""></option>
            <option value="確認" <%= "確認".equals(assemblyspecificationInitialCheck) ? "selected" : "" %>>確認</option>
          </select>
        </td>

        <td>
          <select class="form-control table-input" name="assemblyspecificationInitialWorker" required onchange="updateFinalInspectionRequired();">
            <%= userOptions(userinfolist, assemblyspecificationInitialWorker) %>
          </select>
        </td>

        <td>
          <select class="form-control table-input" name="assemblyspecificationInitialChecker" required onchange="updateFinalInspectionRequired();">
            <%= userOptions(userinfolist, assemblyspecificationInitialChecker) %>
          </select>
        </td>

        <td class="inspection-check-cell">
          <select class="form-control table-input" name="assemblyspecificationFinalCheck" required onchange="updateFinalInspectionRequired();">
            <option value=""></option>
            <option value="確認" <%= "確認".equals(assemblyspecificationFinalCheck) ? "selected" : "" %>>確認</option>
          </select>
        </td>

        <td>
          <select class="form-control table-input" name="assemblyspecificationFinalWorker" required onchange="updateFinalInspectionRequired();">
            <%= userOptions(userinfolist, assemblyspecificationFinalWorker) %>
          </select>
        </td>

        <td>
          <select class="form-control table-input" name="assemblyspecificationFinalChecker" required onchange="updateFinalInspectionRequired();">
            <%= userOptions(userinfolist, assemblyspecificationFinalChecker) %>
          </select>
        </td>
      </tr>

      <!-- ==================================================
           ③ 梱包仕様
      ================================================== -->
      <tr>
        <th class="inspection-no">③</th>
        <th class="inspection-item">梱包仕様</th>
        <td class="inspection-content">作業手順書通りのこと</td>
        <td class="inspection-method">目視</td>

        <td class="inspection-check-cell">
          <select class="form-control table-input" name="packingspecificationInitialCheck" required onchange="updateFinalInspectionRequired();">
            <option value=""></option>
            <option value="確認" <%= "確認".equals(packingspecificationInitialCheck) ? "selected" : "" %>>確認</option>
          </select>
        </td>

        <td>
          <select class="form-control table-input" name="packingspecificationInitialWorker" required onchange="updateFinalInspectionRequired();">
            <%= userOptions(userinfolist, packingspecificationInitialWorker) %>
          </select>
        </td>

        <td>
          <select class="form-control table-input" name="packingspecificationInitialChecker" required onchange="updateFinalInspectionRequired();">
            <%= userOptions(userinfolist, packingspecificationInitialChecker) %>
          </select>
        </td>

        <td class="inspection-check-cell">
          <select class="form-control table-input" name="packingspecificationFinalCheck" required onchange="updateFinalInspectionRequired();">
            <option value=""></option>
            <option value="確認" <%= "確認".equals(packingspecificationFinalCheck) ? "selected" : "" %>>確認</option>
          </select>
        </td>

        <td>
          <select class="form-control table-input" name="packingspecificationFinalWorker" required onchange="updateFinalInspectionRequired();">
            <%= userOptions(userinfolist, packingspecificationFinalWorker) %>
          </select>
        </td>

        <td>
          <select class="form-control table-input" name="packingspecificationFinalChecker" required onchange="updateFinalInspectionRequired();">
            <%= userOptions(userinfolist, packingspecificationFinalChecker) %>
          </select>
        </td>
      </tr>

    </table>

  </div>

  <!-- ==================================================
       備考
  ================================================== -->
  <div class="form-group final-remarks-area">
    <label for="remarks" id="remarks_label"><b>備考:</b></label>
    <input type="text"
           class="form-control"
           id="remarks"
           name="remarks"
           value="<%= util.ViewValue.html(remarks) %>">
  </div>

</fieldset>

<!-- ==================================================
     ⑦ 初物・終物確認：注意書き
     ※ 備考欄・fieldset の後に表示
================================================== -->
<div class="final-inspection-note-area">

  <div class="final-inspection-note-box">
    <div>＊ 生産予定数が出来なかった場合は、管理者に打上げて下さい</div>
    <div>＊ 払出した数量が不足した場合は、管理者に打ち上げて下さい</div>
  </div>

  <div class="final-inspection-point-note">
    組付け方は作業ポイント参照
  </div>

</div>

<!-- ==================================================
     ボタン
================================================== -->
<div class="button-area">

  <% if(id == null || id.equals("") || "一時保存".equals(status)) { %>
    <button type="button" class="btn btn-draft" name="saveMode" value="draft" formnovalidate onclick="submitDraft(event)">
    	一時保存
    </button>
  <% } %>

  <button type="button" class="btn btn-primary custom-btn" id="registration" onclick="submitForm(event)">
    <%=id == null || id.equals("") ? "登録" : "更新"%>
  </button>

  <% if (util.ProductionCarryoverSupport.remaining(baseworkinfo) > 0) { %>
    <%-- 現在の未保存入力ではなく、DBに保存済みの予定残から新規作成する。 --%>
    <a class="btn btn-secondary" href="<%= util.ViewValue.html(request.getContextPath()) %>/BaseWorkForm?action=carryover&amp;id=<%= baseworkinfo.getId() %>"
       onclick="return confirm('保存済みの予定残から新規作成します。編集中の変更は引き継ぎません。既に残数分を登録していないことを確認してください。');">残数分を新規作成</a>
  <% } %>

</div>

<% if(id != null && !id.equals("")) { %>
  <input type="hidden" name="id" value="<%= util.ViewValue.html(id) %>">
<% } %>
 
<footer class="mt-5">
    <ul class="d-flex justify-content-between align-items-center">
        <li><a href="<%= util.ViewValue.html(request.getContextPath()) %>/BaseWorkList">戻る</a></li>
    </ul>
	
</footer>
 
</form>

<script src="${pageContext.request.contextPath}/js/form-input.js?v=20261112_components15"></script>
<script>
/* ==================================================
   メッセージ非表示
================================================== */
const forms = document.getElementsByClassName("form-control");
const alerts = document.getElementsByClassName("alert");
const mainForm = document.getElementById("Form");
const requiredInputMessage = "未記入の項目があります。必須項目を確認してください。";

function showRequiredMessage(form) {
    // 必須未入力時の赤字メッセージを全画面共通文言で表示する。
    const messageArea = document.getElementById("required-message-area");

    if (form) {
        markInvalidRequiredInputs(form);
    }

    if (messageArea) {
        const messageText = messageArea.querySelector(".custom-alert-text");

        if (messageText) {
            messageText.textContent = requiredInputMessage;
        }

        messageArea.style.display = "flex";
        messageArea.scrollIntoView({ behavior: "smooth", block: "center" });
    }

    const firstInvalid = form ? form.querySelector(":invalid") : null;

    if (firstInvalid && typeof firstInvalid.focus === "function") {
        firstInvalid.focus();
    }
}

function markInvalidRequiredInputs(form) {
    // ------------------------------------------------------------
    // 処理概要：未入力・入力不正の項目を赤字・赤枠で表示する
    // 目的　　：dailyFinishingWorkと同じ見た目で、必須項目の確認漏れを防止する
    // 注意点　：radioは同じname内で1つも選択されていない場合を未入力として扱う
    // ------------------------------------------------------------
    const controls = form.querySelectorAll("input, select, textarea");

    controls.forEach(function(control) {
        const isRequiredEmpty = isRequiredControlEmpty(control);

        if (isRequiredEmpty || !control.checkValidity()) {
            control.classList.add("input-required-error");
            return;
        }

        control.classList.remove("input-required-error");
    });
}

function isRequiredControlEmpty(control) {
    // required項目の空欄判定を共通化し、未選択radioも未入力として扱う。
    if (!control || control.disabled || !control.required) {
        return false;
    }

    if (control.type === "radio") {
        const form = control.form;
        const group = form ? form.querySelectorAll("input[type='radio'][name='" + control.name + "']") : [];

        for (let i = 0; i < group.length; i++) {
            if (group[i].checked) {
                return false;
            }
        }

        return true;
    }

    return normalizeFormValue(control.value) === "";
}

function hideRequiredMessage() {
    // 入力を再開したら、前回の未入力メッセージを非表示にする。
    const messageArea = document.getElementById("required-message-area");

    if (messageArea) {
        messageArea.style.display = "none";
    }
}

if (mainForm) {
    mainForm.addEventListener("keydown", function(event) {
        const target = event.target;
        const tagName = target && target.tagName ? target.tagName.toLowerCase() : "";

        // 入力中のEnterキーではフォーム送信しない。
        // 保存処理は一時保存ボタン、または登録/更新ボタン押下時のみ実行する。
        if (event.key === "Enter" && tagName !== "textarea") {
            event.preventDefault();
        }
    });
}

for (let i = 0; i < forms.length; i++) {
    forms[i].addEventListener("focus", () => {
        hideRequiredMessage();
        for (let j = 0; j < alerts.length; j++) {
            alerts[j].style.display = "none";
        }
    });
}

function changeStampSelect(select) {
    // ハンコ内selectの選択値を赤丸表示へ反映する。
    // select本体は透明にし、表示用divで押印レイアウトを維持する。
    if (!select) {
        return;
    }

    // select本体は透明表示のため、選択中の名前は表示用divへ反映する。
    const display = document.getElementById(select.id + "_display");

    if (display) {
        display.textContent = select.value;
    }

    // 値が入っている場合だけ、赤丸を二重線にして押印済みに見せる。
    if (select.value === "") {
        select.classList.remove("stamped");
        if (display) {
            display.classList.remove("stamped");
        }
    } else {
        select.classList.add("stamped");
        if (display) {
            display.classList.add("stamped");
        }
    }

    // 承認ハンコだけは既存DB項目 approver へ保存するためhiddenへコピーする。
    // 確認ハンコ(confirmstamp)とは同期しない。
    if (select.id === "approverstamp") {
        const approver = document.getElementById("approver");
        if (approver) {
            approver.value = select.value;
        }
    }
}


/* ==================================================
   入力チェック
================================================== */
function validateInput(input) {
    // 数量系の整数入力チェック。
    // 空欄は未入力として残し、負数や数値以外は0に補正する。
    if (input.value === "") {
        return;
    }

    if (parseInt(input.value, 10) < 0 || isNaN(input.value)) {
        input.value = 0;
    }
}

function validateInput_floatingpoint(input) {
    // 時間系の小数入力チェック。
    // 自動計算値や手入力値が負数・非数値になった場合は0.0に戻す。
    if (input.value === "") {
        return;
    }

    const value = parseFloat(input.value);

    if (isNaN(value) || value < 0.0) {
        input.value = 0.0;
    }
}


/* ==================================================
   入力文字数制限
================================================== */
function setMaxLengthLimit(elementId, maxLength) {
    // 手配番号専用：英字・記号・全角文字を除去し、半角数字の超過分を切り捨てて入力ミスを防ぐ。
    // 数量・時間には適用せず、先頭の0も手配番号の一部として保持する。
    const element = document.getElementById(elementId);

    if (!element) {
        return;
    }

    function restrictArrangementNumber() {
        element.value = element.value.replace(/[^0-9]/g, "").slice(0, maxLength);
    }
    element.addEventListener("input", restrictArrangementNumber);
    // IME確定時にも再確認し、全角文字を入力欄に残さない。
    element.addEventListener("compositionend", restrictArrangementNumber);
}

setMaxLengthLimit("arrangementnumber", 6);


/* ==================================================
フォーム入力値 正規化
================================================== */
function normalizeFormValue(value) {
    // 入力値共通：全角英数字・全角スペース・危険文字を登録前に整える。
    // 組立日報は子テーブル項目が多いため、全項目を同じルールで正規化する。
    if (!value) {
        return "";
    }

    return value
        // 全角英数字・記号を半角へ寄せる。
        .replace(/[\uFF01-\uFF5E]/g, function(s) {
            return String.fromCharCode(s.charCodeAt(0) - 0xFEE0);
        })
        // 名前などの間の空白は半角スペースだけを残す。
        .replace(/\u3000/g, " ")
        .replace(/ +/g, " ")
        .trim();
}

// ロットNoは入力途中で桁を補わず、入力確定後に25.4.2→25.04.02へ統一する。
// 空欄は任意入力のまま扱い、形式不一致は既存のpatternチェックに任せる。
function normalizeLotNo(value) {
    const normalized = normalizeFormValue(value);
    const parts = normalized.match(/^([0-9]{2})\.([0-9]{1,2})\.([0-9]{1,2})$/);
    if (!parts) return normalized;
    return parts[1] + "." + parts[2].padStart(2, "0") + "." + parts[3].padStart(2, "0");
}

function normalizeFormInputs(form) {
    // 登録・一時保存の直前に、フォーム内の文字入力をまとめて正規化する。
    // readonlyの自動計算欄もDBへ送信されるため対象に含める。
    // 送信直前にも未使用列を空欄・送信対象外にし、0や確認文字が復活して保存されることを防ぐ。
    updateComponentColumnAvailability();
    const elements = form.querySelectorAll("input[type='text'], input[type='number'], textarea");

    elements.forEach(function(element) {
        element.value = element.name === "lotno"
                ? normalizeLotNo(element.value) : normalizeFormValue(element.value);
    });
}

document.addEventListener("DOMContentLoaded", function() {
    const form = document.getElementById("Form");
    if (!form) {
        return;
    }

    const elements = form.querySelectorAll("input[type='text'], input[type='number'], textarea");
    elements.forEach(function(element) {
        // 入力欄を離れた時点で表記ゆれを画面上でも整える。
        element.addEventListener("blur", function() {
            this.value = this.name === "lotno"
                    ? normalizeLotNo(this.value) : normalizeFormValue(this.value);
        });
    });

    document.querySelectorAll(".stamp-select-input, .mini-stamp-select-input").forEach(function(select) {
        changeStampSelect(select);
    });
});


/* ==================================================
登録・更新処理
================================================== */
function submitForm(event) {
 // 登録・更新ボタン処理。
 // 一時保存ではなく本登録扱いのため、必須制御・時刻前後チェック・状態更新を行う。
 event.preventDefault();

 const form = document.getElementById("Form");
 // 構成部品の反映途中で登録すると明細が欠けるため、取得完了を待つ。
 if (form.dataset.componentLoading === "true") return;
 // 共通の半角変換・必須チェックより先に、手配番号が半角数字6桁か確認する。
 // 空欄・桁数不足・数字以外の場合は送信せず、専用メッセージを表示して入力欄へ戻す。
 const arrangementNumberInput = document.getElementById("arrangementnumber");
 if (!/^\d{6}$/.test(arrangementNumberInput.value)) {
     alert("手配番号は6桁の数字で入力してください。");
     arrangementNumberInput.focus();
     return false;
 }
 setSaveMode("");
 calculateWorkTime();

 // patternチェックより先にゼロ埋めし、25.4.2を入力エラーにせず25.04.02として登録する。
 normalizeFormInputs(form);

 // 不良コードありの場合、A～Oの空欄を0埋め
 fillZeroDefectNumberWhenCodeExists();

 // 作業前準備の必須制御
 updatePreparationRequired();

 // 作業終了後の必須制御
 updateCompletionRequired();

 // 初物・終物確認の必須制御
 updateFinalInspectionRequired();

 // 段取・作業・片付け・初物終物検査の開始/終了時刻を共通ルールで確認する。
 // すべて同日内の作業として扱い、開始時刻が終了時刻以上の場合は登録を止める。
 if (!validateAllTimeOrders(true)) {
     return;
 }

 if (!form.checkValidity()) {
     showRequiredMessage(form);
     return;
 }

 // 承認印があれば承認済、なければ未承認
 // 承認ハンコがあれば承認、なければ未承認として保存する。
 const statusElement = document.getElementById("status");
 const approverStamp2 = document.getElementById("approverstamp");
 const approverStamp2Value =
         approverStamp2 ? approverStamp2.value.trim() : "";
 const approverHidden = document.getElementById("approver");

 if (approverHidden) {
     approverHidden.value = approverStamp2Value;
 }

 if (statusElement) {
     if (approverStamp2Value !== "") {
         statusElement.value = "承認";
     } else {
         statusElement.value = "未承認";
     }
 }

 // readonly / disabled 対策
 // readonly / disabled項目もsubmit対象にする。
 const enableFields = [
     "partnumber",
     "productname",
     "colornumber",
     "setuptime",
     "worktime",
     "cleanuptime",
     "firstlastinspectiontime1",
     "firstlastinspectiontime2",
     "firstlastinspectiontime3",
     "totaltime"
 ];

 enableFields.forEach(function (id) {
     const element = document.getElementById(id);

     if (element) {
         element.removeAttribute("disabled");
     }
  });

  // 登録直前にフォーム全体を正規化し、DBへ入る値を揃える。
  normalizeFormInputs(form);
  if (!validateSafeInputs(form)) return false;
  form.submit();
}


/* ==================================================
   一時保存処理
================================================== */
function submitDraft(event) {
    // 一時保存ボタン処理。
    // HTML required を回避し、未記入状態でも途中保存できるようにする。
    event.preventDefault();

    const form = document.getElementById("Form");
    const statusElement = document.getElementById("status");
    // 一時保存でも通信途中の候補・明細は保存しない。
    if (form.dataset.componentLoading === "true") return;
    setSaveMode("draft");
    calculateWorkTime();
    // 開始入力済みの組は一時保存でも終了時刻・作業者を必須とする。
    if (!validateWorkPeriods(true, false)) return false;

    if (statusElement) {
        statusElement.value = "一時保存";
    }

    // 一時保存でも登録時と同じ入力ルールを適用する。
    normalizeFormInputs(form);
    if (!validateSafeInputs(form)) return false;
    form.submit();
}

/* ==================================================
   保存モード設定
   --------------------------------------------------
   type="button"化によりボタンのname/valueは自動送信されないため、
   明示的にhiddenへ保存モードをセットする。
================================================== */
function setSaveMode(value) {
    const form = document.getElementById("Form");

    if (!form) {
        return;
    }

    let saveModeInput = document.getElementById("saveMode");

    if (!saveModeInput) {
        saveModeInput = document.createElement("input");
        saveModeInput.type = "hidden";
        saveModeInput.id = "saveMode";
        saveModeInput.name = "saveMode";
        form.appendChild(saveModeInput);
    }

    saveModeInput.value = value;
}


/* ==================================================
   時間差計算
================================================== */
function calculateTimeDiff(startTime, endTime) {
    // HH:mm形式の開始・終了時刻から差分時間を小数で算出する。
    // 開始 >= 終了の場合は、別の入力チェックで警告する。
    if (!startTime || !endTime) {
        return "";
    }

    const start = new Date("2000-01-01T" + startTime + ":00");
    const end = new Date("2000-01-01T" + endTime + ":00");
    const diffMs = end - start;
    const diffHours = diffMs / (1000 * 60 * 60);

    return diffHours.toFixed(2);
}

function calculateSetupTime() {
    const start = document.getElementById("setupstarttime")?.value;
    const end = document.getElementById("setupendtime")?.value;
    const target = document.getElementById("setuptime");

    if (!target) {
        return;
    }

    if (!validateTimeOrder("setupstarttime", "setupendtime", "段取", false)) {
        target.value = "";
        calculateTotalTime();
        return;
    }

    target.value = calculateTimeDiff(start, end);
    calculateTotalTime();
}

// 作業1～5のうち「作業」の時刻差を秒単位で合算し、作業時間（合計）だけを表示する。
// 各組では丸めず合算後に小数2桁へ丸める。任意の未使用組へ0時などの値は補完しない。
function calculateWorkTime() {
    var target = document.getElementById("worktime");
    if (!target) return;
    updateWorkTimeRequired();
    var seconds = 0;
    for (var i = 1; i <= 5; i++) {
        var suffix = String(i);
        var start = document.getElementById("workstarttime" + suffix).value;
        var end = document.getElementById("workendtime" + suffix).value;
        var diff = start && end ? workDurationSeconds(start, end) : 0;
        if (!start || !end || diff <= 0) continue;
        // 成形と名の付く区分も計算外。workだけを加算し、全枠が計算外・未使用なら0.00とする。
        if (document.getElementById("worktype" + i).value === "work") seconds += diff;
    }
    target.value = validateWorkPeriods(false, true) ? (seconds / 3600).toFixed(2) : "";
    calculateTotalTime();
}

// ブラウザーの時刻入力（HH:mm、秒があればHH:mm:ss）を秒数へ変換する。
function workTimeSeconds(value) {
    var parts = value.split(":");
    return Number(parts[0]) * 3600 + Number(parts[1]) * 60 + Number(parts[2] || 0);
}

// 終了が開始より早い場合は翌日。開始と終了が同じ場合は入力検証で拒否する。
function workDurationSeconds(start, end) {
    var seconds = workTimeSeconds(end) - workTimeSeconds(start);
    return seconds < 0 ? seconds + 86400 : seconds;
}

// 日付を持たない時刻を前日・当日・翌日に展開し、深夜側の重複も検出する。
function workRangesOverlap(from, to, other) {
    for (var day = -1; day <= 1; day++) {
        var otherFrom = other.start + day * 86400;
        var otherTo = other.end + day * 86400;
        if (from < otherTo && otherFrom < to) return true;
    }
    return false;
}

// 区分を選んだ組は開始・終了・作業者を必須にする。区分を消しても入力済み値は勝手に削除しない。
function updateWorkTimeRequired() {
    for (var i = 1; i <= 5; i++) {
        var suffix = String(i);
        var start = document.getElementById("workstarttime" + suffix);
        var end = document.getElementById("workendtime" + suffix);
        var worker = document.getElementById("workworker" + i);
        var type = document.getElementById("worktype" + i);
        var used = !!(type.value || start.value || end.value || worker.value);
        type.required = used;
        document.getElementById(type.id + "_label").classList.toggle("required-label", used);
        start.required = used;
        end.required = used;
        worker.required = used;
        // 翌日の早朝を選べるよう、同日内の最小時刻制限は設定しない。
        end.removeAttribute("min");
        [start, end, worker].forEach(function(input) {
            document.getElementById(input.id + "_label").classList.toggle("required-label", used);
        });
    }
}

// 時刻順序と時間帯の重複を確認し、二重計上を防ぐ。隣接する時間帯は許可する。
// allowPartialは入力中の時間計算専用。登録・一時保存時はfalseで3項目を検証する。
function validateWorkPeriods(showAlert, allowPartial) {
    // BaseWorkInfoの許可コードとそろえる。breakは旧日報を更新するときの互換用。
    var validWorkTypes = ["work", "break", "rest", "lunch", "water", "sick", "other", "wait", "duty", "mold"];
    var ranges = [];
    for (var i = 1; i <= 5; i++) {
        var suffix = String(i);
        var start = document.getElementById("workstarttime" + suffix);
        var end = document.getElementById("workendtime" + suffix);
        document.getElementById("worktype" + i).setCustomValidity("");
        start.setCustomValidity("");
        end.setCustomValidity("");
        document.getElementById("workworker" + i).setCustomValidity("");
    }
    for (var i = 1; i <= 5; i++) {
        var suffix = String(i);
        var start = document.getElementById("workstarttime" + suffix);
        var end = document.getElementById("workendtime" + suffix);
        var worker = document.getElementById("workworker" + i);
        var errorInput = end;
        var message = "";
        var type = document.getElementById("worktype" + i).value;
        var used = !!(type || start.value || end.value || worker.value);
        // 区分だけでなく、開始・終了・作業者のいずれかを入力した組にも区分選択を要求する。
        if ((type && validWorkTypes.indexOf(type) === -1) || (used && !type)) {
            message = "作業区分を選択肢から選んでください。";
            errorInput = document.getElementById("worktype" + i);
        } else if (!allowPartial && used && (!start.value || !end.value || !worker.value)) {
            message = "作業時間" + i + "は開始時刻・終了時刻・作業者をすべて入力してください。";
            errorInput = !start.value ? start : !end.value ? end : worker;
        } else if (start.value && end.value) {
            var from = workTimeSeconds(start.value);
            var to = from + workDurationSeconds(start.value, end.value);
            if (from === to) message = "作業時間" + i + "の開始時刻と終了時刻は異なる時刻を入力してください。";
            for (var j = 0; !message && j < ranges.length; j++) {
                if (workRangesOverlap(from, to, ranges[j])) message = "作業時間" + ranges[j].period + "と" + i + "の時間帯が重複しています。";
            }
            ranges.push({start: from, end: to, period: i});
        }
        if (message) {
            errorInput.setCustomValidity(message);
            if (showAlert) errorInput.reportValidity();
            return false;
        }
    }
    return true;
}

/* ==================================================
   時刻共通：開始時刻 < 終了時刻 チェック
   --------------------------------------------------
   段取・片付け・初物終物検査の各時間について、開始時刻が終了時刻以上の場合は自動計算と登録を止める。
================================================== */
function validateTimeOrder(startId, endId, label, showAlert) {
    // 開始時刻 < 終了時刻 の共通チェック。
    // 登録時だけでなく、終了時刻選択時の即時警告にも使う。
    const startInput = document.getElementById(startId);
    const endInput = document.getElementById(endId);

    if (!startInput || !endInput) {
        return true;
    }

    const start = startInput.value;
    const end = endInput.value;

    // どちらか未入力の場合はrequired側の標準チェックに任せる。
    if (!start || !end) {
        endInput.setCustomValidity("");
        return true;
    }

    if (start >= end) {
        const message = label + "終了時刻は" + label + "開始時刻より後の時刻を入力してください。";
        endInput.setCustomValidity(message);

        if (showAlert) {
            alert(message);
            endInput.reportValidity();
            endInput.focus();
        }

        return false;
    }

    endInput.setCustomValidity("");
    return true;
}

function validateAllTimeOrders(showAlert) {
    if (!validateWorkPeriods(showAlert, false)) return false;
    const timeRules = [
        ["setupstarttime", "setupendtime", "段取"],
        ["cleanupstarttime", "cleanupendtime", "片付け"],
        ["firstlastinspectionstarttime1", "firstlastinspectionendtime1", "初物終物検査1"],
        ["firstlastinspectionstarttime2", "firstlastinspectionendtime2", "初物終物検査2"],
        ["firstlastinspectionstarttime3", "firstlastinspectionendtime3", "初物終物検査3"]
    ];

    for (let i = 0; i < timeRules.length; i++) {
        if (!validateTimeOrder(timeRules[i][0], timeRules[i][1], timeRules[i][2], showAlert)) {
            return false;
        }
    }

    return true;
}

// ------------------------------------------------------------
// 処理概要：終了時刻を選択した時点で、開始時刻 < 終了時刻 の共通警告を出す
// 目的　　：登録ボタン押下前に時刻の入力ミスを現場で気付けるようにする
// 注意点　：開始・終了のどちらかが空欄の場合は警告せず、必須チェックまたは任意項目扱いに任せる
// ------------------------------------------------------------
function bindEndTimeOrderAlert(startId, endId, label) {
    const endInput = document.getElementById(endId);

    if (!endInput) {
        return;
    }

    endInput.addEventListener("change", function() {
        validateTimeOrder(startId, endId, label, true);
    });
}

function calculateCleanupTime() {
    const start = document.getElementById("cleanupstarttime")?.value;
    const end = document.getElementById("cleanupendtime")?.value;
    const target = document.getElementById("cleanuptime");

    if (!target) {
        return;
    }

    if (!validateTimeOrder("cleanupstarttime", "cleanupendtime", "片付け", false)) {
        target.value = "";
        calculateTotalTime();
        return;
    }

    target.value = calculateTimeDiff(start, end);
    calculateTotalTime();
}

function calculateFirstLastInspectionTime1() {
    updateInspectionTimeRequired();
    const start = document.getElementById("firstlastinspectionstarttime1")?.value;
    const end = document.getElementById("firstlastinspectionendtime1")?.value;
    const target = document.getElementById("firstlastinspectiontime1");

    if (!target) {
        return;
    }

    if (!validateTimeOrder("firstlastinspectionstarttime1", "firstlastinspectionendtime1", "初物終物検査1", false)) {
        target.value = "";
        calculateTotalTime();
        return;
    }

    target.value = calculateTimeDiff(start, end);
    calculateTotalTime();
}

function calculateFirstLastInspectionTime2() {
    updateInspectionTimeRequired();
    const start = document.getElementById("firstlastinspectionstarttime2")?.value;
    const end = document.getElementById("firstlastinspectionendtime2")?.value;
    const target = document.getElementById("firstlastinspectiontime2");

    if (!target) {
        return;
    }

    if (!validateTimeOrder("firstlastinspectionstarttime2", "firstlastinspectionendtime2", "初物終物検査2", false)) {
        target.value = "";
        calculateTotalTime();
        return;
    }

    target.value = calculateTimeDiff(start, end);
    calculateTotalTime();
}

function calculateFirstLastInspectionTime3() {
    updateInspectionTimeRequired();
    const start = document.getElementById("firstlastinspectionstarttime3")?.value;
    const end = document.getElementById("firstlastinspectionendtime3")?.value;
    const target = document.getElementById("firstlastinspectiontime3");

    if (!target) {
        return;
    }

    if (!validateTimeOrder("firstlastinspectionstarttime3", "firstlastinspectionendtime3", "初物終物検査3", false)) {
        target.value = "";
        calculateTotalTime();
        return;
    }

    target.value = calculateTimeDiff(start, end);
    calculateTotalTime();
}

function calculateTotalTime() {
    // 段取・作業・片付け・初物終物検査の時間を合算し、合計時間へ反映する。
    // 未入力欄は0として扱い、途中入力中でも画面がNaN表示にならないようにする。
    const setuptime = parseFloat(document.getElementById("setuptime")?.value) || 0;
    const worktime = parseFloat(document.getElementById("worktime")?.value) || 0;
    const cleanuptime = parseFloat(document.getElementById("cleanuptime")?.value) || 0;
    const firstlastinspectiontime1 = parseFloat(document.getElementById("firstlastinspectiontime1")?.value) || 0;
    const firstlastinspectiontime2 = parseFloat(document.getElementById("firstlastinspectiontime2")?.value) || 0;
    const firstlastinspectiontime3 = parseFloat(document.getElementById("firstlastinspectiontime3")?.value) || 0;

    const total =
        setuptime +
        worktime +
        cleanuptime +
        firstlastinspectiontime1 +
        firstlastinspectiontime2 +
        firstlastinspectiontime3;

    const totalElement = document.getElementById("totaltime");

    if (totalElement) {
        totalElement.value = total.toFixed(2);
    }
}


/* ==================================================
   払出必要数・良品使用数計算
   払出必要数：生産予定数 × 員数
   良品使用数：出来高数 × 員数
================================================== */
// 構成品番の有無だけで使用列を判定する。員数0や不良数0を使用列の判定材料にはしない。
function hasComponentAt(index) {
    const input = document.getElementsByName("componentpartnumber")[index];
    return !!input && input.value.trim() !== "";
}

// ------------------------------------------------------------
// 処理概要：構成品番がない列の作業前準備・不良数・数量確認を入力対象外にする
// 目的　　：A～Oのうち構成品番のない列へ0や確認文字を入れず、必須エラーと余分なDB明細を防ぐ
// 注意点　：区分のhiddenも同時に無効化し、送信配列の区分と値の対応を維持する
// ------------------------------------------------------------
function updateComponentColumnAvailability() {
    const names = [
        "preparationcolumnlabel", "componentpartnumber", "componentproductname", "quantity",
        "requiredissuequantity", "lotno", "issuedquantity", "requiredissuequantityconfirmation",
        "defectcolumnlabel", "numberdefectsA1", "numberdefectsA2", "numberdefectsA3",
        "numberdefectsB1", "numberdefectsB2", "numberdefectsB3", "completioncolumnlabel",
        "goodquantity", "defectivequantity", "remainingquantity", "replenishmentquantity", "total",
        "consistencyconfirmation", "quantityconfirmation", "workconfirmation"
    ];
    for (let i = 0; i < document.getElementsByName("componentpartnumber").length; i++) {
        const active = hasComponentAt(i);
        names.forEach(function(name) {
            const input = document.getElementsByName(name)[i];
            if (!input) return;
            // セルだけを隠し、DOM上のA～O順と既存の送信対象制御は維持する。
            // 品番を変更して再び使用する列になった場合も、同じ入力欄を再表示できる。
            const cell = input.closest("td, th");
            if (cell) cell.classList.toggle("component-column-hidden", !active);
            input.disabled = !active;
            if (!active) {
                input.required = false;
                input.setCustomValidity("");
                input.classList.remove("input-required-error", "check-ok", "check-ng");
                input.title = "";
                // hiddenのA～Oラベルは再選択時にも必要なため、値そのものは維持する。
                if (input.type !== "hidden") input.value = "";
                if (input.hasAttribute("placeholder")) {
                    // 未使用列の案内文字も消し、品番を選び直して使用列に戻ったときだけ復元する。
                    input.dataset.componentPlaceholder = input.getAttribute("placeholder");
                    input.removeAttribute("placeholder");
                }
            } else if (input.dataset.componentPlaceholder !== undefined) {
                input.setAttribute("placeholder", input.dataset.componentPlaceholder);
                delete input.dataset.componentPlaceholder;
            }
        });
    }
    updateComponentTableLayout();
}

// ------------------------------------------------------------
// 処理概要：使用する構成部品の列数に合わせ、準備・不良・終了後の3表を縮める
// 目的　　：未使用列による不要な横スクロールをなくし、各列の入力幅は確保する
// 注意点　：途中の空き列も非表示にするが、A～Oのラベルや入力配列は並べ替えない
// ------------------------------------------------------------
function updateComponentTableLayout() {
    const activeColumns = Array.from(document.getElementsByName("componentpartnumber"),
        function(input, index) { return hasComponentAt(index); });
    const count = activeColumns.filter(Boolean).length;
    document.querySelectorAll(".preparation-table, .assembly-defect-table, .workcompletion-table")
        .forEach(function(table) {
            // 左見出しと説明欄に520px、使用部品1列につき170pxを確保する。
            table.style.setProperty("--component-table-min-width", (520 + count * 170) + "px");
            table.querySelectorAll("col.col-item").forEach(function(col, index) {
                col.classList.toggle("component-column-hidden", !activeColumns[index]);
            });
            table.querySelectorAll(".preparation-col-header, .assembly-col-header, .completion-column-label")
                .forEach(function(header, index) {
                    header.classList.toggle("component-column-hidden", !activeColumns[index]);
                });
            // 共通不良コードの結合セルは、見えている部品列の幅だけに広げる。
            // 未選択時は部品列が0本になるため、結合セルも隠して余分な列を作らない。
            table.querySelectorAll(".defect-code-cell").forEach(function(cell) {
                cell.colSpan = Math.max(1, count);
                cell.classList.toggle("component-column-hidden", count === 0);
            });
        });
}

// 不良数が0へ戻った場合は補充数量も解除し、無効な古い数量の加算・保存を防ぐ。
// 使用列はreadonlyで送信配列を維持し、構成品番のない列は既存のdisabled制御に従う。
function updateReplenishmentAvailability() {
    const inputs = document.getElementsByName("replenishmentquantity");
    const defects = document.getElementsByName("defectivequantity");
    for (let i = 0; i < inputs.length; i++) {
        const enabled = hasComponentAt(i) && defects[i] && toNumber(defects[i].value) >= 1;
        inputs[i].readOnly = !enabled;
        inputs[i].required = false;
        if (!enabled) {
            inputs[i].value = "";
            inputs[i].setCustomValidity("");
            inputs[i].classList.remove("input-required-error");
        }
    }
}

function calculateRequiredIssueQuantity() {
    // 作業前は予定数、作業終了後は完成良品の出来高を基準とし、不良数は良品から控除しない。
    const planned = toComparableNumber(document.getElementById("plannedquantity").value);
    const output = toComparableNumber(document.getElementById("productionoutput").value);
    const quantityInputs = document.getElementsByName("quantity");
    const goodInputs = document.getElementsByName("goodquantity");
    const requiredInputs = document.getElementsByName("requiredissuequantity");
    const remainingInput = document.getElementById("plannedremaining");
    // 未入力は未入力のまま、出来高が予定以上の場合は残0とする。部品の残数は現物確認で入力する。
    remainingInput.value = planned !== null && output !== null && planned >= 0 && output >= 0
            ? Math.max(planned - output, 0) : "";
    for (let i = 0; i < quantityInputs.length; i++) {
        const quantity = toComparableNumber(quantityInputs[i].value);
        const active = hasComponentAt(i) && quantity !== null && quantity >= 0;
        if (requiredInputs[i]) requiredInputs[i].value = active && planned !== null && planned >= 0
                ? planned * quantity : "";
        if (goodInputs[i]) goodInputs[i].value = active && output !== null && output >= 0
                ? output * quantity : "";
    }
    calculateCompletionTotal();
}


/* ==================================================
   不良数合計
================================================== */
function calculateDefectiveQuantity() {
    // ⑤組立不良：原不良・加工不良のA～O不良数を列ごとに合計する。
    // 合計結果は⑥作業終了後の不良数へ反映し、良品使用数の再計算につなげる。
    const defectNames = [
        "numberdefectsA1",
        "numberdefectsA2",
        "numberdefectsA3",
        "numberdefectsB1",
        "numberdefectsB2",
        "numberdefectsB3"
    ];

    const defectiveQuantityInputs = document.getElementsByName("defectivequantity");

    for (let i = 0; i < defectiveQuantityInputs.length; i++) {
        // 未使用列には計算結果の0を表示しない。
        if (!hasComponentAt(i)) {
            defectiveQuantityInputs[i].value = "";
            continue;
        }
        let total = 0;

        for (let j = 0; j < defectNames.length; j++) {
            const defectInputs = document.getElementsByName(defectNames[j]);

            if (defectInputs[i]) {
                const value = parseInt(defectInputs[i].value, 10);

                if (!isNaN(value)) {
                    total += value;
                }
            }
        }

        defectiveQuantityInputs[i].value = total;
    }

    calculateRequiredIssueQuantity();
}


/* ==================================================
   ⑥数量確認計算
================================================== */
function toNumber(value) {
    const num = parseInt(value, 10);
    return isNaN(num) ? 0 : num;
}

/* ==================================================
   整合判定用の数値変換
   --------------------------------------------------
   実際払出数・⑥数量確認は文字列比較せず、数値へ変換して比較する。
   空欄や数値化できない値は未判定として扱い、OK/NGを出さない。
================================================== */
function toComparableNumber(value) {
    if (value === null || value === undefined) {
        return null;
    }

    const normalized = normalizeFormValue(String(value));

    if (normalized === "") {
        return null;
    }

    const numberValue = Number(normalized);

    if (!Number.isFinite(numberValue)) {
        return null;
    }

    // 数量は整数運用だが、ブラウザや入力形式により500.0のような値もあり得るため、
    // 比較前に小数3桁へ丸め、表示上同じ数量がNGになることを防ぐ。
    return Math.round(numberValue * 1000) / 1000;
}

function calculateCompletionTotal() {
    // ⑥＝②良品使用数。補充品を使った完成良品も出来高に含まれるため、⑤は再加算しない。
    // ③不良数・④残数は⑥に含めず、整合判定で合算して払出総数と照合する。
    updateReplenishmentAvailability();
    const goodInputs = document.querySelectorAll(".completion-good-input");
    const totalInputs = document.querySelectorAll(".completion-total-input");
    for (let i = 0; i < totalInputs.length; i++) {
        // 出来高未入力を0に変換しない。未確定の実績を誤ってOK判定することを防ぐ。
        totalInputs[i].value = hasComponentAt(i) && goodInputs[i] ? goodInputs[i].value : "";
    }
    checkQuantityConsistency();
    updateCompletionRequired();
}


/* ==================================================
   整合確認
================================================== */
function checkQuantityConsistency() {
    // 指定の比較式：①実際払出数と⑥数量確認＋③不良数＋④残数を比較する。
    // ①は補充を含む払出総数。良品分⑥（②）・不良③・未使用の残数④の合計と照合する。
    const issuedInputs = document.getElementsByName("issuedquantity");
    const replenishmentInputs = document.getElementsByName("replenishmentquantity");
    const remainingInputs = document.getElementsByName("remainingquantity");
    const defectInputs = document.getElementsByName("defectivequantity");
    const totalInputs = document.getElementsByName("total");
    const checkInputs = document.getElementsByName("consistencyconfirmation");

    for (let i = 0; i < checkInputs.length; i++) {
        const issued = issuedInputs[i] ? toComparableNumber(issuedInputs[i].value) : null;
        const remaining = remainingInputs[i] ? toComparableNumber(remainingInputs[i].value) : null;
        const defective = defectInputs[i] ? toComparableNumber(defectInputs[i].value) : null;
        const total = totalInputs[i] ? toComparableNumber(totalInputs[i].value) : null;
        // 任意の補充数量だけ空欄を0とする。数値化できない入力は0に置き換えず未判定にする。
        // 補充は①の内訳として別途検証し、不正な値を入力中はOKと判定しない。
        const replenishmentValue = replenishmentInputs[i] ? replenishmentInputs[i].value : "";
        const replenishment = normalizeFormValue(replenishmentValue) === "" ? 0 : toComparableNumber(replenishmentValue);
        checkInputs[i].classList.remove("check-ok", "check-ng");
        checkInputs[i].title = "";

        if (!hasComponentAt(i) || issued === null || remaining === null
                || total === null || defective === null || replenishment === null) {
            checkInputs[i].value = "";
        } else {
            // 良品・不良・残数の合計にも既存の小数3桁丸めを適用し、浮動小数点の誤差を防ぐ。
            const issuedTotal = issued;
            const confirmedTotal = toComparableNumber(total + defective + remaining);
            const matches = issuedTotal === confirmedTotal;
            checkInputs[i].value = matches ? "OK" : "NG";
            checkInputs[i].classList.add(matches ? "check-ok" : "check-ng");
            checkInputs[i].title = "払出総数（①）=" + issuedTotal
                    + " / 内訳合計（⑥＋③＋④）=" + confirmedTotal
                    + " / 差（払出総数－内訳合計）=" + toComparableNumber(issuedTotal - confirmedTotal);
        }
    }
    // 自動判定結果に応じて、確認欄の入力漏れを防ぐ既存の必須制御を更新する。
    updateCompletionRequired();
}


/* ==================================================
   不良コード制御
================================================== */
const defectItemsA = [
    { codeName: "defectclassificationcodeA1", numberName: "numberdefectsA1" },
    { codeName: "defectclassificationcodeA2", numberName: "numberdefectsA2" },
    { codeName: "defectclassificationcodeA3", numberName: "numberdefectsA3" }
];

const defectItemsB = [
    { codeName: "defectclassificationcodeB1", numberName: "numberdefectsB1" },
    { codeName: "defectclassificationcodeB2", numberName: "numberdefectsB2" },
    { codeName: "defectclassificationcodeB3", numberName: "numberdefectsB3" }
];

function hasAnyDefectNumber(numberName) {
    const numberInputs = document.getElementsByName(numberName);

    for (let i = 0; i < numberInputs.length; i++) {
        if (hasComponentAt(i) && numberInputs[i].value !== "") {
            return true;
        }
    }

    return false;
}

function updateDefectRequired(codeSelect, numberName) {
    // 不良コードと不良数の必須関係を制御する。
    // 不良数がある場合はコード必須、コードがある場合は構成品番のある区分の不良数を必須にする。
    if (!codeSelect) {
        return;
    }

    const numberInputs = document.getElementsByName(numberName);
    const hasCode = codeSelect.value !== "";
    const hasNumber = hasAnyDefectNumber(numberName);

    codeSelect.required = hasNumber;

    for (let i = 0; i < numberInputs.length; i++) {
        numberInputs[i].required = hasComponentAt(i) && hasCode;
    }
}

function preventDuplicateDefectCode(currentSelect, targetItems) {
    // 同じ不良分類内でコードが重複しないようにする。
    // 重複時は現在選択した値を戻し、集計時の分類不整合を防ぐ。
    const selectedValue = currentSelect.value;

    if (!selectedValue) {
        return;
    }

    for (let i = 0; i < targetItems.length; i++) {
        const otherSelect = document.getElementsByName(targetItems[i].codeName)[0];

        if (!otherSelect || otherSelect === currentSelect) {
            continue;
        }

        if (otherSelect.value === selectedValue) {
            alert("同じ不良分類コードが複数選択されています。重複を避けてください。");
            currentSelect.value = "";
            return;
        }
    }
}

function bindDefectControl(targetItems) {
    // 不良コードselectと不良数inputのイベントをまとめて設定する。
    // A側・B側の同じ処理を共通化し、入力時に必須制御と自動計算を連動させる。
    for (let i = 0; i < targetItems.length; i++) {
        const codeSelect = document.getElementsByName(targetItems[i].codeName)[0];
        const numberInputs = document.getElementsByName(targetItems[i].numberName);

        if (!codeSelect) {
            continue;
        }

        codeSelect.setAttribute("data-number-name", targetItems[i].numberName);

        updateDefectRequired(codeSelect, targetItems[i].numberName);

        codeSelect.addEventListener("change", function () {
            const targetNumberName = this.getAttribute("data-number-name");

            preventDuplicateDefectCode(this, targetItems);
            updateDefectRequired(this, targetNumberName);

            if (typeof changeForm === "function") {
                changeForm();
            }
        });

        for (let j = 0; j < numberInputs.length; j++) {
            numberInputs[j].setAttribute("data-code-name", targetItems[i].codeName);
            numberInputs[j].setAttribute("data-number-name", targetItems[i].numberName);

            numberInputs[j].addEventListener("input", function () {
                const targetCodeName = this.getAttribute("data-code-name");
                const targetNumberName = this.getAttribute("data-number-name");
                const targetCodeSelect = document.getElementsByName(targetCodeName)[0];

                validateInput(this);
                updateDefectRequired(targetCodeSelect, targetNumberName);
                calculateDefectiveQuantity();

                if (typeof changeForm === "function") {
                    changeForm();
                }
            });
        }
    }
}

/* ==================================================
不良コードありの場合、構成品番があるA～Oの不良数の空欄を0で埋める
================================================== */
function fillZeroDefectNumberWhenCodeExists() {
 // 登録直前処理。
 // 不良コードが選択されている行では、使用列だけ空欄の不良数を0として保存する。

 const defectPairs = [
     { codeName: "defectclassificationcodeA1", numberName: "numberdefectsA1" },
     { codeName: "defectclassificationcodeA2", numberName: "numberdefectsA2" },
     { codeName: "defectclassificationcodeA3", numberName: "numberdefectsA3" },
     { codeName: "defectclassificationcodeB1", numberName: "numberdefectsB1" },
     { codeName: "defectclassificationcodeB2", numberName: "numberdefectsB2" },
     { codeName: "defectclassificationcodeB3", numberName: "numberdefectsB3" }
 ];

 defectPairs.forEach(function(pair) {

     const codeSelect = document.getElementsByName(pair.codeName)[0];
     const numberInputs = document.getElementsByName(pair.numberName);

     if (!codeSelect) {
         return;
     }

     // 不良コードが空なら、不良数は触らない
     if (codeSelect.value === "") {
         return;
     }

     // 不良コードが入っている場合も、構成品番のない列は空欄のまま維持する。
     for (let i = 0; i < numberInputs.length; i++) {
         if (!hasComponentAt(i)) {
             numberInputs[i].value = "";
             numberInputs[i].required = false;
             continue;
         }
         if (numberInputs[i].value === "") {
             numberInputs[i].value = "0";
         }
     }
 });

 calculateDefectiveQuantity();
 calculateCompletionTotal();
 checkQuantityConsistency();
}

/* ==================================================
   初期値セット用
================================================== */
function setArrayValue(name, index, value) {
    // ServletからJSPへ戻された配列値を、同じindexの入力欄へ復元する。
    // エラー時や更新画面で明細行の入力保持に使用する。
    const elements = document.getElementsByName(name);

    if (elements[index]) {
        elements[index].value = value ? value : "";
    }
}

/* ==================================================
作業前準備：必須制御
・部品名/員数/払出必要数がある場合 → 実際払出数 必須
・実際払出数がある場合 → 確認欄 必須
================================================== */
function updatePreparationRequired() {
 // ④作業前準備の必須制御。
 // 構成部品情報がある行は実際払出数を必須にし、払出数入力後は確認欄を必須にする。
 // ロットNoは現品票確認用の任意項目として扱い、必須判定から除外する。

 const componentpartnumberInputs =
     document.getElementsByName("componentpartnumber");

 const componentproductnameInputs =
     document.getElementsByName("componentproductname");

 const quantityInputs =
     document.getElementsByName("quantity");

 const requiredissuequantityInputs =
     document.getElementsByName("requiredissuequantity");

 const issuedquantityInputs =
     document.getElementsByName("issuedquantity");

 const confirmationSelects =
     document.getElementsByName("requiredissuequantityconfirmation");

 for (let i = 0; i < issuedquantityInputs.length; i++) {

     const componentpartnumber =
         componentpartnumberInputs[i] ? componentpartnumberInputs[i].value.trim() : "";

     const componentproductname =
         componentproductnameInputs[i] ? componentproductnameInputs[i].value.trim() : "";

     const quantity =
         quantityInputs[i] ? quantityInputs[i].value.trim() : "";

     const requiredissuequantity =
         requiredissuequantityInputs[i] ? requiredissuequantityInputs[i].value.trim() : "";

     const issuedquantity =
         issuedquantityInputs[i] ? issuedquantityInputs[i].value.trim() : "";

     const hasPreparationInfo =
         componentpartnumber !== "" ||
         componentproductname !== "" ||
         quantity !== "" ||
         requiredissuequantity !== "";

     const hasIssuedQuantity =
         issuedquantity !== "";

     // 部品名・員数・払出必要数が入っている場合、実際払出数を必須
     if (issuedquantityInputs[i]) {
         issuedquantityInputs[i].required = hasComponentAt(i) && hasPreparationInfo;
     }

     // 実際払出数が入っている場合、確認欄を必須
     if (confirmationSelects[i]) {
         confirmationSelects[i].required = hasComponentAt(i) && hasIssuedQuantity;
     }
 }
}

/* ==================================================
作業終了後：必須制御
・構成品番がある列の④残数は入力必須
・①実際払出数、②良品使用数、③不良数、④残数、⑥数量確認が入っている
  → 整合確認を必須扱い
・整合確認が入っている
  → 確認欄を必須
================================================== */
function updateCompletionRequired() {
 // ⑥作業終了後の必須制御。
 // 使用列の残数を必須にし、数量確認が揃った場合は整合確認と確認欄の入力漏れを防ぐ。

 const issuedquantityInputs =
     document.getElementsByName("issuedquantity");

 const goodquantityInputs =
     document.getElementsByName("goodquantity");

 const defectivequantityInputs =
     document.getElementsByName("defectivequantity");

 const remainingquantityInputs =
     document.getElementsByName("remainingquantity");

 const totalInputs =
     document.getElementsByName("total");

 const consistencyconfirmationInputs =
     document.getElementsByName("consistencyconfirmation");

 const workconfirmationSelects =
     document.getElementsByName("workconfirmation");

 for (let i = 0; i < remainingquantityInputs.length; i++) {

     const issuedquantity =
         issuedquantityInputs[i] ? issuedquantityInputs[i].value.trim() : "";

     const goodquantity =
         goodquantityInputs[i] ? goodquantityInputs[i].value.trim() : "";

     const defectivequantity =
         defectivequantityInputs[i] ? defectivequantityInputs[i].value.trim() : "";

     const remainingquantity =
         remainingquantityInputs[i] ? remainingquantityInputs[i].value.trim() : "";

     const total =
         totalInputs[i] ? totalInputs[i].value.trim() : "";

     const consistencyconfirmation =
         consistencyconfirmationInputs[i] ? consistencyconfirmationInputs[i].value.trim() : "";

     /* 構成品番がある列だけ④残数を必須にする。 */
     if (remainingquantityInputs[i]) {
         remainingquantityInputs[i].required = hasComponentAt(i);
     }

     /*
        ①実際払出数
        ②良品使用数
        ③不良数
        ④残数
        ⑥数量確認
        が入力されている場合、整合確認を必須扱い
     */
     const hasCompletionInfo =
         issuedquantity !== "" &&
         goodquantity !== "" &&
         defectivequantity !== "" &&
         remainingquantity !== "" &&
         total !== "";

     if (consistencyconfirmationInputs[i]) {
         consistencyconfirmationInputs[i].required = hasComponentAt(i) && hasCompletionInfo;
     }

     /*
        整合確認が入っている場合、確認欄を必須
     */
     if (workconfirmationSelects[i]) {
         workconfirmationSelects[i].required = hasComponentAt(i) && consistencyconfirmation !== "";
     }
 }
}

// ③の検査時間設定と入力済みの組に合わせ、時刻の必須表示を更新する。
// 必須時は従来どおり1組目が必須。2・3組目は使用時だけ開始・終了をそろえる。
function updateInspectionTimeRequired() {
    // 新規管理者の選択を即時反映する。保存済み・一般作業者はサーバーの設定で固定する。
    var setting = document.getElementById("inspectionRequirement");
    var inspectionRequired = setting ? setting.value !== "optional" : <%= finalInspectionRequired %>;
    // 管理者が切り替えた直後も、赤字の【必須】と灰色の【任意】を排他的に表示する。
    var requirementStatus = document.getElementById("inspectionRequirementStatus");
    requirementStatus.textContent = "入力設定：";
    requirementStatus.classList.toggle("required-label", inspectionRequired);
    requirementStatus.classList.toggle("optional-label", !inspectionRequired);
    for (var period = 1; period <= 3; period++) {
        var start = document.getElementById("firstlastinspectionstarttime" + period);
        var end = document.getElementById("firstlastinspectionendtime" + period);
        var total = document.getElementById("firstlastinspectiontime" + period);
        var required = (inspectionRequired && period === 1) || !!(start.value || end.value);
        [start, end, total].forEach(function(input) {
            input.required = required;
            document.getElementById(input.id + "_label").classList.toggle("required-label", required);
        });
    }
}

/* ==================================================
初物・終物確認：必須制御
⑦は従来どおり全確認項目を必須とする。③の検査時間設定の影響を受けない。
承認印は管理者入力になるため、未選択でも未承認として登録できるようにする。
================================================== */
function updateFinalInspectionRequired() {
    // ⑦初物・終物確認の必須制御。
    const requiredNames = [
        "productappearanceInitialCheck",
        "productappearanceInitialWorker",
        "productappearanceInitialChecker",
        "productappearanceFinalCheck",
        "productappearanceFinalWorker",
        "productappearanceFinalChecker",
        "assemblyspecificationInitialCheck",
        "assemblyspecificationInitialWorker",
        "assemblyspecificationInitialChecker",
        "assemblyspecificationFinalCheck",
        "assemblyspecificationFinalWorker",
        "assemblyspecificationFinalChecker",
        "packingspecificationInitialCheck",
        "packingspecificationInitialWorker",
        "packingspecificationInitialChecker",
        "packingspecificationFinalCheck",
        "packingspecificationFinalWorker",
        "packingspecificationFinalChecker"
    ];

    requiredNames.forEach(function(name) {
        const element = document.getElementsByName(name)[0];

        if (element) {
            element.required = true;
        }
    });

    // 承認印は作業者登録時に未選択でも登録できるよう、必須対象から外す。
    const approverStamp = document.getElementById("approverstamp");

    if (approverStamp) {
        approverStamp.required = false;
    }
}

/* ==================================================
DOM読込後イベント
================================================== */
document.addEventListener("DOMContentLoaded", function () {

 /* ==================================================
    共通：要素が存在する場合だけイベント設定
 ================================================== */
 function addChangeEvent(id, func) {
     const element = document.getElementById(id);

     if (element) {
         element.addEventListener("change", func);
         element.addEventListener("input", func);
     }
 }


 /* ==================================================
    ① 時間計算イベント
 ================================================== */
 addChangeEvent("setupstarttime", calculateSetupTime);
 addChangeEvent("setupendtime", calculateSetupTime);

 // 追加4組も変更時に合計時間と任意組の必須状態を更新する。
 for (var period = 1; period <= 5; period++) {
     var suffix = String(period);
     addChangeEvent("workstarttime" + suffix, calculateWorkTime);
     addChangeEvent("workendtime" + suffix, calculateWorkTime);
     addChangeEvent("workworker" + period, calculateWorkTime);
     // 区分変更時にも即座に作業以外の時間を除外し、入力済み組の必須状態を更新する。
     addChangeEvent("worktype" + period, calculateWorkTime);
     // 作業1～5は翌日終了を許可する専用チェックで、同時刻・重複を確認する。
     document.getElementById("workendtime" + suffix).addEventListener("change", function() {
         validateWorkPeriods(true, true);
     });
 }

 addChangeEvent("cleanupstarttime", calculateCleanupTime);
 addChangeEvent("cleanupendtime", calculateCleanupTime);

 addChangeEvent("firstlastinspectionstarttime1", calculateFirstLastInspectionTime1);
 addChangeEvent("firstlastinspectionendtime1", calculateFirstLastInspectionTime1);

 addChangeEvent("firstlastinspectionstarttime2", calculateFirstLastInspectionTime2);
 addChangeEvent("firstlastinspectionendtime2", calculateFirstLastInspectionTime2);

  addChangeEvent("firstlastinspectionstarttime3", calculateFirstLastInspectionTime3);
  addChangeEvent("firstlastinspectionendtime3", calculateFirstLastInspectionTime3);

  // 終了時刻を選択したタイミングで、開始時刻より後かどうかを共通ルールで警告する。
  bindEndTimeOrderAlert("setupstarttime", "setupendtime", "段取");
  bindEndTimeOrderAlert("cleanupstarttime", "cleanupendtime", "片付け");
  bindEndTimeOrderAlert("firstlastinspectionstarttime1", "firstlastinspectionendtime1", "初物終物検査1");
  bindEndTimeOrderAlert("firstlastinspectionstarttime2", "firstlastinspectionendtime2", "初物終物検査2");
  bindEndTimeOrderAlert("firstlastinspectionstarttime3", "firstlastinspectionendtime3", "初物終物検査3");


  /* ==================================================
    ② 生産予定数・員数変更時
    払出必要数＝生産予定数 × 員数、良品使用数＝出来高数 × 員数
 ================================================== */
 const plannedquantityInput = document.getElementsByName("plannedquantity")[0];

 if (plannedquantityInput) {
     plannedquantityInput.addEventListener("input", calculateRequiredIssueQuantity);
     plannedquantityInput.addEventListener("change", calculateRequiredIssueQuantity);
 }

 // 出来高の変更時も良品使用数と生産予定残を再計算する。
 const productionoutputInput = document.getElementById("productionoutput");
 productionoutputInput.addEventListener("input", calculateRequiredIssueQuantity);
 productionoutputInput.addEventListener("change", calculateRequiredIssueQuantity);
 const quantityInputs = document.getElementsByName("quantity");

 for (let i = 0; i < quantityInputs.length; i++) {
     quantityInputs[i].addEventListener("input", calculateRequiredIssueQuantity);
     quantityInputs[i].addEventListener("change", calculateRequiredIssueQuantity);
 }


 /* ==================================================
    ③ 補充数量変更時
    良品使用数＝数量確認（補充は払出総数の内訳として記録する）
 ================================================== */
 const replenishmentInputs = document.getElementsByName("replenishmentquantity");

 for (let i = 0; i < replenishmentInputs.length; i++) {
     replenishmentInputs[i].addEventListener("input", calculateCompletionTotal);
     replenishmentInputs[i].addEventListener("change", calculateCompletionTotal);
 }


 /* ==================================================
    ④ 実際払出数・残数変更時
    整合確認を再判定
 ================================================== */
 const issuedInputs = document.getElementsByName("issuedquantity");

 for (let i = 0; i < issuedInputs.length; i++) {
     issuedInputs[i].addEventListener("input", checkQuantityConsistency);
     issuedInputs[i].addEventListener("change", checkQuantityConsistency);
 }

 // 残数の修正でも数量収支を即時再判定する。⑥の自動計算値は変更しない。
 const remainingInputs = document.getElementsByName("remainingquantity");
 for (let i = 0; i < remainingInputs.length; i++) {
     remainingInputs[i].addEventListener("input", checkQuantityConsistency);
     remainingInputs[i].addEventListener("change", checkQuantityConsistency);
 }



 /* ==================================================
    ⑤ 不良コード・不良数制御
 ================================================== */
 bindDefectControl(defectItemsA);
 bindDefectControl(defectItemsB);


 /* ==================================================
    ⑥ 不良コード変更時：構成品番があるA～Oの空欄を0埋め
 ================================================== */
 const defectCodeNames = [
     "defectclassificationcodeA1",
     "defectclassificationcodeA2",
     "defectclassificationcodeA3",
     "defectclassificationcodeB1",
     "defectclassificationcodeB2",
     "defectclassificationcodeB3"
 ];

 defectCodeNames.forEach(function(codeName) {

     const codeSelect = document.getElementsByName(codeName)[0];

     if (codeSelect) {
         codeSelect.addEventListener("change", function() {

             fillZeroDefectNumberWhenCodeExists();
             calculateDefectiveQuantity();
             calculateCompletionTotal();
             checkQuantityConsistency();

             if (typeof changeForm === "function") {
                 changeForm();
             }
         });
     }
 });


 /* ==================================================
    ⑦ 品番・品名・カラーナンバー復元
 ================================================== */


 /* ==================================================
 作業前準備：必須制御
 ・部品名/員数/払出必要数がある場合 → 実際払出数 必須
 ・実際払出数がある場合 → 確認欄 必須
================================================== */
function updatePreparationRequired() {

  const componentpartnumberInputs =
      document.getElementsByName("componentpartnumber");

  const componentproductnameInputs =
      document.getElementsByName("componentproductname");

  const quantityInputs =
      document.getElementsByName("quantity");

  const requiredissuequantityInputs =
      document.getElementsByName("requiredissuequantity");

  const issuedquantityInputs =
      document.getElementsByName("issuedquantity");

  const confirmationSelects =
      document.getElementsByName("requiredissuequantityconfirmation");

  for (let i = 0; i < issuedquantityInputs.length; i++) {

      const componentpartnumber =
          componentpartnumberInputs[i] ? componentpartnumberInputs[i].value.trim() : "";

      const componentproductname =
          componentproductnameInputs[i] ? componentproductnameInputs[i].value.trim() : "";

      const quantity =
          quantityInputs[i] ? quantityInputs[i].value.trim() : "";

      const requiredissuequantity =
          requiredissuequantityInputs[i] ? requiredissuequantityInputs[i].value.trim() : "";

      const issuedquantity =
          issuedquantityInputs[i] ? issuedquantityInputs[i].value.trim() : "";

      const hasPreparationInfo =
          componentpartnumber !== "" ||
          componentproductname !== "" ||
          quantity !== "" ||
          requiredissuequantity !== "";

      const hasIssuedQuantity =
          issuedquantity !== "";

      // 部品名・員数・払出必要数が入っている場合、実際払出数を必須
      if (issuedquantityInputs[i]) {
          issuedquantityInputs[i].required = hasComponentAt(i) && hasPreparationInfo;
      }

      // 実際払出数が入っている場合、確認欄を必須
      if (confirmationSelects[i]) {
          confirmationSelects[i].required = hasComponentAt(i) && hasIssuedQuantity;
      }
  }
}

/* ==================================================
作業前準備：必須制御イベント
--------------------------------------------------
A～Oの関連項目変更時に、実際払出数と確認欄の必須状態を再計算する。
ロットNoは任意項目のため、必須判定の対象から除外する。
================================================== */
const preparationTargetNames = [
 "componentpartnumber",
 "componentproductname",
 "quantity",
 "requiredissuequantity",
 "issuedquantity",
 "requiredissuequantityconfirmation"
];

preparationTargetNames.forEach(function(name) {
 const elements = document.getElementsByName(name);

 for (let i = 0; i < elements.length; i++) {
     elements[i].addEventListener("input", updatePreparationRequired);
     elements[i].addEventListener("change", updatePreparationRequired);
 }
});

/* ==================================================
作業終了後：必須制御イベント
================================================== */
const completionTargetNames = [
 "issuedquantity",
 "goodquantity",
 "defectivequantity",
 "remainingquantity",
 "total",
 "consistencyconfirmation",
 "workconfirmation"
];

completionTargetNames.forEach(function(name) {

 const elements = document.getElementsByName(name);

 for (let i = 0; i < elements.length; i++) {
     elements[i].addEventListener("input", updateCompletionRequired);
     elements[i].addEventListener("change", updateCompletionRequired);
 }
});

//初期表示時にも必須制御
updatePreparationRequired();
updateCompletionRequired();
updateInspectionTimeRequired();
updateFinalInspectionRequired();

const finalInspectionTargetNames = [
 // ⑦の各select。変更時に同じ確認単位のrequired状態を再計算する。
 "productappearanceInitialCheck",
 "productappearanceInitialWorker",
 "productappearanceInitialChecker",
 "productappearanceFinalCheck",
 "productappearanceFinalWorker",
 "productappearanceFinalChecker",
 "assemblyspecificationInitialCheck",
 "assemblyspecificationInitialWorker",
 "assemblyspecificationInitialChecker",
 "assemblyspecificationFinalCheck",
 "assemblyspecificationFinalWorker",
 "assemblyspecificationFinalChecker",
 "packingspecificationInitialCheck",
 "packingspecificationInitialWorker",
 "packingspecificationInitialChecker",
 "packingspecificationFinalCheck",
 "packingspecificationFinalWorker",
 "packingspecificationFinalChecker"
];

finalInspectionTargetNames.forEach(function(name) {
 const element = document.getElementsByName(name)[0];
 if (element) {
     // 初物/終物のどれかを選んだ時点で、不足項目を標準必須エラーに乗せる。
     element.addEventListener("change", updateFinalInspectionRequired);
 }
});

 /* ==================================================
    作業前準備：A～O 初期値設定
 ================================================== */
 <% for(int i = 0; i < preparationLabels.length; i++){ %>

     setArrayValue("componentpartnumber", <%=i%>, <%= util.ViewValue.json(componentpartnumberValue[i]) %>);
     setArrayValue("componentproductname", <%=i%>, <%= util.ViewValue.json(componentproductnameValue[i]) %>);
     setArrayValue("quantity", <%=i%>, <%= util.ViewValue.json(quantityValue[i]) %>);
     setArrayValue("requiredissuequantity", <%=i%>, <%= util.ViewValue.json(requiredissuequantityValue[i]) %>);
     setArrayValue("lotno", <%=i%>, <%= util.ViewValue.json(lotnoValue[i]) %>);
     setArrayValue("issuedquantity", <%=i%>, <%= util.ViewValue.json(issuedquantityValue[i]) %>);
     setArrayValue("requiredissuequantityconfirmation", <%=i%>, <%= util.ViewValue.json(requiredissuequantityconfirmationValue[i]) %>);

 <% } %>


 /* ==================================================
    初期計算
 ================================================== */
 // 差し戻しでは配列位置ではなく区分で入力を復元してから、マスタの選択状態を復元する。
 restoreRejectedDailyInput(document.getElementById("Form"), <%= new com.google.gson.Gson().toJson(request.getAttribute("err") != null && "POST".equals(request.getMethod()) ? request.getParameterMap() : null) %>);
 // 連動取得を専用JSへ集約し、NULL・空文字・未選択の区別と古い通信の破棄を共通化する。
 initializeComponentSelection({
     url: "<%= request.getContextPath() %>/BaseWorkForm",
     normalize: normalizeFormValue,
     // 使用列を先に確定し、その後の自動計算で未使用列へ0や確認結果が再設定されることを防ぐ。
     onComponentsChanged: function() {
         updateComponentColumnAvailability();
         // マスタ変更後も使用列だけ不良数の計算・必須制御を再設定する。
         defectItemsA.concat(defectItemsB).forEach(function(item) {
             updateDefectRequired(document.getElementsByName(item.codeName)[0], item.numberName);
         });
         calculateDefectiveQuantity();
         calculateRequiredIssueQuantity();
         updatePreparationRequired();
         calculateCompletionTotal();
         updateCompletionRequired();
         checkQuantityConsistency();
     }
 });
 // 保存済みの0を含む旧データも、未使用列には復元・再計算しない。
 updateComponentColumnAvailability();
 calculateSetupTime();
 calculateWorkTime();
 calculateCleanupTime();
 calculateFirstLastInspectionTime1();
 calculateFirstLastInspectionTime2();
 calculateFirstLastInspectionTime3();
 calculateTotalTime();

 calculateRequiredIssueQuantity();
 fillZeroDefectNumberWhenCodeExists();
 calculateDefectiveQuantity();
 calculateCompletionTotal();
 checkQuantityConsistency();

});
</script>
<script src="${pageContext.request.contextPath}/js/component-selection.js?v=20261112_components15"></script>
<script src="${pageContext.request.contextPath}/js/assembly-translation.js?v=20261112_components15"></script>
</body>
