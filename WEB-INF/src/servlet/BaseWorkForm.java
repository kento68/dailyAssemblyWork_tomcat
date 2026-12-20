package servlet;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.HashSet;
import java.util.Set;

import javax.servlet.RequestDispatcher;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import dao.AssemblyDefectDAO;
import dao.BaseWorkDAO;
import dao.FinalInspectionDAO;
import dao.ProductComponentDAO;
import dao.UserDAO;
import dao.WorkCompletionDAO;
import dao.WorkPreparationDAO;
import model.AssemblyDefectInfo;
import model.BaseWorkInfo;
import model.FinalInspectionInfo;
import model.ProductComponentInfo;
import model.User;
import model.UserInfo;
import model.WorkCompletionInfo;
import model.WorkPreparationInfo;
import util.FormValueNormalizer;
import util.ComponentSelectionValue;

/*
 * 組立日報入力フォーム用Servlet。
 * 新規/更新表示、Ajaxによる品番連動、登録/一時保存時の親子テーブル保存を担当する。
 */
@WebServlet("/BaseWorkForm")
public class BaseWorkForm extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private BaseWorkDAO baseWorkDao = new BaseWorkDAO();
    private WorkPreparationDAO workPreparationDao = new WorkPreparationDAO();
    private AssemblyDefectDAO assemblyDefectDao = new AssemblyDefectDAO();
    private WorkCompletionDAO workCompletionDao = new WorkCompletionDAO();
    private FinalInspectionDAO finalInspectionDao = new FinalInspectionDAO();
    private ProductComponentDAO productComponentDAO = new ProductComponentDAO();
    private UserDAO userDAO = new UserDAO();


    /* ==================================================
       共通変換処理
    ================================================== */

    /*
     * 画面入力の数値項目は、正規化してからDB保存用のintに変換する。
     * 未入力は0にそろえて、明細行の空欄でも保存処理を止めない。
     */
    private int toInt(String value) {
        value = FormValueNormalizer.normalize(value);
        if (value.equals("")) {
            return 0;
        }
        return Integer.parseInt(value);
    }

    /*
     * 作業時間などの小数項目は、未入力を0として扱う。
     * 画面側の自動計算値もここを通して表記ゆれを吸収する。
     */
    private float toFloat(String value) {
        value = FormValueNormalizer.normalize(value);
        if (value.equals("")) {
            return 0.0f;
        }
        return Float.parseFloat(value);
    }

    /*
     * HTML time入力はHH:mmで届くため、DB保存用にHH:mm:ssへ補完する。
     * 未入力はnullにして、任意の時刻欄を空のまま保存できるようにする。
     */
    private java.sql.Time toTime(String value) {
        value = FormValueNormalizer.normalize(value);
        if (value.equals("")) {
            return null;
        }

        if (value.length() == 5) {
            value = value + ":00";
        }

        return java.sql.Time.valueOf(value);
    }

    /* 検証済みの文字列を半角化・空白整理する。不正文字は保存前の検証で拒否する。 */
    private String toStr(String value) {
        return FormValueNormalizer.normalize(value);
    }

    // ------------------------------------------------------------
    // 処理概要：作業開始時刻と作業終了時刻の前後関係を確認する
    // 目的　　：作業時間が0以下になる登録を防止し、日報の時間集計不整合を防ぐ
    // 注意点　：未入力は画面側/HTML標準の必須チェックに任せるため、ここでは不正扱いしない
    // ------------------------------------------------------------
    private boolean isTimeOrderValid(String startTime, String endTime) {
        String start = FormValueNormalizer.normalize(startTime);
        String end = FormValueNormalizer.normalize(endTime);

        if (start.equals("") || end.equals("")) {
            return true;
        }

        return start.compareTo(end) < 0;
    }

    // ------------------------------------------------------------
    // 処理概要：段取・片付け・初物終物検査の時刻前後関係をまとめて確認する
    // 目的　　：開始時刻 >= 終了時刻のデータをDB登録前に止める
    // 戻り値　：不正がある場合は警告メッセージ、不正がない場合は空文字
    // ------------------------------------------------------------
    private String validateAllTimeOrders(
            String setupstarttime,
            String setupendtime,
            String cleanupstarttime,
            String cleanupendtime,
            String firstlastinspectionstarttime1,
            String firstlastinspectionendtime1,
            String firstlastinspectionstarttime2,
            String firstlastinspectionendtime2,
            String firstlastinspectionstarttime3,
            String firstlastinspectionendtime3) {

        if (!isTimeOrderValid(setupstarttime, setupendtime)) {
            return "段取終了時刻は段取開始時刻より後の時刻を入力してください。";
        }
        // 作業1～5はWorkTimeSupportで翌日終了・同時刻・重複を検証する。
        if (!isTimeOrderValid(cleanupstarttime, cleanupendtime)) {
            return "片付け終了時刻は片付け開始時刻より後の時刻を入力してください。";
        }
        if (!isTimeOrderValid(firstlastinspectionstarttime1, firstlastinspectionendtime1)) {
            return "初物終物検査1終了時刻は初物終物検査1開始時刻より後の時刻を入力してください。";
        }
        if (!isTimeOrderValid(firstlastinspectionstarttime2, firstlastinspectionendtime2)) {
            return "初物終物検査2終了時刻は初物終物検査2開始時刻より後の時刻を入力してください。";
        }
        if (!isTimeOrderValid(firstlastinspectionstarttime3, firstlastinspectionendtime3)) {
            return "初物終物検査3終了時刻は初物終物検査3開始時刻より後の時刻を入力してください。";
        }

        return "";
    }

    // ------------------------------------------------------------
    // 処理概要：承認印にログイン者本人以外が指定されていないか確認する
    // 目的　　：画面改ざんや直接POSTによる不正な承認登録を防止する
    // 注意点　：未選択は未承認として許可し、値がある場合のみログイン者名と一致するか判定する
    // ------------------------------------------------------------
    private String validateApproverSelection(String approver, User loginUser) {
        String approverName = FormValueNormalizer.normalize(approver);

        if (approverName.equals("")) {
            return "";
        }

        if (loginUser == null || loginUser.getName() == null) {
            return "承認印はログイン者本人のみ選択できます。";
        }

        String authority = FormValueNormalizer.normalize(loginUser.getAuthority());

        if (!"管理者".equals(authority) && !"承認者".equals(authority)) {
            return "承認印は管理者または承認者のみ選択できます。";
        }

        String loginUserName = FormValueNormalizer.normalize(loginUser.getName());

        if (!approverName.equals(loginUserName)) {
            return "承認印はログイン者本人のみ選択できます。";
        }

        return "";
    }

    // ------------------------------------------------------------
    // 処理概要：⑦ 初物・終物確認の必須入力を確認する
    // 目的　　：画面側requiredを通らない直接POSTでも、最終確認情報の登録漏れを防止する
    // 注意点　：一時保存は途中入力を許可するため、本登録時のみ必須チェックする
    // ------------------------------------------------------------
    private boolean hasBlankFinalInspectionRequired(
            String... finalInspectionValues) {

        for (String value : finalInspectionValues) {
            if (FormValueNormalizer.normalize(value).equals("")) {
                return true;
            }
        }

        return false;
    }

    // ------------------------------------------------------------
    // 処理概要：エラー時に⑦ 初物・終物確認の入力値を画面へ戻す
    // 目的　　：サーバー側チェックで差し戻した場合も、入力済みの確認値を保持する
    // 注意点　：親IDは未確定の場合があるため0を仮IDとして扱う
    // ------------------------------------------------------------
    private List<FinalInspectionInfo> createFinalInspectionReturnList(
            String productappearanceInitialCheck,
            String productappearanceInitialWorker,
            String productappearanceInitialChecker,
            String productappearanceFinalCheck,
            String productappearanceFinalWorker,
            String productappearanceFinalChecker,
            String assemblyspecificationInitialCheck,
            String assemblyspecificationInitialWorker,
            String assemblyspecificationInitialChecker,
            String assemblyspecificationFinalCheck,
            String assemblyspecificationFinalWorker,
            String assemblyspecificationFinalChecker,
            String packingspecificationInitialCheck,
            String packingspecificationInitialWorker,
            String packingspecificationInitialChecker,
            String packingspecificationFinalCheck,
            String packingspecificationFinalWorker,
            String packingspecificationFinalChecker) {

        List<FinalInspectionInfo> list = new ArrayList<FinalInspectionInfo>();

        list.add(new FinalInspectionInfo(
                0,
                toStr(productappearanceInitialCheck),
                toStr(productappearanceInitialWorker),
                toStr(productappearanceInitialChecker),
                toStr(productappearanceFinalCheck),
                toStr(productappearanceFinalWorker),
                toStr(productappearanceFinalChecker),
                toStr(assemblyspecificationInitialCheck),
                toStr(assemblyspecificationInitialWorker),
                toStr(assemblyspecificationInitialChecker),
                toStr(assemblyspecificationFinalCheck),
                toStr(assemblyspecificationFinalWorker),
                toStr(assemblyspecificationFinalChecker),
                toStr(packingspecificationInitialCheck),
                toStr(packingspecificationInitialWorker),
                toStr(packingspecificationInitialChecker),
                toStr(packingspecificationFinalCheck),
                toStr(packingspecificationFinalWorker),
                toStr(packingspecificationFinalChecker)
        ));

        return list;
    }

    /*
     * 明細行の配列項目は、行数ずれや未入力でも保存処理が止まらないよう安全に読む。
     * 同じindexが画面上の同じ行を表す。
     */
    private String getArrayStr(String[] array, int index) {
        if (array == null || index >= array.length || array[index] == null) {
            return "";
        }
        return FormValueNormalizer.normalize(array[index]);
    }

    // ------------------------------------------------------------
    // 処理概要：A～O共通selectの値を各明細行へ展開して取得する
    // 目的　　：不良コードは画面上1つだけ選択し、不良数はA～O別に入力する構成のため
    // 注意点　：1件だけ届いた不良コードをA～O全行へ適用し、B～Oの不良数が空表示になる不具合を防止する
    // ------------------------------------------------------------
    private String getSharedArrayStr(String[] array, int index) {
        if (array == null || array.length == 0 || array[0] == null) {
            return "";
        }

        if (index < array.length && array[index] != null) {
            return FormValueNormalizer.normalize(array[index]);
        }

        return FormValueNormalizer.normalize(array[0]);
    }

    /* 明細行の数値配列は、未入力や存在しない行を0として扱う。 */
    private int getArrayInt(String[] array, int index) {
        if (array == null || index >= array.length) {
            return 0;
        }
        String value = FormValueNormalizer.normalize(array[index]);
        if (value.equals("")) {
            return 0;
        }
        return Integer.parseInt(value);
    }

    /* ==================================================
       GET処理
       ・新規画面表示
       ・更新画面表示
    ================================================== */

    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");

        /* action/idで新規表示か更新表示かを切り分ける。 */
        String action = request.getParameter("action");
        String idParam = request.getParameter("id");

        System.out.println("DEBUG  : doGetaction = " + action);

        HttpSession session = request.getSession();
        User loginUser = (User) session.getAttribute("loginUser");

        request.setAttribute("loginUser", loginUser);

        // ------------------------------------------------------------
        // 処理概要：保存済み日報の予定残を、新規日報の初期値として表示する
        // 目的　　：予定未達の実績を変更せず、次回分を別の日報として登録する
        // 注意点　：GETではDBへ登録しない。引継ぎ元を再取得し、残数の改ざんを防ぐ
        // ------------------------------------------------------------
        if ("carryover".equals(action)) {
            if (loginUser == null) {
                response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "ログインしてください。");
                return;
            }
            int sourceId;
            try {
                sourceId = util.FormInputValidator.integer(idParam, "元日報No");
                if (sourceId <= 0) throw new IllegalArgumentException();
            } catch (IllegalArgumentException e) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "元日報Noが不正です。");
                return;
            }
            BaseWorkInfo source = baseWorkDao.findOne(sourceId);
            if (source == null) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND, "元の日報が見つかりません。");
                return;
            }
            if (util.ProductionCarryoverSupport.remaining(source) <= 0) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "保存済みの生産予定残がありません。");
                return;
            }
            request.setAttribute("carryoverSource", source);
            request.setAttribute("msg", "予定残分の新規日報です。日付・出来高・現物の払出数を入力してください。重複登録にご注意ください。");
            // baseworkinfoをコピーしないことでID・日時・実績・確認済み項目を新規状態にする。
            idParam = null;
        }

        /* ==================================================
           idなし：新規作成画面表示
        ================================================== */
        if (idParam == null || idParam.trim().equals("")) {

            request.setAttribute("baseworkinfo", null);

            request.setAttribute("workpreparationinfolist", new ArrayList<WorkPreparationInfo>());
            request.setAttribute("assemblydefectinfolist", new ArrayList<AssemblyDefectInfo>());
            request.setAttribute("workcompletioninfolist", new ArrayList<WorkCompletionInfo>());
            request.setAttribute("finalinspectioninfolist", new ArrayList<FinalInspectionInfo>());

            /* 新規画面でも品番候補と名前マスタ候補はプルダウン表示に必要。 */
            List<ProductComponentInfo> partnumberList =
                    productComponentDAO.selectPartNumber();
            List<UserInfo> userinfolist = userDAO.findAll();

            request.setAttribute("partnumberList", partnumberList);
            request.setAttribute("userinfolist", userinfolist);

            RequestDispatcher rd =
                    request.getRequestDispatcher("/WEB-INF/view/baseworkform.jsp");
            rd.forward(request, response);
            return;
        }

        int id = Integer.parseInt(idParam);

        /* ==================================================
           更新画面表示
        ================================================== */
        if ("update".equals(action)) {

        	/* 更新画面では親情報と各明細情報を同じbasework IDでまとめて読み込む。 */
        	BaseWorkInfo baseworkinfo = baseWorkDao.findOne(id);

        	List<WorkPreparationInfo> workpreparationinfolist =
                 workPreparationDao.findAll(id);

        	List<AssemblyDefectInfo> assemblydefectinfolist =
                 assemblyDefectDao.findAll(id);

        	List<WorkCompletionInfo> workcompletioninfolist =
                 workCompletionDao.findAll(id);

        	List<FinalInspectionInfo> finalinspectioninfolist =
                 finalInspectionDao.findAll(id);

        	List<ProductComponentInfo> partnumberList =
                 productComponentDAO.selectPartNumber();
        	List<UserInfo> userinfolist = userDAO.findAll();

        	request.setAttribute("baseworkinfo", baseworkinfo);
        	request.setAttribute("workpreparationinfolist", workpreparationinfolist);
        	request.setAttribute("assemblydefectinfolist", assemblydefectinfolist);
        	request.setAttribute("workcompletioninfolist", workcompletioninfolist);
        	request.setAttribute("finalinspectioninfolist", finalinspectioninfolist);
        	request.setAttribute("partnumberList", partnumberList);
        	request.setAttribute("userinfolist", userinfolist);

        	request.setAttribute("msg", "項目を編集してください。");

        	RequestDispatcher rd =
                 request.getRequestDispatcher("/WEB-INF/view/baseworkform.jsp");
        	rd.forward(request, response);
        	return;
        }
    }

    /* ==================================================
       POST処理
       ・新規画面表示
       ・Ajax処理
       ・登録更新処理
    ================================================== */

    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");

        /* POSTはフォーム遷移、Ajax、登録/更新が同じURLへ来るためaction/modeで分岐する。 */
        String action = request.getParameter("action");

        System.out.println("DEBUG  : doPostaction = " + action);

        // ------------------------------------------------------------
        // 処理概要：POST処理でもログインユーザー情報を取得する
        // 目的　　：承認印の本人チェックと、エラー時のフォーム再表示にログイン者情報を使用する
        // 注意点　：Tomcat9環境のため既存どおり javax.servlet の HttpSession を使用する
        // ------------------------------------------------------------
        HttpSession session = request.getSession();
        User loginUser = (User) session.getAttribute("loginUser");
        request.setAttribute("loginUser", loginUser);

        /* ==================================================
           新規作成フォーム表示
           ※ BaseWorkListの新規作成ボタンからPOSTされた場合
           ※ ここで必ず return して登録処理へ進ませない
        ================================================== */
        if ("baseworkform".equals(action)) {

            request.setAttribute("baseworkinfo", null);

            request.setAttribute("workpreparationinfolist", new ArrayList<WorkPreparationInfo>());
            request.setAttribute("assemblydefectinfolist", new ArrayList<AssemblyDefectInfo>());
            request.setAttribute("workcompletioninfolist", new ArrayList<WorkCompletionInfo>());
            request.setAttribute("finalinspectioninfolist", new ArrayList<FinalInspectionInfo>());

            /* 一覧の新規作成ボタンから来た場合は、空の入力フォームを表示する。 */
            List<ProductComponentInfo> partnumberList =
                    productComponentDAO.selectPartNumber();
            List<UserInfo> userinfolist = userDAO.findAll();

            request.setAttribute("partnumberList", partnumberList);
            request.setAttribute("userinfolist", userinfolist);

            RequestDispatcher rd =
                    request.getRequestDispatcher("/WEB-INF/view/baseworkform.jsp");
            rd.forward(request, response);
            return;
        }


        /* ==================================================
           Ajax用パラメータ取得
        ================================================== */

        /* modeが指定されている場合は、品番・品名・カラーの連動Ajaxとして処理する。 */
        String mode = request.getParameter("mode");
        String partnumber = request.getParameter("partnumber");
        String productname = request.getParameter("productname");
        String colornumber = request.getParameter("colornumber");

        // JSON形式の選択値を実値へ戻す。表示用文言やNULL用トークンをDBへ保存しない。
        // 旧画面からのPOSTも受け付けるが、未選択とNULLを区別できるのは新画面の形式のみ。
        boolean typedSelection = "json-v1".equals(request.getParameter("componentSelectionFormat"));
        // JSONのnullと空文字のトークンは選択済み。復号後の値で判定すると未選択と混同する。
        boolean productSelected = productname != null && !productname.isEmpty();
        boolean colorSelected = colornumber != null && !colornumber.isEmpty();
        String selectionError = "";
        try {
            // 新画面の候補はDBから取得したキーなので、照合前の半角変換・空白整理で変更しない。
            // 保存用モデルの作成時には従来どおりtoStrで正規化する。
            partnumber = typedSelection ? ComponentSelectionValue.validateLookupValue(partnumber, 50)
                    : ComponentSelectionValue.normalize(partnumber, 50);
            productname = typedSelection ? ComponentSelectionValue.decodeForLookup(productname, 100)
                    : ComponentSelectionValue.normalize(productname, 100);
            colornumber = typedSelection ? ComponentSelectionValue.decodeForLookup(colornumber, 50)
                    : ComponentSelectionValue.normalize(colornumber, 50);
            if (!typedSelection) {
                productSelected = productname != null && !productname.isEmpty();
                colorSelected = colornumber != null && !colornumber.isEmpty();
            }
        } catch (IllegalArgumentException e) {
            selectionError = e.getMessage();
            // 不正なトークンは差し戻し用モデルにも実データとして入れない。
            partnumber = "";
            productname = "";
            colornumber = "";
        }

        if (mode != null) {
            boolean knownMode = "getProductName".equals(mode) || "getColorNumber".equals(mode)
                    || "getComponentInfo".equals(mode);
            boolean missingSelection = partnumber == null || partnumber.isEmpty()
                    || (!"getProductName".equals(mode) && !productSelected)
                    || ("getComponentInfo".equals(mode) && !colorSelected);
            // 不正なAjax要求はここで終了し、下段の日報登録処理へ進ませない。
            if (!knownMode || missingSelection || !selectionError.isEmpty()) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                response.setContentType("application/json;charset=UTF-8");
                new Gson().toJson(java.util.Collections.singletonMap("error",
                        selectionError.isEmpty() ? "品番・品名・カラーを順に選択してください。" : selectionError),
                        response.getWriter());
                return;
            }
        }


        /* ==================================================
           Ajax：品番から品名を取得
        ================================================== */

        if ("getProductName".equals(mode)) {

            /* 品番選択後、該当する品名候補だけをJSONで返す。 */
            List<ProductComponentInfo> productnameList =
                    productComponentDAO.selectPartName(partnumber);

            response.setContentType("application/json;charset=UTF-8");

            try (PrintWriter out = response.getWriter()) {
                // NULLのプロパティも返し、画面がundefinedを候補として表示しないようにする。
                new GsonBuilder().serializeNulls().create().toJson(productnameList, out);
            }

            return;
        }


        /* ==================================================
           Ajax：品番＋品名からカラーナンバーを取得
        ================================================== */

        if ("getColorNumber".equals(mode)) {

            /* 品番と品名が決まった後、該当するカラー候補だけをJSONで返す。 */
            List<ProductComponentInfo> colornumberList =
                    productComponentDAO.selectColorNumber(partnumber, productname);

            response.setContentType("application/json;charset=UTF-8");

            try (PrintWriter out = response.getWriter()) {
                new GsonBuilder().serializeNulls().create().toJson(colornumberList, out);
            }

            return;
        }


        /* ==================================================
           Ajax：品番＋品名＋カラーナンバーから構成部品情報を取得
        ================================================== */

        if ("getComponentInfo".equals(mode)) {

            /* 品番・品名・カラーが決まった後、構成部品明細を画面へ返す。 */
            List<ProductComponentInfo> componentInfoList =
                    productComponentDAO.selectComponentInfo(
                            partnumber,
                            productname,
                            colornumber
                    );

            response.setContentType("application/json;charset=UTF-8");

            try (PrintWriter out = response.getWriter()) {
                new Gson().toJson(componentInfoList, out);
            }

            return;
        }


        /* ==================================================
           通常登録・更新処理
        ================================================== */

        /* 通常保存後の再表示に備えて、プルダウン候補を先にrequestへ積む。 */
        List<ProductComponentInfo> partnumberList =
                productComponentDAO.selectPartNumber();
        List<UserInfo> userinfolist = userDAO.findAll();

        request.setAttribute("partnumberList", partnumberList);
        request.setAttribute("userinfolist", userinfolist);


        /* ==================================================
           親テーブル baseworkinfo パラメータ取得
        ================================================== */

        /* 親テーブル(baseworkinfo)の入力値を取得する。 */
        String flag = request.getParameter("flag");
        String workinghours = request.getParameter("workinghours");
        String status = request.getParameter("status");
        String saveMode = request.getParameter("saveMode");
        boolean isDraft = "draft".equals(saveMode);

        // 完了した選択は一時保存でもマスタと照合する。途中の一時保存は従来どおり許可する。
        // NULLと空文字を区別した検索で確認し、改ざん・マスタ削除による登録不整合を防ぐ。
        if (selectionError.isEmpty()) {
            if ((partnumber == null || partnumber.isEmpty() || !productSelected || !colorSelected)) {
                if (!isDraft) {
                    selectionError = "品番・品名・カラーを選択してください。登録なしの候補も選択できます。";
                }
            } else if (productComponentDAO.selectComponentInfo(partnumber, productname, colornumber).isEmpty()) {
                selectionError = "選択した組み合わせの構成部品が登録されていません。品番から選び直してください。";
            }
        }

        // 差し戻し時は送信された選択状態を保持し、NULLと空文字の候補を取り違えない。
        if (typedSelection && selectionError.isEmpty()) {
            request.setAttribute("returnedProductSelection", productSelected
                    ? ComponentSelectionValue.encode(productname) : "");
            request.setAttribute("returnedColorSelection", colorSelected
                    ? ComponentSelectionValue.encode(colornumber) : "");
        }

        String arrangementnumber = request.getParameter("arrangementnumber");
        String workperformancedate = request.getParameter("workperformancedate");
        String workmannumber = request.getParameter("workmannumber");
        String approver = request.getParameter("approver");

        String plannedquantity = request.getParameter("plannedquantity");
        String productionoutput = request.getParameter("productionoutput");

        String targetworktime = request.getParameter("targetworktime");

        String setuptime = request.getParameter("setuptime");
        String setupstarttime = request.getParameter("setupstarttime");
        String setupendtime = request.getParameter("setupendtime");

        // 作業時間（合計）と開始・終了時刻を1～5の組順で受け取る。入力値は保存前にサーバーでも検証する。
        String worktime = request.getParameter("worktime");
        String workstarttime1 = request.getParameter("workstarttime1");
        String workendtime1 = request.getParameter("workendtime1");
        String workstarttime2 = request.getParameter("workstarttime2");
        String workendtime2 = request.getParameter("workendtime2");
        String workstarttime3 = request.getParameter("workstarttime3");
        String workendtime3 = request.getParameter("workendtime3");
        String workstarttime4 = request.getParameter("workstarttime4");
        String workendtime4 = request.getParameter("workendtime4");
        String workstarttime5 = request.getParameter("workstarttime5");
        String workendtime5 = request.getParameter("workendtime5");

        String cleanuptime = request.getParameter("cleanuptime");
        String cleanupstarttime = request.getParameter("cleanupstarttime");
        String cleanupendtime = request.getParameter("cleanupendtime");

        String firstlastinspectionstarttime1 = request.getParameter("firstlastinspectionstarttime1");
        String firstlastinspectionendtime1 = request.getParameter("firstlastinspectionendtime1");
        String firstlastinspectiontime1 = request.getParameter("firstlastinspectiontime1");

        String firstlastinspectionstarttime2 = request.getParameter("firstlastinspectionstarttime2");
        String firstlastinspectionendtime2 = request.getParameter("firstlastinspectionendtime2");
        String firstlastinspectiontime2 = request.getParameter("firstlastinspectiontime2");

        String firstlastinspectionstarttime3 = request.getParameter("firstlastinspectionstarttime3");
        String firstlastinspectionendtime3 = request.getParameter("firstlastinspectionendtime3");
        String firstlastinspectiontime3 = request.getParameter("firstlastinspectiontime3");

        String totaltime = request.getParameter("totaltime");

        String startupinspection = request.getParameter("startupinspection");
        String inspector = request.getParameter("inspector");
        String confirmstamp = request.getParameter("confirmstamp");

        String remarks = request.getParameter("remarks");

        /* ⑦ 初物・終物確認。登録前の必須チェックとDB保存の両方で使用する。 */
        String productappearanceInitialCheck = request.getParameter("productappearanceInitialCheck");
        String productappearanceInitialWorker = request.getParameter("productappearanceInitialWorker");
        String productappearanceInitialChecker = request.getParameter("productappearanceInitialChecker");

        String productappearanceFinalCheck = request.getParameter("productappearanceFinalCheck");
        String productappearanceFinalWorker = request.getParameter("productappearanceFinalWorker");
        String productappearanceFinalChecker = request.getParameter("productappearanceFinalChecker");

        String assemblyspecificationInitialCheck = request.getParameter("assemblyspecificationInitialCheck");
        String assemblyspecificationInitialWorker = request.getParameter("assemblyspecificationInitialWorker");
        String assemblyspecificationInitialChecker = request.getParameter("assemblyspecificationInitialChecker");

        String assemblyspecificationFinalCheck = request.getParameter("assemblyspecificationFinalCheck");
        String assemblyspecificationFinalWorker = request.getParameter("assemblyspecificationFinalWorker");
        String assemblyspecificationFinalChecker = request.getParameter("assemblyspecificationFinalChecker");

        String packingspecificationInitialCheck = request.getParameter("packingspecificationInitialCheck");
        String packingspecificationInitialWorker = request.getParameter("packingspecificationInitialWorker");
        String packingspecificationInitialChecker = request.getParameter("packingspecificationInitialChecker");

        String packingspecificationFinalCheck = request.getParameter("packingspecificationFinalCheck");
        String packingspecificationFinalWorker = request.getParameter("packingspecificationFinalWorker");
        String packingspecificationFinalChecker = request.getParameter("packingspecificationFinalChecker");

        String id = request.getParameter("id");

        /* ④ 作業準備の明細行。登録前チェックとDB保存の両方で使用する。 */
        String[] preparationcolumnlabelArray = request.getParameterValues("preparationcolumnlabel");
        String[] componentpartnumberArray = request.getParameterValues("componentpartnumber");
        String[] componentproductnameArray = request.getParameterValues("componentproductname");
        // 構成品番のある区分だけを保存対象にする。画面で無効化されない直接POSTにも適用する。
        // A・C・Iのような飛び飛びの区分でも、配列位置ではなくA～Oラベルで子テーブルを対応させる。
        // 画面は未使用列のhiddenも無効化するため、同じ表内の送信配列は使用列だけが同順で届く。
        Set<String> activeComponentLabels = new HashSet<>();
        if (preparationcolumnlabelArray != null) {
            for (int i = 0; i < preparationcolumnlabelArray.length; i++) {
                String label = getArrayStr(preparationcolumnlabelArray, i);
                if (label.matches("[A-O]") && !getArrayStr(componentpartnumberArray, i).isEmpty()) {
                    activeComponentLabels.add(label);
                }
            }
        }
        // 更新IDを先に検証し、設定は必ず保存済み日報から復元する。直接POSTで変更できない。
        BaseWorkInfo previousWorkInfo = null;
        boolean finalInspectionRequired = false;
        try {
            if (!toStr(id).isEmpty()) {
                int reportId = util.FormInputValidator.integer(id, "日報ID");
                previousWorkInfo = baseWorkDao.findOne(reportId);
                if (previousWorkInfo == null) {
                    response.sendError(HttpServletResponse.SC_NOT_FOUND, "対象の日報が見つかりません。");
                    return;
                }
                request.setAttribute("baseworkinfo", previousWorkInfo);
            }
            finalInspectionRequired = util.InspectionSettings.resolve(request, previousWorkInfo);
            // 検証エラーで新規画面へ戻る場合も、管理者が選んだ設定を保持する。
            request.setAttribute("finalInspectionRequired", finalInspectionRequired);
        } catch (IllegalArgumentException e) {
            request.setAttribute("err", e.getMessage());
            request.getRequestDispatcher("/WEB-INF/view/baseworkform.jsp").forward(request, response);
            return;
        }

        // 数値変換・親情報の保存より先に全明細を検査し、不正値による途中保存を防ぐ。
        String inputError = util.FormInputValidator.validateDaily(request, activeComponentLabels, finalInspectionRequired);
        if (!inputError.isEmpty()) {
            request.setAttribute("err", inputError);
            request.getRequestDispatcher("/WEB-INF/view/baseworkform.jsp").forward(request, response);
            return;
        }

        // 作業者の選択値は画面と同じマスタで照合する。更新前の担当者は同じ組の履歴として維持できる。
        String workerError = util.WorkTimeSupport.validateWorkers(request, userinfolist, previousWorkInfo);
        if (!workerError.isEmpty()) {
            request.setAttribute("err", workerError);
            request.setAttribute("baseworkinfo", previousWorkInfo);
            request.getRequestDispatcher("/WEB-INF/view/baseworkform.jsp").forward(request, response);
            return;
        }

        String[] quantityArray = request.getParameterValues("quantity");
        String[] requiredissuequantityArray = request.getParameterValues("requiredissuequantity");
        String[] lotnoArray = request.getParameterValues("lotno");
        // ------------------------------------------------------------
        // 処理概要：A～OのロットNoをDB登録前に正規化・形式チェックする
        // 目的　　：JavaScriptを通らないPOSTでも月・日のゼロ埋めを保証する
        // 注意点　：任意項目の空欄と、一時保存時の入力途中の値は従来どおり許可する
        // ------------------------------------------------------------
        String lotNoError = "";
        if (lotnoArray != null) {
            for (int i = 0; i < lotnoArray.length; i++) {
                // 未使用列のロットNoは入力・形式チェック・保存の対象外とする。
                if (getArrayStr(componentpartnumberArray, i).isEmpty()) {
                    lotnoArray[i] = "";
                    continue;
                }
                lotnoArray[i] = FormValueNormalizer.normalizeLotNo(lotnoArray[i]);
                if (!isDraft && !lotnoArray[i].isEmpty()
                        && !lotnoArray[i].matches("[0-9]{2}\\.[0-9]{2}\\.[0-9]{2}")) {
                    lotNoError = "ロットNoは25.04.02の形式で入力してください。";
                }
            }
        }
        String[] issuedquantityArray = request.getParameterValues("issuedquantity");
        String[] requiredissuequantityconfirmationArray = request.getParameterValues("requiredissuequantityconfirmation");

        /* 一時保存ボタンの場合は、画面の状態に関係なくstatusを一時保存へ固定する。 */
        if (isDraft) {
            status = "一時保存";
        }


        /* ==================================================
           ① 親テーブル baseworkinfo 作成
        ================================================== */

        /* 親テーブル保存用モデルを作成する。ここで全項目を正規化・型変換する。 */
        BaseWorkInfo baseworkinfo = new BaseWorkInfo(
                toInt(flag),
                toStr(workinghours),
                toStr(status),
                toStr(arrangementnumber),
                toStr(workperformancedate),
                toStr(workmannumber),
                toStr(approver),

                toInt(plannedquantity),
                toInt(productionoutput),
                toStr(partnumber),
                toStr(productname),
                // 日報のcolornumberはNOT NULLのため、保存時は従来どおり空文字へ変換する。
                toStr(colornumber),
                toFloat(targetworktime),

                toFloat(setuptime),
                toTime(setupstarttime),
                toTime(setupendtime),

                toFloat(worktime),
                toTime(workstarttime1),
                toTime(workendtime1),

                toFloat(cleanuptime),
                toTime(cleanupstarttime),
                toTime(cleanupendtime),

                toTime(firstlastinspectionstarttime1),
                toTime(firstlastinspectionendtime1),
                toFloat(firstlastinspectiontime1),

                toTime(firstlastinspectionstarttime2),
                toTime(firstlastinspectionendtime2),
                toFloat(firstlastinspectiontime2),

                toTime(firstlastinspectionstarttime3),
                toTime(firstlastinspectionendtime3),
                toFloat(firstlastinspectiontime3),

                toFloat(totaltime),

                toStr(startupinspection),
                toStr(inspector),

                toStr(remarks)
        );

        // 1組目は上のコンストラクターで設定済み。追加時刻2～5も同じ正規化で保持し、空欄は0時ではなくNULLとする。
        baseworkinfo.setWorkstarttime2(toTime(workstarttime2));
        baseworkinfo.setWorkendtime2(toTime(workendtime2));
        baseworkinfo.setWorkstarttime3(toTime(workstarttime3));
        baseworkinfo.setWorkendtime3(toTime(workendtime3));
        baseworkinfo.setWorkstarttime4(toTime(workstarttime4));
        baseworkinfo.setWorkendtime4(toTime(workendtime4));
        baseworkinfo.setWorkstarttime5(toTime(workstarttime5));
        baseworkinfo.setWorkendtime5(toTime(workendtime5));
        // 作業・休憩・待機等の区分もサーバーで正規化・検証して保持する。未設定は未選択。
        for (int period = 1; period <= 5; period++) {
            baseworkinfo.setWorkType(period, util.WorkTimeSupport.workType(request, period));
        }
        // ③の検査時間設定を日報自身に保存し、次回編集時にも同じ必須条件を適用する。
        baseworkinfo.setFinalInspectionRequired(finalInspectionRequired);
        // 作業時間と総時間は送信された計算結果を信用せず、作業以外を除外した検証済みの5組から再計算する。
        util.WorkTimeSupport.calculate(baseworkinfo);
        // DB登録直前の正規化：日本語名は許可し、前後空白・全角英数字・文字間の空白を整理する。
        // 未選択の任意組には担当者を自動補完せず、NULLを保存する。
        for (int period = 1; period <= 5; period++) {
            String worker = toStr(request.getParameter("workworker" + period));
            baseworkinfo.setWorkWorker(period, worker.isEmpty() ? null : worker);
        }

        // ------------------------------------------------------------
        // 処理概要：確認印の選択値を親モデルへセットする
        // 目的　　：更新画面を開いた時に確認印が空白へ戻らないよう、既存DBカラムへ保持する
        // 注意点　：承認印(approver)とは同期せず、別々の名前を保存する
        // ------------------------------------------------------------
        baseworkinfo.setConfirmstamp(toStr(confirmstamp));

        // ------------------------------------------------------------
        // 処理概要：マスタ選択値・ロットNo・日勤夜勤区分を親情報の保存前に確認する
        // 目的　　：JavaScriptやHTML requiredを通らないPOSTでも、不正値や必須項目漏れの登録を防止する
        // 注意点　：選択値の不正は一時保存でも止める。ロットNo形式と日勤夜勤区分の必須判定は本登録時に適用する
        // ------------------------------------------------------------
        if (!selectionError.isEmpty() || !lotNoError.isEmpty()
                || (!isDraft && baseworkinfo.getWorkinghours().equals(""))) {
            if (id != null && !id.trim().equals("")) {
                baseworkinfo.setId(toInt(id));
            }

            request.setAttribute("err", !selectionError.isEmpty() ? selectionError
                    : !lotNoError.isEmpty() ? lotNoError
                    : "未記入の項目があります。必須項目を確認してください。");
            request.setAttribute("baseworkinfo", baseworkinfo);
            request.setAttribute("workpreparationinfolist", new ArrayList<WorkPreparationInfo>());
            request.setAttribute("assemblydefectinfolist", new ArrayList<AssemblyDefectInfo>());
            request.setAttribute("workcompletioninfolist", new ArrayList<WorkCompletionInfo>());
            request.setAttribute("finalinspectioninfolist", new ArrayList<FinalInspectionInfo>());
            request.setAttribute("partnumberList", partnumberList);
            request.setAttribute("userinfolist", userinfolist);

            RequestDispatcher rd = request.getRequestDispatcher("/WEB-INF/view/baseworkform.jsp");
            rd.forward(request, response);
            return;
        }

        // ------------------------------------------------------------
        // 処理概要：⑦ 初物・終物確認の必須入力をサーバー側でも確認する
        // 目的　　：JavaScriptやHTML requiredを通らないPOSTでも、最終確認の未入力登録を防止する
        // 注意点　：③の検査時間設定にかかわらず本登録時は必須。一時保存では未選択を許可する
        // ------------------------------------------------------------
        if (!isDraft && hasBlankFinalInspectionRequired(
                productappearanceInitialCheck,
                productappearanceInitialWorker,
                productappearanceInitialChecker,
                productappearanceFinalCheck,
                productappearanceFinalWorker,
                productappearanceFinalChecker,
                assemblyspecificationInitialCheck,
                assemblyspecificationInitialWorker,
                assemblyspecificationInitialChecker,
                assemblyspecificationFinalCheck,
                assemblyspecificationFinalWorker,
                assemblyspecificationFinalChecker,
                packingspecificationInitialCheck,
                packingspecificationInitialWorker,
                packingspecificationInitialChecker,
                packingspecificationFinalCheck,
                packingspecificationFinalWorker,
                packingspecificationFinalChecker)) {

            if (id != null && !id.trim().equals("")) {
                baseworkinfo.setId(toInt(id));
            }

            request.setAttribute("err", "未記入の項目があります。必須項目を確認してください。");
            request.setAttribute("baseworkinfo", baseworkinfo);
            request.setAttribute("workpreparationinfolist", new ArrayList<WorkPreparationInfo>());
            request.setAttribute("assemblydefectinfolist", new ArrayList<AssemblyDefectInfo>());
            request.setAttribute("workcompletioninfolist", new ArrayList<WorkCompletionInfo>());
            request.setAttribute("finalinspectioninfolist", createFinalInspectionReturnList(
                    productappearanceInitialCheck,
                    productappearanceInitialWorker,
                    productappearanceInitialChecker,
                    productappearanceFinalCheck,
                    productappearanceFinalWorker,
                    productappearanceFinalChecker,
                    assemblyspecificationInitialCheck,
                    assemblyspecificationInitialWorker,
                    assemblyspecificationInitialChecker,
                    assemblyspecificationFinalCheck,
                    assemblyspecificationFinalWorker,
                    assemblyspecificationFinalChecker,
                    packingspecificationInitialCheck,
                    packingspecificationInitialWorker,
                    packingspecificationInitialChecker,
                    packingspecificationFinalCheck,
                    packingspecificationFinalWorker,
                    packingspecificationFinalChecker
            ));
            request.setAttribute("partnumberList", partnumberList);
            request.setAttribute("userinfolist", userinfolist);

            RequestDispatcher rd = request.getRequestDispatcher("/WEB-INF/view/baseworkform.jsp");
            rd.forward(request, response);
            return;
        }

        // ------------------------------------------------------------
        // 処理概要：承認印がログイン者本人かどうかを登録前に確認する
        // 目的　　：select要素を改ざんしてログイン者以外を承認者として保存する操作を防止する
        // 注意点　：未選択は未承認として扱い、エラー時は入力値を保持してフォームへ戻す
        // ------------------------------------------------------------
        String approverError = "";

        if (id != null && !id.trim().equals("")) {
            BaseWorkInfo beforeUpdateInfo = previousWorkInfo;
            String beforeApprover = beforeUpdateInfo == null ? "" : FormValueNormalizer.normalize(beforeUpdateInfo.getApprover());
            String currentApprover = FormValueNormalizer.normalize(approver);

            if (!beforeApprover.equals(currentApprover)) {
                approverError = validateApproverSelection(approver, loginUser);
            }
        } else {
            approverError = validateApproverSelection(approver, loginUser);
        }

        if (!approverError.equals("")) {
            // 不正な承認者名は画面へ戻さず、承認印を未選択状態に戻す
            baseworkinfo.setApprover("");

            // 更新画面でエラーになった場合も、同じ日報IDを保持してフォームへ戻す
            if (id != null && !id.trim().equals("")) {
                baseworkinfo.setId(toInt(id));
            }

            request.setAttribute("err", approverError);
            request.setAttribute("baseworkinfo", baseworkinfo);
            request.setAttribute("workpreparationinfolist", new ArrayList<WorkPreparationInfo>());
            request.setAttribute("assemblydefectinfolist", new ArrayList<AssemblyDefectInfo>());
            request.setAttribute("workcompletioninfolist", new ArrayList<WorkCompletionInfo>());
            request.setAttribute("finalinspectioninfolist", new ArrayList<FinalInspectionInfo>());
            request.setAttribute("partnumberList", partnumberList);
            request.setAttribute("userinfolist", userinfolist);

            RequestDispatcher rd = request.getRequestDispatcher("/WEB-INF/view/baseworkform.jsp");
            rd.forward(request, response);
            return;
        }

        // 更新画面へエラーで戻る場合も同じ日報IDを保持する。
        if (id != null && !id.trim().equals("")) {
            baseworkinfo.setId(toInt(id));
        }

        // ------------------------------------------------------------
        // 処理概要：作業時刻の前後関係をサーバー側でも確認する
        // 目的　　：作業は翌日終了を許可し、段取・片付け・検査は従来の同日時刻順序を確認する
        // 注意点　：DB更新前に判定し、エラー時は入力画面へ戻す
        // ------------------------------------------------------------
        String timeOrderError = validateAllTimeOrders(
                setupstarttime,
                setupendtime,
                cleanupstarttime,
                cleanupendtime,
                firstlastinspectionstarttime1,
                firstlastinspectionendtime1,
                firstlastinspectionstarttime2,
                firstlastinspectionendtime2,
                firstlastinspectionstarttime3,
                firstlastinspectionendtime3
        );

        if (!timeOrderError.equals("")) {
            request.setAttribute("err", timeOrderError);
            request.setAttribute("baseworkinfo", baseworkinfo);
            request.setAttribute("workpreparationinfolist", new ArrayList<WorkPreparationInfo>());
            request.setAttribute("assemblydefectinfolist", new ArrayList<AssemblyDefectInfo>());
            request.setAttribute("workcompletioninfolist", new ArrayList<WorkCompletionInfo>());
            request.setAttribute("finalinspectioninfolist", new ArrayList<FinalInspectionInfo>());
            request.setAttribute("partnumberList", productComponentDAO.selectPartNumber());
            request.setAttribute("userinfolist", userDAO.findAll());

            RequestDispatcher rd = request.getRequestDispatcher("/WEB-INF/view/baseworkform.jsp");
            rd.forward(request, response);
            return;
        }


        // 親情報と使用列の明細を一括保存し、途中の例外で更新前の明細が失われないようにする。
        try (util.DatabaseTransaction transaction = util.DatabaseTransaction.begin()) {
        int baseworkinfoId = 0;


        /* ==================================================
           ② 親テーブル 登録・更新
        ================================================== */

        if (id != null && !id.trim().equals("")) {

            /* 更新時は親を更新し、子テーブルは同じbasework IDの明細を作り直す。 */
            baseworkinfo.setId(toInt(id));

            util.DatabaseTransaction.requireSaved(baseWorkDao.updateOne(baseworkinfo));

            baseworkinfoId = toInt(id);

            workPreparationDao.deleteOne(baseworkinfoId);
            assemblyDefectDao.deleteOne(baseworkinfoId);
            workCompletionDao.deleteOne(baseworkinfoId);
            finalInspectionDao.deleteOne(baseworkinfoId);

            request.setAttribute("msg", isDraft ? "1件一時保存しました。" : "1件更新しました。");

        } else {

            /* 新規登録時はinsert後に採番されたIDを子テーブル保存で使用する。 */
            util.DatabaseTransaction.requireSaved(baseWorkDao.insertOne(baseworkinfo));

            baseworkinfoId = baseworkinfo.getId();
            // 採番結果がない場合、親ID=0の子明細を保存せず親のINSERTも取り消す。
            util.DatabaseTransaction.requireSaved(baseworkinfoId > 0);

            System.out.println("baseworkinfo の生成ID: " + baseworkinfoId);

            request.setAttribute("msg", isDraft ? "1件一時保存しました。" : "1件登録しました。");
        }


        /* ==================================================
           ③ 子テーブル workpreparationinfo 登録
        ================================================== */

        if (preparationcolumnlabelArray != null) {

            for (int i = 0; i < preparationcolumnlabelArray.length; i++) {

                // 未使用列の空文字・0だけの明細はINSERTしない。
                if (!activeComponentLabels.contains(getArrayStr(preparationcolumnlabelArray, i))
                        || getArrayStr(componentpartnumberArray, i).isEmpty()) {
                    continue;
                }
                /* 1行分の作業準備明細を親IDに紐づけて保存する。 */
                WorkPreparationInfo workpreparationinfo = new WorkPreparationInfo(
                        baseworkinfoId,
                        toStr(preparationcolumnlabelArray[i]),
                        getArrayStr(componentpartnumberArray, i),
                        getArrayStr(componentproductnameArray, i),
                        getArrayInt(quantityArray, i),
                        getArrayInt(requiredissuequantityArray, i),
                        getArrayStr(lotnoArray, i),
                        getArrayInt(issuedquantityArray, i),
                        getArrayStr(requiredissuequantityconfirmationArray, i)
                );

                util.DatabaseTransaction.requireSaved(workPreparationDao.insertOne(workpreparationinfo));
            }
        }


        /* ==================================================
           ④ 子テーブル assemblydefectinfo 登録
        ================================================== */

        /* ⑤ 組立不良の明細行。A/B各3枠の不良分類と数量を行単位で保存する。 */
        String[] defectcolumnlabelArray = request.getParameterValues("defectcolumnlabel");

        String[] defectclassificationcodeA1Array = request.getParameterValues("defectclassificationcodeA1");
        String[] numberdefectsA1Array = request.getParameterValues("numberdefectsA1");

        String[] defectclassificationcodeA2Array = request.getParameterValues("defectclassificationcodeA2");
        String[] numberdefectsA2Array = request.getParameterValues("numberdefectsA2");

        String[] defectclassificationcodeA3Array = request.getParameterValues("defectclassificationcodeA3");
        String[] numberdefectsA3Array = request.getParameterValues("numberdefectsA3");

        String[] defectclassificationcodeB1Array = request.getParameterValues("defectclassificationcodeB1");
        String[] numberdefectsB1Array = request.getParameterValues("numberdefectsB1");

        String[] defectclassificationcodeB2Array = request.getParameterValues("defectclassificationcodeB2");
        String[] numberdefectsB2Array = request.getParameterValues("numberdefectsB2");

        String[] defectclassificationcodeB3Array = request.getParameterValues("defectclassificationcodeB3");
        String[] numberdefectsB3Array = request.getParameterValues("numberdefectsB3");

        if (defectcolumnlabelArray != null) {

            for (int i = 0; i < defectcolumnlabelArray.length; i++) {

                // 作業前準備に構成品番のない区分は、不良コードや不良数0の明細も保存しない。
                if (!activeComponentLabels.contains(getArrayStr(defectcolumnlabelArray, i))) {
                    continue;
                }
                /* 1行分の不良情報を保存する。未入力の分類・数量は空文字/0にそろえる。 */
                AssemblyDefectInfo assemblydefectinfo = new AssemblyDefectInfo(
                        baseworkinfoId,
                        getArrayStr(defectcolumnlabelArray, i),

                        getSharedArrayStr(defectclassificationcodeA1Array, i),
                        getArrayInt(numberdefectsA1Array, i),

                        getSharedArrayStr(defectclassificationcodeA2Array, i),
                        getArrayInt(numberdefectsA2Array, i),

                        getSharedArrayStr(defectclassificationcodeA3Array, i),
                        getArrayInt(numberdefectsA3Array, i),

                        getSharedArrayStr(defectclassificationcodeB1Array, i),
                        getArrayInt(numberdefectsB1Array, i),

                        getSharedArrayStr(defectclassificationcodeB2Array, i),
                        getArrayInt(numberdefectsB2Array, i),

                        getSharedArrayStr(defectclassificationcodeB3Array, i),
                        getArrayInt(numberdefectsB3Array, i)
                );

                util.DatabaseTransaction.requireSaved(assemblyDefectDao.insertOne(assemblydefectinfo));
            }
        }


        /* ==================================================
           ⑤ 子テーブル workcompletioninfo 登録
        ================================================== */

        /* ⑥ 作業終了後 数量確認の明細行。良品数・不良数・残数・補充数量・確認結果を保存する。 */
        String[] completioncolumnlabelArray = request.getParameterValues("completioncolumnlabel");
        String[] defectivequantityArray = request.getParameterValues("defectivequantity");
        String[] remainingquantityArray = request.getParameterValues("remainingquantity");
        // 良品使用数・数量確認・整合判定は出来高と員数からサーバー側で再計算する。
        String[] workconfirmationArray = request.getParameterValues("workconfirmation");

        if (completioncolumnlabelArray != null) {

            for (int i = 0; i < completioncolumnlabelArray.length; i++) {

                // 構成品番がある区分だけ数量確認を保存し、未使用列の0・確認文字を作らない。
                if (!activeComponentLabels.contains(getArrayStr(completioncolumnlabelArray, i))) {
                    continue;
                }
                /* 1行分の数量確認情報を親IDに紐づけて保存する。 */
                WorkCompletionInfo workcompletioninfo = new WorkCompletionInfo(
                        baseworkinfoId,
                        toStr(completioncolumnlabelArray[i]),
                        util.CompletionQuantitySupport.goodQuantity(request, i),
                        getArrayInt(defectivequantityArray, i),
                        getArrayInt(remainingquantityArray, i),
                        util.CompletionQuantitySupport.total(request, i),
                        util.CompletionQuantitySupport.confirmation(request, i),
                        getArrayStr(workconfirmationArray, i)
                );

                // 未入力は0。不良数0での不正な補充入力は保存開始前に検証済み。
                workcompletioninfo.setReplenishmentquantity(util.CompletionQuantitySupport.replenishment(request, i));
                util.DatabaseTransaction.requireSaved(workCompletionDao.insertOne(workcompletioninfo));
            }
        }


        /* ==================================================
           ⑥ 子テーブル finalinspectioninfo 登録
        ================================================== */

        /* 初物/終物の確認結果、作業者、確認者を1レコードにまとめる。 */
        FinalInspectionInfo finalinspectioninfo = new FinalInspectionInfo(
                baseworkinfoId,

                toStr(productappearanceInitialCheck),
                toStr(productappearanceInitialWorker),
                toStr(productappearanceInitialChecker),
                toStr(productappearanceFinalCheck),
                toStr(productappearanceFinalWorker),
                toStr(productappearanceFinalChecker),

                toStr(assemblyspecificationInitialCheck),
                toStr(assemblyspecificationInitialWorker),
                toStr(assemblyspecificationInitialChecker),
                toStr(assemblyspecificationFinalCheck),
                toStr(assemblyspecificationFinalWorker),
                toStr(assemblyspecificationFinalChecker),

                toStr(packingspecificationInitialCheck),
                toStr(packingspecificationInitialWorker),
                toStr(packingspecificationInitialChecker),
                toStr(packingspecificationFinalCheck),
                toStr(packingspecificationFinalWorker),
                toStr(packingspecificationFinalChecker)
        );

        util.DatabaseTransaction.requireSaved(finalInspectionDao.insertOne(finalinspectioninfo));
        transaction.commit();
        } catch (java.sql.SQLException | javax.naming.NamingException e) {
            throw new ServletException("日報の保存に失敗しました。変更は確定していません。", e);
        }


        /* ==================================================
           登録・更新後：一覧画面へ
        ================================================== */

        /*
         * 登録・更新後は一覧Servletへ戻す。
         * 一覧JSPへ直接forwardすると、ページング情報やボタン表示制御の属性が不足するため、
         * BaseWorkList側で一覧表示条件を作り直す。
         */
        String completeMessage = (String) request.getAttribute("msg");
        if (completeMessage != null) {
            session.setAttribute("msg", completeMessage);
        }
        response.sendRedirect(request.getContextPath() + "/BaseWorkList");
    }
}
