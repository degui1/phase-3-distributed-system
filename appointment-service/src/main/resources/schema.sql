CREATE TABLE IF NOT EXISTS hospital_user (
    id BIGINT PRIMARY KEY,
    email VARCHAR(200) NOT NULL UNIQUE,
    display_name VARCHAR(120) NOT NULL,
    password_hash VARCHAR(100) NOT NULL
);

CREATE TABLE IF NOT EXISTS user_role (
    user_id BIGINT NOT NULL REFERENCES hospital_user(id),
    role_name VARCHAR(20) NOT NULL CHECK (role_name IN ('DOCTOR', 'NURSE', 'PATIENT')),
    PRIMARY KEY (user_id, role_name)
);

CREATE TABLE IF NOT EXISTS appointment (
    id UUID PRIMARY KEY,
    doctor_id BIGINT NOT NULL REFERENCES hospital_user(id),
    patient_id BIGINT NOT NULL REFERENCES hospital_user(id),
    nurse_id BIGINT REFERENCES hospital_user(id),
    starts_at TIMESTAMP WITH TIME ZONE NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('SCHEDULED','CANCELLED','RESCHEDULED','COMPLETED','NO_SHOW')),
    previous_id UUID UNIQUE REFERENCES appointment(id),
    -- Released slots have NULL here, so multiple historical rows can coexist.
    reserved SMALLINT,
    CHECK ((status IN ('CANCELLED','RESCHEDULED') AND reserved IS NULL)
        OR (status IN ('SCHEDULED','COMPLETED','NO_SHOW') AND reserved IS NOT NULL AND reserved = 1)),
    UNIQUE (doctor_id, starts_at, reserved),
    UNIQUE (patient_id, starts_at, reserved)
);

CREATE TABLE IF NOT EXISTS clinical_record (
    appointment_id UUID PRIMARY KEY REFERENCES appointment(id),
    diagnosis TEXT NOT NULL,
    prescriptions TEXT NOT NULL,
    internal_notes TEXT NOT NULL
);
