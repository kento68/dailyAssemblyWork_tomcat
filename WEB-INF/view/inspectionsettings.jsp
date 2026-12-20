<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="model.User" %>
<%
    // JSPへ直接forwardされた場合も管理者権限を確認する。
    Object settingsUser = session.getAttribute("loginUser");
    if (!(settingsUser instanceof User) || !"管理者".equals(((User) settingsUser).getAuthority())) {
        response.sendError(403);
        return;
    }
    boolean required = !Boolean.FALSE.equals(request.getAttribute("inspectionRequired"));
%>
<!DOCTYPE html>
<html lang="ja">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>初物・終物確認の入力設定</title>
  <link rel="stylesheet" href="<%= util.ViewValue.html(request.getContextPath()) %>/css/inspection-settings.css">
</head>
<body>
<main class="settings-panel">
  <h1>初物・終物確認の入力設定</h1>
  <p>⑦の製品外観・組立仕様・梱包仕様の「確認・作業者・確認者」に適用します。</p>
  <p>設定は全作業者に共通です。管理者が設定していない場合は「必須」です。</p>
  <%-- 保存結果とエラーはServletが設定した文字列だけをエスケープして表示する。 --%>
  <% if (request.getAttribute("settingsError") != null) { %>
    <p class="settings-error" role="alert"><%= util.ViewValue.html(request.getAttribute("settingsError")) %></p>
  <% } %>
  <% if (request.getAttribute("settingsMessage") != null) { %>
    <p class="settings-message" role="status"><%= util.ViewValue.html(request.getAttribute("settingsMessage")) %></p>
  <% } %>
  <%-- 設定はPOSTで送信し、セッションのトークンと管理者権限をサーバーでも再確認する。 --%>
  <form method="post" action="<%= util.ViewValue.html(request.getContextPath()) %>/InspectionSettingsForm" id="inspection-settings-form">
    <input type="hidden" name="settingsToken" value="<%= util.ViewValue.html(request.getAttribute("settingsToken")) %>">
    <label for="inspectionRequirement">初物・終物確認</label>
    <select name="inspectionRequirement" id="inspectionRequirement" required>
      <option value="required" <%= required ? "selected" : "" %>>必須</option>
      <option value="optional" <%= required ? "" : "selected" %>>任意</option>
    </select>
    <p>「任意」では未選択のまま登録できます。選択済みの内容はそのまま保存します。</p>
    <div class="settings-actions">
      <button type="submit">設定を保存</button>
      <a href="<%= util.ViewValue.html(request.getContextPath()) %>/BaseWorkList">日報一覧へ戻る</a>
    </div>
  </form>
</main>
<script>
// 選択値も保存前に正規化し、候補外・空欄の場合は画面で送信を止める。サーバーでも同じ検証を行う。
document.getElementById("inspection-settings-form").addEventListener("submit", function(event) {
    var input = document.getElementById("inspectionRequirement");
    var value = input.value.replace(/[！-～]/g, function(ch) {
        return String.fromCharCode(ch.charCodeAt(0) - 0xFEE0);
    }).replace(/　/g, " ").trim();
    if (value !== "required" && value !== "optional") {
        event.preventDefault();
        alert("必須／任意を選択してください。");
        return;
    }
    input.value = value;
});
</script>
</body>
</html>
