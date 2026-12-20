package servlet;

import java.io.IOException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/** 旧共有設定URLの互換窓口。個別設定へ移行したため、共有設定の更新は受け付けない。 */
@WebServlet("/InspectionSettingsForm")
public class InspectionSettingsForm extends HttpServlet {
    private static final long serialVersionUID = 1L;

    /** 古いブックマークは日報一覧へ戻し、新規作成画面から設定してもらう。 */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.sendRedirect(request.getContextPath() + "/BaseWorkList");
    }

    /** 開いたままの旧設定フォームから共有設定を書き換えない。 */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.sendError(HttpServletResponse.SC_GONE, "設定は日報の新規作成画面で行ってください。");
    }
}
