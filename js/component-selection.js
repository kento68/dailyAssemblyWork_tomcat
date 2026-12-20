/*
 * 日報フォームの品番→品名→カラー→構成部品の連動処理。
 * 未選択は空文字、選択済みはJSONの文字列/nullで表し、DBのNULLと空文字を区別する。
 * Eclipseの構文解析との互換性を保つため、変数宣言はvar、非同期処理はPromiseで記述する。
 */
/**
 * 品番・品名・カラーの候補取得と編集時の復元を初期化する。
 * @param {Object} config urlはBaseWorkFormのURL、normalizeは入力検査用の正規化関数、
 * onComponentsChangedは明細反映後に使用列・計算・必須制御を更新するコールバック。
 * @returns {Promise<void>|undefined} 初期復元の完了。対象の選択欄がない画面では何もしない。
 */
function initializeComponentSelection(config) {
    "use strict";
    var partnumberSelect = document.getElementById("partnumber");
    var productnameSelect = document.getElementById("productname");
    var colornumberSelect = document.getElementById("colornumber");
    var form = document.getElementById("Form");
    if (!partnumberSelect || !productnameSelect || !colornumberSelect || !form) return;

    // 世代番号が一致する通信だけを反映し、連続選択時に古い応答で明細を上書きしない。
    var generation = 0;
    var controller;

    // 通信中の登録・一時保存を止め、未反映の構成部品で保存されることを防ぐ。
    function setLoading(loading) {
        form.dataset.componentLoading = String(loading);
        form.querySelectorAll("#registration, .btn-draft").forEach(function(button) {
            button.disabled = loading;
        });
    }

    // 空の送信値は未選択専用。NULL候補や実データの空文字はfillOptionsで別トークンにする。
    function resetSelect(select, label) {
        select.replaceChildren(new Option(label + "を選択してください", ""));
    }

    // 品番などが変わった時だけ明細・払出数・確認を消す。編集画面の初期表示では保存済み明細を守る。
    function clearComponents() {
        ["componentpartnumber", "componentproductname", "quantity", "requiredissuequantity",
            "lotno", "issuedquantity", "requiredissuequantityconfirmation"].forEach(function(name) {
            document.getElementsByName(name).forEach(function(input) { input.value = ""; });
        });
        config.onComponentsChanged();
    }

    // マスタの選択値は検査だけ行い、検索に使う元の表記を維持する。
    // 全角括弧・空白などをここで置換すると、マスタの品名・カラーと一致しなくなる。
    function normalizeMasterValue(value, maxLength) {
        if (value === null) return null;
        if (typeof value !== "string") throw new Error("マスタの候補形式が不正です。");
        var normalized = config.normalize(value).replace(/ +/g, " ");
        if (/[<>＜＞\u0000-\u001f\u007f]/.test(value)
                || /["'`\\;&|]/.test(normalized) || normalized.length > maxLength || value.length > maxLength) {
            throw new Error("マスタの品番・品名・カラーに使用できない文字、または桁数超過があります。");
        }
        return value;
    }

    // 候補は値ごとにJSON化する。NULLと空文字が共存する場合も別々のoptionとして残す。
    // restoreTokenは復元用JSON、legacySnapshotはNULLと空文字を区別せず保存した既存日報を示す。
    // 候補が複数に一致する場合は自動決定せず、選択待ちにして別グループへの誤切替を防ぐ。
    function fillOptions(select, data, field, label, restoreToken, legacySnapshot) {
        // GsonのUnicodeエスケープなど送信時の表現差を除き、復元値も実値で比較する。
        if (restoreToken !== undefined && restoreToken !== "") {
            restoreToken = JSON.stringify(normalizeMasterValue(JSON.parse(restoreToken), field === "productname" ? 100 : 50));
        }
        var values = data.map(function(item) {
            if (!Object.prototype.hasOwnProperty.call(item, field)) {
                throw new Error("マスタの候補に必要な項目がありません。");
            }
            return normalizeMasterValue(item[field], field === "productname" ? 100 : 50);
        });
        values.forEach(function(value) {
            var text = value === null ? label + "登録なし"
                    : value === "" ? label + "空欄" : value;
            select.add(new Option(text, JSON.stringify(value)));
        });
        var blankSnapshot = legacySnapshot && (restoreToken === '""' || restoreToken === "null");
        var ambiguousBlank = blankSnapshot && values.includes(null) && values.includes("");
        if (ambiguousBlank) {
            return;
        }
        if (blankSnapshot && values.includes(null)) {
            // 日報側で空欄保存されたNULLを復元する。空文字との共存は上で再選択にしている。
            select.value = "null";
        } else {
            var restored = false;
            if (restoreToken !== undefined && restoreToken !== "") {
                var savedValue = JSON.parse(restoreToken);
                if (values.includes(savedValue)) {
                    select.value = restoreToken;
                    restored = true;
                } else if (legacySnapshot && savedValue !== null) {
                    // 日報は正規化済みの場合があるため、表記差だけの候補が1件なら元のマスタ値へ復元する。
                    // 複数候補が同じ表記になる場合は、自動で別グループを選ばず再選択にする。
                    var matches = values.filter(function(value) {
                        return value !== null && config.normalize(value).replace(/ +/g, " ")
                                === config.normalize(savedValue).replace(/ +/g, " ");
                    });
                    if (matches.length === 1) {
                        select.value = JSON.stringify(matches[0]);
                        restored = true;
                    }
                }
            }
            if (!restored && values.length === 1 && (restoreToken === undefined || restoreToken === "" || blankSnapshot)) {
                // 新規作成時は候補が1件なら自動選択。保存済みの非空値が消えている場合は自動置換しない。
                select.selectedIndex = 1;
            }
        }
    }

    // HTTPエラーも処理し、取得失敗を「構成部品なし」と誤認しないようにする。
    // epochは選択変更ごとの世代番号。戻り値nullは古い応答の破棄、空配列は該当候補0件を表す。
    // 候補配列のプロパティに含まれるDBのNULLとは意味が異なる。
    // EclipseのJavaScript構文解析でも扱えるよう、非同期処理はPromiseチェーンで記述する。
    function fetchCandidates(mode, epoch) {
        var body = new URLSearchParams({
            mode: mode, componentSelectionFormat: "json-v1",
            partnumber: normalizeMasterValue(partnumberSelect.value, 50),
            productname: productnameSelect.value, colornumber: colornumberSelect.value
        });
        return fetch(config.url, {
            method: "POST", headers: { "Content-Type": "application/x-www-form-urlencoded; charset=UTF-8" },
            body: body.toString(), signal: controller.signal
        }).then(function(response) {
            if (!response.ok) throw new Error("構成部品情報の取得に失敗しました。品番を選び直してください。");
            return response.json();
        }).then(function(data) {
            if (epoch !== generation) return null;
            if (!Array.isArray(data)) throw new Error("構成部品情報の応答形式が不正です。");
            return data;
        });
    }

    // 品番から品名候補を取得する。NULL候補も有効な選択として次へ進める。
    function loadProductName(epoch, restore) {
        if (!partnumberSelect.value) return Promise.resolve();
        return fetchCandidates("getProductName", epoch).then(function(data) {
            if (data === null) return;
            fillOptions(productnameSelect, data, "productname", "品名", restore.product, restore.legacy);
            // 後続のカラー・構成部品取得の完了まで、呼び出し元へ同じPromiseを返して待つ。
            if (productnameSelect.value !== "") return loadColorNumber(epoch, restore);
        });
    }

    // 品番＋品名でカラーを絞り込む。未選択だけを止め、NULLや空文字の選択は許可する。
    function loadColorNumber(epoch, restore) {
        if (!productnameSelect.value) return Promise.resolve();
        return fetchCandidates("getColorNumber", epoch).then(function(data) {
            if (data === null) return;
            fillOptions(colornumberSelect, data, "colornumber", "カラー", restore.color, restore.legacy);
            if (colornumberSelect.value !== "" && !restore.preserveComponents) {
                return loadComponentInfo(epoch);
            }
        });
    }

    // NULLと未設定だけを空欄にし、員数0や文字列の実値は維持する。
    function valueOrEmpty(value) {
        return value === null || value === undefined ? "" : value;
    }

    // 品番＋品名＋カラーの選択が完了した時点で、A～Oの構成部品と員数を自動反映する。
    function loadComponentInfo(epoch) {
        if (!colornumberSelect.value) return Promise.resolve();
        return fetchCandidates("getComponentInfo", epoch).then(function(data) {
            if (data === null) return;
            // 対応しない区分や重複区分は黙って上書きせず、登録前にマスタ確認を促す。
            var labels = new Set();
            data.forEach(function(item) {
                if (!/^[A-O]$/.test(item.columnlabel) || labels.has(item.columnlabel)
                        || item.columnlabel.charCodeAt(0) - 65 >= document.getElementsByName("componentpartnumber").length) {
                    throw new Error("構成部品の区分に不正または重複があります。マスタを確認してください。");
                }
                labels.add(item.columnlabel);
            });
            clearComponents();
            data.forEach(function(item) {
                var index = item.columnlabel.charCodeAt(0) - 65;
                document.getElementsByName("componentpartnumber")[index].value = valueOrEmpty(item.componentpartnumber);
                document.getElementsByName("componentproductname")[index].value = valueOrEmpty(item.componentproductname);
                // 員数0も取得値として保持し、空欄へ変換しない。
                document.getElementsByName("quantity")[index].value = valueOrEmpty(item.quantity);
            });
            config.onComponentsChanged();
            colornumberSelect.setCustomValidity(data.length === 0 ? "構成部品が登録されていません。" : "");
        });
    }

    // 上位項目の変更で下位候補をリセットし、通信をまとめて管理する。
    function refresh(level, restore) {
        restore = restore || {};
        // 中断だけでは完了済み応答を除外できないため、世代番号による確認も併用する。
        var epoch = ++generation;
        if (controller) controller.abort();
        controller = new AbortController();
        productnameSelect.setCustomValidity("");
        colornumberSelect.setCustomValidity("");
        if (level === "part") resetSelect(productnameSelect, "品名");
        if (level !== "color") resetSelect(colornumberSelect, "ｶﾗｰﾅﾝﾊﾞｰ");
        if (!restore.preserveComponents) clearComponents();
        setLoading(true);
        function finishLoading() {
            // 古い通信の終了処理で、最新の取得中に保存ボタンを有効化しない。
            if (epoch === generation) setLoading(false);
        }
        // Promise内で呼び出し、入力検査などの同期例外も通信エラーと同じ終了処理へ渡す。
        return Promise.resolve().then(function() {
            if (epoch !== generation) return;
            if (level === "part") return loadProductName(epoch, restore);
            if (level === "product") return loadColorNumber(epoch, restore);
            return loadComponentInfo(epoch);
        }).then(function() {
            finishLoading();
        }, function(error) {
            try {
                if (epoch !== generation || error.name === "AbortError") return;
                if (!restore.preserveComponents) clearComponents();
                colornumberSelect.setCustomValidity(error.message);
            } finally {
                finishLoading();
            }
        });
    }

    partnumberSelect.addEventListener("change", function() { refresh("part"); });
    productnameSelect.addEventListener("change", function() { refresh("product"); });
    colornumberSelect.addEventListener("change", function() { refresh("color"); });

    // 更新・差し戻しでは保存済みの明細を再取得で上書きしない。選択値だけを復元する。
    var product = document.getElementById("selectedProductname");
    var color = document.getElementById("selectedColornumber");
    var preserveComponents = Array.from(document.getElementsByName("componentpartnumber"))
            .some(function(input) { return input.value !== ""; });
    return refresh("part", {
        product: product && product.dataset.restore === "true" ? product.value : undefined,
        color: color && color.dataset.restore === "true" ? color.value : undefined,
        legacy: !!product && product.dataset.legacy === "true", preserveComponents: preserveComponents
    });
}
