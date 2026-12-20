package dao;

import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;

import model.ProductComponentInfo;

/*
 * 構成部品マスタのDAO。
 * 品番・品名・カラー単位で区分別の構成部品をまとめて登録/検索/CSV出力する。日報画面はA～Oに対応する。
 */
public class ProductComponentDAO {
    // DAO内の接続・結果セットを共有するため公開操作を同期し、並行アクセスによる取り違えを防ぐ。

    private Connection db;
    private PreparedStatement ps;
    private ResultSet rs;

    // ------------------------------------------------------------
    // 処理概要：構成部品マスタの検索対象カラムを返す
    // 目的　　：通常検索、検索件数取得、検索ページ取得でLIKE条件を統一する
    // ------------------------------------------------------------
    private String[] getSearchColumns() {
        return new String[] {
                "partnumber",
                "productname",
                "colornumber",
                "columnlabel",
                "componentpartnumber",
                "componentproductname"
        };
    }

    // ------------------------------------------------------------
    // 処理概要：ResultSetの1行をProductComponentInfoへ変換する
    // 目的　　：一覧、検索、ページング取得で同じ詰め替え処理を使う
    // ------------------------------------------------------------
    private ProductComponentInfo createProductComponentInfo(ResultSet rs) throws SQLException {
        return new ProductComponentInfo(
                rs.getInt("id"),
                rs.getString("partnumber"),
                rs.getString("productname"),
                rs.getString("colornumber"),
                rs.getString("columnlabel"),
                rs.getString("componentpartnumber"),
                rs.getString("componentproductname"),
                rs.getInt("quantity")
        );
    }

    // JNDIでTomcatのDataSourceを取得する。各DAOで同じ jdbc/jsp を参照する。
    private void getConnection() throws NamingException, SQLException {
        this.db = openConnection();
    }

    // Ajaxが並行して到着しても接続を共有しないよう、呼び出し元で閉じる接続を返す。
    private Connection openConnection() throws NamingException, SQLException {
        Context context = new InitialContext();
        DataSource ds = (DataSource) context.lookup("java:comp/env/jdbc/jsp");
        return util.DatabaseTransaction.open(ds);
    }

    // DB関連リソースを閉じる共通後処理。finallyから必ず呼ぶ。
    private void disconnect() {
        // 例外時もResultSet・Statement・Connectionをそれぞれ解放する。保存中の実接続はTransactionが管理する。
        for (AutoCloseable resource : new AutoCloseable[] { rs, ps, db }) {
            if (resource == null) continue;
            try { resource.close(); } catch (Exception e) { e.printStackTrace(); }
        }
        rs = null;
        ps = null;
        db = null;
    }

    // 構成部品マスタを全件取得する。一覧画面では品番・品名・カラーでグループ化して表示する。
    public synchronized List<ProductComponentInfo> findAll() {

        List<ProductComponentInfo> productcomponentlist = new ArrayList<>();

        try {
            this.getConnection();

            ps = db.prepareStatement(
                    "SELECT * FROM productcomponentinfo ORDER BY partnumber ASC, columnlabel ASC, id ASC"
            );

            rs = ps.executeQuery();

            while (rs.next()) {

                int id = rs.getInt("id");

                String partnumber = rs.getString("partnumber");
                String productname = rs.getString("productname");
                String colornumber = rs.getString("colornumber");
                String columnlabel = rs.getString("columnlabel");

                String componentpartnumber = rs.getString("componentpartnumber");
                String componentproductname = rs.getString("componentproductname");
                int quantity = rs.getInt("quantity");

                ProductComponentInfo productcomponentinfo = new ProductComponentInfo(
                        id,
                        partnumber,
                        productname,
                        colornumber,
                        columnlabel,
                        componentpartnumber,
                        componentproductname,
                        quantity
                );

                productcomponentlist.add(productcomponentinfo);
            }

        } catch (SQLException e) {
            // 取得失敗を0件、保存失敗を成功と扱わず、上位のエラー処理・ロールバックへ渡す。
            throw new IllegalStateException("DB処理に失敗しました。", e);
        } catch (NamingException e) {
            // 取得失敗を0件、保存失敗を成功と扱わず、上位のエラー処理・ロールバックへ渡す。
            throw new IllegalStateException("DB処理に失敗しました。", e);
        } finally {
            this.disconnect();
        }

        return productcomponentlist;
    }

    // ------------------------------------------------------------
    // 処理概要：構成部品マスタ一覧の表示グループ件数を取得する
    // 目的　　：区分別の明細行数ではなく、品番・品名・カラーのグループ数でページ数を計算する
    // ------------------------------------------------------------
    public synchronized int countAllGroups() {
        int count = 0;

        try {
            this.getConnection();

            ps = db.prepareStatement(
                    "SELECT COUNT(*) FROM (" +
                    "SELECT partnumber, productname, colornumber " +
                    "FROM productcomponentinfo " +
                    "GROUP BY partnumber, productname, colornumber" +
                    ") grouped"
            );
            rs = ps.executeQuery();

            if (rs.next()) {
                count = rs.getInt(1);
            }

        } catch (SQLException | NamingException e) {
            // 取得失敗を0件、保存失敗を成功と扱わず、上位のエラー処理・ロールバックへ渡す。
            throw new IllegalStateException("DB処理に失敗しました。", e);
        } finally {
            this.disconnect();
        }

        return count;
    }

    // ------------------------------------------------------------
    // 処理概要：構成部品マスタ一覧を指定ページ分だけ取得する
    // 目的　　：画面表示行である品番・品名・カラー単位で25/50/100件表示にする
    // 注意点　：GROUP BYに含まれるNULLも結合できるよう、MySQLのNULL安全等価演算子を使う
    // ------------------------------------------------------------
    public synchronized List<ProductComponentInfo> findPage(int limit, int offset) {
        List<ProductComponentInfo> productcomponentlist = new ArrayList<>();

        try {
            this.getConnection();

            ps = db.prepareStatement(
                    "SELECT p.* FROM productcomponentinfo p " +
                    "INNER JOIN (" +
                    "SELECT partnumber, productname, colornumber " +
                    "FROM productcomponentinfo " +
                    "GROUP BY partnumber, productname, colornumber " +
                    "ORDER BY partnumber ASC, productname ASC, colornumber ASC " +
                    "LIMIT ? OFFSET ?" +
                    ") g ON p.partnumber <=> g.partnumber " +
                    "AND p.productname <=> g.productname " +
                    "AND p.colornumber <=> g.colornumber " +
                    "ORDER BY p.partnumber ASC, p.productname ASC, p.colornumber ASC, p.columnlabel ASC, p.id ASC"
            );
            ps.setInt(1, limit);
            ps.setInt(2, offset);
            rs = ps.executeQuery();

            while (rs.next()) {
                productcomponentlist.add(createProductComponentInfo(rs));
            }

        } catch (SQLException | NamingException e) {
            // 取得失敗を0件、保存失敗を成功と扱わず、上位のエラー処理・ロールバックへ渡す。
            throw new IllegalStateException("DB処理に失敗しました。", e);
        } finally {
            this.disconnect();
        }

        return productcomponentlist;
    }

    // ------------------------------------------------------------
    // 処理概要：検索条件に一致する構成部品マスタの表示グループ件数を取得する
    // 目的　　：検索中も画面の1行単位でページ数を計算する
    // ------------------------------------------------------------
    public synchronized int countSearchGroups(String search) {
        int count = 0;

        try {
            this.getConnection();

            String[] columns = getSearchColumns();
            StringBuilder sql = new StringBuilder();
            sql.append("SELECT COUNT(*) FROM (");
            sql.append("SELECT partnumber, productname, colornumber FROM productcomponentinfo WHERE ");
            sql.append(String.join(" LIKE ? OR ", columns)).append(" LIKE ? ");
            sql.append("GROUP BY partnumber, productname, colornumber");
            sql.append(") grouped");

            ps = db.prepareStatement(sql.toString());

            String pattern = "%" + search + "%";
            for (int i = 1; i <= columns.length; i++) {
                ps.setString(i, pattern);
            }

            rs = ps.executeQuery();

            if (rs.next()) {
                count = rs.getInt(1);
            }

        } catch (SQLException | NamingException e) {
            // 取得失敗を0件、保存失敗を成功と扱わず、上位のエラー処理・ロールバックへ渡す。
            throw new IllegalStateException("DB処理に失敗しました。", e);
        } finally {
            this.disconnect();
        }

        return count;
    }

    // ------------------------------------------------------------
    // 処理概要：検索条件に一致する構成部品マスタを指定ページ分だけ取得する
    // 目的　　：検索中も品番・品名・カラー単位のページングを維持する
    // 注意点　：品名・カラーなどがNULLでも、検索件数に含まれるグループを一覧から除外しない
    // ------------------------------------------------------------
    public synchronized List<ProductComponentInfo> searchPage(String search, int limit, int offset) {
        List<ProductComponentInfo> productcomponentlist = new ArrayList<>();

        try {
            this.getConnection();

            String[] columns = getSearchColumns();
            String where = String.join(" LIKE ? OR ", columns) + " LIKE ?";

            StringBuilder sql = new StringBuilder();
            sql.append("SELECT p.* FROM productcomponentinfo p ");
            sql.append("INNER JOIN (");
            sql.append("SELECT partnumber, productname, colornumber FROM productcomponentinfo WHERE ");
            sql.append(where).append(" ");
            sql.append("GROUP BY partnumber, productname, colornumber ");
            sql.append("ORDER BY partnumber ASC, productname ASC, colornumber ASC ");
            sql.append("LIMIT ? OFFSET ?");
            sql.append(") g ON p.partnumber <=> g.partnumber ");
            sql.append("AND p.productname <=> g.productname ");
            sql.append("AND p.colornumber <=> g.colornumber ");
            sql.append("ORDER BY p.partnumber ASC, p.productname ASC, p.colornumber ASC, p.columnlabel ASC, p.id ASC");

            ps = db.prepareStatement(sql.toString());

            String pattern = "%" + search + "%";
            for (int i = 1; i <= columns.length; i++) {
                ps.setString(i, pattern);
            }
            ps.setInt(columns.length + 1, limit);
            ps.setInt(columns.length + 2, offset);

            rs = ps.executeQuery();

            while (rs.next()) {
                productcomponentlist.add(createProductComponentInfo(rs));
            }

        } catch (SQLException | NamingException e) {
            // 取得失敗を0件、保存失敗を成功と扱わず、上位のエラー処理・ロールバックへ渡す。
            throw new IllegalStateException("DB処理に失敗しました。", e);
        } finally {
            this.disconnect();
        }

        return productcomponentlist;
    }

    // 構成部品マスタを1行登録する。各区分の構成部品を個別行として保存する。
    public synchronized boolean insertOne(ProductComponentInfo productcomponentinfo) {

        try {
            this.getConnection();

            ps = db.prepareStatement(
                    "INSERT INTO productcomponentinfo(" +
                    "partnumber,productname,colornumber,columnlabel," +
                    "componentpartnumber,componentproductname,quantity" +
                    ") VALUES(?,?,?,?,?,?,?)"
            );

            ps.setString(1, productcomponentinfo.getPartnumber());
            ps.setString(2, productcomponentinfo.getProductname());
            ps.setString(3, productcomponentinfo.getColornumber());
            ps.setString(4, productcomponentinfo.getColumnlabel());
            ps.setString(5, productcomponentinfo.getComponentpartnumber());
            ps.setString(6, productcomponentinfo.getComponentproductname());
            ps.setInt(7, productcomponentinfo.getQuantity());

            int result = ps.executeUpdate();

            if (result != 1) {
                return false;
            }

        } catch (SQLException e) {
            // 取得失敗を0件、保存失敗を成功と扱わず、上位のエラー処理・ロールバックへ渡す。
            throw new IllegalStateException("DB処理に失敗しました。", e);
        } catch (NamingException e) {
            // 取得失敗を0件、保存失敗を成功と扱わず、上位のエラー処理・ロールバックへ渡す。
            throw new IllegalStateException("DB処理に失敗しました。", e);
        } finally {
            this.disconnect();
        }

        return true;
    }


    // ID指定で構成部品マスタを1行取得する。代表IDからグループ情報をたどる入口にも使う。
    public synchronized ProductComponentInfo findOne(int id) {

        ProductComponentInfo productcomponentinfo = null;

        try {
            this.getConnection();

            ps = db.prepareStatement("SELECT * FROM productcomponentinfo WHERE id = ?");
            ps.setInt(1, id);
            rs = ps.executeQuery();

            if (rs.next()) {

                String partnumber = rs.getString("partnumber");
                String productname = rs.getString("productname");
                String colornumber = rs.getString("colornumber");
                String columnlabel = rs.getString("columnlabel");

                String componentpartnumber = rs.getString("componentpartnumber");
                String componentproductname = rs.getString("componentproductname");
                int quantity = rs.getInt("quantity");

                productcomponentinfo = new ProductComponentInfo(
                        id,
                        partnumber,
                        productname,
                        colornumber,
                        columnlabel,
                        componentpartnumber,
                        componentproductname,
                        quantity
                );
            }

        } catch (SQLException e) {
            // 取得失敗を0件、保存失敗を成功と扱わず、上位のエラー処理・ロールバックへ渡す。
            throw new IllegalStateException("DB処理に失敗しました。", e);
        } catch (NamingException e) {
            // 取得失敗を0件、保存失敗を成功と扱わず、上位のエラー処理・ロールバックへ渡す。
            throw new IllegalStateException("DB処理に失敗しました。", e);
        } finally {
            this.disconnect();
        }

        return productcomponentinfo;
    }
    
    // ID指定で構成部品1行を更新する。通常の画面更新はグループ削除後の再登録を使う。
    public synchronized boolean updateOne(ProductComponentInfo productcomponentinfo) {

        try {
            this.getConnection();

            ps = db.prepareStatement(
                    "UPDATE productcomponentinfo SET " +
                    "partnumber=?,productname=?,colornumber=?,columnlabel=?," +
                    "componentpartnumber=?,componentproductname=?,quantity=? " +
                    "WHERE id=?"
            );

            ps.setString(1, productcomponentinfo.getPartnumber());
            ps.setString(2, productcomponentinfo.getProductname());
            ps.setString(3, productcomponentinfo.getColornumber());
            ps.setString(4, productcomponentinfo.getColumnlabel());
            ps.setString(5, productcomponentinfo.getComponentpartnumber());
            ps.setString(6, productcomponentinfo.getComponentproductname());
            ps.setInt(7, productcomponentinfo.getQuantity());

            ps.setInt(8, productcomponentinfo.getId());

            int result = ps.executeUpdate();

            if (result != 1) {
                return false;
            }

        } catch (SQLException e) {
            // 取得失敗を0件、保存失敗を成功と扱わず、上位のエラー処理・ロールバックへ渡す。
            throw new IllegalStateException("DB処理に失敗しました。", e);
        } catch (NamingException e) {
            // 取得失敗を0件、保存失敗を成功と扱わず、上位のエラー処理・ロールバックへ渡す。
            throw new IllegalStateException("DB処理に失敗しました。", e);
        } finally {
            this.disconnect();
        }

        return true;
    }
    
    // 品番・品名・カラー・構成部品情報を部分一致検索する。
    public synchronized List<ProductComponentInfo> searchOne(String search) {

        List<ProductComponentInfo> productcomponentinfolist = new ArrayList<>();

        try {
            this.getConnection();

            String[] columns = {
                    "partnumber",
                    "productname",
                    "colornumber",
                    "columnlabel",
                    "componentpartnumber",
                    "componentproductname"
            };

            StringBuilder sql = new StringBuilder("SELECT * FROM productcomponentinfo WHERE ");
            sql.append(String.join(" LIKE ? OR ", columns)).append(" LIKE ?");
            sql.append(" ORDER BY partnumber ASC, columnlabel ASC, id ASC");

            ps = db.prepareStatement(sql.toString());

            String pattern = "%" + search + "%";
            for (int i = 1; i <= columns.length; i++) {
                ps.setString(i, pattern);
            }

            rs = ps.executeQuery();

            while (rs.next()) {

                int id = rs.getInt("id");

                String partnumber = rs.getString("partnumber");
                String productname = rs.getString("productname");
                String colornumber = rs.getString("colornumber");
                String columnlabel = rs.getString("columnlabel");

                String componentpartnumber = rs.getString("componentpartnumber");
                String componentproductname = rs.getString("componentproductname");
                int quantity = rs.getInt("quantity");

                ProductComponentInfo productcomponentinfo = new ProductComponentInfo(
                        id,
                        partnumber,
                        productname,
                        colornumber,
                        columnlabel,
                        componentpartnumber,
                        componentproductname,
                        quantity
                );

                productcomponentinfolist.add(productcomponentinfo);
            }

        } catch (SQLException | NamingException e) {
            // 取得失敗を0件、保存失敗を成功と扱わず、上位のエラー処理・ロールバックへ渡す。
            throw new IllegalStateException("DB処理に失敗しました。", e);
        } finally {
            this.disconnect();
        }

        return productcomponentinfolist;
    }
    
	// ID指定で1行だけ削除する低レベル処理。グループ削除にはdeleteGroupByRepresentativeIdを使う。
	public synchronized boolean deleteOne(int id){

		try{
			this.getConnection();
			ps=db.prepareStatement("DELETE FROM productcomponentinfo WHERE id=?");
			ps.setInt(1, id);
			int result=ps.executeUpdate();
			if(result != 1){
				return false;
			}
		}catch (SQLException e) {
            // 取得失敗を0件、保存失敗を成功と扱わず、上位のエラー処理・ロールバックへ渡す。
            throw new IllegalStateException("DB処理に失敗しました。", e);
        } catch (NamingException e) {
            // 取得失敗を0件、保存失敗を成功と扱わず、上位のエラー処理・ロールバックへ渡す。
            throw new IllegalStateException("DB処理に失敗しました。", e);
        }finally{
			this.disconnect();
		}
		return true;
	}

	// 一覧の代表IDから品番・品名・カラーを取得し、同じグループ全体を削除する。
	public synchronized boolean deleteGroupByRepresentativeId(int id) {
	    ProductComponentInfo productcomponentinfo = findOne(id);

	    if (productcomponentinfo == null) {
	        return false;
	    }

	    deleteByProduct(
	            productcomponentinfo.getPartnumber(),
	            productcomponentinfo.getProductname(),
	            productcomponentinfo.getColornumber()
	    );

	    return true;
	}
	
	// 日報フォームの品番プルダウン用に、重複しない品番だけを取得する。
	public synchronized List<ProductComponentInfo> selectPartNumber() {

	    List<ProductComponentInfo> partnumberList = new ArrayList<>();

	    try {
	        this.getConnection();

	        ps = db.prepareStatement(
	            "SELECT DISTINCT partnumber " +
	            "FROM productcomponentinfo " +
	            "WHERE partnumber IS NOT NULL " +
	            "AND partnumber <> '' " +
	            "ORDER BY partnumber ASC"
	        );

	        rs = ps.executeQuery();

	        while (rs.next()) {
	            ProductComponentInfo productcomponentinfo = new ProductComponentInfo();

	            productcomponentinfo.setPartnumber(rs.getString("partnumber"));

	            partnumberList.add(productcomponentinfo);
	        }

	    } catch (SQLException e) {
            // 取得失敗を0件、保存失敗を成功と扱わず、上位のエラー処理・ロールバックへ渡す。
            throw new IllegalStateException("DB処理に失敗しました。", e);
        } catch (NamingException e) {
            // 取得失敗を0件、保存失敗を成功と扱わず、上位のエラー処理・ロールバックへ渡す。
            throw new IllegalStateException("DB処理に失敗しました。", e);
        } finally {
	        this.disconnect();
	    }

	    return partnumberList;
	}
	
    // 選択された品番に紐づく品名候補を取得する。日報フォームのAjaxで使用する。
    public synchronized List<ProductComponentInfo> selectPartName(String partnumber) {
        List<ProductComponentInfo> productnameList = new ArrayList<>();
        String sql = "SELECT DISTINCT productname FROM productcomponentinfo "
                + "WHERE partnumber = ? ORDER BY productname ASC";

        // 選択変更による並行リクエストでも、この呼び出し専用の接続を使用する。
        try (Connection connection = openConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, partnumber);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    ProductComponentInfo item = new ProductComponentInfo();
                    item.setProductname(result.getString("productname"));
                    productnameList.add(item);
                }
            }
        } catch (SQLException | NamingException e) {
            // DB障害を空の候補として返さず、HTTPエラーとして画面へ伝える。
            throw new IllegalStateException("構成部品マスタの品名取得に失敗しました。", e);
        }
        return productnameList;
    }

    // 選択された品番・品名に紐づくカラー候補を取得する。日報フォームのAjaxで使用する。
    // 品名がNULLの候補も取得し、空文字の品名とは別グループとして扱う。
    public synchronized List<ProductComponentInfo> selectColorNumber(String partnumber, String productname) {
        List<ProductComponentInfo> colornumberList = new ArrayList<>();
        String sql = "SELECT DISTINCT colornumber FROM productcomponentinfo "
                + "WHERE partnumber = ? AND productname <=> ? ORDER BY colornumber ASC";

        // 接続・結果セットを共有せず、別のAjaxによるクローズや上書きを防ぐ。
        try (Connection connection = openConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, partnumber);
            statement.setString(2, productname);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    ProductComponentInfo item = new ProductComponentInfo();
                    item.setColornumber(result.getString("colornumber"));
                    colornumberList.add(item);
                }
            }
        } catch (SQLException | NamingException e) {
            // DB障害を「カラー登録なし」と誤認させないよう、取得失敗を呼び出し元へ通知する。
            throw new IllegalStateException("構成部品マスタのカラー取得に失敗しました。", e);
        }
        return colornumberList;
    }

    // 日報フォームで品番・品名・カラー選択後、A～Oの構成部品を自動反映するために使う。
    // NULLの場合も3項目すべての条件で絞り込み、別品名・別カラーの明細混入を防ぐ。
    // 引数はJSON復号後のマスタ実値。半角変換せず、<=>でNULL同士も一致させ、空文字とは区別する。
    // SQLは区分を省かず取得する。画面側でA～Oの範囲・重複を検査してから反映する。
    public synchronized List<ProductComponentInfo> selectComponentInfo(
            String partnumber, String productname, String colornumber) {
        List<ProductComponentInfo> componentInfoList = new ArrayList<>();
        String sql = "SELECT * FROM productcomponentinfo WHERE partnumber = ? "
                + "AND productname <=> ? AND colornumber <=> ? ORDER BY columnlabel ASC";

        // 構成部品取得も呼び出しごとに接続を管理し、例外時を含め確実に閉じる。
        try (Connection connection = openConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, partnumber);
            statement.setString(2, productname);
            statement.setString(3, colornumber);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    componentInfoList.add(createProductComponentInfo(result));
                }
            }
        } catch (SQLException | NamingException e) {
            // DB障害と該当明細0件を区別し、取得失敗のまま登録することを防ぐ。
            throw new IllegalStateException("構成部品マスタの明細取得に失敗しました。", e);
        }
        return componentInfoList;
    }
	// 品番・品名・カラーが同じ構成部品グループを取得する。更新/削除/CSVで共通利用する。
	// 一覧で表示したNULLを含むグループも取得する。NULLと空文字は別グループのまま扱う。
	public synchronized List<ProductComponentInfo> findByProduct(
	        String partnumber,
	        String productname,
	        String colornumber
	) {
	    List<ProductComponentInfo> list = new ArrayList<>();

	    try {
	        this.getConnection();

	        String sql =
	                "SELECT * FROM productcomponentinfo "
	              + "WHERE partnumber <=> ? "
	              + "AND productname <=> ? "
	              + "AND colornumber <=> ? "
	              + "ORDER BY columnlabel ASC";

	        ps = db.prepareStatement(sql);
	        ps.setString(1, partnumber);
	        ps.setString(2, productname);
	        ps.setString(3, colornumber);

	        rs = ps.executeQuery();

	        while (rs.next()) {
	            ProductComponentInfo info = new ProductComponentInfo(
	                    rs.getInt("id"),
	                    rs.getString("partnumber"),
	                    rs.getString("productname"),
	                    rs.getString("colornumber"),
	                    rs.getString("columnlabel"),
	                    rs.getString("componentpartnumber"),
	                    rs.getString("componentproductname"),
	                    rs.getInt("quantity")
	            );

	            list.add(info);
	        }

	    } catch (Exception e) {
	        e.printStackTrace();
	    } finally {
	        this.disconnect();
	    }

	    return list;
	}
	
	// 品番・品名・カラーが同じ構成部品グループをまとめて削除する。
	// 代表IDから得た値がNULLでも対象を一致させ、更新時の旧データ残存を防ぐ。空文字とは区別する。
	public synchronized void deleteByProduct(
	        String partnumber,
	        String productname,
	        String colornumber
	) {
	    try {
	        this.getConnection();

	        String sql =
	                "DELETE FROM productcomponentinfo "
	              + "WHERE partnumber <=> ? "
	              + "AND productname <=> ? "
	              + "AND colornumber <=> ?";

	        ps = db.prepareStatement(sql);
	        ps.setString(1, partnumber);
	        ps.setString(2, productname);
	        ps.setString(3, colornumber);

	        ps.executeUpdate();

	    } catch (Exception e) {
	        e.printStackTrace();
	    } finally {
	        this.disconnect();
	    }
	}

    // 一覧の代表IDから同じグループ全体をCSV出力する。
    public synchronized boolean downloadOne(int id) {
        List<ProductComponentInfo> list = findComponentGroupByRepresentativeId(id);
        return writeProductComponentCsv(list);
    }

    // 選択された代表IDごとにグループを取得し、1つのCSVへまとめて出力する。
    public synchronized boolean downloadSelected(String[] selectedIds) {
        List<ProductComponentInfo> downloadList = new ArrayList<>();

        if (selectedIds != null) {
            for (String idStr : selectedIds) {
                try {
                    // チェックボックスの値は代表ID。そこからグループ全体へ展開する。
                    int id = Integer.parseInt(idStr);
                    downloadList.addAll(findComponentGroupByRepresentativeId(id));
                } catch (NumberFormatException e) {
                    System.err.println("ERROR : ID変換エラー = " + idStr);
                }
            }
        }

        return writeProductComponentCsv(downloadList);
    }

    // 代表IDの1行から品番・品名・カラーを取り出し、同一グループ全体を取得する。
    private List<ProductComponentInfo> findComponentGroupByRepresentativeId(int id) {
        ProductComponentInfo representative = findOne(id);

        if (representative == null) {
            return new ArrayList<>();
        }

        return findByProduct(
                representative.getPartnumber(),
                representative.getProductname(),
                representative.getColornumber()
        );
    }

    // 構成部品CSVをサーバー側既定フォルダへShift-JISで出力する。
    private boolean writeProductComponentCsv(List<ProductComponentInfo> list) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd_HHmmss");
        String currentDateAndTime = sdf.format(new Date());
        String fileName = "ProductComponentList " + currentDateAndTime + ".csv";

        String filePath = "/var/samba/Data_Transfer/DailyAssemblyWork_tomcat/Download_Files/"+ fileName;

        //<!-- UM425QA-KIR915W -->
        //<!-- DESKTOP-KBUH9GC -->
        //<!-- String filePath = "."+ fileName; -->

        //<!-- Raspberry Pi(127.0.0.1 ) -->
        //<!-- Raspberry Pi(127.0.0.1 ) -->
        //<!-- Raspberry Pi(127.0.0.1 ) -->
        //<!-- String filePath = "/var/samba/Data_Transfer/DailyAssemblyWork_tomcat/Download_Files/"+ fileName; -->

        try (PrintWriter csvWriter = new PrintWriter(filePath, "Shift-JIS")) {
            writeCsvRow(
                    csvWriter,
                    "品番",
                    "品名",
                    "カラー",
                    "列",
                    "構成品番",
                    "構成品名",
                    "員数"
            );

            // 取得した全区分の構成部品行をCSVへ出力する。
            for (ProductComponentInfo item : list) {
                writeCsvRow(
                        csvWriter,
                        item.getPartnumber(),
                        item.getProductname(),
                        item.getColornumber(),
                        item.getColumnlabel(),
                        item.getComponentpartnumber(),
                        item.getComponentproductname(),
                        String.valueOf(item.getQuantity())
                );
            }

        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }

        return true;
    }

    // CSV 1行分を書き込む。列数が増えても呼び出し側の配列だけで済むようにする。
    private void writeCsvRow(PrintWriter writer, String... values) {
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                writer.append(",");
            }

            writer.append(toCsvValue(values[i]));
        }

        writer.append("\r\n");
    }

    // カンマ・ダブルクォート・改行を含む値をCSV仕様に合わせてエスケープする。
    private String toCsvValue(String value) {
        if (value == null) {
            return "";
        }

        String escaped = value.replace("\"", "\"\"");

        if (escaped.contains(",") || escaped.contains("\"") || escaped.contains("\r") || escaped.contains("\n")) {
            return "\"" + escaped + "\"";
        }

        return escaped;
    }
}
