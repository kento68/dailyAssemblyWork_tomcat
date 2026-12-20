package util;

/*
 * フォーム入力値の共通正規化クラス。
 * 全角英数字の半角化、前後スペース除去、空白整理をまとめる。
 */
public class FormValueNormalizer {

    /* インスタンス化せず、各Servletから共通関数として呼び出す。 */
    private FormValueNormalizer() {
    }

    /*
     * 登録前にフォーム値を共通ルールで整える。不正文字は呼び出し元で検査し、削除して別の値にしない。
     * JavaScriptを通らない送信でも、サーバー側で同じ保存ルールを適用する。
     */
    public static String normalize(String value) {
        if (value == null) {
            return "";
        }

        String normalized = toHalfWidth(value)
                .replaceAll("[\\p{Cntrl}&&[^\r\n\t]]", "")
                .replaceAll(" +", " ")
                .trim();

        return normalized;
    }

    // ------------------------------------------------------------
    // 処理概要：ロットNoをYY.MM.DDの桁数に統一する
    // 目的　　：25.4.2と25.04.02の表記ゆれを防止する
    // 処理内容：前後スペース除去・半角変換後、月・日の左側を0で埋める
    // 注意点　：空欄は任意入力として維持し、形式不一致は呼び出し元で判定する
    // 注意点　：桁数の補正のみ行い、実在日付の判定はしない。途中入力は補正せず返す
    // ------------------------------------------------------------
    public static String normalizeLotNo(String value) {
        String normalized = normalize(value);
        if (!normalized.matches("[0-9]{2}\\.[0-9]{1,2}\\.[0-9]{1,2}")) {
            return normalized;
        }

        String[] parts = normalized.split("\\.");
        String month = parts[1].length() == 1 ? "0" + parts[1] : parts[1];
        String day = parts[2].length() == 1 ? "0" + parts[2] : parts[2];
        return parts[0] + "." + month + "." + day;
    }

    /* 全角英数字・ASCIIに対応する全角記号・全角スペースを半角へ寄せる。漢字やカタカナは変換しない。 */
    private static String toHalfWidth(String value) {
        StringBuilder builder = new StringBuilder();

        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);

            // 名前の間の空白は、全角ではなく半角スペースとして保存する。
            if (c == '\u3000') {
                builder.append(' ');
            } else if (c >= '\uFF01' && c <= '\uFF5E') {
                builder.append((char) (c - 0xFEE0));
            } else {
                builder.append(c);
            }
        }

        return builder.toString();
    }
}
