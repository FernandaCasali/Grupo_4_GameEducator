"""RAG (AF / RF03): recomendacao baseada em documentos institucionais.

1. Recuperacao (Retrieval): os documentos de documentos/*.md sao divididos em trechos e indexados com
   TF-IDF; a pergunta do colaborador busca os trechos mais parecidos (similaridade do cosseno).
2. Geracao (Generation): os trechos recuperados vao no prompt do LLM (Gemini). O LLM so pode usar
   esse contexto.
3. Degradacao: sem GEMINI_API_KEY (ou com o Gemini fora), devolve so os trechos recuperados.
"""
from __future__ import annotations

import os
from dataclasses import dataclass
from pathlib import Path

from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.metrics.pairwise import cosine_similarity


@dataclass(frozen=True)
class Trecho:
    documento: str
    texto: str
    score: float


class BaseConhecimento:
    def __init__(self, pasta: Path):
        self.trechos: list[tuple[str, str]] = []
        for arquivo in sorted(Path(pasta).glob("*.md")):
            for bloco in arquivo.read_text(encoding="utf-8").split("\n\n"):
                texto = " ".join(bloco.split())
                if texto and not texto.startswith("#"):
                    self.trechos.append((arquivo.stem, texto))
        self._vetorizador = TfidfVectorizer(strip_accents="unicode", lowercase=True)
        self._matriz = self._vetorizador.fit_transform([t for _, t in self.trechos])

    def buscar(self, consulta: str, k: int = 3) -> list[Trecho]:
        similaridades = cosine_similarity(self._vetorizador.transform([consulta]), self._matriz)[0]
        melhores = similaridades.argsort()[::-1][:k]
        return [Trecho(self.trechos[i][0], self.trechos[i][1], round(float(similaridades[i]), 4))
                for i in melhores if similaridades[i] > 0]


def montar_prompt(pergunta: str, trechos: list[Trecho]) -> str:
    contexto = "\n".join(f"- [{t.documento}] {t.texto}" for t in trechos)
    return (
        "Voce e o orientador de formacao da plataforma GameEducator. Responda em portugues, em ate 6 frases, "
        "usando SOMENTE as informacoes do CONTEXTO. Se o contexto nao bastar, diga isso.\n\n"
        f"CONTEXTO:\n{contexto}\n\nPEDIDO:\n{pergunta}"
    )


class GeradorGemini:
    """Adapter para o LLM (Google Gemini). Trocar de provedor = trocar so esta classe."""

    def __init__(self, api_key: str, modelo: str):
        from google import genai  # importado aqui: sem chave, a biblioteca nem e carregada
        self._cliente = genai.Client(api_key=api_key)
        self.modelo = modelo

    def gerar(self, prompt: str) -> str:  # pragma: no cover - chamada real a API externa
        resposta = self._cliente.models.generate_content(model=self.modelo, contents=prompt)
        return (resposta.text or "").strip()


def criar_gerador():
    chave = os.getenv("GEMINI_API_KEY", "").strip()
    if not chave:
        return None
    return GeradorGemini(chave, os.getenv("GEMINI_MODEL", "gemini-3.8-flash"))


def resposta_sem_llm(trechos: list[Trecho]) -> str:
    if not trechos:
        return "Nenhum trecho dos documentos institucionais corresponde ao pedido."
    return "LLM indisponivel; trechos mais relevantes dos documentos: " + " | ".join(t.texto for t in trechos)


def recomendar(pergunta: str, base: BaseConhecimento, gerador) -> dict:
    trechos = base.buscar(pergunta)
    fontes = [{"documento": t.documento, "trecho": t.texto, "score": t.score} for t in trechos]
    if gerador is not None and trechos:
        try:
            return {"resposta": gerador.gerar(montar_prompt(pergunta, trechos)), "fontes": fontes,
                    "degradado": False, "modelo": gerador.modelo}
        except Exception as erro:  # noqa: BLE001 - qualquer falha do LLM degrada, nao derruba
            print(f"LLM falhou, respondendo sem geracao: {erro}", flush=True)
    return {"resposta": resposta_sem_llm(trechos), "fontes": fontes, "degradado": True, "modelo": None}
