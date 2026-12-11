-- Lista constante de tipos de training. Es idempotente: se puede ejecutar en cada arranque.
INSERT INTO training_types (training_type_name)
SELECT v.name
FROM (VALUES ('Fitness'), ('Yoga'), ('Zumba'), ('Stretching'), ('Resistance')) AS v(name)
WHERE NOT EXISTS (
    SELECT 1 FROM training_types t WHERE lower(t.training_type_name) = lower(v.name)
);
