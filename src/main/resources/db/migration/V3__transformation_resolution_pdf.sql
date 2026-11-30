ALTER TABLE Transformaciones ADD COLUMN IF NOT EXISTS pdf_path varchar(500);
ALTER TABLE Transformaciones ADD COLUMN IF NOT EXISTS pdf_file_name varchar(255);
ALTER TABLE Transformaciones ADD COLUMN IF NOT EXISTS pdf_content_type varchar(100);
