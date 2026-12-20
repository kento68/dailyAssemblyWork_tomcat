<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8" import="model.*,java.util.*,java.net.*"%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>

<%-- 
    組立日報一覧画面。
    一覧表示、検索、新規作成、更新、削除、承認済み日報のCSV出力を行う。
--%>
<%
    /* ==================================================
       1. 組立日報：一覧データ取得
       --------------------------------------------------
       BaseWorkList Servlet 側で
       request.setAttribute("baseworkinfolist", baseworkinfolist);
       されている一覧データを受け取る。
    ================================================== */
    List<BaseWorkInfo> baseworkinfolist =
            (List<BaseWorkInfo>) request.getAttribute("baseworkinfolist");

    if (baseworkinfolist == null) {
        baseworkinfolist = new ArrayList<BaseWorkInfo>();
    }


    /* ==================================================
       2. 編集対象取得
       --------------------------------------------------
       一覧画面では基本的に使用しないが、
       既存処理との互換性を考えて残している。
    ================================================== */
    BaseWorkInfo baseworkinfo =
            (BaseWorkInfo) request.getAttribute("baseworkinfo");

    String id = "";

    if (baseworkinfo != null && baseworkinfo.getId() > 0) {
        id = String.valueOf(baseworkinfo.getId());
    }


    /* ==================================================
       3. BaseWorkInfo 各項目の値取得
       --------------------------------------------------
       一覧画面では直接使用しない項目もあるが、
       既存画面の処理と合わせて残している。
    ================================================== */
    String flag = baseworkinfo == null ? "" : String.valueOf(baseworkinfo.getFlag());
    String status = baseworkinfo == null ? "" : baseworkinfo.getStatus();
    String arrangementnumber = baseworkinfo == null ? "" : baseworkinfo.getArrangementnumber();
    String workperformancedate = baseworkinfo == null ? "" : baseworkinfo.getWorkperformancedate();
    String workmannumber = baseworkinfo == null ? "" : baseworkinfo.getWorkmannumber();
    String approver = baseworkinfo == null ? "" : baseworkinfo.getApprover();
    String plannedquantity = baseworkinfo == null ? "" : String.valueOf(baseworkinfo.getPlannedquantity());
    String productionoutput = baseworkinfo == null ? "" : String.valueOf(baseworkinfo.getProductionoutput());
    String partnumber = baseworkinfo == null ? "" : baseworkinfo.getPartnumber();
    String productname = baseworkinfo == null ? "" : baseworkinfo.getProductname();
    String colornumber = baseworkinfo == null ? "" : baseworkinfo.getColornumber();
    String targetworktime = baseworkinfo == null ? "" : String.valueOf(baseworkinfo.getTargetworktime());
    String setuptime = baseworkinfo == null ? "" : String.valueOf(baseworkinfo.getSetuptime());

    String setupstarttime =
            baseworkinfo == null || baseworkinfo.getSetupstarttime() == null
            ? "" : baseworkinfo.getSetupstarttime().toString().substring(0, 5);

    String setupendtime =
            baseworkinfo == null || baseworkinfo.getSetupendtime() == null
            ? "" : baseworkinfo.getSetupendtime().toString().substring(0, 5);

    String worktime = baseworkinfo == null ? "" : String.valueOf(baseworkinfo.getWorktime());

    String workstarttime1 =
            baseworkinfo == null || baseworkinfo.getWorkstarttime1() == null
            ? "" : baseworkinfo.getWorkstarttime1().toString().substring(0, 5);

    String workendtime1 =
            baseworkinfo == null || baseworkinfo.getWorkendtime1() == null
            ? "" : baseworkinfo.getWorkendtime1().toString().substring(0, 5);

    String cleanuptime = baseworkinfo == null ? "" : String.valueOf(baseworkinfo.getCleanuptime());

    String cleanupstarttime =
            baseworkinfo == null || baseworkinfo.getCleanupstarttime() == null
            ? "" : baseworkinfo.getCleanupstarttime().toString().substring(0, 5);

    String cleanupendtime =
            baseworkinfo == null || baseworkinfo.getCleanupendtime() == null
            ? "" : baseworkinfo.getCleanupendtime().toString().substring(0, 5);

    String firstlastinspectionstarttime1 =
            baseworkinfo == null || baseworkinfo.getFirstlastinspectionstarttime1() == null
            ? "" : baseworkinfo.getFirstlastinspectionstarttime1().toString().substring(0, 5);

    String firstlastinspectionendtime1 =
            baseworkinfo == null || baseworkinfo.getFirstlastinspectionendtime1() == null
            ? "" : baseworkinfo.getFirstlastinspectionendtime1().toString().substring(0, 5);

    String firstlastinspectiontime1 =
            baseworkinfo == null ? "" : String.valueOf(baseworkinfo.getFirstlastinspectiontime1());

    String firstlastinspectionstarttime2 =
            baseworkinfo == null || baseworkinfo.getFirstlastinspectionstarttime2() == null
            ? "" : baseworkinfo.getFirstlastinspectionstarttime2().toString().substring(0, 5);

    String firstlastinspectionendtime2 =
            baseworkinfo == null || baseworkinfo.getFirstlastinspectionendtime2() == null
            ? "" : baseworkinfo.getFirstlastinspectionendtime2().toString().substring(0, 5);

    String firstlastinspectiontime2 =
            baseworkinfo == null ? "" : String.valueOf(baseworkinfo.getFirstlastinspectiontime2());

    String firstlastinspectionstarttime3 =
            baseworkinfo == null || baseworkinfo.getFirstlastinspectionstarttime3() == null
            ? "" : baseworkinfo.getFirstlastinspectionstarttime3().toString().substring(0, 5);

    String firstlastinspectionendtime3 =
            baseworkinfo == null || baseworkinfo.getFirstlastinspectionendtime3() == null
            ? "" : baseworkinfo.getFirstlastinspectionendtime3().toString().substring(0, 5);

    String firstlastinspectiontime3 =
            baseworkinfo == null ? "" : String.valueOf(baseworkinfo.getFirstlastinspectiontime3());

    String totaltime = baseworkinfo == null ? "" : String.valueOf(baseworkinfo.getTotaltime());
    String startupinspection = baseworkinfo == null ? "" : baseworkinfo.getStartupinspection();
    String inspector = baseworkinfo == null ? "" : baseworkinfo.getInspector();
    String remarks = baseworkinfo == null ? "" : baseworkinfo.getRemarks();


    /* ==================================================
       4. メッセージ取得
       --------------------------------------------------
       登録・更新・削除後のメッセージを表示する。
       request と session の両方を見る形にしておく。
    ================================================== */
    String err = (String) request.getAttribute("err");

    if (err == null) {
        err = (String) session.getAttribute("err");
    }

    String msg = (String) request.getAttribute("msg");

    if (msg == null) {
        msg = (String) session.getAttribute("msg");
    }

    session.removeAttribute("err");
    session.removeAttribute("msg");


    /* ==================================================
       5. ログインユーザー取得
       --------------------------------------------------
       ヘッダー表示、CSV・削除ボタンの表示制御に使用する。
    ================================================== */
    User loginUser = (User) session.getAttribute("loginUser");
    boolean isAdmin = loginUser != null && "管理者".equals(loginUser.getAuthority());


    /* ==================================================
       6. 検索キーワード取得
       --------------------------------------------------
       検索後も検索欄に入力値を残すために使用する。
    ================================================== */
    String searchKeyword = request.getParameter("searchKeyword");

    if (searchKeyword == null) {
        searchKeyword = "";
    }

    Integer pageSizeObj = (Integer) request.getAttribute("pageSize");
    Integer currentPageObj = (Integer) request.getAttribute("currentPage");
    Integer totalPagesObj = (Integer) request.getAttribute("totalPages");
    Integer totalCountObj = (Integer) request.getAttribute("totalCount");

    int pageSize = pageSizeObj == null ? 25 : pageSizeObj.intValue();
    int currentPage = currentPageObj == null ? 1 : currentPageObj.intValue();
    int totalPages = totalPagesObj == null ? 1 : totalPagesObj.intValue();
    int totalCount = totalCountObj == null ? baseworkinfolist.size() : totalCountObj.intValue();
    String encodedSearchKeyword = URLEncoder.encode(searchKeyword, "UTF-8");
%>

<!DOCTYPE html>
<html lang="ja">
<head>
<meta charset="UTF-8">

<!-- ==================================================
     画面幅対応
================================================== -->
<meta name="viewport" content="width=device-width, initial-scale=1, shrink-to-fit=no">

<!-- ==================================================
     Bootstrap Icons
================================================== -->
<link href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.3/font/bootstrap-icons.css" rel="stylesheet">

<!-- ==================================================
     Bootstrap CSS
================================================== -->
<link rel="stylesheet"
      href="https://maxcdn.bootstrapcdn.com/bootstrap/4.0.0-beta/css/bootstrap.min.css"
      integrity="sha384-/Y6pD6FV/Vv2HJnA6t+vslU6fwYXjCFtcEpHbNJ0lyAFsXTsjBbfaDjzALeQsN6M"
      crossorigin="anonymous">

<!-- ==================================================
     一覧画面共通CSS
     --------------------------------------------------
     名前マスタ一覧・構成部品マスタ一覧と同じCSSを使用する。
================================================== -->
<link rel="stylesheet" type="text/css"
      href="${pageContext.request.contextPath}/css/app-common.css?v=20260630_common">
<link rel="stylesheet" type="text/css"
      href="${pageContext.request.contextPath}/css/list-common.css?v=20260711_page_size_layout">

<title>DailyAssemblyWork</title>
</head>

<body>

<!-- ==================================================
     ヘッダー
================================================== -->

<header>
	<ul> 
	    <!-- loginUser分岐処理 -->
    	<% if(loginUser != null) {%>
    	<li class="contact"><c:out value="${loginUser.name}"/>:ﾛｸﾞｲﾝ中</li>
    	<% } else { %>
    	<li class="contact"><c:out value="localuser"/>:ﾛｸﾞｲﾝ中</li>
    	<% } %>
        <!-- 翻訳ボタン：作業者権限でも閲覧する組立日報一覧画面のみ、日本語/ベトナム語の表示を切り替える -->
        <li>
            <button type="button" class="btn btn-primary custom-btn" id="toggle-language-btn">
                <i class="bi bi-translate"></i>
                <span class="translation-label">Dịch văn bản</span>
            </button>
        </li>
	</ul>
</header>

<!-- ==================================================
     メインコンテナ
================================================== -->
<div class="container-fluid list-page-container">

    <!-- ==================================================
         エラーメッセージ表示
    ================================================== -->
    <% if (err != null) { %>
        <div class="alert alert-danger d-flex align-items-start" role="alert">
            <i class="bi bi-info-circle-fill custom-alert-icon"></i>
            <div class="custom-alert-text">
                <%= util.ViewValue.html(err) %>
            </div>
        </div>
    <% } %>


    <!-- ==================================================
         通常メッセージ表示
    ================================================== -->
    <% if (msg != null) { %>
        <div class="alert alert-success d-flex align-items-start" role="alert">
            <i class="bi bi-info-circle-fill custom-alert-icon"></i>
            <div class="custom-alert-text">
                <%= util.ViewValue.html(msg) %>
            </div>
        </div>
    <% } %>


    <!-- ==================================================
         画面タイトル
    ================================================== -->
    <h4 class="list-page-title">
        組立日報一覧
    </h4>


    <!-- ==================================================
         検索エリア
         --------------------------------------------------
         GETで BaseWorkList に検索条件を送信する。
         action=searchKeyword で Servlet 側の検索処理に入る想定。
    ================================================== -->
    <div class="search-area">

        <form action="<%= util.ViewValue.html(request.getContextPath()) %>/BaseWorkList"
              method="post">

            <input type="hidden" name="action" value="searchKeyword">
            <input type="hidden" name="page" value="1">

            <input type="text"
                   id="searchInput"
                   name="searchKeyword"
                   class="form-control search-input"
                   value="<%= util.ViewValue.html(searchKeyword) %>"
                   placeholder="手配番号・作業日・担当者・日勤夜勤区分・品番・カラー・備考で検索">

            <!-- 表示件数は検索条件と同時に送信し、検索後も25/50/100件の選択状態を維持する -->
            <label class="page-size-label" for="pageSize">
                表示件数
            </label>
            <select id="pageSize"
                    name="pageSize"
                    class="form-control page-size-select"
                    onchange="this.form.submit();">
                <option value="25" <%= pageSize == 25 ? "selected" : "" %>>25件</option>
                <option value="50" <%= pageSize == 50 ? "selected" : "" %>>50件</option>
                <option value="100" <%= pageSize == 100 ? "selected" : "" %>>100件</option>
            </select>

            <span class="pagination-status">
                表示件数 <%= util.ViewValue.html(pageSize) %>件 / <%= util.ViewValue.html(currentPage) %> / <%= util.ViewValue.html(totalPages) %>ページ（全<%= util.ViewValue.html(totalCount) %>件）
            </span>

            <button type="submit"
                    class="btn btn-primary search-btn">
                <i class="bi bi-search"></i>
                検索
            </button>

        </form>

    </div>

    <!-- ==================================================
         一覧操作・テーブルフォーム
         --------------------------------------------------
         一覧内のチェックボックス、選択項目CSV、選択削除などは
         この form から BaseWorkList へ POST 送信する。
    ================================================== -->
    <form action="<%= util.ViewValue.html(request.getContextPath()) %>/BaseWorkList"
          method="post">

        <!-- 検索条件・ページ番号・表示件数をPOST操作後も維持する -->
        <input type="hidden" name="searchKeyword" value="<%= util.ViewValue.html(searchKeyword) %>">
        <input type="hidden" name="page" value="<%= util.ViewValue.html(currentPage) %>">
        <input type="hidden" name="pageSize" value="<%= util.ViewValue.html(pageSize) %>">

        <!-- ==================================================
             操作ボタンエリア
             --------------------------------------------------
             名前マスタ一覧・構成部品マスタ一覧と同じ横並び配置。
        ================================================== -->
        	<div class="list-button-area">

            	<!-- 新規作成 -->
            <button type="submit"
            		name="action"
        			value="baseworkform"
        			
        			class="btn btn-info list-action-btn">
    			<i class="bi bi-plus-circle"></i>
    			新規作成
			</button>

            <!-- 一覧更新 -->
            <button type="button"
                    class="btn btn-secondary list-action-btn"
                    onclick="location.href='<%= util.ViewValue.html(request.getContextPath()) %>/BaseWorkList?page=<%= util.ViewValue.html(currentPage) %>&pageSize=<%= util.ViewValue.html(pageSize) %>&searchKeyword=<%= util.ViewValue.html(encodedSearchKeyword) %>'">
                <i class="bi bi-arrow-clockwise"></i>
                一覧更新
            </button>

            <%-- 初物・終物確認設定は日報の新規作成画面内で管理者が指定する。 --%>

            <!-- 構成部品リスト -->
            <% if (isAdmin) { %>
                <button type="button"
                        class="btn btn-primary list-action-btn"
                        onclick="location.href='<%= util.ViewValue.html(request.getContextPath()) %>/ProductComponentList'">
                    <i class="bi bi-list-ul"></i>
                    構成部品ﾏｽﾀ
                </button>
            <% } %>

            <!-- 選択項目CSV -->
            <% if (isAdmin) { %>
                <button type="submit"
                        name="action"
                        value="downloadSelected"
                        class="btn btn-success list-action-btn"
                        onclick="return confirmAndDisableSelected();">
                    <i class="bi bi-filetype-csv"></i>
                    選択項目 CSV
                </button>
            <% } %>

            <!-- 選択項目削除 -->
            <% if (isAdmin) { %>
                <button type="submit"
                        name="action"
                        value="deleteSelected"
                        class="btn btn-danger list-action-btn"
                        onclick="return confirmSelectedDelete();">
                    <i class="bi bi-trash"></i>
                    選択項目 削除
                </button>
            <% } %>

        </div>


        <!-- ==================================================
             一覧テーブル
        ================================================== -->
        <% if (baseworkinfolist != null && !baseworkinfolist.isEmpty()) { %>

            <div class="list-table-wrap">

                <table class="table table-bordered list-table">

                    <thead>
                        <tr>
                            <!-- 全選択チェック -->
                            <th class="check-cell">
                                <input type="checkbox"
                                       id="selectAll"
                                       onclick="toggleSelectAll(this)">
                            </th>

                            <th style="width: 90px;">状態</th>
                            <th style="width: 140px;">手配番号</th>
                            <th style="width: 130px;">作業実績日</th>
                            <th style="width: 130px;">作業担当者</th>
                            <th style="width: 120px;">日勤夜勤区分</th>
                            <th style="width: 170px;">品番</th>
                            <th style="width: 120px;">ｶﾗｰﾅﾝﾊﾞｰ</th>
                            <th>備考</th>
                            <th class="operation-cell">操作項目</th>
                        </tr>
                    </thead>

                    <tbody>

                        <%
                            /* ==================================================
                               BaseWorkInfo 一覧表示
                            ================================================== */
                            for (BaseWorkInfo b : baseworkinfolist) {
                        %>

                            <tr>

                                <!-- ==================================================
                                     チェックボックス
                                     --------------------------------------------------
                                     選択項目CSV・選択項目削除で使用する。
                                ================================================== -->
                                <td class="select-cell">
                                     <input type="checkbox"
                                            name="selectedIds"
                                            value="<%= util.ViewValue.html(b.getId()) %>"
                                            data-status="<%= util.ViewValue.html(b.getStatus()) %>">
                                </td>


                                <!-- ==================================================
                                     flag hidden
                                     --------------------------------------------------
                                     選択項目CSVなどで flag が必要な場合に使用する。
                                ================================================== -->
                                <td style="display: none;">
                                    <input type="hidden"
                                           name="flag_<%= util.ViewValue.html(b.getId()) %>"
                                           value="<%= util.ViewValue.html(b.getFlag()) %>">
                                </td>


                                <!-- ==================================================
                                     状態
                                     --------------------------------------------------
                                     承認：緑
                                     承認以外：赤
                                ================================================== -->
                                <td style="color: <%= "承認".equals(b.getStatus()) ? "green" : "red" %>; font-weight: bold;">
                                    <%= util.ViewValue.html(b.getStatus()) %>
                                </td>


                                <!-- ==================================================
                                     基本情報
                                ================================================== -->
                                <td><%= util.ViewValue.html(b.getArrangementnumber()) %></td>
                                <td><%= util.ViewValue.html(b.getWorkperformancedate()) %></td>
                                <td><%= util.ViewValue.html(b.getWorkmannumber()) %></td>
                                <td><%= b.getWorkinghours() == null ? "" : b.getWorkinghours() %></td>
                                <td><%= util.ViewValue.html(b.getPartnumber()) %></td>
                                <td><%= util.ViewValue.html(b.getColornumber()) %></td>
                                <td><%= b.getRemarks() == null ? "" : b.getRemarks() %></td>


                                <!-- ==================================================
                                     操作項目
                                ================================================== -->
                                <td class="operation-cell">

                                    <%-- 元日報を上書きせず、保存済みの生産予定残だけを次回の予定へ引き継ぐ。 --%>
                                    <% if (util.ProductionCarryoverSupport.remaining(b) > 0) { %>
                                        <a class="btn btn-secondary btn-sm"
                                           href="<%= util.ViewValue.html(request.getContextPath()) %>/BaseWorkForm?action=carryover&amp;id=<%= b.getId() %>"
                                           onclick="return confirm('残数分の日報を新規作成します。既に同じ残数分を登録していないことを確認してください。');">
                                            残数分を新規作成（<%= util.ProductionCarryoverSupport.remaining(b) %>個）
                                        </a>
                                    <% } %>

                                    <!-- ==================================================
                                         更新・削除
                                         --------------------------------------------------
                                         flag=1/2 の組立日報を編集可能にする。
                                         過去に一時保存・新規登録でflag=2になったデータも操作できるようにする。
                                    ================================================== -->
                                    <% if (b.getFlag() == 1 || b.getFlag() == 2) { %>

                                        <!-- 更新 -->
                                        <a href="<%= util.ViewValue.html(request.getContextPath()) %>/BaseWorkForm?action=update&id=<%= util.ViewValue.html(b.getId()) %>"
                                           class="btn btn-primary btn-sm">
                                            <i class="bi bi-pencil-square"></i>
                                            更新
                                        </a>

                                        <!-- 削除：POST送信用 -->
                                        <% if (isAdmin) { %>
                                            <button type="submit"
                                                    name="action"
                                                    value="delete"
                                                    class="btn btn-danger btn-sm"
                                                    onclick="document.getElementById('deleteId').value='<%= util.ViewValue.html(b.getId()) %>'; return confirm('削除してよろしいですか？');">
                                                <i class="bi bi-trash"></i>
                                                削除
                                            </button>
                                        <% } %>

                                    <% } %>


                                    <!-- ==================================================
                                         CSVダウンロード
                                         --------------------------------------------------
                                         承認以外は JavaScript 側で無効化する。
                                    ================================================== -->
                                    <% if (isAdmin) { %>

                                        <% if (b.getFlag() == 1 || b.getFlag() == 2) { %>

                                            <a href="<%= util.ViewValue.html(request.getContextPath()) %>/BaseWorkList?action=<%= b.getFlag() == 1 ? "download" : "download2" %>&id=<%= util.ViewValue.html(b.getId()) %>&page=<%= util.ViewValue.html(currentPage) %>&pageSize=<%= util.ViewValue.html(pageSize) %>&searchKeyword=<%= util.ViewValue.html(encodedSearchKeyword) %>"
                                               id="downloadBtn_<%= util.ViewValue.html(b.getId()) %>"
                                               class="btn btn-success btn-sm"
                                               data-status="<%= util.ViewValue.html(b.getStatus()) %>"
                                               onclick="return confirmDownload('ダウンロードしてよろしいですか？', '<%= util.ViewValue.html(b.getId()) %>');">
                                                <i class="bi bi-filetype-csv"></i>
                                                CSV
                                            </a>

                                        <% } %>

                                    <% } %>

                                </td>

                            </tr>

                        <%
                            }
                        %>

                    </tbody>

                </table>

            </div>

        <% } else { %>

            <!-- ==================================================
                 データなし表示
            ================================================== -->
            <div class="no-data-message">
                表示する組立日報がありません。
            </div>

        <% } %>


        <!-- ==================================================
             ページング操作エリア
             --------------------------------------------------
             dailyMoldingWorkと同じく、一覧下部で前後ページへ移動する。
             検索条件と表示件数をURLに含め、検索中でもページ移動できるようにする。
        ================================================== -->
        <div class="pagination-area">
            <% if (currentPage > 1) { %>
                <a class="btn btn-secondary pagination-btn"
                   href="<%= util.ViewValue.html(request.getContextPath()) %>/BaseWorkList?searchKeyword=<%= util.ViewValue.html(encodedSearchKeyword) %>&page=<%= util.ViewValue.html(currentPage - 1) %>&pageSize=<%= util.ViewValue.html(pageSize) %>">◀</a>
            <% } else { %>
                <button type="button" class="btn btn-secondary pagination-btn" disabled>◀</button>
            <% } %>

            <span class="pagination-status">
                表示件数 <%= util.ViewValue.html(pageSize) %>件 / <%= util.ViewValue.html(currentPage) %> / <%= util.ViewValue.html(totalPages) %>ページ（全<%= util.ViewValue.html(totalCount) %>件）
            </span>

            <% if (currentPage < totalPages) { %>
                <a class="btn btn-secondary pagination-btn"
                   href="<%= util.ViewValue.html(request.getContextPath()) %>/BaseWorkList?searchKeyword=<%= util.ViewValue.html(encodedSearchKeyword) %>&page=<%= util.ViewValue.html(currentPage + 1) %>&pageSize=<%= util.ViewValue.html(pageSize) %>">▶</a>
            <% } else { %>
                <button type="button" class="btn btn-secondary pagination-btn" disabled>▶</button>
            <% } %>
        </div>


        <!-- ==================================================
             単体削除用 hidden
             --------------------------------------------------
             行内の削除ボタンを押した時に、JavaScriptでIDをセットする。
        ================================================== -->
        <input type="hidden" id="deleteId" name="id" value="">

    </form>

</div>


<!-- ==================================================
     フッター
================================================== -->
<footer>
    <ul class="d-flex justify-content-between align-items-center">
        <li>
            <a href="<%= util.ViewValue.html(request.getContextPath()) %>/Logout">
                Logout
            </a>
        </li>
    </ul>
</footer>


<script>
/* ==================================================
   1. アラート非表示処理
   --------------------------------------------------
   入力欄にフォーカスしたら、表示中のメッセージを非表示にする。
================================================== */
const forms = document.getElementsByClassName("form-control");
const alerts = document.getElementsByClassName("alert");

for (let i = 0; i < forms.length; i++) {
    forms[i].addEventListener("focus", () => {
        for (let j = 0; j < alerts.length; j++) {
            alerts[j].style.display = "none";
        }
    });
}


/* ==================================================
   2. CSVダウンロード確認
   --------------------------------------------------
   行単位のCSVボタン押下時に確認する。
   OKの場合は、見た目を無効化状態に変更し、
   sessionStorage に状態を保存する。
================================================== */
function confirmDownload(message, id) {

    const confirmed = confirm(message);

    if (!confirmed) {
        return false;
    }

    const downloadBtn = document.getElementById("downloadBtn_" + id);

    if (downloadBtn) {
        downloadBtn.classList.add("disabled");
        downloadBtn.classList.remove("btn-success");
        downloadBtn.classList.add("btn-dark");
        downloadBtn.style.backgroundColor = "black";
    }

    sessionStorage.setItem("downloadBtnDisabled_" + id, "true");

    return true;
}


/* ==================================================
   3. 全選択 / 全解除
   --------------------------------------------------
   ヘッダーのチェックボックスを押すと、
   一覧内の selectedIds を全選択・全解除する。
================================================== */
function toggleSelectAll(source) {

    const checkboxes = document.getElementsByName("selectedIds");

    for (let i = 0; i < checkboxes.length; i++) {
        checkboxes[i].checked = source.checked;
    }
}


/* ==================================================
   4. 選択項目削除チェック
   --------------------------------------------------
   選択項目削除ボタンを押した際、
   1件も選択されていない場合は送信を止める。
================================================== */
function confirmSelectedDelete() {

    const checkedItems =
            document.querySelectorAll("input[name='selectedIds']:checked");

    if (checkedItems.length === 0) {
        alert("削除する項目を選択してください。");
        return false;
    }

    return confirm("選択した項目を削除してよろしいですか？");
}


/* ==================================================
   5. 選択項目CSV確認
   --------------------------------------------------
   選択項目CSVボタンを押した際、
   1件も選択されていない場合は送信を止める。
   選択された行のCSVボタンも見た目上は無効化する。
================================================== */
function confirmAndDisableSelected() {

    const checkedItems =
            document.querySelectorAll("input[name='selectedIds']:checked");

    if (checkedItems.length === 0) {
        alert("CSV出力する項目を選択してください。");
        return false;
    }

    const notApprovedItems =
            Array.from(checkedItems).filter(function(checkbox) {
                return checkbox.getAttribute("data-status") !== "承認";
            });

    if (notApprovedItems.length > 0) {
        alert("状態が承認の項目のみCSV出力できます。");
        return false;
    }

    const confirmed =
            confirm("選択した項目をダウンロードしてよろしいですか？");

    if (!confirmed) {
        return false;
    }

    checkedItems.forEach(function(checkbox) {

        const id = checkbox.value;
        const downloadBtn = document.getElementById("downloadBtn_" + id);

        if (downloadBtn) {
            downloadBtn.classList.add("disabled");
            downloadBtn.classList.remove("btn-success");
            downloadBtn.classList.add("btn-dark");
            downloadBtn.style.backgroundColor = "black";

            sessionStorage.setItem("downloadBtnDisabled_" + id, "true");
        }
    });

    return true;
}


/* ==================================================
   6. CSVボタン状態復元・承認以外のCSV無効化
   --------------------------------------------------
   画面読込時に以下を実行する。
   1. sessionStorage に保存したCSVボタン無効状態を復元
   2. data-status が「承認」以外のCSVボタンを無効化
================================================== */
document.addEventListener("DOMContentLoaded", function() {

    const downloadButtons =
            document.querySelectorAll("a[id^='downloadBtn_']");

    downloadButtons.forEach(function(button) {

        const id = button.id.replace("downloadBtn_", "");
        const isDisabled =
                sessionStorage.getItem("downloadBtnDisabled_" + id);

        if (isDisabled === "true") {
            button.classList.add("disabled");
            button.classList.remove("btn-success");
            button.classList.add("btn-dark");
            button.style.backgroundColor = "black";
        }

        const status = button.getAttribute("data-status");

        if (status !== "承認") {
            button.classList.remove("btn-success");
            button.classList.add("btn-dark", "disabled");
            button.style.backgroundColor = "black";
            button.removeAttribute("href");
            button.removeAttribute("onclick");
            button.style.pointerEvents = "none";
            button.style.opacity = "0.5";
        }
    });
});
</script>
<script src="${pageContext.request.contextPath}/js/assembly-translation.js?v=20260911_work_workers"></script>

</body>
</html>
