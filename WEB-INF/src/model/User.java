package model;

import java.io.Serializable;

/*
 * ログイン処理で使うユーザー情報モデル。
 * 画面入力された名前とPINを一時的に保持する。
 */
public class User implements Serializable {
	  private String name; // ユーザー名
	  private String pass; // パスワード
	  private String authority; // 権限

	  public User() {
	  }

	  public User(String name, String pass) {
	    this.name = name;
	    this.pass = pass;
	  }

	  public User(String name, String pass, String authority) {
	    this.name = name;
	    this.pass = pass;
	    this.authority = authority;
	  }

	  public String getName() {
	    return name;
	  }

	  public String getPass() {
	    return pass;
	  }

	  public String getAuthority() {
	    return authority;
	  }
}
