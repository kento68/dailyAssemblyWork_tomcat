package model;

/*
 * 名前マスタの1行分を表すモデル。
 * ユーザーID、部署、名前、PIN、権限、状態を保持し、日報フォームの作業者プルダウンにも利用する。
 */
public class UserInfo {

    private int id;
    private String userid;//ﾕｰｻﾞID
    private String department;//部署
    private String name;//名前(担当者)
    private String pin;//ﾊﾟｽﾜｰﾄﾞ
    private String authority;//権限
    private String condition;//状態
    
	public UserInfo(){}
	public UserInfo(String userid,String department,String name,String pin,String authority,String condition){
		
        this.userid = userid;
        this.department = department;
        this.name = name;
        this.pin = pin;
        this.authority = authority;
        this.condition = condition;
	}
	public UserInfo(int id, String userid,String department,String name,String pin,String authority,String condition){
		this(userid, department, name, pin, authority, condition);
		
		this.id=id;
	}
	public int getId() {
		return id;
	}
	public String getUserid() {
		return userid;
	}
	public void setUserid(String userid) {
		this.userid = userid;
	}
	public String getDepartment() {
		return department;
	}
	public void setDepartment(String department) {
		this.department = department;
	}
	public String getName() {
		return name;
	}
	public void setName(String name) {
		this.name = name;
	}
	public String getPin() {
		return pin;
	}
	public void setPin(String pin) {
		this.pin = pin;
	}
	public String getAuthority() {
		return authority;
	}
	public void setAuthority(String authority) {
		this.authority = authority;
	}
	public String getCondition() {
		return condition;
	}
	public void setCondition(String condition) {
		this.condition = condition;
	}
}
