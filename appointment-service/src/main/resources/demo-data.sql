-- Fictional classroom accounts only. Re-running this script preserves existing credentials.
INSERT INTO hospital_user (id, email, display_name, password_hash)
SELECT seed.id, seed.email, seed.display_name, '$2a$10$VZnnI446sHtjO1qfMqhoAOKYP7xaX6Uhx2cvNrCQxJKDsCBHTAC3C'
FROM (VALUES
    (1, 'doctor@example.test', 'Ana Lima'),
    (2, 'nurse@example.test', 'Bruno Reis'),
    (3, 'patient@example.test', 'Carla Dias'),
    (4, 'dual@example.test', 'Daniel Costa'),
    (5, 'patient2@example.test', 'Eva Melo')
) AS seed(id, email, display_name)
WHERE NOT EXISTS (SELECT 1 FROM hospital_user u WHERE u.id = seed.id);

INSERT INTO user_role (user_id, role_name)
SELECT seed.id, seed.role_name
FROM (VALUES (1, 'DOCTOR'), (2, 'NURSE'), (3, 'PATIENT'),
             (4, 'DOCTOR'), (4, 'PATIENT'), (5, 'PATIENT')) AS seed(id, role_name)
WHERE NOT EXISTS (
    SELECT 1 FROM user_role r WHERE r.user_id = seed.id AND r.role_name = seed.role_name
);
