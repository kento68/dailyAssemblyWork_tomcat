-- 各作業時間の作業者名を保存するための追加カラム。名前マスタの選択値を正規化して保存する。
-- 先に20260911_add_work_periods.sqlを適用する。既存の同名カラムがない場合に一度だけ実行する。
-- 確認環境：MariaDB 10.4.28 / InnoDB。既存レコードの値は変更せず、追加項目はNULLとなる。
-- 担当者の自動補完はしない。旧日報を更新する際は、使用した組の作業者を選択する。
SET SESSION lock_wait_timeout = 5;
ALTER TABLE baseworkinfo
    ADD COLUMN workworker1 VARCHAR(100) NULL DEFAULT NULL,
    ADD COLUMN workworker2 VARCHAR(100) NULL DEFAULT NULL,
    ADD COLUMN workworker3 VARCHAR(100) NULL DEFAULT NULL,
    ADD COLUMN workworker4 VARCHAR(100) NULL DEFAULT NULL,
    ADD COLUMN workworker5 VARCHAR(100) NULL DEFAULT NULL,
    ALGORITHM=INSTANT;
