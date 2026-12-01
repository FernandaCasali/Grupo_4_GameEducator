"""Agente de orientacao (AF / RF04 / RNF03).

O agente COORDENA tarefas, mas nao acessa banco nem dados diretamente: ele so usa FERRAMENTAS,
que sao endpoints do Core em /api/agente/**. O Core exige o token do agente, verifica o
consentimento do colaborador e registra cada acesso em auditoria. Sem autorizacao, o Core
responde 401/403 e o agente para (PermissionError).

Plano do agente: (1) ler o contexto do colaborador -> (2) classificar a competencia (ML) ->
(3) buscar recomendacoes nos documentos (RAG) -> (4) montar o plano de estudos (LLM, se houver).
"""
from __future__ import annotations

import httpx


class FerramentasCore:
    def __init__(self, base_url: str, token: str, timeout: float = 15.0):
        self._http = httpx.Client(base_url=base_url, headers={"X-Agente-Token": token}, timeout=timeout)

    def _get(self, caminho: str, params: dict | None = None) -> dict:
        resposta = self._http.get(caminho, params=params)
        if resposta.status_code in (401, 403):
            raise PermissionError(f"Core negou a ferramenta {caminho}: HTTP {resposta.status_code}")
        resposta.raise_for_status()
        return resposta.json()

    def contexto(self, aluno_id: int) -> dict:
        return self._get(f"/api/agente/alunos/{aluno_id}/contexto")

    def competencia(self, aluno_id: int, nota: float) -> dict:
        return self._get(f"/api/agente/alunos/{aluno_id}/competencia", {"nota": nota})

    def recomendacoes(self, aluno_id: int, interesses: str) -> dict:
        return self._get(f"/api/agente/alunos/{aluno_id}/recomendacoes", {"interesses": interesses})


def montar_prompt_plano(objetivo: str, contexto: dict, competencia: dict, recomendacao: dict) -> str:
    return (
        "Voce e um agente de orientacao de aprendizagem. Monte um plano de estudos curto (ate 5 itens) "
        "em portugues, coerente com o nivel e com as recomendacoes abaixo. Nao invente cursos.\n"
        f"Objetivo do colaborador: {objetivo}\n"
        f"Colaborador: {contexto.get('nome')} | cursos concluidos: {contexto.get('totalCursos')}\n"
        f"Nivel de competencia: {competencia.get('nivel')}\n"
        f"Recomendacao baseada nos documentos: {recomendacao.get('texto')}"
    )


def plano_sem_llm(competencia: dict, recomendacao: dict) -> str:
    return (f"Nivel {competencia.get('nivel')}. Siga a recomendacao: {recomendacao.get('texto')} "
            "Revise o progresso no proximo acompanhamento.")


def orientar(aluno_id: int, objetivo: str, nota: float, ferramentas, gerador) -> dict:
    passos = []
    contexto = ferramentas.contexto(aluno_id)
    passos.append({"ferramenta": "contexto", "resumo": f"{contexto.get('totalCursos')} cursos concluidos"})
    competencia = ferramentas.competencia(aluno_id, nota)
    passos.append({"ferramenta": "competencia", "resumo": f"nivel {competencia.get('nivel')} "
                                                          f"(origem {competencia.get('origem')})"})
    recomendacao = ferramentas.recomendacoes(aluno_id, objetivo)
    passos.append({"ferramenta": "recomendacoes", "resumo": f"{len(recomendacao.get('fontes', []))} fontes"})

    if gerador is not None:
        try:
            plano = gerador.gerar(montar_prompt_plano(objetivo, contexto, competencia, recomendacao))
            return {"alunoId": aluno_id, "plano": plano, "passos": passos, "degradado": False}
        except Exception as erro:  # noqa: BLE001
            print(f"LLM falhou no agente, usando plano padrao: {erro}", flush=True)
    return {"alunoId": aluno_id, "plano": plano_sem_llm(competencia, recomendacao), "passos": passos,
            "degradado": True}
