package model;

import java.io.Serializable;

/*
 * 組立日報の「④ 作業前準備」1行分を表すモデル。
 * A～O列ごとの構成部品、員数、払出数、確認欄を保持する。
 */
public class WorkPreparationInfo implements Serializable {

    private int id;
    private int baseworkinfoId; // 親ID

    private String columnlabel; // 構成部品の区分A～O（DBのcolumnlabel、画面の列と対応）

    private String componentpartnumber; // 構成品番
    private String componentproductname; // 構成品名
    private int quantity; // 員数
    private int requiredissuequantity; // 払出必要数
    private String lotno; // ロットNo
    private int issuedquantity; // 払出数量
    private String requiredissuequantityconfirmation; // 払出必要数確認

    public WorkPreparationInfo() {
    }

    public WorkPreparationInfo(
            int baseworkinfoId, String columnlabel,
            String componentpartnumber,String componentproductname,
            int quantity, int requiredissuequantity, String lotno, int issuedquantity,
            String requiredissuequantityconfirmation
    ) {
        this.baseworkinfoId = baseworkinfoId;
        this.columnlabel = columnlabel;
        this.componentpartnumber = componentpartnumber;
        this.componentproductname = componentproductname;
        this.quantity = quantity;
        this.requiredissuequantity = requiredissuequantity;
        this.lotno = lotno;
        this.issuedquantity = issuedquantity;
        this.requiredissuequantityconfirmation = requiredissuequantityconfirmation;
    }

    public WorkPreparationInfo(
            int id, int baseworkinfoId, String columnlabel,
            String componentpartnumber,String componentproductname,
            int quantity, int requiredissuequantity, String lotno, int issuedquantity,
            String requiredissuequantityconfirmation
    ) {
        this(baseworkinfoId, columnlabel, componentpartnumber, componentproductname, 
        	quantity, requiredissuequantity, lotno, issuedquantity, requiredissuequantityconfirmation);
        this.id = id;
    }

	public int getId() {
		return id;
	}

	public void setId(int id) {
		this.id = id;
	}

	public int getBaseworkinfoId() {
		return baseworkinfoId;
	}

	public void setBaseworkinfoId(int baseworkinfoId) {
		this.baseworkinfoId = baseworkinfoId;
	}

	public String getColumnlabel() {
		return columnlabel;
	}

	public void setColumnlabel(String columnlabel) {
		this.columnlabel = columnlabel;
	}

	public String getComponentpartnumber() {
		return componentpartnumber;
	}

	public void setComponentpartnumber(String componentpartnumber) {
		this.componentpartnumber = componentpartnumber;
	}

	public String getComponentproductname() {
		return componentproductname;
	}

	public void setComponentproductname(String componentproductname) {
		this.componentproductname = componentproductname;
	}

	public int getQuantity() {
		return quantity;
	}

	public void setQuantity(int quantity) {
		this.quantity = quantity;
	}

	public int getRequiredissuequantity() {
		return requiredissuequantity;
	}

	public void setRequiredissuequantity(int requiredissuequantity) {
		this.requiredissuequantity = requiredissuequantity;
	}

	public String getLotno() {
		return lotno;
	}

	public void setLotno(String lotno) {
		this.lotno = lotno;
	}

	public int getIssuedquantity() {
		return issuedquantity;
	}

	public void setIssuedquantity(int issuedquantity) {
		this.issuedquantity = issuedquantity;
	}

	public String getRequiredissuequantityconfirmation() {
		return requiredissuequantityconfirmation;
	}

	public void setRequiredissuequantityconfirmation(String requiredissuequantityconfirmation) {
		this.requiredissuequantityconfirmation = requiredissuequantityconfirmation;
	}
 
}
