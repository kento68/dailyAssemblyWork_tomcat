package util;

import javax.servlet.http.HttpServletRequest;
import model.BaseWorkInfo;
import model.User;

/** 日報ごとの③初物・終物検査時間の必須設定を決定する。全員共通の設定テーブルは参照しない。 */
public final class InspectionSettings {
    private InspectionSettings() { }

    /** 新規作成時の管理者だけが切り替えられる。既存日報は一時保存を含め保存済み設定を維持する。 */
    public static boolean resolve(HttpServletRequest request, BaseWorkInfo previous) {
        var session = request.getSession(false);
        Object user = session == null ? null : session.getAttribute("loginUser");
        boolean canChange = previous == null && user instanceof User
                && "管理者".equals(((User) user).getAuthority());
        // 管理者が指定しない新規日報は任意。保存済み日報は設定を維持する。
        boolean required = previous != null && previous.isFinalInspectionRequired();
        // form入力値は前後空白除去・半角化・不正文字検証後に候補と照合する。
        String[] values = request.getParameterValues("inspectionRequirement");
        if (values != null) {
            if (values.length != 1) throw new IllegalArgumentException("初物・終物検査時間の入力設定が重複しています。");
            String value = FormInputValidator.text(values[0], 8, "初物・終物検査時間の入力設定");
            if (!"required".equals(value) && !"optional".equals(value)) {
                throw new IllegalArgumentException("初物・終物検査時間は必須／任意を選択してください。");
            }
            boolean selected = "required".equals(value);
            if (!canChange && selected != required) {
                throw new IllegalArgumentException("初物・終物検査時間の入力設定は新規作成時に管理者のみ変更できます。");
            }
            if (canChange) required = selected;
        }
        return required;
    }
}
