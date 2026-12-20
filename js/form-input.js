/*
 * 3つの入力画面で共通の使用文字チェック。
 * 不正文字を黙って削除して別の品番・数値にせず、既存の入力エラー表示で修正を促す。
 */
function validateSafeInputs(form) {
    let valid = true;
    form.querySelectorAll("input[type='text'], input[type='number'], textarea").forEach(function(input) {
        if (input.disabled) return;
        const normalized = normalizeFormValue(input.value);
        const invalid = /[<>＜＞"'`\\;&|\u0000-\u001f\u007f]/.test(normalized);
        // このチェックが付けたエラーだけを解除し、他の必須・整合チェックの結果は維持する。
        if (invalid) {
            input.setCustomValidity("使用できない文字が含まれています。");
            input.dataset.invalidCharacters = "true";
            valid = false;
        } else if (input.dataset.invalidCharacters) {
            input.setCustomValidity("");
            delete input.dataset.invalidCharacters;
        }
    });
    if (!valid) form.reportValidity();
    return valid;
}

// 再入力で禁止文字を解消した時点でエラーを解除し、直した項目が送信を妨げないようにする。
document.addEventListener("input", function(event) {
    const input = event.target;
    if (input.dataset && input.dataset.invalidCharacters) {
        input.setCustomValidity("");
        delete input.dataset.invalidCharacters;
    }
});

/**
 * サーバー検証で差し戻された日報の入力値を復元する。
 * 数値化前の文字列をJSONで受け取り、疎な明細は各表の区分ラベルでA～Oへ戻す。
 */
function restoreRejectedDailyInput(form, values) {
    if (!values) return;
    const preparation = ["componentpartnumber", "componentproductname", "quantity", "requiredissuequantity",
        "lotno", "issuedquantity", "requiredissuequantityconfirmation"];
    const completion = ["goodquantity", "defectivequantity", "remainingquantity", "replenishmentquantity", "total",
        "quantityconfirmation", "consistencyconfirmation", "workconfirmation"];
    Object.entries(values).forEach(function([name, items]) {
        if (["preparationcolumnlabel", "defectcolumnlabel", "completioncolumnlabel"].includes(name)) return;
        if (name === "productname" || name === "colornumber") {
            const hidden = document.getElementById(name === "productname" ? "selectedProductname" : "selectedColornumber");
            if (hidden) {
                hidden.value = items[0] || "";
                hidden.dataset.restore = "true";
                hidden.dataset.legacy = "false";
            }
            return;
        }
        const controls = Array.from(form.elements).filter(function(control) {
            return control.name === name && !["button", "submit"].includes(control.type);
        });
        const labelName = preparation.includes(name) ? "preparationcolumnlabel"
                : completion.includes(name) ? "completioncolumnlabel"
                : name.startsWith("numberdefects") ? "defectcolumnlabel" : null;
        items.forEach(function(value, index) {
            if (labelName) {
                const label = normalizeFormValue((values[labelName] || [])[index] || "");
                index = /^[A-O]$/.test(label) ? label.charCodeAt(0) - 65 : -1;
            }
            if (controls[0] && ["radio", "checkbox"].includes(controls[0].type)) {
                controls.forEach(function(control) { control.checked = items.includes(control.value); });
            } else if (controls[index]) {
                // 作業者の選択肢も保存前と同じ正規化名を使用し、全角・空白を含む差し戻しでも選択を保持する。
                controls[index].value = /^workworker[1-5]$/.test(name)
                        ? normalizeFormValue(value) : value == null ? "" : value;
            }
        });
    });
}
