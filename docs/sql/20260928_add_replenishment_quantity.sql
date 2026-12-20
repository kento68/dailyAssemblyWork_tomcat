-- ⑤補充数量を区分A～I別に保存し、再表示・CSV出力で復元するための追加カラム。
-- 対象：組立日報DBのworkcompletioninfo。新コードの利用前に一度だけ適用する。
-- 既存の残数・合計などは更新しない。既存レコードの補充数量は0とする。
-- 新規登録・更新時から、合計は良品数＋補充数量で再計算する（良品数は不良控除済み）。
SET SESSION lock_wait_timeout = 5;
ALTER TABLE workcompletioninfo
    ADD COLUMN replenishmentquantity INT NOT NULL DEFAULT 0;
