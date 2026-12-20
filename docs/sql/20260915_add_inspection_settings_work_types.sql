-- 管理者による初物・終物確認の必須／任意と、各時間帯の作業／休憩を保存する。
-- 20260911の時刻・作業者追加を適用した日報DBで実行する。既存列がある場合はALTERを再実行しない。
-- 既存日報は全組をwork（作業）にし、従来の作業時間を変えない。
SET SESSION lock_wait_timeout = 5;
ALTER TABLE baseworkinfo
    ADD COLUMN worktype1 VARCHAR(5) NOT NULL DEFAULT 'work',
    ADD COLUMN worktype2 VARCHAR(5) NOT NULL DEFAULT 'work',
    ADD COLUMN worktype3 VARCHAR(5) NOT NULL DEFAULT 'work',
    ADD COLUMN worktype4 VARCHAR(5) NOT NULL DEFAULT 'work',
    ADD COLUMN worktype5 VARCHAR(5) NOT NULL DEFAULT 'work';

-- 設定行を追加しなければアプリ側で必須とする。既存の管理者設定は上書きしない。
CREATE TABLE IF NOT EXISTS assembly_settings (
    setting_key VARCHAR(64) NOT NULL PRIMARY KEY,
    setting_value VARCHAR(16) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
