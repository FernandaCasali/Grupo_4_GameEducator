from pathlib import Path

from fastapi.testclient import TestClient

from app.main import CSV_PATH, app
from app.ml import NIVEIS, Classificador, treinar

client = TestClient(app)


def corpo(**extra):
    base = {"alunoId": 1, "totalCursos": 5, "cursosDesbloqueados": 3, "saldoMoedas": 800, "notaAvaliacao": 6.0}
    base.update(extra)
    return base


def test_treino_gera_modelo_e_metricas(tmp_path):
    destino = tmp_path / "m.joblib"
    resultado = treinar(CSV_PATH, destino, seed=7)
    assert destino.exists()
    assert resultado["versao"].startswith("logreg-")
    assert resultado["acuracia"] >= 0.75          # modelo aprende o padrao do dataset
    assert resultado["amostras_treino"] == 480
    assert resultado["amostras_teste"] == 120


def test_classificador_treina_na_subida_quando_nao_ha_modelo(tmp_path):
    destino = tmp_path / "novo" / "m.joblib"
    modelo = Classificador(CSV_PATH, destino)
    assert destino.exists()
    nivel, probs = modelo.classificar(5, 3, 800, 6.0)
    assert nivel in NIVEIS
    assert abs(sum(probs.values()) - 1) < 0.01


def test_classificar_devolve_nivel_probabilidades_e_versao():
    r = client.post("/classificar", json=corpo())
    assert r.status_code == 200
    dados = r.json()
    assert dados["nivel"] in NIVEIS
    assert set(dados["probabilidades"]) == set(NIVEIS)
    assert dados["versaoModelo"].startswith("logreg-")


def test_perfil_forte_e_avancado_e_perfil_fraco_e_iniciante():
    forte = client.post("/classificar", json=corpo(totalCursos=25, cursosDesbloqueados=15,
                                                   saldoMoedas=4000, notaAvaliacao=9.5)).json()
    fraco = client.post("/classificar", json=corpo(totalCursos=0, cursosDesbloqueados=0,
                                                   saldoMoedas=0, notaAvaliacao=1.0)).json()
    assert forte["nivel"] == "AVANCADO"
    assert fraco["nivel"] == "INICIANTE"


def test_rejeita_nota_fora_de_0_a_10():
    assert client.post("/classificar", json=corpo(notaAvaliacao=11)).status_code == 422
    assert client.post("/classificar", json=corpo(totalCursos=-1)).status_code == 422


def test_modelo_expoe_versao_e_metricas():
    r = client.get("/modelo")
    assert r.status_code == 200
    assert r.json()["versao"].startswith("logreg-")
    assert "acuracia" in r.json()["metricas"]
