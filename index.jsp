<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" import="dao.UserDAO,model.UserInfo,java.util.*"%>
<%!
    /**
     * ログイン画面に入力値を再表示するためのHTMLエスケープ処理。
     * JSPへ直接文字列を出力するため、画面崩れやHTML解釈を防止する。
     */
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
%>
<%
    // Login Servletから戻されたエラー表示、選択済みユーザー、プルダウン候補を受け取る
    String err = (String) request.getAttribute("err");
    String name = (String) request.getAttribute("name");
    List<UserInfo> loginUserList = (List<UserInfo>) request.getAttribute("loginUserList");
    if (loginUserList == null) {
        // index.jspを直接表示した場合でも、user_masterの有効ユーザーを選択できるようにする
        loginUserList = new UserDAO().findLoginCandidates();
    }
%>
<!DOCTYPE html>
<html lang="ja">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>Login</title>
  <%-- Bootstrap Icons：ログイン入力欄のアイコン表示に使用する。 --%>
  <link href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.3/font/bootstrap-icons.css" rel="stylesheet">
  <%-- select追加後のCSSがブラウザキャッシュで古いまま残らないよう、ログイン画面だけ版数を付けて読み込む --%>
  <link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath}/css/login.css?v=20260708_common_user_login">
</head>
<body>
    <%-- ログイン入力フォーム。送信先はTomcat9上のLogin Servlet。 --%>
    <div id="login">
      <% if (err != null) { %>
        <%-- Login Servletで設定した認証エラー、必須チェックエラーを表示する --%>
        <div class="login-error"><%= escapeHtml(err) %></div>
      <% } %>

      <form action="${pageContext.request.contextPath}/Login" method="post" name="form-login" id="loginForm">
        <div class="login-field">
          <i class="bi bi-person-fill login-icon" aria-hidden="true"></i>
          <%-- ログイン対象ユーザーは手入力ではなく、user_master.usersの有効ユーザーから選択する --%>
          <select id="user" name="name" required>
            <option value="">ユーザー名を選択</option>
            <option value="共通ユーザー" <%= "共通ユーザー".equals(name) || "共有ユーザー".equals(name) ? "selected" : "" %>>共通ユーザー</option>
            <% for (UserInfo userinfo : loginUserList) {
                   String userid = userinfo.getUserid() == null ? "" : userinfo.getUserid();
                   String userName = userinfo.getName() == null ? "" : userinfo.getName();
                   if (userid.trim().equals("") || userName.trim().equals("")) {
                       continue;
                   }
            %>
              <option value="<%= escapeHtml(userid) %>"
                      <%= userid.equals(name) || userName.equals(name) ? "selected" : "" %>>
                <%= escapeHtml(userid) %> <%= escapeHtml(userName) %>
              </option>
            <% } %>
          </select>
        </div>

        <div class="login-field">
          <i class="bi bi-lock-fill login-icon" aria-hidden="true"></i>
          <input type="password" id="pass" placeholder="Password" name="pass">
        </div>

        <input type="submit" value="Login">
      </form>
    </div>

    <jsp:include page="/footer.jsp"/>

    <script>
      // ------------------------------------------------------------
      // 処理概要：ログインform入力値を送信前に正規化・チェックする
      // 目的　　：表記ゆれ、認証エラー、画面表示不具合を防止する
      // 処理内容：前後スペース除去、半角変換、不正文字チェックを行う
      // ------------------------------------------------------------
      (function () {
        const loginForm = document.getElementById('loginForm');
        const userInput = document.getElementById('user');
        const passInput = document.getElementById('pass');
        const invalidPattern = /[<>"'`\\;&|\x00-\x1F\x7F]/;

        // 全角英数字・全角記号・全角スペースを半角へ変換し、ログイン入力の表記ゆれを防止する
        function normalizeLoginValue(value) {
          return (value || '')
            .replace(/\u3000/g, ' ')
            .replace(/[！-～]/g, function (ch) {
              return String.fromCharCode(ch.charCodeAt(0) - 0xFEE0);
            })
            .trim()
            .replace(/[ \t\r\n]+/g, ' ');
        }

        // 登録・認証前に画面表示やSQLで問題になりやすい文字を入力値から除外する
        function hasInvalidChar(value) {
          return invalidPattern.test(value);
        }

        // 共通/共有ユーザー選択時は作業者権限の共通アカウントとして扱うため、PINなしを許可する
        function isCommonUser(value) {
          return value === '共通ユーザー' || value === '共通ﾕｰｻﾞｰ'
              || value === '共有ユーザー' || value === '共有ﾕｰｻﾞｰ';
        }

        // Loginボタン押下時に入力値を最終確認し、問題がある場合は送信を止める
        loginForm.addEventListener('submit', function (event) {
          userInput.value = normalizeLoginValue(userInput.value);
          passInput.value = normalizeLoginValue(passInput.value);

          if (!userInput.value) {
            event.preventDefault();
            alert('ユーザーを選択してください。');
            return;
          }

          if (!isCommonUser(userInput.value) && !passInput.value) {
            event.preventDefault();
            alert('PINを入力してください。');
            return;
          }

          if (hasInvalidChar(userInput.value) || hasInvalidChar(passInput.value)) {
            event.preventDefault();
            alert('使用できない文字が含まれています。');
          }
        });

        // 共通ユーザー選択時はPIN入力が不要であることを画面側でも明確にする
        userInput.addEventListener('change', function () {
          if (isCommonUser(userInput.value)) {
            passInput.value = '';
            passInput.placeholder = '共通ユーザーはPIN不要';
          } else {
            passInput.placeholder = 'Password';
          }
        });
        userInput.dispatchEvent(new Event('change'));
      })();
    </script>
</body>
</html>
