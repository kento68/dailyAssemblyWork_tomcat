package util;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Map;
import java.util.Set;

import javax.servlet.http.HttpServletRequest;

/** formの不正文字・数値・日付を、親子テーブルの保存開始前に検証する。 */
public final class FormInputValidator {
    private FormInputValidator() { }

    /** 半角化・空白整理後の文字を返す。不正文字を削除して別の値として登録しない。 */
    public static String text(String value, int maxLength, String label) {
        String normalized = FormValueNormalizer.normalize(value);
        if ((value != null && value.matches("(?s).*[<>＜＞\\p{Cntrl}].*"))
                || normalized.matches("(?s).*[\"'`\\\\;&|].*") || normalized.length() > maxLength) {
            throw new IllegalArgumentException(label + "に使用できない文字、または文字数超過があります。");
        }
        return normalized;
    }

    /** 空欄は0として扱うが、負数・小数・桁あふれを整数へ勝手に変換しない。 */
    public static int integer(String value, String label) {
        String normalized = text(value, 10, label);
        if (normalized.isEmpty()) return 0;
        if (!normalized.matches("[0-9]+")) throw new IllegalArgumentException(label + "は0以上の整数で入力してください。");
        try { return Integer.parseInt(normalized); }
        catch (NumberFormatException e) { throw new IllegalArgumentException(label + "の数値が大きすぎます。", e); }
    }

    // 各表の配列は別々のラベルに対応する。未使用列の直接POSTも画面のdisabledと同様に除外する。
    private static final Set<String> PREPARATION = Set.of("componentpartnumber", "componentproductname", "quantity",
            "requiredissuequantity", "lotno", "issuedquantity", "requiredissuequantityconfirmation");
    private static final Set<String> COMPLETION = Set.of("goodquantity", "defectivequantity", "remainingquantity", "replenishmentquantity",
            "total", "quantityconfirmation", "consistencyconfirmation", "workconfirmation");
    private static final Set<String> INTEGERS = Set.of("flag", "id", "plannedquantity", "productionoutput", "quantity",
            "requiredissuequantity", "issuedquantity", "goodquantity", "defectivequantity", "remainingquantity", "replenishmentquantity", "total");
    private static final Set<String> DECIMALS = Set.of("targetworktime", "setuptime", "worktime", "cleanuptime",
            "firstlastinspectiontime1", "firstlastinspectiontime2", "firstlastinspectiontime3", "totaltime");

    /**
     * 日報の全送信項目を検証する。JSON化した品名・カラーは専用処理で検証済みなので除く。
     * 任意欄・一時保存の空欄は許可し、入力された数値と日付は一時保存でも形式を確認する。
     */
    public static String validateDaily(HttpServletRequest request, Set<String> activeLabels, boolean inspectionTimeRequired) {
        try {
            // 手配番号は半角変換前に検証し、直接POSTされた全角文字・英字・記号も登録させない。
            // 本登録・更新は6桁必須。一時保存は従来どおり空欄と6桁以内の途中入力を許可する。
            String arrangementnumber = request.getParameter("arrangementnumber");
            if (arrangementnumber == null) arrangementnumber = "";
            String arrangementPattern = "draft".equals(request.getParameter("saveMode")) ? "[0-9]{0,6}" : "[0-9]{6}";
            if (!arrangementnumber.matches(arrangementPattern)) {
                return "手配番号は6桁の数字で入力してください。";
            }
            // 本登録の必須条件を画面とそろえる。一時保存は未入力を許可し、入力済み値の形式だけ検査する。
            if (!"draft".equals(request.getParameter("saveMode"))) {
                for (String name : Set.of("workperformancedate", "workmannumber", "workinghours", "arrangementnumber",
                        "plannedquantity", "productionoutput", "targetworktime", "startupinspection", "inspector",
                        "setuptime", "setupstarttime", "setupendtime",
                        // 作業枠は区分選択時だけWorkTimeSupportで必須検証する。合計はサーバーで再計算する。
                        "cleanuptime", "cleanupstarttime", "cleanupendtime")) {
                    if (FormValueNormalizer.normalize(request.getParameter(name)).isEmpty()) {
                        return "未記入の項目があります。必須項目を確認してください。";
                    }
                }
            }
            // ③の検査時間だけ日報別設定で必須を切り替える。⑦の確認欄はServletで従来の必須検証を行う。
            // 一時保存は検査時刻の途中入力を許可し、本登録では使用した組の開始・終了をそろえる。
            if (!"draft".equals(request.getParameter("saveMode"))) {
                for (int period = 1; period <= 3; period++) {
                    String start = FormValueNormalizer.normalize(request.getParameter("firstlastinspectionstarttime" + period));
                    String end = FormValueNormalizer.normalize(request.getParameter("firstlastinspectionendtime" + period));
                    boolean required = (inspectionTimeRequired && period == 1) || !start.isEmpty() || !end.isEmpty();
                    if (required && (start.isEmpty() || end.isEmpty())) {
                        return "初物・終物検査時間" + period + "の開始時刻・終了時刻を入力してください。";
                    }
                }
            }
            for (Map.Entry<String, String[]> entry : request.getParameterMap().entrySet()) {
                String name = entry.getKey();
                if (Set.of("partnumber", "productname", "colornumber").contains(name)) continue;
                String labelName = PREPARATION.contains(name) ? "preparationcolumnlabel"
                        : COMPLETION.contains(name) ? "completioncolumnlabel"
                        : name.startsWith("numberdefects") ? "defectcolumnlabel" : null;
                String[] labels = labelName == null ? null : request.getParameterValues(labelName);
                String[] values = entry.getValue();
                if (values == null) continue;
                for (int i = 0; i < values.length; i++) {
                    if (labelName != null && (labels == null || i >= labels.length
                            || !activeLabels.contains(FormValueNormalizer.normalize(labels[i])))) continue;
                    String value = text(values[i], name.equals("remarks") ? 255 : 100, "入力項目「" + name + "」");
                    if (value.isEmpty()) continue;
                    // 昼夜勤区分は画面の3択と同じ保存値だけを許可する。一時保存の空欄は上で許可する。
                    if (name.equals("workinghours") && !Set.of("日勤", "夜勤", "終日").contains(value)) {
                        return "昼夜勤区分は昼勤・夜勤・終日から選択してください。";
                    }
                    if (INTEGERS.contains(name) || name.startsWith("numberdefects")) integer(value, name);
                    if (DECIMALS.contains(name) && (!value.matches("[0-9]+(?:\\.[0-9]+)?")
                            || !Float.isFinite(Float.parseFloat(value)))) {
                        return "作業時間は0以上の数値で入力してください。";
                    }
                    if (name.contains("starttime") || name.contains("endtime")) {
                        if (!value.matches("[0-9]{2}:[0-9]{2}(:[0-9]{2})?")) return "時刻の形式が不正です。";
                        LocalTime.parse(value);
                    }
                    if (name.equals("workperformancedate")) LocalDate.parse(value);
                    // 生産予定数・出来高数には6桁制限を設けず、上のinteger検証で整数の範囲を確認する。
                }
            }
            // 補充数量の入力条件と合計の桁あふれを、親子テーブルの保存開始前に検証する。
            String completionError = CompletionQuantitySupport.validate(request, activeLabels);
            if (!completionError.isEmpty()) return completionError;
            // 任意の作業時間2～5も、開始・終了の組と重複を保存前に検証する。
            String workTimeError = WorkTimeSupport.validate(request);
            if (!workTimeError.isEmpty()) return workTimeError;
            // 表内の区分重複や範囲外を許すと明細の対応が崩れるため、DB保存前に止める。
            for (String labelName : Set.of("preparationcolumnlabel", "defectcolumnlabel", "completioncolumnlabel")) {
                Set<String> seen = new java.util.HashSet<>();
                String[] labels = request.getParameterValues(labelName);
                if (labels == null) continue;
                for (String raw : labels) {
                    String label = FormValueNormalizer.normalize(raw);
                    if (!label.matches("[A-O]") || !seen.add(label)) return "構成部品の区分が不正、または重複しています。";
                }
            }
        } catch (IllegalArgumentException | java.time.DateTimeException e) {
            return "入力値を確認してください。数値・日付・時刻の形式、使用文字に誤りがあります。";
        }
        return "";
    }
}
