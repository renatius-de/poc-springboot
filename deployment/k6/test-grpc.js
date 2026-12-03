import grpc from 'k6/net/grpc';
import { check } from 'k6';
import { SEARCH_PAGE_SIZE, SEED_STUDENTS, scenarios, thresholdsFor, summaryJson, pickOperation, randomId } from './common.js';

const GRPC_ADDR = __ENV.GRPC_ADDR || 'grpc-service.load-testing.svc.cluster.local:9090';
const PROTO_DIR = __ENV.PROTO_DIR || './proto';

const client = new grpc.Client();
client.load([PROTO_DIR], 'academic.proto');
const API_KEY = __ENV.APP_SECURITY_API_KEY || 'benchmark-api-key';

export const options = {
  scenarios: scenarios('mixedOperations'),
  thresholds: thresholdsFor('grpc_req_duration', 'checks', 'rate>0.99'),
  summaryTrendStats: ['avg', 'min', 'med', 'max', 'p(90)', 'p(95)', 'p(99)'],
};

let connected = false;

const SERVICE = 'de.renatius.poc.springboot.grpc.v1.StudentService';

export function setup() {
  client.connect(GRPC_ADDR, { plaintext: true });
  const ids = [];
  for (let i = 0; i < SEED_STUDENTS; i++) {
    const res = client.invoke(
      `${SERVICE}/CreateStudent`,
      { first_name: `Bench${i}`, last_name: `Student${i}` },
      { metadata: { 'X-API-Key': API_KEY } },
    );
    if (check(res, { 'seed created': (r) => r && r.status === grpc.StatusOK })) {
      ids.push(res.message.id);
    }
  }
  client.close();
  return { ids };
}

const metadata = { metadata: { 'X-API-Key': API_KEY } };

function ensureConnected() {
  if (!connected) {
    client.connect(GRPC_ADDR, { plaintext: true });
    connected = true;
  }
}

function search(request) {
  const res = client.invoke(
    `${SERVICE}/SearchStudents`,
    { ...request, page: { page: 0, size: SEARCH_PAGE_SIZE } },
    metadata,
  );
  check(res, {
    'status is OK': (r) => r && r.status === grpc.StatusOK,
    'has students': (r) => r && r.message && r.message.students !== undefined,
  });
}

function getById(ids) {
  const res = client.invoke(`${SERVICE}/GetStudent`, { id: randomId(ids) }, metadata);
  check(res, { 'status is OK': (r) => r && r.status === grpc.StatusOK });
}

export function mixedOperations(data) {
  ensureConnected();
  const operation = pickOperation();
  if (operation === 'getById' && data.ids.length > 0) {
    getById(data.ids);
  } else if (operation === 'searchLastName') {
    search({ last_name: 'Student' });
  } else {
    search({ first_name: 'Bench' });
  }
}

export function handleSummary(data) {
  const summary = summaryJson('grpc', data, 'grpc_req_duration', 'checks');
  return { stdout: `BENCHMARK_SUMMARY_JSON:${JSON.stringify(summary)}\n` };
}
