from fastapi.testclient import TestClient

import app.main as principal
from app import rag
from app.main import DOCUMENTOS_PATH, app

client = TestClient(app)


class GeradorFalso:
    modelo = "falso"

    def __init__(self, texto="Recomendo a Trilha de Qualidade de Software.", falhar=False):
        self.texto, self.falhar, self.prompt = texto, falhar, None

    def gerar(self, prompt):
        self.prompt = prompt
        if self.falhar:
            raise RuntimeError("cota excedida")
        return self.texto


def test_busca_recupera_o_trecho_mais_relevante():
    base = rag.BaseConhecimento(DOCUMENTOS_PATH)
    trechos = base.buscar("quero aprender testes automatizados e QA com Jenkins")
    assert trechos
    assert "Qualidade de Software" in trechos[0].texto
    assert trechos[0].documento == "catalogo-de-trilhas"


def test_busca_sem_relacao_nao_devolve_trechos():
    assert rag.BaseConhecimento(DOCUMENTOS_PATH).buscar("xyzzy qwerty") == []


def test_com_llm_gera_resposta_usando_os_trechos_no_prompt():
    gerador = GeradorFalso()
    resultado = rag.recomendar("testes automatizados", rag.BaseConhecimento(DOCUMENTOS_PATH), gerador)
    assert resultado["degradado"] is False
    assert resultado["resposta"] == "Recomendo a Trilha de Qualidade de Software."
    assert "CONTEXTO" in gerador.prompt and "Testes Automatizados" in gerador.prompt


def test_llm_falhando_degrada_para_os_trechos():
    resultado = rag.recomendar("testes automatizados", rag.BaseConhecimento(DOCUMENTOS_PATH),
                               GeradorFalso(falhar=True))
    assert resultado["degradado"] is True
    assert resultado["fontes"]


def test_sem_trechos_responde_que_nao_encontrou():
    resultado = rag.recomendar("xyzzy", rag.BaseConhecimento(DOCUMENTOS_PATH), None)
    assert resultado["degradado"] is True
    assert "Nenhum trecho" in resultado["resposta"]


def test_sem_chave_nao_cria_gerador(monkeypatch):
    monkeypatch.delenv("GEMINI_API_KEY", raising=False)
    assert rag.criar_gerador() is None


def test_endpoint_sem_llm_responde_degradado_com_fontes(monkeypatch):
    monkeypatch.setattr(principal, "gerador", lambda: None)
    r = client.post("/rag/recomendar", json={"alunoId": 1, "interesses": "arquitetura de software e RabbitMQ"})
    assert r.status_code == 200
    corpo = r.json()
    assert corpo["degradado"] is True
    assert any("Arquitetura" in f["trecho"] for f in corpo["fontes"])


def test_endpoint_com_llm(monkeypatch):
    monkeypatch.setattr(principal, "gerador", lambda: GeradorFalso("Plano gerado"))
    r = client.post("/rag/recomendar", json={"alunoId": 1, "interesses": "docker", "cursosConcluidos": ["Java Basico"]})
    assert r.json()["resposta"] == "Plano gerado"
    assert r.json()["modelo"] == "falso"


def test_endpoint_rejeita_interesses_vazios():
    assert client.post("/rag/recomendar", json={"alunoId": 1, "interesses": ""}).status_code == 422
