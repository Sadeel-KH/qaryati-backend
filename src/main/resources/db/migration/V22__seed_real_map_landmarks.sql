-- Optional seed for Palestinian landmarks.
-- Run manually after database migrations.

INSERT INTO sources (title, organization, source_type, url, description)
SELECT s.title, s.organization, s.source_type, s.url, s.description
FROM (VALUES
    (
        'Burqin Church - Travel Palestine',
        'Travel Palestine',
        'OFFICIAL_WEBSITE',
        'https://www.travelpalestine.ps/ar/Site/38/Burqin-Church',
        'Historical information about Burqin Church.'
    ),
    (
        'Sebastia - UNESCO World Heritage Centre',
        'UNESCO',
        'OFFICIAL_WEBSITE',
        'https://whc.unesco.org/en/list/1809/maps/',
        'Geographical reference for Sebastia archaeological site.'
    )
) AS s(title, organization, source_type, url, description)
WHERE NOT EXISTS (
    SELECT 1 FROM sources existing WHERE existing.url = s.url
);

INSERT INTO landmarks (
    village_id, name_ar, name_en, landmark_type,
    description, latitude, longitude, source_id, created_by
)
SELECT
    v.id, l.name_ar, l.name_en, l.landmark_type,
    l.description, l.latitude, l.longitude, s.id, 'map-seed'
FROM (VALUES
    (
        'Burqin',
        'كنيسة القديس جاورجيوس في برقين',
        'Burqin Church',
        'RELIGIOUS',
        'كنيسة تاريخية في بلدة برقين بمحافظة جنين.',
        32.457720,
        35.260130,
        'https://www.travelpalestine.ps/ar/Site/38/Burqin-Church'
    ),
    (
        'Sebastia',
        'الموقع الأثري في سبسطية',
        'Sebastia Archaeological Site',
        'ARCHAEOLOGICAL',
        'موقع أثري وتاريخي في بلدة سبسطية بمحافظة نابلس.',
        32.276339,
        35.188875,
        'https://whc.unesco.org/en/list/1809/maps/'
    )
) AS l(
    village_name, name_ar, name_en, landmark_type,
    description, latitude, longitude, source_url
)
JOIN village v
    ON v.name_en = l.village_name AND v.deleted = FALSE
JOIN sources s
    ON s.url = l.source_url
WHERE NOT EXISTS (
    SELECT 1
    FROM landmarks existing
    WHERE existing.village_id = v.id
      AND existing.name_en = l.name_en
);