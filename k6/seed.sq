-- Test source (required for historical events)
INSERT INTO sources (title, organization, source_type)
SELECT 'Seed source', 'k6 seed', 'OTHER'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title = 'Seed source');

-- Landmarks: 200 per village
INSERT INTO landmarks (village_id, name_ar, name_en, landmark_type, description, latitude, longitude, created_by)
SELECT v.id,
       'معلم ' || v.id || '-' || g,
       'Landmark ' || v.id || '-' || g,
       (ARRAY['HERITAGE_SITE','ARCHAEOLOGICAL','TRADITIONAL_BUILDING','SPRING','RELIGIOUS','VIEWPOINT','OTHER'])[1 + (g % 7)],
       'Seed landmark',
       32.0, 35.0,
       'seed'
FROM village v, generate_series(1, 200) g;

-- Historical events: 200 per village
INSERT INTO historical_events (village_id, title, description, event_year, source_id, created_by)
SELECT v.id,
       'حدث ' || v.id || '-' || g,
       'Seed event',
       1800 + (g % 200),
       (SELECT id FROM sources WHERE title = 'Seed source' LIMIT 1),
       'seed'
FROM village v, generate_series(1, 200) g;

-- Heritage items: 200 per village
INSERT INTO heritage_items (village_id, category, name, description, created_by)
SELECT v.id,
       (ARRAY['CRAFT','FOOD','PRACTICE','OTHER'])[1 + (g % 4)],
       'تراث ' || v.id || '-' || g,
       'Seed heritage',
       'seed'
FROM village v, generate_series(1, 200) g;