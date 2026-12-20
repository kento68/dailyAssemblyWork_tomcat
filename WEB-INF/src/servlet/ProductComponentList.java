package servlet;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import javax.servlet.RequestDispatcher;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import dao.ProductComponentDAO;
import model.ProductComponentInfo;

/*
 * 構成部品マスタ一覧用Servlet。
 * 一覧表示、検索、削除、CSV出力を受け付け、DB処理はProductComponentDAOへ集約する。
 */
@WebServlet("/ProductComponentList")
public class ProductComponentList extends HttpServlet {
    private static final long serialVersionUID = 1L;

    private ProductComponentDAO dao = new ProductComponentDAO();
    private static final int DEFAULT_PAGE_SIZE = 25;

    // ------------------------------------------------------------
    // 処理概要：表示件数parameterを25/50/100件のいずれかに正規化する
    // 目的　　：想定外の件数指定による一覧画面の負荷増加を防ぐ
    // ------------------------------------------------------------
    private int normalizePageSize(String pageSizeParam) {
        int pageSize = toPositiveInt(pageSizeParam, DEFAULT_PAGE_SIZE);

        if (pageSize == 50 || pageSize == 100) {
            return pageSize;
        }

        return DEFAULT_PAGE_SIZE;
    }

    // ------------------------------------------------------------
    // 処理概要：文字列parameterを正の整数へ変換する
    // 目的　　：ページ番号に不正値が入っても一覧表示を継続する
    // ------------------------------------------------------------
    private int toPositiveInt(String value, int defaultValue) {
        if (value == null || value.trim().equals("")) {
            return defaultValue;
        }

        try {
            int number = Integer.parseInt(value.trim());
            return number > 0 ? number : defaultValue;
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    // ------------------------------------------------------------
    // 処理概要：検索条件・ページ番号・表示件数を維持した一覧URLを作成する
    // 目的　　：削除やCSV出力後も同じ一覧状態へ戻す
    // ------------------------------------------------------------
    private String buildListUrl(HttpServletRequest request) {
        String searchKeyword = util.FormValueNormalizer.normalize(request.getParameter("searchKeyword"));
        StringBuilder url = new StringBuilder(request.getContextPath()).append("/ProductComponentList");

        url.append("?page=").append(toPositiveInt(request.getParameter("page"), 1));
        url.append("&pageSize=").append(normalizePageSize(request.getParameter("pageSize")));

        if (searchKeyword != null && !searchKeyword.trim().equals("")) {
            url.append("&searchKeyword=")
                    .append(URLEncoder.encode(searchKeyword.trim(), StandardCharsets.UTF_8));
        }

        return url.toString();
    }

    // ------------------------------------------------------------
    // 処理概要：構成部品マスタ一覧に必要なページング属性をrequestへ設定する
    // 目的　　：DB行ではなく、画面表示行である品番・品名・カラー単位で25/50/100件表示にする
    // ------------------------------------------------------------
    private void setPagedListAttributes(HttpServletRequest request) {
        String searchKeyword = util.FormValueNormalizer.normalize(request.getParameter("searchKeyword"));
        if (searchKeyword == null) {
            searchKeyword = "";
        }
        searchKeyword = searchKeyword.trim();

        int pageSize = normalizePageSize(request.getParameter("pageSize"));
        int currentPage = toPositiveInt(request.getParameter("page"), 1);
        int totalCount = searchKeyword.equals("")
                ? dao.countAllGroups()
                : dao.countSearchGroups(searchKeyword);
        int totalPages = totalCount == 0 ? 1 : (int) Math.ceil((double) totalCount / pageSize);

        if (currentPage > totalPages) {
            currentPage = totalPages;
        }

        int offset = (currentPage - 1) * pageSize;
        List<ProductComponentInfo> productcomponentlist = searchKeyword.equals("")
                ? dao.findPage(pageSize, offset)
                : dao.searchPage(searchKeyword, pageSize, offset);

        request.setAttribute("productcomponentlist", productcomponentlist);
        request.setAttribute("searchKeyword", searchKeyword);
        request.setAttribute("pageSize", pageSize);
        request.setAttribute("currentPage", currentPage);
        request.setAttribute("totalPages", totalPages);
        request.setAttribute("totalCount", totalCount);
    }

    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");
        response.setCharacterEncoding("UTF-8");

        String action = request.getParameter("action");
        String id = request.getParameter("id");

        System.out.println("DEBUG : ProductComponentList doGet action = " + action);

        try {
            if ("download".equals(action)) {
                if (id != null && !id.isEmpty()) {
                    dao.downloadOne(Integer.parseInt(id));

                    HttpSession session = request.getSession();
                    session.setAttribute("msg", "1件ダウンロードしました。");
                }

                response.sendRedirect(buildListUrl(request));
                return;
            }

            if ("delete".equals(action)) {
                if (id != null && !id.isEmpty()) {
                    dao.deleteGroupByRepresentativeId(Integer.parseInt(id));
                    request.setAttribute("msg", "1件削除しました。");
                }
            }

            showList(request, response);

        } catch (Exception e) {
            e.printStackTrace();
            setErrorListAttributes(request);
            request.setAttribute("err", "一覧処理中にエラーが発生しました。管理者に連絡してください。");
            forwardList(request, response);
        }
    }

    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");
        response.setCharacterEncoding("UTF-8");

        String action = request.getParameter("action");
        String[] selectedIds = request.getParameterValues("selectedIds");
        String searchKeyword = util.FormValueNormalizer.normalize(request.getParameter("searchKeyword"));

        System.out.println("DEBUG : ProductComponentList doPost action = " + action);

        try {
            if ("productcomponentform".equals(action)) {
                request.setAttribute("baseworkinfo", null);

                RequestDispatcher rd =
                        request.getRequestDispatcher("/WEB-INF/view/productcomponentform.jsp");
                rd.forward(request, response);
                return;
            }

            if ("productcomponentlist".equals(action)) {
                showList(request, response);
                return;
            }

            if ("delete".equals(action)) {
                String id = request.getParameter("id");

                if (id != null && !id.isEmpty()) {
                    dao.deleteGroupByRepresentativeId(Integer.parseInt(id));
                    request.setAttribute("msg", "1件削除しました。");
                }

                showList(request, response);
                return;
            }

            if ("deleteSelected".equals(action)) {
                deleteSelected(selectedIds);

                request.setAttribute("msg", getSelectedCount(selectedIds) + "件削除しました。");
                showList(request, response);
                return;
            }

            if ("downloadSelected".equals(action)) {
                dao.downloadSelected(selectedIds);

                request.setAttribute("msg", getSelectedCount(selectedIds) + "件ダウンロードしました。");
                showList(request, response);
                return;
            }

            if (searchKeyword != null && !searchKeyword.isEmpty()) {
                System.out.println("RUN : ProductComponent searchPage実行");
            } else {
                System.out.println("RUN : ProductComponent findPage実行");
            }

            showList(request, response);

        } catch (Exception e) {
            e.printStackTrace();
            setErrorListAttributes(request);
            request.setAttribute("err", "処理中にエラーが発生しました。管理者に連絡してください。");
            forwardList(request, response);
        }
    }

    // ------------------------------------------------------------
    // 処理概要：一覧JSPへページング済みデータをforwardする
    // 目的　　：GET/POST/検索/削除/CSV後の一覧表示処理を統一する
    // ------------------------------------------------------------
    private void showList(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        setPagedListAttributes(request);
        forwardList(request, response);
    }

    // 一覧JSPへのforward先を1か所にまとめ、URL変更時の修正漏れを防ぐ
    private void forwardList(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        RequestDispatcher rd =
                request.getRequestDispatcher("/WEB-INF/view/productcomponentlist.jsp");
        rd.forward(request, response);
    }

    // 例外時でもJSP側のページング表示がnullにならないように初期値を設定する
    private void setErrorListAttributes(HttpServletRequest request) {
        request.setAttribute("productcomponentlist", new ArrayList<ProductComponentInfo>());
        request.setAttribute("searchKeyword", "");
        request.setAttribute("pageSize", DEFAULT_PAGE_SIZE);
        request.setAttribute("currentPage", 1);
        request.setAttribute("totalPages", 1);
        request.setAttribute("totalCount", 0);
    }

    // 選択削除の共通処理。無効なIDはログ出力し、他の選択項目の処理は継続する。
    private void deleteSelected(String[] selectedIds) {
        if (selectedIds == null) {
            return;
        }

        for (String idStr : selectedIds) {
            try {
                int id = Integer.parseInt(idStr);
                System.out.println("RUN : productcomponentinfo deleteGroup id = " + id);
                dao.deleteGroupByRepresentativeId(id);
            } catch (NumberFormatException e) {
                System.err.println("ERROR : ID変換エラー = " + idStr);
            }
        }
    }

    // メッセージ表示用に、未選択時も0件として扱う
    private int getSelectedCount(String[] selectedIds) {
        return selectedIds == null ? 0 : selectedIds.length;
    }
}
