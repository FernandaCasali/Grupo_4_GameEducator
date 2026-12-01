"""Servico de IA (B1 / Desafio 3 + AF).

Fronteira arquitetural: o Core Java chama este servico por HTTP/JSON.
O modelo aqui e uma regra simples (trilhas de aprendizagem) que representa o ponto onde
entraria o ML real; o que o desafio avalia e a FRONTEIRA, o contrato e a degradacao.
"""
import os
from functools import lru_cache
from pathlib import Path

from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, Field

from app import agente, rag
from app.ml import Classificador

app = FastAPI(title="GameEducator IA Service", version="0.2.0")

RAIZ = Path(__file__).resolve().parent.parent
CSV_PATH = Path(os.getenv("DATASET_PATH", RAIZ / "data" / "competencias.csv"))
MODEL_PATH = Path(os.getenv("MODEL_PATH", RAIZ / "modelos" / "classificador.joblib"))


DOCUMENTOS_PATH = Path(os.getenv("DOCUMENTOS_PATH", RAIZ / "documentos"))
CORE_URL = os.getenv("CORE_URL", "http://localhost:8080")
AGENTE_TOKEN = os.getenv("AGENTE_TOKEN", "dev-token-agente")


@lru_cache(maxsize=1)
def base_conhecimento() -> rag.BaseConhecimento:
    return rag.BaseConhecimento(DOCUMENTOS_PATH)


@lru_cache(maxsize=1)
def gerador():
    """LLM (Gemini) se GEMINI_API_KEY estiver definida; senao None (modo degradado)."""
    return rag.criar_gerador()


def ferramentas_core() -> agente.FerramentasCore:
    return agente.FerramentasCore(CORE_URL, AGENTE_TOKEN)


@lru_cache(maxsize=1)
def classificador() -> Classificador:
    """Carregado uma unica vez e mantido em memoria (RNF01)."""
    return Classificador(CSV_PATH, MODEL_PATH)

# Trilhas: cada curso concluido aponta para os proximos sugeridos.
TRILHAS: dict[str, list[str]] = {
    "logica": ["Java Basico", "Estruturas de Dados"],
    "java basico": ["Spring Boot", "Orientacao a Objetos"],
    "estruturas de dados": ["Algoritmos", "Banco de Dados"],
    "spring boot": ["Testes Automatizados", "Arquitetura de Software"],
    "banco de dados": ["Modelagem de Dados", "SQL Avancado"],
}
CATALOGO_INICIAL = ["Logica", "Introducao a Computacao"]


class RecomendacaoRequest(BaseModel):
    aluno_id: int = Field(alias="alunoId")
    cursos_concluidos: list[str] = Field(default_factory=list, alias="cursosConcluidos")
    limite: int = Field(default=3, ge=1, le=10)

    model_config = {"populate_by_name": True}


class Recomendacao(BaseModel):
    curso: str
    motivo: str


class RecomendacaoResponse(BaseModel):
    recomendacoes: list[Recomendacao]
    modelo: str = "regras-trilha-v1"


@app.get("/health")
def health() -> dict[str, str]:
    return {"status": "ok"}


@app.post("/recomendacoes", response_model=RecomendacaoResponse)
def recomendar(req: RecomendacaoRequest) -> RecomendacaoResponse:
    ja_tem = {c.strip().lower() for c in req.cursos_concluidos}
    sugestoes: list[Recomendacao] = []
    vistos: set[str] = set()

    for concluido in req.cursos_concluidos:
        base = concluido.strip().lower()
        for proximo in TRILHAS.get(base, []):
            chave = proximo.lower()
            if chave not in ja_tem and chave not in vistos:
                vistos.add(chave)
                sugestoes.append(Recomendacao(curso=proximo, motivo=f"Proximo passo apos {concluido}"))

    if not sugestoes:
        for inicial in CATALOGO_INICIAL:
            if inicial.lower() not in ja_tem:
                sugestoes.append(Recomendacao(curso=inicial, motivo="Curso inicial da trilha"))

    return RecomendacaoResponse(recomendacoes=sugestoes[: req.limite])


# ---------------------------------------------------------------------------
# AF / RF02 - Classificacao de competencia com ML (regressao logistica)
# ---------------------------------------------------------------------------

class ClassificacaoRequest(BaseModel):
    aluno_id: int = Field(alias="alunoId")
    total_cursos: int = Field(ge=0, alias="totalCursos")
    cursos_desbloqueados: int = Field(ge=0, alias="cursosDesbloqueados")
    saldo_moedas: int = Field(ge=0, alias="saldoMoedas")
    nota_avaliacao: float = Field(ge=0, le=10, alias="notaAvaliacao")

    model_config = {"populate_by_name": True}


class ClassificacaoResponse(BaseModel):
    nivel: str
    probabilidades: dict[str, float]
    versao_modelo: str = Field(serialization_alias="versaoModelo")


@app.post("/classificar", response_model=ClassificacaoResponse, response_model_by_alias=True)
def classificar(req: ClassificacaoRequest) -> ClassificacaoResponse:
    modelo = classificador()
    modelo.atualizar_se_mudou()
    nivel, probabilidades = modelo.classificar(
        req.total_cursos, req.cursos_desbloqueados, req.saldo_moedas, req.nota_avaliacao)
    return ClassificacaoResponse(nivel=nivel, probabilidades=probabilidades, versao_modelo=modelo.versao)


@app.get("/modelo")
def modelo_atual() -> dict:
    """Versao e metricas do modelo em uso (mostradas no status do treino na Fase 2)."""
    modelo = classificador()
    modelo.atualizar_se_mudou()
    return {"versao": modelo.versao, "metricas": modelo.metricas}


# ---------------------------------------------------------------------------
# AF / RF03 - RAG: recomendacao com documentos institucionais + LLM (Gemini)
# ---------------------------------------------------------------------------

class RagRequest(BaseModel):
    aluno_id: int = Field(alias="alunoId")
    interesses: str = Field(min_length=1, max_length=500)
    cursos_concluidos: list[str] = Field(default_factory=list, alias="cursosConcluidos")

    model_config = {"populate_by_name": True}


@app.post("/rag/recomendar")
def recomendar_rag(req: RagRequest) -> dict:
    pergunta = f"Interesses: {req.interesses}. Cursos ja concluidos: {', '.join(req.cursos_concluidos) or 'nenhum'}."
    return rag.recomendar(pergunta, base_conhecimento(), gerador())


# ---------------------------------------------------------------------------
# AF / RF04 - Agente de orientacao (usa ferramentas do Core com autorizacao)
# ---------------------------------------------------------------------------

class OrientacaoRequest(BaseModel):
    aluno_id: int = Field(alias="alunoId")
    objetivo: str = Field(min_length=1, max_length=500)
    nota_avaliacao: float = Field(ge=0, le=10, alias="notaAvaliacao")

    model_config = {"populate_by_name": True}


@app.post("/agente/orientar")
def orientar(req: OrientacaoRequest) -> dict:
    try:
        return agente.orientar(req.aluno_id, req.objetivo, req.nota_avaliacao, ferramentas_core(), gerador())
    except PermissionError as erro:
        raise HTTPException(status_code=403, detail=str(erro)) from erro

