import { afterEach, describe, expect, it, vi } from 'vitest'
import { chamar, ErroApi, mensagemPorStatus } from './api.js'

function respostaFalsa(status, corpo) {
  return { ok: status < 400, status, text: async () => corpo }
}

describe('chamar (cliente da API)', () => {
  afterEach(() => vi.unstubAllGlobals())

  it('faz GET na base informada e devolve o JSON', async () => {
    const fetchFalso = vi.fn().mockResolvedValue(respostaFalsa(200, '{"id":1}'))
    vi.stubGlobal('fetch', fetchFalso)

    await expect(chamar('/api/alunos/1', {}, 'http://gw')).resolves.toEqual({ id: 1 })
    expect(fetchFalso).toHaveBeenCalledWith('http://gw/api/alunos/1', { method: 'GET' })
  })

  it('envia JSON com Content-Type quando ha corpo (inclusive {} vazio)', async () => {
    const fetchFalso = vi.fn().mockResolvedValue(respostaFalsa(202, '{"status":"PENDENTE"}'))
    vi.stubGlobal('fetch', fetchFalso)

    await chamar('/api/ml/treinamentos', { metodo: 'POST', corpo: {} }, '')

    expect(fetchFalso).toHaveBeenCalledWith('/api/ml/treinamentos', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: '{}'
    })
  })

  it('resposta sem corpo devolve null', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(respostaFalsa(200, '')))

    await expect(chamar('/x', {}, '')).resolves.toBeNull()
  })

  it('erro de rede vira mensagem amigavel com status 0', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('Failed to fetch')))

    const erro = await chamar('/x', {}, '').catch(e => e)
    expect(erro).toBeInstanceOf(ErroApi)
    expect(erro.status).toBe(0)
    expect(erro.message).toContain('Nao foi possivel falar com o servidor')
  })

  it('usa o campo "erro" do Core/gateway quando existe', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(respostaFalsa(503, '{"erro":"o servico ia esta indisponivel"}')))

    const erro = await chamar('/x', {}, '').catch(e => e)
    expect(erro.status).toBe(503)
    expect(erro.message).toBe('o servico ia esta indisponivel')
  })

  it('sem JSON de erro usa a mensagem do status', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(respostaFalsa(403, '<html>proibido</html>')))

    const erro = await chamar('/x', {}, '').catch(e => e)
    expect(erro.status).toBe(403)
    expect(erro.message).toBe('Acesso negado.')
  })
})

describe('mensagemPorStatus', () => {
  it('tem mensagem para os status comuns e uma generica para o resto', () => {
    expect(mensagemPorStatus(504)).toContain('demorou')
    expect(mensagemPorStatus(418)).toBe('Erro inesperado (HTTP 418).')
  })
})
