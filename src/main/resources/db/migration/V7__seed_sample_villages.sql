-- Sample data for demo only. Coordinates are approximate; verify before presenting.
INSERT INTO village (name_ar, name_en, governorate_id, latitude, longitude, overview, created_by)
SELECT v.name_ar, v.name_en, g.id, v.lat, v.lon, v.overview, 'seed'
FROM (VALUES
    ('برقين',   'Burqin',    'جنين',   32.4600, 35.2700, 'قرية في محافظة جنين، ذات طابع زراعي.'),
    ('عرابة',   'Arraba',    'جنين',   32.4000, 35.2000, 'بلدة في محافظة جنين، تقع في سهل عرابة.'),
    ('بيتا',    'Beita',     'نابلس',  32.1500, 35.2900, 'بلدة في محافظة نابلس جنوب المدينة.'),
    ('سبسطية',  'Sebastia',  'نابلس',  32.2750, 35.1930, 'قرية أثرية قرب نابلس.'),
    ('بيت جالا','Beit Jala', 'بيت لحم', 31.7150, 35.1860, 'بلدة قرب بيت لحم.')
) AS v(name_ar, name_en, gov, lat, lon, overview)
JOIN governorate g ON g.name_ar = v.gov;