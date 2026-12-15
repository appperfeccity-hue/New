-- C-01 (DR-21, §19.3 #4): the Project-to-TPS association and the protection reference are owned by the Project
-- module (project.project_tps_document). The TPS capability keeps technical artifact metadata only (DR-17).
ALTER TABLE tps.tps_document DROP COLUMN request_subject_id;
ALTER TABLE tps.tps_document DROP COLUMN protection_reference;
