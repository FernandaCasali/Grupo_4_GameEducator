// AF: cliente HTTP unico do front. Tudo passa pelo API Gateway (ponto unico de entrada).
// VITE_API_URL e definido no build (Docker: http://localhost:8088); sem ele, usa o gateway local.
export const API_BASE = import.meta.env.VITE_API_URL ?? 'http://localhost:8088'

export class ErroApi extends Error {
  constructor(mensagem, status) {
    super(mensagem)
    this.status = status
  }
}

const MENSAGENS_POR_STATUS = {
  400: 'Dados invalidos. Confira os campos e tente de novo.',
  401: 'Acesso nao autorizado.',
  403: 'Acesso negado.',
  404: 'Nao encontrado.',
  502: 'O servidor respondeu com erro. Tente de novo em instantes.',
  503: 'Servico indisponivel no momento. Tente de novo em instantes.',
  504: 'O servico demorou demais para responder. Tente de novo.'
}

export function mensagemPorStatus(status) {
  return MENSAGENS_POR_STATUS[status] ?? `Erro inesperado (HTTP ${status}).`
}

function lerJson(texto) {
  try {
    return JSON.parse(texto)
  } catch {
    return null
  }
}

/**
 * Chama a API e devolve o JSON da resposta (ou null sem corpo).
 * Erro de rede ou HTTP >= 400 vira ErroApi com mensagem amigavel (usa o campo "erro" do Core/gateway se houver).
 */
export async function chamar(caminho, { metodo = 'GET', corpo } = {}, base = API_BASE) {
  const opcoes = { method: metodo }
  if (corpo !== undefined) {
    opcoes.headers = { 'Content-Type': 'application/json' }
    opcoes.body = JSON.stringify(corpo)
  }
  let resp
  try {
    resp = await fetch(`${base}${caminho}`, opcoes)
  } catch {
    throw new ErroApi('Nao foi possivel falar com o servidor. Verifique se o sistema esta no ar e tente de novo.', 0)
  }
  const texto = await resp.text()
  const dados = texto ? lerJson(texto) : null
  if (!resp.ok) {
    throw new ErroApi(dados?.erro || mensagemPorStatus(resp.status), resp.status)
  }
  return dados
}
