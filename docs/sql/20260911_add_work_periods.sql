-- 作業時間を1組から5組へ拡張し、追加4組の開始・終了を保存する。
-- 適用先：日報用DBのbaseworkinfo。既存レコードの追加項目はNULLとなる。
-- 確認環境：MariaDB 10.4.28 / InnoDB（MySQL互換接続）。
-- 既存の同名カラムがないことを確認してから一度だけ実行する。
-- アプリの新コードを利用する前に適用する。CSV保存先・既存カラムは変更しない。
-- INSTANT対応根拠：https://mariadb.com/docs/server/server-usage/storage-engines/innodb/innodb-online-ddl/instant-add-column-for-innodb
SET SESSION lock_wait_timeout = 5;
ALTER TABLE baseworkinfo
    ADD COLUMN workstarttime2 TIME NULL DEFAULT NULL,
    ADD COLUMN workendtime2 TIME NULL DEFAULT NULL,
    ADD COLUMN workstarttime3 TIME NULL DEFAULT NULL,
    ADD COLUMN workendtime3 TIME NULL DEFAULT NULL,
    ADD COLUMN workstarttime4 TIME NULL DEFAULT NULL,
    ADD COLUMN workendtime4 TIME NULL DEFAULT NULL,
    ADD COLUMN workstarttime5 TIME NULL DEFAULT NULL,
    ADD COLUMN workendtime5 TIME NULL DEFAULT NULL,
    ALGORITHM=INSTANT;
