export const SEARCH_PAGE_SIZE = 20;
export const SEED_STUDENTS = 100;

// Identical load profile for REST and gRPC (open model, requests per second).
// Phase 1 low: 10-50 RPS, Phase 2 medium: 100-500 RPS, Phase 3 peak: 1000+ RPS.
export const stages = [
  { duration: '30s', target: 10 },
  { duration: '30s', target: 50 },
  { duration: '30s', target: 100 },
  { duration: '60s', target: 500 },
  { duration: '30s', target: 1000 },
  { duration: '60s', target: 1500 },
  { duration: '30s', target: 0 },
];

const WARMUP_DURATION = '60s';
const LOAD_TAG = '{phase:load}';

export function scenarios(exec) {
  return {
    warmup: {
      executor: 'constant-arrival-rate',
      rate: 50,
      timeUnit: '1s',
      duration: WARMUP_DURATION,
      preAllocatedVUs: 50,
      maxVUs: 200,
      tags: { phase: 'warmup' },
      exec,
    },
    load_profile: {
      executor: 'ramping-arrival-rate',
      startTime: WARMUP_DURATION,
      startRate: 10,
      timeUnit: '1s',
      preAllocatedVUs: 200,
      maxVUs: 2000,
      stages,
      tags: { phase: 'load' },
      exec,
    },
  };
}

// Thresholds only evaluate the load phase; the warm-up phase is excluded from all results.
export function thresholdsFor(durationMetric, failedMetric, failedRule) {
  const abort = { abortOnFail: true, delayAbortEval: '120s' };
  const thresholds = {
    [`${durationMetric}${LOAD_TAG}`]: [
      'p(90)<500',
      'p(95)<800',
      { threshold: 'p(99)<1500', ...abort },
    ],
    [`${failedMetric}${LOAD_TAG}`]: [{ threshold: failedRule, ...abort }],
    [`iterations${LOAD_TAG}`]: ['rate>100'],
  };
  const checksKey = `checks${LOAD_TAG}`;
  thresholds[checksKey] = [...(thresholds[checksKey] || []), 'rate>0.95'];
  return thresholds;
}

// Weighted operation mix: 70% first-name search, 20% last-name search, 10% lookup by id.
export function pickOperation() {
  const r = Math.random();
  if (r < 0.7) return 'searchFirstName';
  if (r < 0.9) return 'searchLastName';
  return 'getById';
}

export function randomId(ids) {
  return ids[Math.floor(Math.random() * ids.length)];
}

export function summaryJson(protocol, data, durationMetric, failedMetric) {
  const m = data.metrics;
  const v = (name, key) => (m[name] && m[name].values[key] !== undefined ? m[name].values[key] : null);
  return {
    protocol,
    latency_ms: {
      p50: v(`${durationMetric}${LOAD_TAG}`, 'med'),
      p90: v(`${durationMetric}${LOAD_TAG}`, 'p(90)'),
      p95: v(`${durationMetric}${LOAD_TAG}`, 'p(95)'),
      p99: v(`${durationMetric}${LOAD_TAG}`, 'p(99)'),
      avg: v(`${durationMetric}${LOAD_TAG}`, 'avg'),
      max: v(`${durationMetric}${LOAD_TAG}`, 'max'),
    },
    throughput_rps: v(`iterations${LOAD_TAG}`, 'rate'),
    iterations: v(`iterations${LOAD_TAG}`, 'count'),
    error_rate: failedMetric === 'checks' ? 1 - (v(`checks${LOAD_TAG}`, 'rate') ?? 0) : v(`${failedMetric}${LOAD_TAG}`, 'rate'),
    dropped_iterations: v('dropped_iterations', 'count') ?? 0,
    max_vus: v('vus_max', 'max'),
    data_sent_bytes: v('data_sent', 'count'),
    data_received_bytes: v('data_received', 'count'),
  };
}
