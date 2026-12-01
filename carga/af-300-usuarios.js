// AF - teste de carga (k6)
//   Caso 1 / RNF01: 300 usuarios simultaneos, p95 <= 2 s na classificacao (endpoint de IA mais usado).
//   Caso 2: p95 <= 300 ms nas operacoes transacionais enquanto a IA esta sob carga.
// Rodar: docker compose --profile carga run --rm k6
// O setup() cria ALUNOS colaboradores (padrao 50) antes da carga.
import http from 'k6/http';
import { check, sleep } from 'k6';

const BASE = __ENV.BASE_URL || 'http://localhost:8088'; // AF: entra pelo gateway
const ALUNOS = Number(__ENV.ALUNOS || 50);

export const options = {
  scenarios: {
    ia: {
      executor: 'ramping-vus',
      exec: 'ia',
      startVUs: 0,
      stages: [
        { duration: '30s', target: 300 },
        { duration: '1m', target: 300 },
        { duration: '15s', target: 0 },
      ],
    },
    transacional: {
      executor: 'constant-vus',
      exec: 'transacional',
      vus: 30,
      duration: '1m45s',
    },
  },
  thresholds: {
    'http_req_duration{grupo:ia}': ['p(95)<2000'],
    'http_req_duration{grupo:transacional}': ['p(95)<300'],
    'http_req_failed': ['rate<0.01'],
  },
};

const json = { headers: { 'Content-Type': 'application/json' } };
const sortear = (ids) => ids[Math.floor(Math.random() * ids.length)];

export function setup() {
  const ids = [];
  for (let i = 0; i < ALUNOS; i++) {
    const r = http.post(`${BASE}/api/alunos`,
      JSON.stringify({ nome: `Carga ${i}`, planoNome: 'Basico', planoLimiteCursos: 20 }), json);
    if (r.status === 200 || r.status === 201) ids.push(r.json('id'));
  }
  if (ids.length === 0) throw new Error('nao foi possivel criar alunos para a carga');
  return { ids };
}

export function ia(dados) {
  const nota = Math.round(Math.random() * 100) / 10;
  const r = http.post(`${BASE}/api/alunos/${sortear(dados.ids)}/competencia`, JSON.stringify({ notaAvaliacao: nota }),
    { ...json, tags: { grupo: 'ia' } });
  check(r, { 'classificacao 200': (x) => x.status === 200 });
  sleep(1);
}

export function transacional(dados) {
  const r1 = http.get(`${BASE}/api/ranking`, { tags: { grupo: 'transacional' } });
  const r2 = http.get(`${BASE}/api/alunos/${sortear(dados.ids)}`, { tags: { grupo: 'transacional' } });
  check(r1, { 'ranking 200': (x) => x.status === 200 });
  check(r2, { 'aluno 200': (x) => x.status === 200 });
  sleep(0.5);
}
