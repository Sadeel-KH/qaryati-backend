import http from 'k6/http';
import { check } from 'k6';

const BASE_URL = __ENV.BASE_URL || 'http://127.0.0.1:8081/api/v1';
const VILLAGE_IDS = [1, 2, 3, 4, 5];
const RESOURCES = ['landmarks', 'events', 'heritage-items'];

export const options = {
  stages: [
    { duration: '20s', target: 30 },
    { duration: '60s', target: 30 },
    { duration: '10s', target: 0 },
  ],
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<500'],
  },
};

export default function () {
  const villageId = VILLAGE_IDS[Math.floor(Math.random() * VILLAGE_IDS.length)];
  const resource = RESOURCES[Math.floor(Math.random() * RESOURCES.length)];
  const page = Math.floor(Math.random() * 10);

  const res = http.get(
    `${BASE_URL}/villages/${villageId}/${resource}?page=${page}&size=20`,
    { tags: { resource: resource } }
  );

  check(res, { 'status is 200': (r) => r.status === 200 });
}