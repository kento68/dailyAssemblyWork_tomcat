<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8" import="model.*,java.util.*"%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>

<%@ page import="java.util.List" %>
<%@ page import="java.util.ArrayList" %>
<%@ page import="model.WorkPreparationInfo" %>

<%-- 
    構成部品マスタ入力画面。
    品番・品名・カラーごとにA～O列の構成部品と員数を登録/更新する。
--%>
<%
    // ==================================================
    // 構成部品ﾏｽﾀ：A～O 表示用
    // ==================================================
    List<ProductComponentInfo> productcomponentlist =
            (List<ProductComponentInfo>) request.getAttribute("productcomponentlist");

    if (productcomponentlist == null) {
        productcomponentlist = new ArrayList<ProductComponentInfo>();
    }

    String[] preparationLabels = {"A","B","C","D","E","F","G","H","I","J","K","L","M","N","O"};

    String[] componentpartnumberValue = {"","","","","","","","","","","","","","",""};
    String[] componentproductnameValue = {"","","","","","","","","","","","","","",""};
    String[] quantityValue = {"","","","","","","","","","","","","","",""};

    if (productcomponentlist != null) {
        for (ProductComponentInfo p : productcomponentlist) {
            for (int i = 0; i < preparationLabels.length; i++) {
                if (preparationLabels[i].equals(p.getColumnlabel())) {

                    componentpartnumberValue[i] =
                            p.getComponentpartnumber() == null ? "" : p.getComponentpartnumber();

                    componentproductnameValue[i] =
                            p.getComponentproductname() == null ? "" : p.getComponentproductname();

                    quantityValue[i] =
                            String.valueOf(p.getQuantity());
                }
            }
        }
    }

    // 入力エラー時は送信時のラベルでA～Oへ戻す。配列位置だけで復元すると飛び飛びの区分がずれる。
    if (request.getAttribute("err") != null && "POST".equals(request.getMethod())) {
        String[] postedLabels = request.getParameterValues("preparationcolumnlabel");
        String[][] postedValues = {request.getParameterValues("componentpartnumber"), request.getParameterValues("componentproductname"), request.getParameterValues("quantity")};
        String[][] displayValues = {componentpartnumberValue, componentproductnameValue, quantityValue};
        if (postedLabels != null) for (int row = 0; row < postedLabels.length; row++) {
            int index = Arrays.asList(preparationLabels).indexOf(postedLabels[row]);
            if (index < 0) continue;
            for (int field = 0; field < postedValues.length; field++) {
                if (postedValues[field] != null && row < postedValues[field].length) displayValues[field][index] = postedValues[field][row];
            }
        }
    }

    // ==================================================
    // 編集対象取得
    // ==================================================
    ProductComponentInfo productcomponentinfo =
            (ProductComponentInfo) request.getAttribute("productcomponentinfo");

    String id = "";

    if (productcomponentinfo != null && productcomponentinfo.getId() > 0) {
        id = String.valueOf(productcomponentinfo.getId());
    }

    // NULLを含む既存マスタの編集時に、入力欄へ文字列「null」を渡さない。
    String partnumber =
            productcomponentinfo == null || productcomponentinfo.getPartnumber() == null
                    ? "" : productcomponentinfo.getPartnumber();

    String productname =
            productcomponentinfo == null || productcomponentinfo.getProductname() == null
                    ? "" : productcomponentinfo.getProductname();

    String colornumber =
            productcomponentinfo == null || productcomponentinfo.getColornumber() == null
                    ? "" : productcomponentinfo.getColornumber();

    // ==================================================
    // メッセージ取得
    // ==================================================
    String err = (String) request.getAttribute("err");
    if (err == null) err = (String) session.getAttribute("err");

    String msg = (String) request.getAttribute("msg");

    if (msg == null) {
        msg = (String) session.getAttribute("msg");
    }

    session.removeAttribute("err");
    session.removeAttribute("msg");

    // ==================================================
    // ログインユーザー取得
    // ==================================================
    User loginUser = (User) session.getAttribute("loginUser");

    String searchKeyword = request.getParameter("searchKeyword");

    if (searchKeyword == null) {
        searchKeyword = "";
    }
%>

<!DOCTYPE html>
<html lang="ja">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1, shrink-to-fit=no">

<link href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.3/font/bootstrap-icons.css" rel="stylesheet">
<link rel="stylesheet" href="https://maxcdn.bootstrapcdn.com/bootstrap/4.0.0-beta/css/bootstrap.min.css"
      integrity="sha384-/Y6pD6FV/Vv2HJnA6t+vslU6fwYXjCFtcEpHbNJ0lyAFsXTsjBbfaDjzALeQsN6M"
      crossorigin="anonymous">
<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath}/css/app-common.css?v=20260708_required_finishing">
<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath}/css/product-component-form.css?v=20261112_components15">

<title>DailyAssemblyWork</title>
</head>

<body>

<% if (err != null) { %>
<div class="alert alert-danger d-flex align-items-start" role="alert">
  <i class="bi bi-info-circle-fill custom-alert-icon"></i>　　
  <div class="custom-alert-text">
    <%= util.ViewValue.html(err) %>
  </div>
</div>
<% } %>

<% if (msg != null) { %>
<div class="alert alert-success d-flex align-items-start" role="alert">
  <i class="bi bi-info-circle-fill custom-alert-icon"></i>　　
  <div class="custom-alert-text">
    <%= util.ViewValue.html(msg) %>
  </div>
</div>
<% } %>

<div class="container-fluid list-page-container">

<form id="Form" action="<%= util.ViewValue.html(request.getContextPath()) %>/ProductComponentForm" method="post">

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
	</ul>
</header>

<!-- ==================================================
     画面タイトル
================================================== -->
<h4 class="list-page-title">
    構成部品ﾏｽﾀ 新規入力ﾌｫｰﾑ
</h4>

<!-- ==================================================
     ① 基本情報
================================================== -->
<fieldset class="form-frame">
  <legend>① 基本情報</legend>

  <div class="frame-note">
    品番・品名・ｶﾗｰﾅﾝﾊﾞｰの基本情報を入力します。
  </div>

  <div class="form-row">
    <div class="form-group col-sm-6">
      <label for="partnumber" class="required-label" id="partnumber_label"><b>品番:</b></label>
      <input type="text" class="form-control" id="partnumber" name="partnumber" value="<%= util.ViewValue.html(partnumber) %>" placeholder="品番を入力してください" maxlength="50" required>
    </div>
    
    <div class="form-group col-sm-6">
      <label for="productname" id="productname_label"><b>品名:</b></label>
      <input type="text" class="form-control" id="productname" name="productname" value="<%= util.ViewValue.html(productname) %>" placeholder="品名を入力してください" maxlength="100">
    </div>
    
    <div class="form-group col-sm-6">
      <label for="colornumber" id="colornumber_label"><b>ｶﾗｰﾅﾝﾊﾞｰ:</b></label>
      <input type="text" class="form-control" id="colornumber" name="colornumber" value="<%= util.ViewValue.html(colornumber) %>" placeholder="ｶﾗｰﾅﾝﾊﾞｰを入力してください" maxlength="50">
    </div>

  </div>
</fieldset>

<!-- ==================================================
     ② 構成部品情報
================================================== -->
<fieldset class="form-frame">
  <legend>② 構成部品情報</legend>

  <div class="frame-note">
    A～Oごとの構成部品・員数を入力します。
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
      </colgroup>

      <!-- ==================================================
           見出し行：項目／区分・A～O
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
      </tr>

      <!-- ==================================================
           1行目：部品名
      ================================================== -->
      <tr class="auto-input-row">
        <th class="side-title" rowspan="3">
            作業前準備
        </th>

        <th class="row-title auto-input-title" colspan="2">
            部品名<br>
        </th>

        <%
            for (int i = 0; i < preparationLabels.length; i++) {
        %>
              <td class="auto-input-cell component-cell">
                <input type="hidden" name="preparationcolumnlabel"
                       value="<%= util.ViewValue.html(preparationLabels[i]) %>">

                <input type="text" class="form-control table-input auto-input-field compact-input"
                       name="componentpartnumber" value="<%= util.ViewValue.html(componentpartnumberValue[i]) %>" maxlength="50" placeholder="構成品番" onchange="updateComponentRequired();">

                <input type="text" class="form-control table-input auto-input-field compact-input"
                       name="componentproductname" value="<%= util.ViewValue.html(componentproductnameValue[i]) %>" maxlength="100" placeholder="構成品名" onchange="updateComponentRequired();">
              </td>
        <%
            }
        %>
      </tr>

      <!-- ==================================================
           2行目：員数
      ================================================== -->
      <tr class="auto-input-row">
        <th class="row-title auto-input-title" colspan="2">
            員数<br>
        </th>

        <%
            for (int i = 0; i < preparationLabels.length; i++) {
        %>
              <td class="auto-input-cell">
                <input type="text" class="form-control table-input auto-input-field"
                       name="quantity" value="<%= util.ViewValue.html(quantityValue[i]) %>" inputmode="numeric" maxlength="10" pattern="[0-9]+" placeholder="員数" onchange="updateComponentRequired();">
              </td>
        <%
            }
        %>
      </tr>

    </table>
  </div>
</fieldset>

<!-- ==================================================
     ボタン
================================================== -->
<div class="button-area">

  <button type="submit" class="btn btn-primary custom-btn" id="registration" onclick="submitForm(event)">
    <%= id == null || id.equals("") ? "登録" : "更新" %>
  </button>

</div>

<% if (id != null && !id.equals("")) { %>
  <input type="hidden" name="id" value="<%= util.ViewValue.html(id) %>">
<% } %>

<footer class="mt-5">
    <ul class="d-flex justify-content-between align-items-center">
        <li>
            <a href="<%= util.ViewValue.html(request.getContextPath()) %>/ProductComponentList">
                戻る
            </a>
        </li>
    </ul>
</footer>

</form>
</div>

<script src="${pageContext.request.contextPath}/js/form-input.js?v=20261112_components15"></script>
<script>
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
   入力ルール：全角英数字・全角スペースを半角へ変換
================================================== */

/**
 * 全角英数字・一部記号・全角スペースを半角へ変換
 */
function toFullWidth(value) {
    return normalizeFormValue(value);
}

function normalizeFormValue(value) {
    // 入力値共通：全角英数字・全角スペース・危険文字を登録前に整える。
    // 構成部品マスタでは品番・品名・カラー・構成品番の表記ゆれ防止に使う。
    if (!value) {
        return "";
    }

    return value
            // 全角英数字・全角記号は半角へ寄せる。
            .replace(/[！-～]/g, function(s) {
                return String.fromCharCode(s.charCodeAt(0) - 0xFEE0);
            })
            // 品名などの途中空白は半角スペースだけを残す。
            .replace(/　/g, " ")
        .replace(/ +/g, " ")
            .trim();
}


/**
 * 数字を半角数字へ変換
 * ※ DB登録用
 */
function toHalfWidthNumber(value) {
    // 員数などの数値項目用。半角化だけ行い、小数や負数を別の数に変換せず入力チェックで止める。
    return normalizeFormValue(value);
}


/**
 * 旧チェック互換用
 */
function hasHalfWidthAlphaNumber(value) {
    return false;
}


/**
 * 員数の表記を半角へ統一し、数字以外は後続チェックで検出
 */
function keepFullWidthNumberOnly(value) {
    return toHalfWidthNumber(value);
}


/* ==================================================
   対象項目へ入力ルール適用
================================================== */
function applyFullWidthRule() {
    // 入力中に正規化を行い、画面上でも登録値に近い表記へ揃える。
    // 区分A～Oの必須制御も同時に更新し、入力漏れをその場で防ぐ。

    const textTargetNames = [
        "partnumber",
        "productname",
        "colornumber",
        "componentpartnumber",
        "componentproductname"
    ];

    textTargetNames.forEach(function(name) {
        const elements = document.getElementsByName(name);

        for (let i = 0; i < elements.length; i++) {
            elements[i].addEventListener("input", function() {
                this.value = toFullWidth(this.value);
                updateComponentRequired();
            });
        }
    });


    /* 員数：半角数字のみ */
    const quantityElements = document.getElementsByName("quantity");

    for (let i = 0; i < quantityElements.length; i++) {
        quantityElements[i].addEventListener("input", function() {
            this.value = toFullWidth(this.value);
            this.value = keepFullWidthNumberOnly(this.value);
            updateComponentRequired();
        });
    }
}


function validateFullWidthInput() {
    return true;
}

function normalizeFormInputs(form) {
    // 登録直前にフォーム全体を正規化し、サーバーへ送る値を最終整形する。
    const elements = form.querySelectorAll("input[type='text'], input[type='number'], textarea");

    elements.forEach(function(element) {
        element.value = normalizeFormValue(element.value);
    });
}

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
    if (!control || !control.required) {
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

function updateComponentRequired() {
    // 区分A～Oのいずれかに入力があった場合、同じ区分内の構成品番・構成品名・員数を必須にする。
    // 目的：途中まで入力された構成部品情報がDBへ登録されることを防ぐ。
    const partnumberElements = document.getElementsByName("componentpartnumber");
    const productnameElements = document.getElementsByName("componentproductname");
    const quantityElements = document.getElementsByName("quantity");

    for (let i = 0; i < partnumberElements.length; i++) {
        const componentPartnumber = partnumberElements[i];
        const componentProductname = productnameElements[i];
        const quantity = quantityElements[i];

        if (!componentPartnumber || !componentProductname || !quantity) {
            continue;
        }

        const hasAnyValue =
                componentPartnumber.value.trim() !== ""
                || componentProductname.value.trim() !== ""
                || quantity.value.trim() !== "";

        componentPartnumber.required = hasAnyValue;
        componentProductname.required = hasAnyValue;
        quantity.required = hasAnyValue;
        // 0・小数・負数・int上限超過を保存前に止める。未使用列の空欄は任意のままにする。
        const value = normalizeFormValue(quantity.value);
        quantity.setCustomValidity(value !== "" && (!/^[0-9]+$/.test(value) || Number(value) < 1 || Number(value) > 2147483647)
                ? "員数は1～2147483647の整数で入力してください。" : "");
    }
}

document.addEventListener("DOMContentLoaded", function() {
    const form = document.getElementById("Form");
    if (!form) {
        return;
    }

    const elements = form.querySelectorAll("input[type='text'], input[type='number'], textarea");
    elements.forEach(function(element) {
        // 入力欄を離れた時点で表記ゆれを画面上でも整える。
        element.addEventListener("focus", hideRequiredMessage);
        element.addEventListener("blur", function() {
            this.value = normalizeFormValue(this.value);
        });
    });

    updateComponentRequired();
});


/* ==================================================
   登録ボタン処理
   ※ 画面入力は送信前に半角・前後スペース除去へ整える
================================================== */
function submitForm(event) {
    // 登録・更新ボタン処理。
    // 数値変換、フォーム正規化、区分ごとの必須制御を行ってから送信する。

    event.preventDefault();

    if (!validateFullWidthInput()) {
        return false;
    }

    const quantityElements = document.getElementsByName("quantity");

    for (let i = 0; i < quantityElements.length; i++) {
        quantityElements[i].value = toHalfWidthNumber(quantityElements[i].value);
    }

    const form = document.getElementById("Form");
    // 登録直前にフォーム全体を正規化し、DBへ入る値を揃える。
    normalizeFormInputs(form);
    updateComponentRequired();

    if (!form.checkValidity()) {
        showRequiredMessage(form);
        return false;
    }

    if (!validateSafeInputs(form)) return false;

    form.submit();
}


document.addEventListener('DOMContentLoaded', function () {

    /* ==================================================
       共通関数
    ================================================== */
    function setArrayValue(name, index, value) {
        var elements = document.getElementsByName(name);

        if (elements[index]) {
            elements[index].value = value ? value : '';
        }
    }

    /* ==================================================
       作業前準備：A～O 初期値設定
    ================================================== */
    <% for (int i = 0; i < preparationLabels.length; i++) { %>

        setArrayValue('componentpartnumber', <%= i %>, <%= util.ViewValue.json(componentpartnumberValue[i]) %>);
        setArrayValue('componentproductname', <%= i %>, <%= util.ViewValue.json(componentproductnameValue[i]) %>);
        setArrayValue('quantity', <%= i %>, toFullWidth(<%= util.ViewValue.json(quantityValue[i]) %>));

    <% } %>

    /* ==================================================
       入力ルール適用
    ================================================== */
    applyFullWidthRule();

});
</script>

</body>
</html>
