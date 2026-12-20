package model;

import java.io.Serializable;

/*
 * 構成部品マスタの1行分を表すモデル。
 * 品番・品名・カラーに紐づくA～O列の構成部品と員数を保持する。
 */
public class ProductComponentInfo implements Serializable {

    private int id;
    private String columnlabel;             // 構成部品の区分A～O（DBのcolumnlabel、画面の列と対応）

    private String partnumber;              // 品番
    private String productname;             // 品名
    private String colornumber;             // ｶﾗｰﾅﾝﾊﾞｰ

    private String componentpartnumber;     // 構成品番
    private String componentproductname;    // 構成品名
    private int quantity;                   // 員数

    public ProductComponentInfo() {
    }

    /*
     * ==================================================
     * INSERT用コンストラクタ
     * ==================================================
     */
    public ProductComponentInfo(
            String partnumber,
            String productname,
            String colornumber,
            String columnlabel,
            String componentpartnumber,
            String componentproductname,
            int quantity
    ) {
        this.partnumber = partnumber;
        this.productname = productname;
        this.colornumber = colornumber;
        this.columnlabel = columnlabel;
        this.componentpartnumber = componentpartnumber;
        this.componentproductname = componentproductname;
        this.quantity = quantity;
    }

    /*
     * ==================================================
     * SELECT / UPDATE用コンストラクタ
     * ==================================================
     */
    public ProductComponentInfo(
            int id,
            String partnumber,
            String productname,
            String colornumber,
            String columnlabel,
            String componentpartnumber,
            String componentproductname,
            int quantity
    ) {
        this(
                partnumber,
                productname,
                colornumber,
                columnlabel,
                componentpartnumber,
                componentproductname,
                quantity
        );
        this.id = id;
    }

    public int getId() {
        return id;
    }

    public String getPartnumber() {
        return partnumber;
    }

    public String getProductname() {
        return productname;
    }

    public String getColornumber() {
        return colornumber;
    }

    public String getColumnlabel() {
        return columnlabel;
    }

    public String getComponentpartnumber() {
        return componentpartnumber;
    }

    public String getComponentproductname() {
        return componentproductname;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setId(int id) {
        this.id = id;
    }

    public void setPartnumber(String partnumber) {
        this.partnumber = partnumber;
    }

    public void setProductname(String productname) {
        this.productname = productname;
    }

    public void setColornumber(String colornumber) {
        this.colornumber = colornumber;
    }

    public void setColumnlabel(String columnlabel) {
        this.columnlabel = columnlabel;
    }

    public void setComponentpartnumber(String componentpartnumber) {
        this.componentpartnumber = componentpartnumber;
    }

    public void setComponentproductname(String componentproductname) {
        this.componentproductname = componentproductname;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }
}
