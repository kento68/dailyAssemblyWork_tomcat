package model;

import java.io.Serializable;

/*
 * 初物・終物確認情報を表すモデル。
 * 製品外観・組立仕様・梱包仕様の確認結果、作業者、確認者を保持する。
 */
public class FinalInspectionInfo implements Serializable {

    private int id;
    private int baseworkinfoId; // 親ID

    private String productappearanceInitialCheck;   // 製品外観：初物確認
    private String productappearanceInitialWorker;  // 製品外観：初物作業者
    private String productappearanceInitialChecker; // 製品外観：初物確認者

    private String productappearanceFinalCheck;     // 製品外観：終物確認
    private String productappearanceFinalWorker;    // 製品外観：終物作業者
    private String productappearanceFinalChecker;   // 製品外観：終物確認者
    
    private String assemblyspecificationInitialCheck;   // 組立仕様：初物確認
    private String assemblyspecificationInitialWorker;  // 組立仕様：初物作業者
    private String assemblyspecificationInitialChecker; // 組立仕様：初物確認者

    private String assemblyspecificationFinalCheck;     // 組立仕様：終物確認
    private String assemblyspecificationFinalWorker;    // 組立仕様：終物作業者
    private String assemblyspecificationFinalChecker;   // 組立仕様：終物確認者
    
    private String packingspecificationInitialCheck;   // 梱包仕様：初物確認
    private String packingspecificationInitialWorker;  // 梱包仕様：初物作業者
    private String packingspecificationInitialChecker; // 梱包仕様：初物確認者

    private String packingspecificationFinalCheck;     // 梱包仕様：終物確認
    private String packingspecificationFinalWorker;    // 梱包仕様：終物作業者
    private String packingspecificationFinalChecker;   // 梱包仕様：終物確認者
    
    public FinalInspectionInfo() {
    }

    public FinalInspectionInfo(
            int baseworkinfoId,

            String productappearanceInitialCheck,
            String productappearanceInitialWorker,
            String productappearanceInitialChecker,
            String productappearanceFinalCheck,
            String productappearanceFinalWorker,
            String productappearanceFinalChecker,

            String assemblyspecificationInitialCheck,
            String assemblyspecificationInitialWorker,
            String assemblyspecificationInitialChecker,
            String assemblyspecificationFinalCheck,
            String assemblyspecificationFinalWorker,
            String assemblyspecificationFinalChecker,

            String packingspecificationInitialCheck,
            String packingspecificationInitialWorker,
            String packingspecificationInitialChecker,
            String packingspecificationFinalCheck,
            String packingspecificationFinalWorker,
            String packingspecificationFinalChecker
    ) {
        this.baseworkinfoId = baseworkinfoId;

        this.productappearanceInitialCheck = productappearanceInitialCheck;
        this.productappearanceInitialWorker = productappearanceInitialWorker;
        this.productappearanceInitialChecker = productappearanceInitialChecker;
        this.productappearanceFinalCheck = productappearanceFinalCheck;
        this.productappearanceFinalWorker = productappearanceFinalWorker;
        this.productappearanceFinalChecker = productappearanceFinalChecker;

        this.assemblyspecificationInitialCheck = assemblyspecificationInitialCheck;
        this.assemblyspecificationInitialWorker = assemblyspecificationInitialWorker;
        this.assemblyspecificationInitialChecker = assemblyspecificationInitialChecker;
        this.assemblyspecificationFinalCheck = assemblyspecificationFinalCheck;
        this.assemblyspecificationFinalWorker = assemblyspecificationFinalWorker;
        this.assemblyspecificationFinalChecker = assemblyspecificationFinalChecker;

        this.packingspecificationInitialCheck = packingspecificationInitialCheck;
        this.packingspecificationInitialWorker = packingspecificationInitialWorker;
        this.packingspecificationInitialChecker = packingspecificationInitialChecker;
        this.packingspecificationFinalCheck = packingspecificationFinalCheck;
        this.packingspecificationFinalWorker = packingspecificationFinalWorker;
        this.packingspecificationFinalChecker = packingspecificationFinalChecker;
    }


    /*
     * ==================================================
     * SELECT / UPDATE用コンストラクタ
     * ==================================================
     */
    public FinalInspectionInfo(
            int id,
            int baseworkinfoId,

            String productappearanceInitialCheck,
            String productappearanceInitialWorker,
            String productappearanceInitialChecker,
            String productappearanceFinalCheck,
            String productappearanceFinalWorker,
            String productappearanceFinalChecker,

            String assemblyspecificationInitialCheck,
            String assemblyspecificationInitialWorker,
            String assemblyspecificationInitialChecker,
            String assemblyspecificationFinalCheck,
            String assemblyspecificationFinalWorker,
            String assemblyspecificationFinalChecker,

            String packingspecificationInitialCheck,
            String packingspecificationInitialWorker,
            String packingspecificationInitialChecker,
            String packingspecificationFinalCheck,
            String packingspecificationFinalWorker,
            String packingspecificationFinalChecker
    ) {
        this(
                baseworkinfoId,

                productappearanceInitialCheck,
                productappearanceInitialWorker,
                productappearanceInitialChecker,
                productappearanceFinalCheck,
                productappearanceFinalWorker,
                productappearanceFinalChecker,

                assemblyspecificationInitialCheck,
                assemblyspecificationInitialWorker,
                assemblyspecificationInitialChecker,
                assemblyspecificationFinalCheck,
                assemblyspecificationFinalWorker,
                assemblyspecificationFinalChecker,

                packingspecificationInitialCheck,
                packingspecificationInitialWorker,
                packingspecificationInitialChecker,
                packingspecificationFinalCheck,
                packingspecificationFinalWorker,
                packingspecificationFinalChecker
        );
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

	public String getProductappearanceInitialCheck() {
		return productappearanceInitialCheck;
	}

	public void setProductappearanceInitialCheck(String productappearanceInitialCheck) {
		this.productappearanceInitialCheck = productappearanceInitialCheck;
	}

	public String getProductappearanceInitialWorker() {
		return productappearanceInitialWorker;
	}

	public void setProductappearanceInitialWorker(String productappearanceInitialWorker) {
		this.productappearanceInitialWorker = productappearanceInitialWorker;
	}

	public String getProductappearanceInitialChecker() {
		return productappearanceInitialChecker;
	}

	public void setProductappearanceInitialChecker(String productappearanceInitialChecker) {
		this.productappearanceInitialChecker = productappearanceInitialChecker;
	}

	public String getProductappearanceFinalCheck() {
		return productappearanceFinalCheck;
	}

	public void setProductappearanceFinalCheck(String productappearanceFinalCheck) {
		this.productappearanceFinalCheck = productappearanceFinalCheck;
	}

	public String getProductappearanceFinalWorker() {
		return productappearanceFinalWorker;
	}

	public void setProductappearanceFinalWorker(String productappearanceFinalWorker) {
		this.productappearanceFinalWorker = productappearanceFinalWorker;
	}

	public String getProductappearanceFinalChecker() {
		return productappearanceFinalChecker;
	}

	public void setProductappearanceFinalChecker(String productappearanceFinalChecker) {
		this.productappearanceFinalChecker = productappearanceFinalChecker;
	}

	public String getAssemblyspecificationInitialCheck() {
		return assemblyspecificationInitialCheck;
	}

	public void setAssemblyspecificationInitialCheck(String assemblyspecificationInitialCheck) {
		this.assemblyspecificationInitialCheck = assemblyspecificationInitialCheck;
	}

	public String getAssemblyspecificationInitialWorker() {
		return assemblyspecificationInitialWorker;
	}

	public void setAssemblyspecificationInitialWorker(String assemblyspecificationInitialWorker) {
		this.assemblyspecificationInitialWorker = assemblyspecificationInitialWorker;
	}

	public String getAssemblyspecificationInitialChecker() {
		return assemblyspecificationInitialChecker;
	}

	public void setAssemblyspecificationInitialChecker(String assemblyspecificationInitialChecker) {
		this.assemblyspecificationInitialChecker = assemblyspecificationInitialChecker;
	}

	public String getAssemblyspecificationFinalCheck() {
		return assemblyspecificationFinalCheck;
	}

	public void setAssemblyspecificationFinalCheck(String assemblyspecificationFinalCheck) {
		this.assemblyspecificationFinalCheck = assemblyspecificationFinalCheck;
	}

	public String getAssemblyspecificationFinalWorker() {
		return assemblyspecificationFinalWorker;
	}

	public void setAssemblyspecificationFinalWorker(String assemblyspecificationFinalWorker) {
		this.assemblyspecificationFinalWorker = assemblyspecificationFinalWorker;
	}

	public String getAssemblyspecificationFinalChecker() {
		return assemblyspecificationFinalChecker;
	}

	public void setAssemblyspecificationFinalChecker(String assemblyspecificationFinalChecker) {
		this.assemblyspecificationFinalChecker = assemblyspecificationFinalChecker;
	}

	public String getPackingspecificationInitialCheck() {
		return packingspecificationInitialCheck;
	}

	public void setPackingspecificationInitialCheck(String packingspecificationInitialCheck) {
		this.packingspecificationInitialCheck = packingspecificationInitialCheck;
	}

	public String getPackingspecificationInitialWorker() {
		return packingspecificationInitialWorker;
	}

	public void setPackingspecificationInitialWorker(String packingspecificationInitialWorker) {
		this.packingspecificationInitialWorker = packingspecificationInitialWorker;
	}

	public String getPackingspecificationInitialChecker() {
		return packingspecificationInitialChecker;
	}

	public void setPackingspecificationInitialChecker(String packingspecificationInitialChecker) {
		this.packingspecificationInitialChecker = packingspecificationInitialChecker;
	}

	public String getPackingspecificationFinalCheck() {
		return packingspecificationFinalCheck;
	}

	public void setPackingspecificationFinalCheck(String packingspecificationFinalCheck) {
		this.packingspecificationFinalCheck = packingspecificationFinalCheck;
	}

	public String getPackingspecificationFinalWorker() {
		return packingspecificationFinalWorker;
	}

	public void setPackingspecificationFinalWorker(String packingspecificationFinalWorker) {
		this.packingspecificationFinalWorker = packingspecificationFinalWorker;
	}

	public String getPackingspecificationFinalChecker() {
		return packingspecificationFinalChecker;
	}

	public void setPackingspecificationFinalChecker(String packingspecificationFinalChecker) {
		this.packingspecificationFinalChecker = packingspecificationFinalChecker;
	}
    
    
}
