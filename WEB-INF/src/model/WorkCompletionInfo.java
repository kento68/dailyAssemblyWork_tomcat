package model;

import java.io.Serializable;

/*
 * 組立日報の「⑥ 作業終了後 数量確認」1行分を表すモデル。
 * A～O列ごとの良品数・不良数・残数・補充数量・合計・確認欄を保持する。
 */
public class WorkCompletionInfo implements Serializable {

    private int id;
    private int baseworkinfoId; // 親ID

    private String columnlabel; // 構成部品の区分A～O（DBのcolumnlabel、画面の列と対応）

    private int goodquantity; // 良品数
    private int defectivequantity; // 不良数
    private int remainingquantity; // 残数
    private int replenishmentquantity; // ⑤補充数量：DBのreplenishmentquantity。未入力・旧データは0
    private int total; // ⑥数量確認：出来高数×部品員数の良品使用数（補充は払出総数の内訳。二重加算しない）

    private String quantityconfirmation; // 数量確認
    private String workconfirmation; // 作業確認

    public WorkCompletionInfo() {
    }

    public WorkCompletionInfo(
            int baseworkinfoId, String columnlabel,
            int goodquantity, int defectivequantity, int remainingquantity, int total,
            String quantityconfirmation, String workconfirmation
    ) {
        this.baseworkinfoId = baseworkinfoId;
        this.columnlabel = columnlabel;
        this.goodquantity = goodquantity;
        this.defectivequantity = defectivequantity;
        this.remainingquantity = remainingquantity;
        this.total = total;
        this.quantityconfirmation = quantityconfirmation;
        this.workconfirmation = workconfirmation;
    }

    public WorkCompletionInfo(
            int id, int baseworkinfoId, String columnlabel,
            int goodquantity, int defectivequantity, int remainingquantity, int total,
            String quantityconfirmation, String workconfirmation
    ) {
        this(baseworkinfoId, columnlabel, goodquantity, defectivequantity, remainingquantity, total,
                quantityconfirmation, workconfirmation);
        this.id = id;
    }

    public int getId() {
        return id;
    }

    public int getBaseworkinfoId() {
        return baseworkinfoId;
    }

    public String getColumnlabel() {
        return columnlabel;
    }

    public int getGoodquantity() {
        return goodquantity;
    }

    public int getDefectivequantity() {
        return defectivequantity;
    }

    public int getRemainingquantity() {
        return remainingquantity;
    }

    /** 区分別の補充数量を返す。 */
    public int getReplenishmentquantity() {
        return replenishmentquantity;
    }

    /** 検証済みの補充数量を保存・再表示用に設定する。 */
    public void setReplenishmentquantity(int replenishmentquantity) {
        this.replenishmentquantity = replenishmentquantity;
    }

    public int getTotal() {
        return total;
    }

    public String getQuantityconfirmation() {
        return quantityconfirmation;
    }

    public String getWorkconfirmation() {
        return workconfirmation;
    }

    public void setId(int id) {
        this.id = id;
    }

    public void setBaseworkinfoId(int baseworkinfoId) {
        this.baseworkinfoId = baseworkinfoId;
    }

    public void setColumnlabel(String columnlabel) {
        this.columnlabel = columnlabel;
    }

    public void setGoodquantity(int goodquantity) {
        this.goodquantity = goodquantity;
    }

    public void setDefectivequantity(int defectivequantity) {
        this.defectivequantity = defectivequantity;
    }

    public void setRemainingquantity(int remainingquantity) {
        this.remainingquantity = remainingquantity;
    }

    public void setTotal(int total) {
        this.total = total;
    }

    public void setQuantityconfirmation(String quantityconfirmation) {
        this.quantityconfirmation = quantityconfirmation;
    }

    public void setWorkconfirmation(String workconfirmation) {
        this.workconfirmation = workconfirmation;
    }
}
