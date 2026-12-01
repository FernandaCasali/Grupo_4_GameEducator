"""Classificacao de competencia (AF / RF02) com regressao logistica.

- treinar(): le o CSV, treina, mede no conjunto de teste e salva o modelo em disco (joblib).
  Na Fase 2 o ml-worker chama esta MESMA funcao a partir da fila do RabbitMQ.
- Classificador: carrega o modelo UMA vez e o mantem em memoria. Inferencia em memoria
  e o que permite responder rapido (RNF01: p95 <= 2 s com 300 usuarios).
"""
from __future__ import annotations

import csv
import os
from datetime import datetime, timezone
from pathlib import Path

import joblib
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import accuracy_score, f1_score
from sklearn.model_selection import train_test_split
from sklearn.pipeline import make_pipeline
from sklearn.preprocessing import StandardScaler

FEATURES = ["total_cursos", "cursos_desbloqueados", "saldo_moedas", "nota_avaliacao"]
NIVEIS = ["INICIANTE", "INTERMEDIARIO", "AVANCADO"]


def carregar_dataset(csv_path: Path) -> tuple[list[list[float]], list[str]]:
    x, y = [], []
    with Path(csv_path).open(encoding="utf-8") as f:
        for linha in csv.DictReader(f):
            x.append([float(linha[c]) for c in FEATURES])
            y.append(linha["nivel"])
    return x, y


def treinar(csv_path: Path, model_path: Path, seed: int = 42) -> dict:
    """Treina, avalia e salva. Retorna as metricas (usadas tambem no status do treino da Fase 2)."""
    x, y = carregar_dataset(csv_path)
    x_tr, x_te, y_tr, y_te = train_test_split(x, y, test_size=0.2, random_state=seed, stratify=y)

    modelo = make_pipeline(StandardScaler(), LogisticRegression(max_iter=1000))
    modelo.fit(x_tr, y_tr)
    previsto = modelo.predict(x_te)

    versao = "logreg-" + datetime.now(timezone.utc).strftime("%Y%m%d%H%M%S")
    metricas = {
        "acuracia": round(float(accuracy_score(y_te, previsto)), 4),
        "f1_macro": round(float(f1_score(y_te, previsto, average="macro")), 4),
        "amostras_treino": len(x_tr),
        "amostras_teste": len(x_te),
        "seed": seed,
    }
    model_path = Path(model_path)
    model_path.parent.mkdir(parents=True, exist_ok=True)
    # Escrita atomica: grava num arquivo temporario e troca de uma vez. Assim o ia-service
    # nunca le um modelo pela metade enquanto o ml-worker esta salvando (Fase 2).
    temporario = model_path.with_name(model_path.name + ".tmp")
    joblib.dump({"modelo": modelo, "versao": versao, "metricas": metricas}, temporario)
    os.replace(temporario, model_path)
    return {"versao": versao, **metricas}


class Classificador:
    """Modelo carregado em memoria. Se ainda nao existir arquivo de modelo, treina um na subida."""

    def __init__(self, csv_path: Path, model_path: Path):
        self.csv_path = Path(csv_path)
        self.model_path = Path(model_path)
        if not self.model_path.exists():
            treinar(self.csv_path, self.model_path)
        self.recarregar()

    def recarregar(self) -> None:
        self._mtime = self.model_path.stat().st_mtime
        pacote = joblib.load(self.model_path)
        self._modelo = pacote["modelo"]
        self.versao = pacote["versao"]
        self.metricas = pacote["metricas"]

    def atualizar_se_mudou(self) -> bool:
        """Recarrega quando o ml-worker publica um modelo novo no volume compartilhado."""
        if self.model_path.stat().st_mtime != self._mtime:
            self.recarregar()
            return True
        return False

    def classificar(self, total_cursos: int, cursos_desbloqueados: int,
                    saldo_moedas: int, nota_avaliacao: float) -> tuple[str, dict[str, float]]:
        entrada = [[total_cursos, cursos_desbloqueados, saldo_moedas, nota_avaliacao]]
        nivel = str(self._modelo.predict(entrada)[0])
        probs = self._modelo.predict_proba(entrada)[0]
        probabilidades = {str(c): round(float(p), 4) for c, p in zip(self._modelo.classes_, probs)}
        return nivel, probabilidades
