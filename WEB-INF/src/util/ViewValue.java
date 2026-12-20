package util;

import com.google.gson.Gson;

/** DBの既存値や入力エラーの戻り値を、HTMLとJavaScriptの出力先に合わせて安全に表示する。 */
public final class ViewValue {
    private ViewValue() { }

    /** 属性値・本文用。NULLは空欄とし、引用符やタグ文字を画面の構造として解釈させない。 */
    public static String html(Object value) {
        if (value == null) return "";
        return value.toString().replace("&", "&amp;").replace("\"", "&quot;")
                .replace("'", "&#39;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /** スクリプトの文字列用。改行・引用符・終了タグをJSONエスケープして構文崩れを防ぐ。 */
    public static String json(Object value) {
        return new Gson().toJson(value == null ? "" : value.toString());
    }
}
