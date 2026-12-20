-- 日報単位で③の初物・終物検査時間の必須条件を保存する。9月15日の作業区分追加SQLを先に適用する。
-- finalinspectionrequired列が未追加のDBで一度だけ実行する。
-- 移行前の日報は従来の必須(1)を保持し、追加後の新規日報の既定値を任意(0)へ変更する。
SET SESSION lock_wait_timeout = 5;
ALTER TABLE baseworkinfo
    ADD COLUMN finalinspectionrequired TINYINT(1) NOT NULL DEFAULT 1,
    MODIFY COLUMN worktype1 VARCHAR(5) NOT NULL DEFAULT '',
    MODIFY COLUMN worktype2 VARCHAR(5) NOT NULL DEFAULT '',
    MODIFY COLUMN worktype3 VARCHAR(5) NOT NULL DEFAULT '',
    MODIFY COLUMN worktype4 VARCHAR(5) NOT NULL DEFAULT '',
    MODIFY COLUMN worktype5 VARCHAR(5) NOT NULL DEFAULT '';

-- 列を追加済みの場合は、この既定値変更だけを適用する。保存済みの値は書き換えない。
ALTER TABLE baseworkinfo ALTER COLUMN finalinspectionrequired SET DEFAULT 0;

-- 既存列の値は変更しない。旧版の未使用組に残るworkはDAOの読出し時に未選択へ復元する。
-- 旧共有設定テーブルassembly_settingsは参照しない。履歴保全のため削除しない。
