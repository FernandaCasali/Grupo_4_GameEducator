# ia-service (B1 · Desafio 3)

Servico Python/FastAPI de recomendacao. O Core Spring Boot o consome por HTTP/JSON.

```bash
pip install -r requirements.txt
python -m pytest -q                       # testes do servico
uvicorn app.main:app --port 8000          # subir o servico
curl -X POST localhost:8000/recomendacoes -H 'Content-Type: application/json' \
     -d '{"alunoId":1,"cursosConcluidos":["Logica"]}'
```

## AF / RF02 — Classificação de competência (Machine Learning)

Modelo: **regressão logística** (scikit-learn) treinada com `data/competencias.csv`
(600 colaboradores sintéticos; para regerar: `python data/gerar_dataset.py`).
Na primeira subida, se não houver modelo salvo, o serviço treina e salva em `modelos/classificador.joblib`;
depois o modelo fica **em memória** (inferência rápida — RNF01).

```bash
curl -X POST localhost:8000/classificar -H 'Content-Type: application/json' \
     -d '{"alunoId":1,"totalCursos":12,"cursosDesbloqueados":3,"saldoMoedas":800,"notaAvaliacao":8.5}'
# {"nivel":"AVANCADO","probabilidades":{...},"versaoModelo":"logreg-..."}

curl localhost:8000/modelo      # versão e métricas (acurácia, F1) do modelo em uso
```

No Core: `POST /api/alunos/{id}/competencia` com `{"notaAvaliacao": 8.5}`. Se este serviço estiver fora,
o Core responde em **modo degradado** (`degradado=true`, `origem=FALLBACK_REGRA`).

