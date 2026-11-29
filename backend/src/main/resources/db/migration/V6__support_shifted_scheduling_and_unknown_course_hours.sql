ALTER TABLE time_slots
    DROP INDEX uq_slot_day_period,
    ADD UNIQUE KEY uq_slot_day_period_shift(institution_id, day_of_week, period, shift);

ALTER TABLE courses
    MODIFY COLUMN credits INT NULL,
    MODIFY COLUMN sessions_per_week INT NULL;
