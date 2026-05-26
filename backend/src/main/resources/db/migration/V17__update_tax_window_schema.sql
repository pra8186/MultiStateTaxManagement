CREATE TABLE update_window (
    update_window_id UUID PRIMARY KEY DEFAULT gen_random_uuid() NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL
);
