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
import model.UserInfo;
import model.WorkCompletionInfo;
import model.WorkPreparationInfo;

/*
 * 組付け日報一覧用Servlet。
 * 一覧表示、検索、ページング、削除、CSV出力の受付を行い、
 * DB操作やCSV作成などの詳細処理はDAOへ委譲する。
 *
 * Tomcat9環境のため、Servlet APIはjavax.servlet.*を使用する。
 */
@WebServlet("/BaseWorkList")
public class BaseWorkList extends HttpServlet {
    private static final long serialVersionUID = 1L;

    // 一覧取得、件数取得、CSV出力など、組付け日報の親テーブル操作を担当するDAO。
    private BaseWorkDAO dao = new BaseWorkDAO();

    // 初期表示件数。dailyMoldingWorkと同じく、初回表示は25件に統一する。
    private static final int DEFAULT_PAGE_SIZE = 25;

    // ------------------------------------------------------------
    // 処理概要：表示件数parameterを許可値へ補正する
    // 目的　　：想定外の表示件数指定による画面負荷やレイアウト崩れを防止する
    // 注意点　：許可する表示件数は25件、50件、100件のみ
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
    // 目的　　：ページ番号や表示件数に不正値が入っても一覧表示を継続する
    // 注意点　：未指定、数値以外、0以下は既定値へ戻す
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
    // 処理概要：一覧画面へ戻るためのURLを作成する
    // 目的　　：削除やCSV出力後も検索条件、ページ番号、表示件数を維持する
    // 注意点　：検索条件はURL用にUTF-8でエンコードする
    // ------------------------------------------------------------
    private String buildListUrl(HttpServletRequest request) {
        String searchKeyword = util.FormValueNormalizer.normalize(request.getParameter("searchKeyword"));
        StringBuilder url = new StringBuilder(request.getContextPath()).append("/BaseWorkList");

        url.append("?page=").append(toPositiveInt(request.getParameter("page"), 1));
        url.append("&pageSize=").append(normalizePageSize(request.getParameter("pageSize")));

        if (searchKeyword != null && !searchKeyword.trim().equals("")) {
            url.append("&searchKeyword=")
                    .append(URLEncoder.encode(searchKeyword.trim(), StandardCharsets.UTF_8));
        }

        return url.toString();
    }

    // ------------------------------------------------------------
    // 処理概要：一覧表示に必要なデータとページング情報をrequestへ設定する
    // 目的　　：初期表示、検索、ページ移動、削除/CSV後の再表示を同じ処理に統一する
    // 注意点　：DAO側ではLIMIT/OFFSETを使用し、必要な件数だけ取得する
    // ------------------------------------------------------------
    private void setPagedListAttributes(HttpServletRequest request) {
        String searchKeyword = util.FormValueNormalizer.normalize(request.getParameter("searchKeyword"));
        if (searchKeyword == null) {
            searchKeyword = "";
        }
        searchKeyword = searchKeyword.trim();

        int pageSize = normalizePageSize(request.getParameter("pageSize"));
        int currentPage = toPositiveInt(request.getParameter("page"), 1);
        int totalCount = searchKeyword.equals("") ? dao.countAll() : dao.countSearch(searchKeyword);
        int totalPages = totalCount == 0 ? 1 : (int) Math.ceil((double) totalCount / pageSize);

        // 削除後などで現在ページが総ページ数を超えた場合は、最終ページへ補正する。
        if (currentPage > totalPages) {
            currentPage = totalPages;
        }

        int offset = (currentPage - 1) * pageSize;
        List<BaseWorkInfo> baseworkinfolist = searchKeyword.equals("")
                ? dao.findPage(pageSize, offset)
                : dao.searchPage(searchKeyword, pageSize, offset);

        request.setAttribute("baseworkinfolist", baseworkinfolist);
        request.setAttribute("searchKeyword", searchKeyword);
        request.setAttribute("pageSize", pageSize);
        request.setAttribute("currentPage", currentPage);
        request.setAttribute("totalPages", totalPages);
        request.setAttribute("totalCount", totalCount);
    }

    /*
     * GET処理。
     * 通常表示と単票CSV出力を扱う。
     */
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String action = request.getParameter("action");

        System.out.println("DEBUG  : doGet action = " + action);

        try {
            if ("download".equals(action) || "download2".equals(action)) {
                // CSV作成の詳細処理はDAOへ集約し、Servletは対象IDの受け渡しだけを行う。
                System.out.println("RUN    : downloadOne実行");
                dao.downloadOne(Integer.parseInt(request.getParameter("id")));

                HttpSession session = request.getSession();
                session.setAttribute("msg", "CSVを出力しました。");

                response.sendRedirect(buildListUrl(request));
                return;
            }

            // 通常表示ではページング済みの一覧データをJSPへ渡す。
            setPagedListAttributes(request);

        } catch (Exception e) {
            e.printStackTrace();

            // 例外時もJSPが参照する属性を設定し、画面表示時のNullPointerExceptionを防止する。
            request.setAttribute("err", "一覧処理中にエラーが発生しました。管理者に連絡してください。");
            request.setAttribute("baseworkinfolist", new ArrayList<BaseWorkInfo>());
            request.setAttribute("searchKeyword", "");
            request.setAttribute("pageSize", DEFAULT_PAGE_SIZE);
            request.setAttribute("currentPage", 1);
            request.setAttribute("totalPages", 1);
            request.setAttribute("totalCount", 0);
        }

        RequestDispatcher rd = request.getRequestDispatcher("/WEB-INF/view/baseworklist.jsp");
        rd.forward(request, response);
    }

    /*
     * POST処理。
     * 一覧画面上の新規作成、削除、選択CSV、選択削除、検索を扱う。
     */
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        BaseWorkDAO baseWorkDao = new BaseWorkDAO();
        WorkPreparationDAO workPreparationDao = new WorkPreparationDAO();
        AssemblyDefectDAO assemblyDefectDao = new AssemblyDefectDAO();
        WorkCompletionDAO workCompletionDao = new WorkCompletionDAO();
        FinalInspectionDAO finalInspectionDao = new FinalInspectionDAO();
        ProductComponentDAO productComponentDAO = new ProductComponentDAO();
        UserDAO userDAO = new UserDAO();

        String jspPath = "/WEB-INF/view/baseworklist.jsp";
        String action = request.getParameter("action");
        String[] selectedIds = request.getParameterValues("selectedIds");
        String searchKeyword = util.FormValueNormalizer.normalize(request.getParameter("searchKeyword"));

        System.out.println("DEBUG  : doPost action = " + action);

        try {
            if ("baseworkform".equals(action)) {
                // 新規作成時は空の親/明細情報を設定し、入力フォーム側で初期値を表示する。
                request.setAttribute("baseworkinfo", null);
                request.setAttribute("workpreparationinfolist", new ArrayList<WorkPreparationInfo>());
                request.setAttribute("assemblydefectinfolist", new ArrayList<AssemblyDefectInfo>());
                request.setAttribute("workcompletioninfolist", new ArrayList<WorkCompletionInfo>());
                request.setAttribute("finalinspectioninfolist", new ArrayList<FinalInspectionInfo>());

                // 品番選択リストと作業者選択リストは、新規作成時にも必ず表示できるように設定する。
                List<ProductComponentInfo> partnumberList = productComponentDAO.selectPartNumber();
                List<UserInfo> userinfolist = userDAO.findAll();
                request.setAttribute("partnumberList", partnumberList);
                request.setAttribute("userinfolist", userinfolist);

                RequestDispatcher rd = request.getRequestDispatcher("/WEB-INF/view/baseworkform.jsp");
                rd.forward(request, response);
                return;

            } else if ("productcomponentlist".equals(action)) {
                // 構成部品マスタ一覧へ遷移するため、構成部品情報を取得してJSPへ渡す。
                List<ProductComponentInfo> productcomponentlist = productComponentDAO.findAll();
                request.setAttribute("productcomponentlist", productcomponentlist);

                RequestDispatcher rd = request.getRequestDispatcher("/WEB-INF/view/productcomponentlist.jsp");
                rd.forward(request, response);
                return;

            } else if ("delete".equals(action)) {
                // 行単位の削除。対象IDが指定されている場合のみ削除処理を実行する。
                String id = request.getParameter("id");

                if (id != null && !id.isEmpty()) {
                    deleteWorkGroup(util.FormInputValidator.integer(id, "ID"));

                    HttpSession session = request.getSession();
                    session.setAttribute("msg", "1件削除しました。");
                }

                response.sendRedirect(buildListUrl(request));
                return;
            }

            if (selectedIds != null && selectedIds.length > 0) {
                if ("downloadSelected".equals(action)) {
                    // チェックボックスで選択された日報は、DAO側で1件ずつCSVとして出力する。
                    System.out.println("RUN    : downloadSelected実行");
                    baseWorkDao.downloadSelected(selectedIds);

                    request.setAttribute("msg", selectedIds.length + "件CSVを出力しました。");

                    setPagedListAttributes(request);
                    RequestDispatcher rd = request.getRequestDispatcher(jspPath);
                    rd.forward(request, response);
                    return;
                }

                if ("deleteSelected".equals(action)) {
                    // 複数削除では参照順序を守るため、子テーブルを先に削除してから親テーブルを削除する。
                    for (String idStr : selectedIds) {
                        try {
                            int baseId = Integer.parseInt(idStr);
                            System.out.println("RUN    : 削除対象 baseId = " + baseId);

                            deleteWorkGroup(baseId);

                        } catch (NumberFormatException e) {
                            System.err.println("ERROR  : ID変換エラー = " + idStr);
                        } catch (Exception e) {
                            throw new IllegalStateException("日報の削除に失敗しました。", e);
                        }
                    }

                    request.setAttribute("msg", selectedIds.length + "件削除しました。");

                    setPagedListAttributes(request);
                    RequestDispatcher rd = request.getRequestDispatcher(jspPath);
                    rd.forward(request, response);
                    return;
                }
            }

            // 検索ボタンまたは表示件数変更時は、検索条件を維持したままページング済み一覧を再取得する。
            setPagedListAttributes(request);
            if (searchKeyword != null && !searchKeyword.isEmpty()) {
                System.out.println("RUN    : searchPage実行");
            } else {
                System.out.println("RUN    : findPage実行");
            }

            request.getRequestDispatcher(jspPath).forward(request, response);

        } catch (Exception e) {
            e.printStackTrace();

            // エラー時も一覧JSPが参照するページング属性を必ず設定し、表示崩れを防止する。
            request.setAttribute("err", "処理中にエラーが発生しました。管理者に連絡してください。");
            request.setAttribute("baseworkinfolist", new ArrayList<BaseWorkInfo>());
            request.setAttribute("searchKeyword", "");
            request.setAttribute("pageSize", DEFAULT_PAGE_SIZE);
            request.setAttribute("currentPage", 1);
            request.setAttribute("totalPages", 1);
            request.setAttribute("totalCount", 0);
            request.getRequestDispatcher(jspPath).forward(request, response);
        }
    }
    // 子テーブルを先に削除し、親の削除失敗時は同じ日報の明細も元に戻す。
    private void deleteWorkGroup(int id) throws java.sql.SQLException, javax.naming.NamingException {
        try (util.DatabaseTransaction transaction = util.DatabaseTransaction.begin()) {
            new WorkPreparationDAO().deleteOne(id);
            new AssemblyDefectDAO().deleteOne(id);
            new WorkCompletionDAO().deleteOne(id);
            new FinalInspectionDAO().deleteOne(id);
            util.DatabaseTransaction.requireSaved(new BaseWorkDAO().deleteOne(id));
            transaction.commit();
        }
    }
}
