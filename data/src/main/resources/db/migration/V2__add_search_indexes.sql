CREATE EXTENSION IF NOT EXISTS pg_trgm;

CREATE INDEX idx_student_first_name_trgm ON student USING gin (lower(first_name) gin_trgm_ops);
CREATE INDEX idx_student_last_name_trgm ON student USING gin (lower(last_name) gin_trgm_ops);
CREATE INDEX idx_professor_first_name_trgm ON professor USING gin (lower(first_name) gin_trgm_ops);
CREATE INDEX idx_professor_last_name_trgm ON professor USING gin (lower(last_name) gin_trgm_ops);
CREATE INDEX idx_course_name_trgm ON course USING gin (lower(name) gin_trgm_ops);
