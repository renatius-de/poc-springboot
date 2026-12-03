import http from 'k6/http';
import { check } from 'k6';
import { SEARCH_PAGE_SIZE, SEED_STUDENTS, scenarios, thresholdsFor, summaryJson, pickOperation, randomId } from './common.js';

const BASE_URL = __ENV.REST_URL || 'http://rest-service.load-testing.svc.cluster.local:8080';

export const options = {
  scenarios: scenarios('mixedOperations'),
  thresholds: thresholdsFor('http_req_duration', 'http_req_failed', 'rate<0.01'),
  summaryTrendStats: ['avg', 'min', 'med', 'max', 'p(90)', 'p(95)', 'p(99)'],
};

const API_KEY = __ENV.APP_SECURITY_API_KEY || 'benchmark-api-key';

export function setup() {
  const params = {
    headers: {
      'Content-Type': 'application/json',
      'X-API-Key': API_KEY,
    },
  };
  const ids = [];
  for (let i = 0; i < SEED_STUDENTS; i++) {
    const res = http.post(
      `${BASE_URL}/api/students`,
      JSON.stringify({ firstName: `Bench${i}`, lastName: `Student${i}` }),
      params,
    );
    if (check(res, { 'seed created': (r) => r.status === 201 })) {
      ids.push(res.json('id'));
    }
  }
  return { ids };
}

const headers = { 'X-API-Key': API_KEY };

function search(param, name) {
  const res = http.get(
    `${BASE_URL}/api/students/search?${param}=Bench&page=0&size=${SEARCH_PAGE_SIZE}`,
    { headers, tags: { name } },
  );
  check(res, {
    'status is 200': (r) => r.status === 200,
    'has content': (r) => r.json('content') !== undefined,
  });
}

function getById(ids) {
  const res = http.get(`${BASE_URL}/api/students/${randomId(ids)}`, {
    headers,
    tags: { name: 'GetStudent' },
  });
  check(res, { 'status is 200': (r) => r.status === 200 });
}

export function mixedOperations(data) {
  const operation = pickOperation();
  if (operation === 'getById' && data.ids.length > 0) {
    getById(data.ids);
  } else if (operation === 'searchLastName') {
    search('last_name', 'SearchStudentsByLastName');
  } else {
    search('first_name', 'SearchStudents');
  }
}

export function handleSummary(data) {
  const summary = summaryJson('rest', data, 'http_req_duration', 'http_req_failed');
  return { stdout: `BENCHMARK_SUMMARY_JSON:${JSON.stringify(summary)}\n` };
}
