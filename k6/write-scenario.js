import http from 'k6/http';
import { check, fail } from 'k6';

const BASE_URL = __ENV.BASE_URL || 'http://127.0.0.1:8081/api/v1';
const USERNAME = __ENV.K6_USER;
const PASSWORD = __ENV.K6_PASS;
const LANDMARK_TYPE = __ENV.LANDMARK_TYPE;
const VILLAGE_IDS = [1, 2, 3, 4, 5];

export const options = {
  stages: [
    { duration: '30s', target: 10 },
    { duration: '30s', target: 10 },
    { duration: '10s', target: 0 },
  ],
  thresholds: {
    http_req_failed: ['rate<0.01'],
    'http_req_duration{op:create}': ['p(95)<500'],
    'http_req_duration{op:update}': ['p(95)<500'],
  },
};

export function setup() {
  if (!USERNAME || !PASSWORD || !LANDMARK_TYPE) {
    fail('Set K6_USER, K6_PASS and LANDMARK_TYPE with -e');
  }
  const res = http.post(
    `${BASE_URL}/auth/login`,
    JSON.stringify({ username: USERNAME, password: PASSWORD }),
    { headers: { 'Content-Type': 'application/json' } }
  );
  if (res.status !== 200) {
    fail(`Login failed with status ${res.status}`);
  }
  return { token: res.json('accessToken') };
}

export default function (data) {
  const headers = {
    'Content-Type': 'application/json',
    Authorization: `Bearer ${data.token}`,
  };
  const villageId = VILLAGE_IDS[Math.floor(Math.random() * VILLAGE_IDS.length)];

  const payload = {
    villageId: villageId,
    nameAr: `k6-load-${__VU}-${__ITER}`,
    nameEn: `k6-load-${__VU}-${__ITER}`,
    landmarkType: LANDMARK_TYPE,
    description: 'load test',
    latitude: 31.53,
    longitude: 35.1,
  };

  const created = http.post(`${BASE_URL}/landmarks`, JSON.stringify(payload), {
    headers: headers,
    tags: { op: 'create' },
  });
  const ok = check(created, { 'create is 201': (r) => r.status === 201 });
  if (!ok) {
    return;
  }

  payload.description = 'load test (updated)';
  const updated = http.put(
    `${BASE_URL}/landmarks/${created.json('id')}`,
    JSON.stringify(payload),
    { headers: headers, tags: { op: 'update' } }
  );
  check(updated, { 'update is 200': (r) => r.status === 200 });
}