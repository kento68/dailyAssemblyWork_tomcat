package servlet;

import java.io.IOException;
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
import model.User;
import util.FormValueNormalizer;

/*
 * 構成部品マスタ入力フォーム用Servlet。
 * 品番・品名・カラー単位で、A～Oの構成部品をまとめて登録/更新する。
 */
@WebServlet("/ProductComponentForm")
public class ProductComponentForm extends HttpServlet {
    private static final long serialVersionUID = 1L;

    private ProductComponentDAO productComponentDAO = new ProductComponentDAO();

    private int toInt(String value) {
        value = FormValueNormalizer.normalize(value);
        if (value.equals("")) {
            return 0;
        }
        return util.FormInputValidator.integer(value, "ID");
    }

    private String toStr(String value) {
        return FormValueNormalizer.normalize(value);
    }

    private String getArrayStr(String[] array, int index) {
        if (array == null || index >= array.length || array[index] == null) {
            return "";
        }
        return FormValueNormalizer.normalize(array[index]);
    }

    private int getArrayInt(String[] array, int index) {
        if (array == null || index >= array.length) {
            return 0;
        }

        String value = FormValueNormalizer.normalize(array[index]);
        if (value.equals("")) {
            return 0;
        }
        return util.FormInputValidator.integer(value, "員数");
    }

    private boolean hasAnyComponentValue(String componentpartnumber, String componentproductname, int quantity) {
        return !componentpartnumber.equals("")
                || !componentproductname.equals("")
                || quantity != 0;
    }

    private boolean hasAllComponentValues(String componentpartnumber, String componentproductname, int quantity) {
        return !componentpartnumber.equals("")
                && !componentproductname.equals("")
                && quantity > 0;
    }

    private List<ProductComponentInfo> buildComponentList(
            String partnumber,
            String productname,
            String colornumber,
            String[] columnlabelArray,
            String[] componentpartnumberArray,
            String[] componentproductnameArray,
            String[] quantityArray
    ) {
        List<ProductComponentInfo> componentList = new ArrayList<>();

        if (columnlabelArray == null) {
            return componentList;
        }

        for (int i = 0; i < columnlabelArray.length; i++) {
            String componentpartnumber = getArrayStr(componentpartnumberArray, i);
            String componentproductname = getArrayStr(componentproductnameArray, i);
            int quantity = getArrayInt(quantityArray, i);

            if (!hasAnyComponentValue(componentpartnumber, componentproductname, quantity)) {
                continue;
            }

            ProductComponentInfo productcomponentinfo = new ProductComponentInfo(
                    partnumber,
                    productname,
                    colornumber,
                    getArrayStr(columnlabelArray, i),
                    componentpartnumber,
                    componentproductname,
                    quantity
            );

            componentList.add(productcomponentinfo);
        }

        return componentList;
    }

    private String validateComponentRows(
            String[] columnlabelArray,
            String[] componentpartnumberArray,
            String[] componentproductnameArray,
            String[] quantityArray
    ) {
        if (columnlabelArray == null) {
            return null;
        }

        java.util.Set<String> labels = new java.util.HashSet<>();
        for (int i = 0; i < columnlabelArray.length; i++) {
            String label = getArrayStr(columnlabelArray, i);
            if (!label.matches("[A-O]") || !labels.add(label)) return "区分はA～Oを重複なく指定してください。";
            util.FormInputValidator.text(getRaw(componentpartnumberArray, i), 50, "構成品番");
            util.FormInputValidator.text(getRaw(componentproductnameArray, i), 100, "構成品名");
            String componentpartnumber = getArrayStr(componentpartnumberArray, i);
            String componentproductname = getArrayStr(componentproductnameArray, i);
            int quantity = getArrayInt(quantityArray, i);

            if (hasAnyComponentValue(componentpartnumber, componentproductname, quantity)
                    && !hasAllComponentValues(componentpartnumber, componentproductname, quantity)) {
                return "区分" + label + "はいずれかに入力があるため、構成品番・構成品名・員数をすべて入力してください。";
            }
        }

        return null;
    }

    private void setLoginUser(HttpServletRequest request) {
        HttpSession session = request.getSession();
        User loginUser = (User) session.getAttribute("loginUser");
        request.setAttribute("loginUser", loginUser);
    }

    private void forwardForm(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws ServletException, IOException {
        setLoginUser(request);
        RequestDispatcher rd = request.getRequestDispatcher("/WEB-INF/view/productcomponentform.jsp");
        rd.forward(request, response);
    }

    // 配列欠落は空欄として扱い、不正文字検査には正規化前の送信値を渡す。
    private String getRaw(String[] values, int index) {
        return values == null || index >= values.length ? "" : values[index];
    }

    // 任意の品名・カラーは新規の空欄をNULLにする。既存の空文字とNULLは変更がなければ保持する。
    private String optionalKey(String input, String oldValue, boolean updating) {
        if (updating && input.equals(toStr(oldValue))) return oldValue;
        return input.isEmpty() ? null : input;
    }

    // 新規表示、または代表IDに紐づく構成部品グループを編集画面へ渡す。
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");
        response.setCharacterEncoding("UTF-8");

        String action = request.getParameter("action");
        String id = request.getParameter("id");

        if ("update".equals(action) && id != null && !id.isEmpty()) {
            ProductComponentInfo productcomponentinfo =
                    productComponentDAO.findOne(Integer.parseInt(id));

            request.setAttribute("productcomponentinfo", productcomponentinfo);

            if (productcomponentinfo != null) {
                List<ProductComponentInfo> editComponentList =
                        productComponentDAO.findByProduct(
                                productcomponentinfo.getPartnumber(),
                                productcomponentinfo.getProductname(),
                                productcomponentinfo.getColornumber()
                        );

                request.setAttribute("productcomponentlist", editComponentList);
            }

            request.setAttribute("msg", "項目を編集してください。");
        } else {
            request.setAttribute("productcomponentlist", new ArrayList<ProductComponentInfo>());
        }

        forwardForm(request, response);
    }

    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");
        response.setCharacterEncoding("UTF-8");

        String partnumber = toStr(request.getParameter("partnumber"));
        String productname = toStr(request.getParameter("productname"));
        String colornumber = toStr(request.getParameter("colornumber"));
        String id = request.getParameter("id");
        String[] labels = request.getParameterValues("preparationcolumnlabel");
        String[] parts = request.getParameterValues("componentpartnumber");
        String[] names = request.getParameterValues("componentproductname");
        String[] quantities = request.getParameterValues("quantity");
        int editId = 0;
        List<ProductComponentInfo> componentList = new ArrayList<>();
        try {
            // ------------------------------------------------------------
            // 処理概要：form入力値をDB登録前に正規化・検証する
            // 目的　　：不正文字・数値エラー・区分欠落による登録漏れと更新時のデータ消失を防止する
            // ------------------------------------------------------------
            editId = util.FormInputValidator.integer(id, "ID");
            partnumber = util.FormInputValidator.text(request.getParameter("partnumber"), 50, "品番");
            productname = util.FormInputValidator.text(request.getParameter("productname"), 100, "品名");
            colornumber = util.FormInputValidator.text(request.getParameter("colornumber"), 50, "カラー");
            if (partnumber.isEmpty()) throw new IllegalArgumentException("品番を入力してください。");
            if (labels == null || labels.length != 15 || parts == null || names == null || quantities == null
                    || parts.length != 15 || names.length != 15 || quantities.length != 15) {
                throw new IllegalArgumentException("A～Oの入力欄が不足しています。最新の画面を開き直してください。");
            }
            String error = validateComponentRows(labels, parts, names, quantities);
            if (error != null) throw new IllegalArgumentException(error);

            // 削除・再登録を同じ接続で行い、1区分でも失敗した場合は元のグループ全体を戻す。
            try (util.DatabaseTransaction transaction = util.DatabaseTransaction.begin()) {
                ProductComponentInfo old = editId > 0 ? productComponentDAO.findOne(editId) : null;
                if (editId > 0 && old == null) throw new IllegalArgumentException("編集対象が見つかりません。一覧を開き直してください。");
                productname = optionalKey(productname, old == null ? null : old.getProductname(), old != null);
                colornumber = optionalKey(colornumber, old == null ? null : old.getColornumber(), old != null);
                // 表記を変えていないキーはマスタ実値を保持し、全角括弧などの一律変換で別グループにしない。
                if (old != null && partnumber.equals(toStr(old.getPartnumber()))) partnumber = old.getPartnumber();
                componentList = buildComponentList(partnumber, productname, colornumber, labels, parts, names, quantities);
                if (componentList.isEmpty()) throw new IllegalArgumentException("構成部品を1件以上入力してください。");
                boolean sameGroup = old != null && java.util.Objects.equals(partnumber, old.getPartnumber())
                        && java.util.Objects.equals(productname, old.getProductname())
                        && java.util.Objects.equals(colornumber, old.getColornumber());
                if (!sameGroup && !productComponentDAO.findByProduct(partnumber, productname, colornumber).isEmpty()) {
                    throw new IllegalArgumentException("同じ品番・品名・カラーが登録済みです。一覧から更新してください。");
                }
                if (old != null) {
                    // 画面で表現できない重複区分・範囲外区分を、表示された1件だけで上書きしない。
                    java.util.Set<String> seen = new java.util.HashSet<>();
                    for (ProductComponentInfo item : productComponentDAO.findByProduct(old.getPartnumber(), old.getProductname(), old.getColornumber())) {
                        String label = item.getColumnlabel();
                        if (label == null || !label.matches("[A-O]") || !seen.add(label)) {
                            throw new IllegalArgumentException("既存マスタの区分に重複または範囲外があります。マスタを確認してください。");
                        }
                    }
                    productComponentDAO.deleteByProduct(old.getPartnumber(), old.getProductname(), old.getColornumber());
                }
                for (ProductComponentInfo item : componentList) {
                    util.DatabaseTransaction.requireSaved(productComponentDAO.insertOne(item));
                }
                transaction.commit();
            }
        } catch (IllegalArgumentException | IllegalStateException | java.sql.SQLException | javax.naming.NamingException e) {
            // 失敗時は親入力と送信されたA～Oの文字列を戻す。数値化できない員数も画面で修正できる。
            ProductComponentInfo input = new ProductComponentInfo(partnumber, productname, colornumber, "", "", "", 0);
            input.setId(editId);
            request.setAttribute("productcomponentinfo", input);
            request.setAttribute("productcomponentlist", componentList);
            request.setAttribute("err", e instanceof IllegalArgumentException ? e.getMessage() : "保存に失敗しました。変更は確定していません。");
            forwardForm(request, response);
            return;
        }
        request.getSession().setAttribute("msg", editId > 0 ? "1件更新しました。" : "1件登録しました。");
        response.sendRedirect(request.getContextPath() + "/ProductComponentList");
    }
}
