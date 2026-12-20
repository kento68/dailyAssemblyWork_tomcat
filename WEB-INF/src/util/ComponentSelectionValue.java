package util;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

/** 品名・カラーの選択値を、未選択・NULL・空文字を混同せず画面とServlet間で渡す。 */
public final class ComponentSelectionValue {
    private ComponentSelectionValue() { }

    // JSONのnullと文字列を使うため、実データが「null」でもNULLと区別できる。
    // 戻り値はoptionや復元用hiddenの送信値であり、画面の表示名やDB保存値ではない。
    public static String encode(String value) {
        return new Gson().toJson(value);
    }

    // 未選択は空の送信値、NULL選択はnull、空文字選択は二重引用符2文字として受け取る。
    // 正規化済みの値が必要な呼び出し元向け。マスタ照合にはdecodeForLookupを使用する。
    public static String decode(String token, int maxLength) {
        return normalize(decodeForLookup(token, maxLength), maxLength);
    }

    // マスタ照合用の選択値は表記を保持する。全角括弧などを変換するとDBのキーと一致しなくなる。
    // 登録値の半角変換は照合後に行い、検索時には選択したマスタの文字列をそのまま使用する。
    /**
     * マスタ選択用JSONを検査し、検索キーの元表記を保持した実値へ戻す。
     * @param token 画面の送信値。未選択は空、NULL選択はJSONのnull、文字列選択はJSON文字列
     * @param maxLength 実値の最大文字数（JSONの引用符やエスケープ分は含めない）
     * @return NULL選択はnull、未選択と空文字選択は空文字、それ以外は元のマスタ文字列
     * @throws IllegalArgumentException JSON形式・使用文字・文字数が不正な場合
     */
    // 未選択と空文字選択は復号後に区別できないため、Servletで復号前の送信値を確認する。
    public static String decodeForLookup(String token, int maxLength) {
        if (token == null || token.isEmpty()) {
            return "";
        }
        if (!"null".equals(token) && !(token.startsWith("\"") && token.endsWith("\""))) {
            throw new IllegalArgumentException("選択値の形式が不正です。品名・カラーを選び直してください。");
        }
        try {
            JsonElement element = JsonParser.parseString(token);
            if (element.isJsonNull()) {
                return null;
            }
            if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
                throw new IllegalArgumentException();
            }
            return validateLookupValue(element.getAsString(), maxLength);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("選択値が不正です。品名・カラーを選び直してください。", e);
        }
    }

    // 不正文字・桁数の確認は共通処理を利用するが、照合キーの文字自体は置換しない。
    public static String validateLookupValue(String value, int maxLength) {
        // 正規化後の禁止文字も検査するが、返された変換結果を検索キーとして採用しない。
        normalize(value, maxLength);
        if (value != null && value.length() > maxLength) {
            throw new IllegalArgumentException("選択値の桁数が上限を超えています。");
        }
        return value;
    }

    // ------------------------------------------------------------
    // 処理概要：form入力値を正規化し、使用文字と文字数を検査する
    // 目的　　：表記ゆれ、登録エラー、画面表示不具合を防止する
    // 処理内容：前後スペース除去、半角変換、連続空白整理、不正文字・長さチェック
    // 注意点　：名前の日本語は許可し、NULLと空文字の区別を維持する
    // 呼出元　：旧形式の入力では変換結果を使い、マスタ照合では検査だけ利用して元表記を保持する
    // ------------------------------------------------------------
    public static String normalize(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        String normalized = FormValueNormalizer.normalize(value).replaceAll(" +", " ");
        if (value.matches("(?s).*[<>＜＞\\p{Cntrl}].*")
                || normalized.matches("(?s).*[\"'`\\\\;&|].*")
                || normalized.length() > maxLength) {
            throw new IllegalArgumentException("品番・品名・カラーに使用できない文字、または桁数超過があります。");
        }
        return normalized;
    }
}
