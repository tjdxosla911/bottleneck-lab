-- Demo tries (Lab 5 run buttons, PMS moves) next to page views.
ALTER TABLE visit_log ADD COLUMN kind VARCHAR(10) NOT NULL DEFAULT 'PAGE';
ALTER TABLE visit_log ADD COLUMN action VARCHAR(200);
ALTER TABLE visit_log ADD COLUMN result VARCHAR(120);
