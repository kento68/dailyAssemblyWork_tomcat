<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8" import="model.*,java.util.*,java.net.*"%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>

<%@ page import="java.util.Map" %>
<%@ page import="java.util.LinkedHashMap" %>

<%-- 
    構成部品マスタ一覧画面。
    構成部品マスタの検索、更新、削除、CSV出力を行う。
--%>
<%
    /* ==================================================
       1. 構成部品ﾏｽﾀ：一覧データ取得
       --------------------------------------------------
       ProductComponentList Servlet 側で
       request.setAttribute("productcomponentlist", productcomponentlist);
       されている一覧データを受け取る。
       
       DB上はA～Oが複数行で登録されているため、
       このJSP側で品番・品名・カラー単位にまとめて表示する。
    ================================================== */
    List<ProductComponentInfo> productcomponentlist =
            (List<ProductComponentInfo>) request.getAttribute("productcomponentlist");

    if (productcomponentlist == null) {
        productcomponentlist = new ArrayList<ProductComponentInfo>();
    }


    /* ==================================================
       2. メッセージ取得
       --------------------------------------------------
       登録・更新・削除後のメッセージを表示する。
       msg は request または session から取得する。
       表示後は session の msg / err を削除する。
    ================================================== */
    String err = (String) request.getAttribute("err");
    if (err == null) err = (String) session.getAttribute("err");

    String msg = (String) request.getAttribute("msg");

    if (msg == null) {
        msg = (String) session.getAttribute("msg");
    }

    session.removeAttribute("err");
    session.removeAttribute("msg");


    /* ==================================================
       3. ログインユーザー取得
       --------------------------------------------------
       ヘッダー表示、および削除ボタン表示制御に使用する。
    ================================================== */
    User loginUser = (User) session.getAttribute("loginUser");
    boolean isAdmin = loginUser != null && "管理者".equals(loginUser.getAuthority());


    /* ==================================================
       4. 検索キーワード取得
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
    int totalCount = totalCountObj == null ? productcomponentlist.size() : totalCountObj.intValue();
    String encodedSearchKeyword = URLEncoder.encode(searchKeyword, "UTF-8");


    /* ==================================================
       5. 品番・品名・カラー単位でグループ化
       --------------------------------------------------
       DB上：
         P-001 / A
         P-001 / B
         P-001 / C
       
       画面表示：
         P-001を1行にして、A～O列へ横並び表示する。
    ================================================== */
    Map<List<String>, List<ProductComponentInfo>> groupedMap =
            new LinkedHashMap<List<String>, List<ProductComponentInfo>>();

    for (ProductComponentInfo item : productcomponentlist) {

        // 区切り文字連結ではNULLと文字列null、区切り文字を含む値が衝突するため実値のリストで比較する。
        List<String> key = Arrays.asList(item.getPartnumber(), item.getProductname(), item.getColornumber());

        if (!groupedMap.containsKey(key)) {
            groupedMap.put(key, new ArrayList<ProductComponentInfo>());
        }

        groupedMap.get(key).add(item);
    }


    /* ==================================================
       6. A～O列用ラベル
    ================================================== */
    String[] labels = {"A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K", "L", "M", "N", "O"};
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
     名前ﾏｽﾀ一覧と同じ list-common.css を使用する。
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
     --------------------------------------------------
     名前マスタ一覧と同じ構成。
================================================== -->

<header>
	<ul> 
	    <!-- loginUser分岐処理 -->
    	<% if(loginUser != null) {%>
    	<li class="contact"><c:out value="${loginUser.name}"/>:ﾛｸﾞｲﾝ中</li>
    	<% } else { %>
    	<li class="contact"><c:out value="localuser"/>:ﾛｸﾞｲﾝ中</li>
    	<% } %>
	</ul>
</header>

<!-- ==================================================
     メインコンテナ
================================================== -->
<div class="container-fluid list-page-container">

    <!-- ==================================================
         メッセージ表示：エラー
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
         メッセージ表示：通常メッセージ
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
        構成部品ﾏｽﾀ一覧
    </h4>


    <!-- ==================================================
         検索エリア
         --------------------------------------------------
         名前マスタ一覧と同じ見た目。
         構成部品マスタは品番・品名・カラー・構成品番・構成品名で検索。
    ================================================== -->
    <div class="search-area">

        <form action="<%= util.ViewValue.html(request.getContextPath()) %>/ProductComponentList"
              method="post">

            <input type="hidden" name="action" value="searchKeyword">
            <input type="hidden" name="page" value="1">

            <input type="text"
                   id="searchInput"
                   name="searchKeyword"
                   class="form-control search-input"
                   value="<%= util.ViewValue.html(searchKeyword) %>"
                   placeholder="品番・品名・カラー・構成品番・構成品名で検索">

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
         名前マスタ一覧と同じ操作ボタン配置。
         削除系はPOST送信に統一する。
    ================================================== -->
    <form action="<%= util.ViewValue.html(request.getContextPath()) %>/ProductComponentList"
          method="post">

        <!-- 検索条件・ページ番号・表示件数をPOST操作後も維持する -->
        <input type="hidden" name="searchKeyword" value="<%= util.ViewValue.html(searchKeyword) %>">
        <input type="hidden" name="page" value="<%= util.ViewValue.html(currentPage) %>">
        <input type="hidden" name="pageSize" value="<%= util.ViewValue.html(pageSize) %>">

        <!-- ==================================================
             操作ボタンエリア
        ================================================== -->
        <div class="list-button-area">

            <!-- 新規作成 -->
            <% if (isAdmin) { %>
                <button type="button"
                        class="btn btn-info list-action-btn"
                        onclick="location.href='<%= util.ViewValue.html(request.getContextPath()) %>/ProductComponentForm'">
                    <i class="bi bi-plus-circle"></i>
                    新規作成
                </button>
            <% } %>

            <!-- 一覧更新 -->
            <button type="button"
                    class="btn btn-secondary list-action-btn"
                    onclick="location.href='<%= util.ViewValue.html(request.getContextPath()) %>/ProductComponentList?searchKeyword=<%= util.ViewValue.html(encodedSearchKeyword) %>&page=<%= util.ViewValue.html(currentPage) %>&pageSize=<%= util.ViewValue.html(pageSize) %>'">
                <i class="bi bi-arrow-clockwise"></i>
                一覧更新
            </button>

            <!-- 選択項目削除 -->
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
             構成部品マスタ一覧テーブル
             --------------------------------------------------
             品番・品名・カラーごとに1行表示。
             A～Oの構成部品を横並びで表示する。
        ================================================== -->
        <% if (!groupedMap.isEmpty()) { %>

            <div class="list-table-wrap">

                <table class="table table-bordered product-component-list-table">

                    <thead>
                        <tr>
                            <!-- 全選択チェック -->
                            <th class="check-cell">
                                <input type="checkbox"
                                       id="selectAll"
                                       onclick="toggleSelectAll(this)">
                            </th>

                            <th style="width: 130px;">品番</th>
                            <th style="width: 220px;">品名</th>
                            <th style="width: 110px;">ｶﾗｰﾅﾝﾊﾞｰ</th>

                            <th>A</th>
                            <th>B</th>
                            <th>C</th>
                            <th>D</th>
                            <th>E</th>
                            <th>F</th>
                            <th>G</th>
                            <th>H</th>
                            <th>I</th>

                            <th class="operation-cell">操作</th>
                        </tr>
                    </thead>

                    <tbody>

                        <%
                            /* ==================================================
                               グループごとに1行表示
                            ================================================== */
                            for (Map.Entry<List<String>, List<ProductComponentInfo>> entry : groupedMap.entrySet()) {

                                List<ProductComponentInfo> groupList = entry.getValue();

                                if (groupList == null || groupList.isEmpty()) {
                                    continue;
                                }

                                /*
                                   base は代表データ。
                                   更新・削除時のIDとして使用する。
                                */
                                ProductComponentInfo base = groupList.get(0);
                        %>

                            <tr>

                                <!-- ==================================================
                                     チェックボックス
                                     --------------------------------------------------
                                     選択削除時に selectedIds として代表IDを送信する。
                                ================================================== -->
                                <td class="select-cell">
                                    <input type="checkbox"
                                           name="selectedIds"
                                           value="<%= util.ViewValue.html(base.getId()) %>">
                                </td>


                                <!-- ==================================================
                                     基本情報
                                ================================================== -->
                                <%-- DBのNULLは空欄として表示し、既存マスタの文字列はHTMLエスケープする。 --%>
                                <td><c:out value="<%= base.getPartnumber() %>" /></td>
                                <td><c:out value="<%= base.getProductname() %>" /></td>
                                <td><c:out value="<%= base.getColornumber() %>" /></td>


                                <!-- ==================================================
                                     A～O 構成部品表示
                                     --------------------------------------------------
                                     groupList の中から columnlabel が A～O に一致する
                                     データを探して表示する。
                                ================================================== -->
                                <%
                                    for (int i = 0; i < labels.length; i++) {

                                        // 同一区分に複数行ある既存マスタも一覧では全件表示し、先頭の1件だけに隠さない。
                                        List<ProductComponentInfo> targets = new ArrayList<>();

                                        for (ProductComponentInfo component : groupList) {
                                            if (labels[i].equals(component.getColumnlabel())) {
                                                targets.add(component);
                                            }
                                        }
                                %>

                                    <td class="component-cell">

                                        <% if (!targets.isEmpty()) { for (ProductComponentInfo target : targets) { %>

                                            <!-- 構成品番 -->
                                            <div class="component-partnumber">
                                                <%= util.ViewValue.html(target.getComponentpartnumber()) %>
                                            </div>

                                            <!-- 構成品名 -->
                                            <div class="component-productname">
                                                <%= util.ViewValue.html(target.getComponentproductname()) %>
                                            </div>

                                            <!-- 員数 -->
                                            <div class="component-quantity">
                                                員数：<%= util.ViewValue.html(target.getQuantity()) %>
                                            </div>

                                        <% } } else { %>

                                            <div class="text-muted">
                                                -
                                            </div>

                                        <% } %>

                                    </td>

                                <%
                                    }
                                %>


                                <!-- ==================================================
                                     操作ボタン
                                     --------------------------------------------------
                                     更新：
                                       ProductComponentFormへGET遷移する。
                                       IDから同じ品番・品名・カラーのA～Oを取得して編集する。
                                     
                                     削除：
                                       ProductComponentListへPOST送信する。
                                ================================================== -->
                                <td class="operation-cell">

                                    <!-- 更新ボタン -->
                                    <% if (isAdmin) { %>
                                        <a href="<%= util.ViewValue.html(request.getContextPath()) %>/ProductComponentForm?action=update&id=<%= util.ViewValue.html(base.getId()) %>"
                                           class="btn btn-primary btn-sm">
                                            <i class="bi bi-pencil-square"></i>
                                            更新
                                        </a>
                                    <% } %>

                                    <!-- 削除ボタン -->
                                    <% if (isAdmin) { %>
                                        <button type="submit"
                                                name="action"
                                                value="delete"
                                                class="btn btn-danger btn-sm"
                                                onclick="document.getElementById('deleteId').value='<%= util.ViewValue.html(base.getId()) %>'; return confirm('削除してよろしいですか？');">
                                            <i class="bi bi-trash"></i>
                                            削除
                                        </button>
                                    <% } %>
                                    <% if (isAdmin) { %>
                                        <a href="<%= util.ViewValue.html(request.getContextPath()) %>/ProductComponentList?action=download&id=<%= util.ViewValue.html(base.getId()) %>&searchKeyword=<%= util.ViewValue.html(encodedSearchKeyword) %>&page=<%= util.ViewValue.html(currentPage) %>&pageSize=<%= util.ViewValue.html(pageSize) %>"
                                           id="downloadBtn_<%= util.ViewValue.html(base.getId()) %>"
                                           class="btn btn-success btn-sm"
                                           onclick="return confirmDownload('ダウンロードしてよろしいですか？', '<%= util.ViewValue.html(base.getId()) %>');">
                                            <i class="bi bi-filetype-csv"></i>
                                            CSV
                                        </a>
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
                表示する構成部品マスタがありません。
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
                   href="<%= util.ViewValue.html(request.getContextPath()) %>/ProductComponentList?searchKeyword=<%= util.ViewValue.html(encodedSearchKeyword) %>&page=<%= util.ViewValue.html(currentPage - 1) %>&pageSize=<%= util.ViewValue.html(pageSize) %>">◀</a>
            <% } else { %>
                <button type="button" class="btn btn-secondary pagination-btn" disabled>◀</button>
            <% } %>

            <span class="pagination-status">
                表示件数 <%= util.ViewValue.html(pageSize) %>件 / <%= util.ViewValue.html(currentPage) %> / <%= util.ViewValue.html(totalPages) %>ページ（全<%= util.ViewValue.html(totalCount) %>件）
            </span>

            <% if (currentPage < totalPages) { %>
                <a class="btn btn-secondary pagination-btn"
                   href="<%= util.ViewValue.html(request.getContextPath()) %>/ProductComponentList?searchKeyword=<%= util.ViewValue.html(encodedSearchKeyword) %>&page=<%= util.ViewValue.html(currentPage + 1) %>&pageSize=<%= util.ViewValue.html(pageSize) %>">▶</a>
            <% } else { %>
                <button type="button" class="btn btn-secondary pagination-btn" disabled>▶</button>
            <% } %>
        </div>


        <!-- ==================================================
             単体削除用 hidden
             --------------------------------------------------
             行内の削除ボタンを押したときに、
             JavaScriptでここへ削除対象IDをセットする。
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
            <a href="<%= util.ViewValue.html(request.getContextPath()) %>/BaseWorkList">
                戻る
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
   2. 全選択 / 全解除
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
   3. 選択削除チェック
   --------------------------------------------------
   選択項目削除ボタンを押した際、
   1件も選択されていない場合は送信を止める。
================================================== */
function confirmSelectedDelete() {
    const checkedItems = document.querySelectorAll("input[name='selectedIds']:checked");

    if (checkedItems.length === 0) {
        alert("削除する項目を選択してください。");
        return false;
    }

    return confirm("選択した項目を削除してよろしいですか？");
}


/* ==================================================
   4. CSVダウンロード確認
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
   5. 選択項目CSV確認
================================================== */
function confirmAndDisableSelected() {
    const checkedItems = document.querySelectorAll("input[name='selectedIds']:checked");

    if (checkedItems.length === 0) {
        alert("CSV出力する項目を選択してください。");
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
</script>

</body>
</html>

