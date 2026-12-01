"""Gera o dataset sintetico de competencias (AF / RF02).

Cada linha e um colaborador com 4 sinais que o Core ja conhece ou coleta:
  total_cursos, cursos_desbloqueados, saldo_moedas e nota_avaliacao (0 a 10).
O nivel (INICIANTE, INTERMEDIARIO, AVANCADO) sai de uma pontuacao com ruido,
para o modelo ter o que aprender sem decorar uma regra exata.

Uso: python data/gerar_dataset.py   (semente fixa: o CSV e sempre o mesmo)
"""
import csv
import random
from pathlib import Path

SEMENTE = 42
LINHAS = 600
DESTINO = Path(__file__).parent / "competencias.csv"


def nivel(pontuacao: float) -> str:
    if pontuacao < 0.40:
        return "INICIANTE"
    if pontuacao < 0.68:
        return "INTERMEDIARIO"
    return "AVANCADO"


def gerar(linhas: int = LINHAS, semente: int = SEMENTE) -> list[dict]:
    rnd = random.Random(semente)
    dados = []
    for _ in range(linhas):
        total_cursos = rnd.randint(0, 30)
        desbloqueados = rnd.randint(0, min(30, total_cursos + 6))
        moedas = rnd.randint(0, 5000)
        nota = round(rnd.uniform(0, 10), 1)
        pontuacao = (0.45 * nota / 10
                     + 0.30 * min(total_cursos, 20) / 20
                     + 0.15 * min(moedas, 3000) / 3000
                     + 0.10 * min(desbloqueados, 15) / 15
                     + rnd.gauss(0, 0.04))
        dados.append({"total_cursos": total_cursos, "cursos_desbloqueados": desbloqueados,
                      "saldo_moedas": moedas, "nota_avaliacao": nota, "nivel": nivel(pontuacao)})
    return dados


if __name__ == "__main__":
    linhas = gerar()
    with DESTINO.open("w", newline="", encoding="utf-8") as f:
        w = csv.DictWriter(f, fieldnames=list(linhas[0].keys()))
        w.writeheader()
        w.writerows(linhas)
    print(f"{len(linhas)} linhas em {DESTINO}")
