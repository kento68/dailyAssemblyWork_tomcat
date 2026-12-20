package util;

import java.time.LocalTime;
import javax.servlet.http.HttpServletRequest;
import model.BaseWorkInfo;

/** 作業時間1～5の時刻・担当者チェックと、保存前の合計時間計算を共通化する。 */
public final class WorkTimeSupport {
    private WorkTimeSupport() { }

    /**
     * formの作業区分をDB保存前に正規化・検証する。
     * 前後空白と全角英数字を整え、不正文字・候補外・重複parameterを拒否する。
     * 未送信・空欄は未選択とする。時刻だけが送られた場合も区分の選択を要求する。
     */
    public static String workType(HttpServletRequest request, int period) {
        String[] values = request.getParameterValues("worktype" + period);
        // 同じ組の区分が複数送られると保存値が曖昧になるため、単一値だけを受け付ける。
        if (values != null && values.length != 1) {
            throw new IllegalArgumentException("作業区分が重複しています。");
        }
        // DBのworktype1～5はVARCHAR(5)。表示名ではなく半角の区分コードを保存する。
        String value = FormInputValidator.text(request.getParameter("worktype" + period), 5, "作業区分");
        if (value.isEmpty()) {
            return "";
        }
        if (!BaseWorkInfo.isValidWorkType(value)) {
            throw new IllegalArgumentException("作業区分を選択肢から選んでください。");
        }
        return value;
    }

    /**
     * form入力値を半角化・前後空白除去して時刻として検証する。
     * 1～5組とも区分を選んだ組は、一時保存でも開始・終了・作業者を必須とする。
     * 時刻・作業者だけの登録も防ぎ、未使用の組は区分を含めすべて空欄を許可する。
     */
    public static String validate(HttpServletRequest request) {
        LocalTime[] starts = new LocalTime[5];
        LocalTime[] ends = new LocalTime[5];
        for (int i = 0; i < 5; i++) {
            String suffix = String.valueOf(i + 1);
            String type = workType(request, i + 1);
            String start = FormInputValidator.text(request.getParameter("workstarttime" + suffix), 8, "作業開始時刻");
            String end = FormInputValidator.text(request.getParameter("workendtime" + suffix), 8, "作業終了時刻");
            String worker = FormInputValidator.text(request.getParameter("workworker" + (i + 1)), 100, "作業者");
            boolean used = !type.isEmpty() || !start.isEmpty() || !end.isEmpty() || !worker.isEmpty();
            if (used && type.isEmpty()) return "作業時間" + (i + 1) + "の作業区分を選択してください。";
            if (used && (start.isEmpty() || end.isEmpty() || worker.isEmpty())) {
                return "作業時間" + (i + 1) + "は開始時刻・終了時刻・作業者をすべて入力してください。";
            }
            starts[i] = start.isEmpty() ? null : LocalTime.parse(start);
            ends[i] = end.isEmpty() ? null : LocalTime.parse(end);
            if (starts[i] == null || ends[i] == null) continue;
            if (starts[i].equals(ends[i])) {
                return "作業時間" + (i + 1) + "の開始時刻と終了時刻は異なる時刻を入力してください。";
            }
            // 同じ時間帯の二重計上を防ぐ。直前の終了と次の開始が同じ場合は許可する。
            for (int j = 0; j < i; j++) {
                if (starts[j] != null && ends[j] != null
                        && overlaps(starts[i], ends[i], starts[j], ends[j])) {
                    return "作業時間" + (j + 1) + "と" + (i + 1) + "の時間帯が重複しています。";
                }
            }
        }
        return "";
    }

    /** 終了が開始より早い場合は翌日とする。同時刻は24時間と解釈せず入力検証で拒否する。 */
    private static int durationSeconds(LocalTime start, LocalTime end) {
        int seconds = end.toSecondOfDay() - start.toSecondOfDay();
        return seconds < 0 ? seconds + 24 * 60 * 60 : seconds;
    }

    /** 日付を持たない時刻を前日・当日・翌日に展開し、深夜側の重複も検出する。境界の接続は許可する。 */
    private static boolean overlaps(LocalTime start, LocalTime end, LocalTime otherStart, LocalTime otherEnd) {
        int from = start.toSecondOfDay();
        int to = from + durationSeconds(start, end);
        for (int day = -1; day <= 1; day++) {
            int otherFrom = otherStart.toSecondOfDay() + day * 24 * 60 * 60;
            int otherTo = otherFrom + durationSeconds(otherStart, otherEnd);
            if (from < otherTo && otherFrom < to) return true;
        }
        return false;
    }

    /**
     * 作業者は画面と同じ名前マスタで照合し、直接POSTで候補外の名前が保存されることを防ぐ。
     * 保存後に名前マスタから消えた担当者は、更新前と同じ組の同じ値を維持する場合のみ許可する。
     * 名前は日本語を許可し、全角英数字・全角スペースを半角へ、連続空白を1つへ正規化する。
     */
    public static String validateWorkers(HttpServletRequest request, java.util.List<model.UserInfo> users, BaseWorkInfo previous) {
        java.util.Set<String> names = new java.util.HashSet<>();
        if (users != null) for (model.UserInfo user : users) {
            if (user != null) names.add(FormValueNormalizer.normalize(user.getName()));
        }
        for (int i = 1; i <= 5; i++) {
            String worker = FormValueNormalizer.normalize(request.getParameter("workworker" + i));
            if (worker.isEmpty() || names.contains(worker)) continue;
            String saved = previous == null ? "" : FormValueNormalizer.normalize(previous.getWorkWorker(i));
            if (!worker.equals(saved)) return "作業時間" + i + "の作業者を選択肢から選び直してください。";
        }
        return "";
    }

    /**
     * 検証済みの開始・終了から作業時間を再計算し、画面のreadonly値の改ざんを防ぐ。
     * 作業区分の組だけ秒数を合算してから小数2桁へ丸める。未使用・休憩・待機・当番対応・成形応援の組は加算しない。
     * 総時間は従来の段取・片付け・検査時間と合算し、既存の一覧・CSVにも反映する。
     */
    public static void calculate(BaseWorkInfo info) {
        // 任意の検査時間を空欄にした場合は0とし、画面の旧計算値や直接POSTの値を合計へ残さない。
        info.setFirstlastinspectiontime1(inspectionDuration(info.getFirstlastinspectionstarttime1(), info.getFirstlastinspectionendtime1()));
        info.setFirstlastinspectiontime2(inspectionDuration(info.getFirstlastinspectionstarttime2(), info.getFirstlastinspectionendtime2()));
        info.setFirstlastinspectiontime3(inspectionDuration(info.getFirstlastinspectionstarttime3(), info.getFirstlastinspectionendtime3()));
        long seconds = 0;
        for (int i = 1; i <= 5; i++) {
            // 成形と名の付く区分は記録のみとし、作業時間・総時間から除外する。加算対象はworkだけ。
            if (!"work".equals(info.getWorkType(i))) continue;
            java.sql.Time start = info.getWorkStartTime(i);
            java.sql.Time end = info.getWorkEndTime(i);
            if (start != null && end != null) {
                // DBのTIME値はそのまま保持し、日付をまたぐ組だけ翌日までの経過秒数を求める。
                seconds += durationSeconds(start.toLocalTime(), end.toLocalTime());
            }
        }
        info.setWorktime(Math.round(seconds / 36.0) / 100.0f);
        double total = (double) info.getSetuptime() + info.getWorktime() + info.getCleanuptime()
                + info.getFirstlastinspectiontime1() + info.getFirstlastinspectiontime2() + info.getFirstlastinspectiontime3();
        info.setTotaltime((float) (Math.round(total * 100.0) / 100.0));
    }
    /** 検証済みの検査時刻から時間数を算出する。空欄・一時保存中の片側入力は0とする。 */
    private static float inspectionDuration(java.sql.Time start, java.sql.Time end) {
        if (start == null || end == null) return 0f;
        int seconds = end.toLocalTime().toSecondOfDay() - start.toLocalTime().toSecondOfDay();
        return Math.round(seconds / 36.0) / 100.0f;
    }
}
