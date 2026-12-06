# Qaryati Interactive Map API

## Overview

The Interactive Map feature provides geographic data through
read-only REST endpoints.

This is a backend-only feature. No frontend is required.

## Base URL

Local development example:

http://localhost:8082/api/v1/map

The port depends on the application's configuration.

## Endpoints

### GET /governorates

Returns governorates matched with their geographic boundaries.

Response fields:
- id: Governorate database ID
- nameAr: Arabic governorate name
- nameEn: English governorate name
- geometry: GeoJSON geometry object

The geometry uses GeoJSON coordinate order:
[longitude, latitude]

The geographic boundary file is located at:

src/main/resources/map/palestine-governorates.geojson

The boundary dataset is based on geoBoundaries
Palestine ADM2 geographic data.

### GET /villages

Returns villages available for map display.

Response fields:
- id: Village ID
- nameAr: Arabic village name
- nameEn: English village name
- governorateId: Related governorate ID
- governorateNameAr: Arabic governorate name
- latitude: Village latitude
- longitude: Village longitude

### GET /landmarks

Returns landmarks available for map display.

Response fields:
- id: Landmark ID
- villageId: Related village ID
- nameAr: Arabic landmark name
- nameEn: English landmark name
- landmarkType: Landmark category
- latitude: Landmark latitude
- longitude: Landmark longitude

## Data Sources

### Governorate boundaries

Geographic boundary data:
geoBoundaries - Palestine ADM2

Website:
https://www.geoboundaries.org/

The GeoJSON features are matched to governorates
stored in the application database.

### Burqin Church

Source: Travel Palestine

https://www.travelpalestine.ps/ar/Site/38/Burqin-Church

### Sebastia Archaeological Site

Source: UNESCO World Heritage Centre

https://whc.unesco.org/en/list/1809/maps/

## Optional Landmark Seed

File:

scripts/seed-real-map-landmarks.sql

The SQL file adds two landmark records and their sources.

Prerequisites:
- The database schema and migrations already exist.
- The Burqin and Sebastia villages exist.
- The required tables are available.

The seed is executed manually and is not part
of the automatic database migrations.

It checks for existing source URLs and landmark
names within their villages before inserting records.

The script has been tested for repeated execution.

## Verification

The map endpoints were manually tested using PowerShell.

Observed local development data:
- 16 governorates
- 6 villages
- 2 landmarks

The village-to-governorate and landmark-to-village
relationships passed the final verification.

These counts describe the tested local database,
not fixed API limits.

## Notes

- The endpoints return data rather than a rendered map.
- A separate frontend may consume the endpoints.
- Geographic coordinates should be handled consistently.
- Test records in the database may appear in map results.
- The original team database must not be reset
  when testing this feature.
