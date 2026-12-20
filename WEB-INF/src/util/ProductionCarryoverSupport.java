package util;

import model.BaseWorkInfo;

/** 保存済み日報から次回の生産予定残を算出する。部品残数や作業実績は引き継がない。 */
public final class ProductionCarryoverSupport {
    private ProductionCarryoverSupport() { }

    /** 完成数が予定以上なら残数は0。一時保存は実績未確定のため、新規日報の元にしない。 */
    public static int remaining(BaseWorkInfo source) {
        if (source == null || source.getId() <= 0 || "一時保存".equals(source.getStatus())
                || source.getPlannedquantity() < 0 || source.getProductionoutput() < 0) return 0;
        return Math.max(source.getPlannedquantity() - source.getProductionoutput(), 0);
    }

    /** 元日報と残数の関係を備考へ残す。元の自由記入備考や承認情報はコピーしない。 */
    public static String remarks(BaseWorkInfo source) {
        return "前回日報の予定残分 元日報No." + source.getId() + " 残数" + remaining(source) + "個";
    }
}
