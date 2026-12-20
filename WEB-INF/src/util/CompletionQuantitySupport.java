package util;

import java.util.Set;
import javax.servlet.http.HttpServletRequest;

/** 作業終了後の補充数量を検証し、残数を含めない数量確認をサーバー側で計算する。 */
public final class CompletionQuantitySupport {
    private CompletionQuantitySupport() { }

    /** 同じ区分の値を正規化して整数で取得する。任意欄の未送信・空欄は0とする。 */
    private static int quantity(HttpServletRequest request, String name, int index) {
        String[] values = request.getParameterValues(name);
        return FormInputValidator.integer(values == null || index >= values.length ? null : values[index], name);
    }

    /** 補充数量は不良数1以上の場合のみ許可する。直接POSTでも入力条件を維持する。 */
    public static int replenishment(HttpServletRequest request, int index) {
        int value = quantity(request, "replenishmentquantity", index);
        if (value > 0 && quantity(request, "defectivequantity", index) < 1) {
            throw new IllegalArgumentException("補充数量は不良数が1以上の場合に入力してください。");
        }
        return value;
    }

    /**
     * 処理概要：完成した良品の出来高×部品員数から、②良品使用数を保存直前に再計算する。
     * 目的　　：予定未達でも実績を記録し、readonlyの送信値の改ざん・旧計算値を保存しない。
     * 注意点　：非表示列で配列位置が変わるため、準備表とはA～Oの区分で対応させる。
     */
    public static int goodQuantity(HttpServletRequest request, int index) {
        int preparationIndex = preparationIndex(request, index);
        int output = FormInputValidator.integer(request.getParameter("productionoutput"), "出来高数");
        return Math.multiplyExact(output, quantity(request, "quantity", preparationIndex));
    }

    /** 作業終了後の区分に対応する作業前準備の行番号を返す。対応しない明細は保存しない。 */
    private static int preparationIndex(HttpServletRequest request, int index) {
        String[] completed = request.getParameterValues("completioncolumnlabel");
        String[] prepared = request.getParameterValues("preparationcolumnlabel");
        if (completed != null && index >= 0 && index < completed.length && prepared != null) {
            String label = FormValueNormalizer.normalize(completed[index]);
            for (int i = 0; i < prepared.length; i++) {
                if (label.equals(FormValueNormalizer.normalize(prepared[i]))) return i;
            }
        }
        throw new IllegalArgumentException("作業前準備と作業終了後の区分が一致しません。画面を確認してください。");
    }

    /** ⑥数量確認＝②良品使用数。⑤補充は①払出総数に含む内訳なので、良品へ二重加算しない。 */
    public static int total(HttpServletRequest request, int index) {
        replenishment(request, index);
        return goodQuantity(request, index);
    }

    /** サーバーでも①＝②＋③＋④を照合する。未入力の収支は未判定とし、一時保存を妨げない。 */
    public static String confirmation(HttpServletRequest request, int index) {
        int preparationIndex = preparationIndex(request, index);
        String[] issued = request.getParameterValues("issuedquantity");
        String[] remaining = request.getParameterValues("remainingquantity");
        if (issued == null || preparationIndex >= issued.length
                || FormValueNormalizer.normalize(issued[preparationIndex]).isEmpty()
                || remaining == null || index >= remaining.length
                || FormValueNormalizer.normalize(remaining[index]).isEmpty()
                || FormValueNormalizer.normalize(request.getParameter("productionoutput")).isEmpty()) return "";
        long accounted = (long) total(request, index) + quantity(request, "defectivequantity", index)
                + quantity(request, "remainingquantity", index);
        return quantity(request, "issuedquantity", preparationIndex) == accounted ? "OK" : "NG";
    }

    /** 保存前に全使用区分を検証し、配列ずれ・負数・小数・桁あふれによる途中保存を防ぐ。 */
    public static String validate(HttpServletRequest request, Set<String> activeLabels) {
        String[] labels = request.getParameterValues("completioncolumnlabel");
        String[] values = request.getParameterValues("replenishmentquantity");
        // 旧画面からの未送信は0として受け付ける。送信がある場合は各区分と1対1に対応させる。
        if (values != null && (labels == null || labels.length != values.length)) {
            return "補充数量と構成部品の区分が一致しません。画面を再表示してください。";
        }
        if (labels == null) return "";
        try {
            for (int i = 0; i < labels.length; i++) {
                if (activeLabels.contains(FormValueNormalizer.normalize(labels[i]))) total(request, i);
            }
        } catch (IllegalArgumentException e) {
            return e.getMessage();
        } catch (ArithmeticException e) {
            return "良品使用数が大きすぎます。出来高数・部品員数を確認してください。";
        }
        return "";
    }
}
