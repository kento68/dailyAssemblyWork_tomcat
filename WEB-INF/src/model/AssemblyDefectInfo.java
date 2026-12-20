package model;

import java.io.Serializable;

/*
 * 組立日報の「⑤ 組立不良」1行分を表すモデル。
 * A～O列ごとに、原不良/加工不良の分類コードと不良数を保持する。
 */
public class AssemblyDefectInfo implements Serializable {

    private int id;
    private int baseworkinfoId; // 親ID
    private String columnlabel; // 構成部品の区分A～O（DBのcolumnlabel、画面の列と対応）

    private String defectclassificationcodeA1; // 不良分類コードA1
    private int numberdefectsA1; // 不良数A1
    private String defectclassificationcodeA2; // 不良分類コードA2
    private int numberdefectsA2; // 不良数A2
    private String defectclassificationcodeA3; // 不良分類コードA3
    private int numberdefectsA3; // 不良数A3

    private String defectclassificationcodeB1; // 不良分類コードB1
    private int numberdefectsB1; // 不良数B1
    private String defectclassificationcodeB2; // 不良分類コードB2
    private int numberdefectsB2; // 不良数B2
    private String defectclassificationcodeB3; // 不良分類コードB3
    private int numberdefectsB3; // 不良数B3

    public AssemblyDefectInfo() {
    }

    public AssemblyDefectInfo(
            int baseworkinfoId,String columnlabel,
            String defectclassificationcodeA1, int numberdefectsA1,
            String defectclassificationcodeA2, int numberdefectsA2,
            String defectclassificationcodeA3, int numberdefectsA3,
            String defectclassificationcodeB1, int numberdefectsB1,
            String defectclassificationcodeB2, int numberdefectsB2,
            String defectclassificationcodeB3, int numberdefectsB3
    ) {
        this.baseworkinfoId = baseworkinfoId;
        this.columnlabel = columnlabel;

        this.defectclassificationcodeA1 = defectclassificationcodeA1;
        this.numberdefectsA1 = numberdefectsA1;
        this.defectclassificationcodeA2 = defectclassificationcodeA2;
        this.numberdefectsA2 = numberdefectsA2;
        this.defectclassificationcodeA3 = defectclassificationcodeA3;
        this.numberdefectsA3 = numberdefectsA3;

        this.defectclassificationcodeB1 = defectclassificationcodeB1;
        this.numberdefectsB1 = numberdefectsB1;
        this.defectclassificationcodeB2 = defectclassificationcodeB2;
        this.numberdefectsB2 = numberdefectsB2;
        this.defectclassificationcodeB3 = defectclassificationcodeB3;
        this.numberdefectsB3 = numberdefectsB3;
    }

    public AssemblyDefectInfo(
            int id, int baseworkinfoId,String columnlabel,
            String defectclassificationcodeA1, int numberdefectsA1,
            String defectclassificationcodeA2, int numberdefectsA2,
            String defectclassificationcodeA3, int numberdefectsA3,
            String defectclassificationcodeB1, int numberdefectsB1,
            String defectclassificationcodeB2, int numberdefectsB2,
            String defectclassificationcodeB3, int numberdefectsB3
    ) {
        this(baseworkinfoId,columnlabel,
                defectclassificationcodeA1, numberdefectsA1,
                defectclassificationcodeA2, numberdefectsA2,
                defectclassificationcodeA3, numberdefectsA3,
                defectclassificationcodeB1, numberdefectsB1,
                defectclassificationcodeB2, numberdefectsB2,
                defectclassificationcodeB3, numberdefectsB3);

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

	public String getDefectclassificationcodeA1() {
		return defectclassificationcodeA1;
	}

	public void setDefectclassificationcodeA1(String defectclassificationcodeA1) {
		this.defectclassificationcodeA1 = defectclassificationcodeA1;
	}

	public int getNumberdefectsA1() {
		return numberdefectsA1;
	}

	public void setNumberdefectsA1(int numberdefectsA1) {
		this.numberdefectsA1 = numberdefectsA1;
	}

	public String getDefectclassificationcodeA2() {
		return defectclassificationcodeA2;
	}

	public void setDefectclassificationcodeA2(String defectclassificationcodeA2) {
		this.defectclassificationcodeA2 = defectclassificationcodeA2;
	}

	public int getNumberdefectsA2() {
		return numberdefectsA2;
	}

	public void setNumberdefectsA2(int numberdefectsA2) {
		this.numberdefectsA2 = numberdefectsA2;
	}

	public String getDefectclassificationcodeA3() {
		return defectclassificationcodeA3;
	}

	public void setDefectclassificationcodeA3(String defectclassificationcodeA3) {
		this.defectclassificationcodeA3 = defectclassificationcodeA3;
	}

	public int getNumberdefectsA3() {
		return numberdefectsA3;
	}

	public void setNumberdefectsA3(int numberdefectsA3) {
		this.numberdefectsA3 = numberdefectsA3;
	}

	public String getDefectclassificationcodeB1() {
		return defectclassificationcodeB1;
	}

	public void setDefectclassificationcodeB1(String defectclassificationcodeB1) {
		this.defectclassificationcodeB1 = defectclassificationcodeB1;
	}

	public int getNumberdefectsB1() {
		return numberdefectsB1;
	}

	public void setNumberdefectsB1(int numberdefectsB1) {
		this.numberdefectsB1 = numberdefectsB1;
	}

	public String getDefectclassificationcodeB2() {
		return defectclassificationcodeB2;
	}

	public void setDefectclassificationcodeB2(String defectclassificationcodeB2) {
		this.defectclassificationcodeB2 = defectclassificationcodeB2;
	}

	public int getNumberdefectsB2() {
		return numberdefectsB2;
	}

	public void setNumberdefectsB2(int numberdefectsB2) {
		this.numberdefectsB2 = numberdefectsB2;
	}

	public String getDefectclassificationcodeB3() {
		return defectclassificationcodeB3;
	}

	public void setDefectclassificationcodeB3(String defectclassificationcodeB3) {
		this.defectclassificationcodeB3 = defectclassificationcodeB3;
	}

	public int getNumberdefectsB3() {
		return numberdefectsB3;
	}

	public void setNumberdefectsB3(int numberdefectsB3) {
		this.numberdefectsB3 = numberdefectsB3;
	}

}
