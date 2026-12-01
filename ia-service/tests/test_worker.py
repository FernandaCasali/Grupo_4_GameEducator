import json

from app.main import CSV_PATH
from app.ml import Classificador
from app.worker import processar


def test_mensagem_valida_treina_e_salva_o_modelo(tmp_path):
    destino = tmp_path / "m.joblib"
    resultado = processar(json.dumps({"jobId": "job-1", "seed": 7}).encode(), CSV_PATH, destino)
    assert resultado["status"] == "CONCLUIDO"
    assert resultado["jobId"] == "job-1"
    assert resultado["versaoModelo"].startswith("logreg-")
    assert resultado["acuracia"] >= 0.75
    assert destino.exists()


def test_seed_padrao_quando_nao_informada(tmp_path):
    resultado = processar(json.dumps({"jobId": "job-2"}).encode(), CSV_PATH, tmp_path / "m.joblib")
    assert resultado["status"] == "CONCLUIDO"


def test_mensagem_invalida_vira_falhou_sem_derrubar_o_worker(tmp_path):
    assert processar(b"isto nao e json", CSV_PATH, tmp_path / "m.joblib")["status"] == "FALHOU"
    assert processar(json.dumps({"seed": 1}).encode(), CSV_PATH, tmp_path / "m.joblib")["status"] == "FALHOU"


def test_erro_no_treino_vira_falhou(tmp_path):
    resultado = processar(json.dumps({"jobId": "job-3"}).encode(), tmp_path / "nao-existe.csv", tmp_path / "m.joblib")
    assert resultado["status"] == "FALHOU"
    assert resultado["jobId"] == "job-3"


def test_ia_service_recarrega_o_modelo_quando_o_worker_publica_outro(tmp_path):
    destino = tmp_path / "m.joblib"
    modelo = Classificador(CSV_PATH, destino)
    assert modelo.atualizar_se_mudou() is False
    import os
    processar(json.dumps({"jobId": "job-4", "seed": 99}).encode(), CSV_PATH, destino)
    os.utime(destino, (1, 1))  # garante mtime diferente mesmo em sistemas de arquivos com baixa resolucao
    assert modelo.atualizar_se_mudou() is True
