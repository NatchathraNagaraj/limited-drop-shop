import http from 'k6/http';
import { check } from 'k6';
import { Counter } from 'k6/metrics';

const reserved = new Counter('reserved_ok');
const rejected = new Counter('rejected_409');

const BASE = __ENV.BASE_URL || 'http://localhost:8083';
const PRODUCT_ID = __ENV.PRODUCT_ID || '3';

export const options = {
  scenarios: {
    drop: {
      executor: 'per-vu-iterations',
      vus: 200,          // 200 buyers at the same time
      iterations: 1,     // each tries to buy once
      maxDuration: '30s',
    },
  },
};

export default function () {
  const res = http.post(
    `${BASE}/products/${PRODUCT_ID}/reserve`,
    JSON.stringify({ quantity: 1 }),
    { headers: { 'Content-Type': 'application/json' } }
  );

  if (res.status === 200) reserved.add(1);
  if (res.status === 409) rejected.add(1);

  check(res, { 'status is 200 or 409': (r) => r.status === 200 || r.status === 409 });
}