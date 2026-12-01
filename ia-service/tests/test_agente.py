import httpx
from fastapi.testclient import TestClient

import app.main as principal
from app import agente
from app.main import app

client = TestClient(app)


class FerramentasFalsas:
    def __init__(self, negar=False):
        self.negar, self.chamadas = negar, []

    def contexto(self, aluno_id):
        self.chamadas.append("contexto")
        if self.negar:
            raise PermissionError("Core negou a ferramenta: HTTP 403")
        return {"nome": "Ana", "totalCursos": 4}

    def competencia(self, aluno_id, nota):
        self.chamadas.append("competencia")
        return {"nivel": "INTERMEDIARIO", "origem": "ML"}

    def recomendacoes(self, aluno_id, interesses):
        self.chamadas.append("recomendacoes")
        return {"texto": "Trilha de Qualidade de Software", "fontes": [{"documento": "catalogo"}]}


class GeradorFalso:
    modelo = "falso"

    def __init__(self, falhar=False):
        self.falhar = falhar

    def gerar(self, prompt):
        if self.falhar:
            raise RuntimeError("fora")
        assert "INTERMEDIARIO" in prompt
        return "1. Testes Automatizados 2. TDD"


def test_agente_usa_as_tres_ferramentas_em_ordem_e_gera_o_plano():
    ferramentas = FerramentasFalsas()
    r = agente.orientar(1, "virar QA", 7.0, ferramentas, GeradorFalso())
    assert ferramentas.chamadas == ["contexto", "competencia", "recomendacoes"]
    assert r["plano"].startswith("1. Testes")
    assert r["degradado"] is False
    assert [p["ferramenta"] for p in r["passos"]] == ["contexto", "competencia", "recomendacoes"]


def test_sem_llm_ou_com_llm_falhando_usa_plano_padrao():
    assert agente.orientar(1, "QA", 7.0, FerramentasFalsas(), None)["degradado"] is True
    r = agente.orientar(1, "QA", 7.0, FerramentasFalsas(), GeradorFalso(falhar=True))
    assert r["degradado"] is True
    assert "INTERMEDIARIO" in r["plano"]


def test_endpoint_devolve_403_quando_o_core_nega_acesso(monkeypatch):
    monkeypatch.setattr(principal, "ferramentas_core", lambda: FerramentasFalsas(negar=True))
    monkeypatch.setattr(principal, "gerador", lambda: None)
    r = client.post("/agente/orientar", json={"alunoId": 1, "objetivo": "QA", "notaAvaliacao": 7})
    assert r.status_code == 403


def test_endpoint_orienta(monkeypatch):
    monkeypatch.setattr(principal, "ferramentas_core", lambda: FerramentasFalsas())
    monkeypatch.setattr(principal, "gerador", lambda: None)
    r = client.post("/agente/orientar", json={"alunoId": 1, "objetivo": "QA", "notaAvaliacao": 7})
    assert r.status_code == 200
    assert len(r.json()["passos"]) == 3


def _ferramentas_com_core_falso(status, corpo=None):
    def responder(request):
        assert request.headers["X-Agente-Token"] == "tok"
        return httpx.Response(status, json=corpo or {})
    f = agente.FerramentasCore("http://core", "tok")
    f._http = httpx.Client(base_url="http://core", headers={"X-Agente-Token": "tok"},
                           transport=httpx.MockTransport(responder))
    return f


def test_ferramentas_enviam_o_token_e_leem_o_json():
    f = _ferramentas_com_core_falso(200, {"nome": "Ana"})
    assert f.contexto(1) == {"nome": "Ana"}
    assert f.competencia(1, 7.0) == {"nome": "Ana"}
    assert f.recomendacoes(1, "qa") == {"nome": "Ana"}


def test_ferramentas_transformam_401_e_403_em_permission_error():
    import pytest
    for status in (401, 403):
        with pytest.raises(PermissionError):
            _ferramentas_com_core_falso(status).contexto(1)
