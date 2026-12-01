<script setup>
import { ref, watch } from 'vue'
import { chamar } from '../api.js'
import { alunoSelecionado } from '../estado.js'
import CampoAluno from '../components/CampoAluno.vue'
import SeloOrigem from '../components/SeloOrigem.vue'

// O Core nao tem GET do consentimento: o estado mostrado e o da ultima alteracao (padrao do Core: negado)
const consentimento = ref(null)
const objetivo = ref('virar dev backend')
const nota = ref(7)
const orientacao = ref(null)
const auditoria = ref([])
const erro = ref('')
const carregando = ref(false)

watch(alunoSelecionado, () => {
  consentimento.value = null
  orientacao.value = null
  auditoria.value = []
})

async function alterarConsentimento(permitido) {
  erro.value = ''
  try {
    const resp = await chamar(`/api/alunos/${alunoSelecionado.value}/consentimento-agente`, {
      metodo: 'PUT',
      corpo: { permitido }
    })
    consentimento.value = resp.permitido
  } catch (e) {
    erro.value = e.message
  }
}

async function pedirOrientacao() {
  carregando.value = true
  erro.value = ''
  orientacao.value = null
  try {
    orientacao.value = await chamar(`/api/alunos/${alunoSelecionado.value}/orientacao`, {
      metodo: 'POST',
      corpo: { objetivo: objetivo.value, notaAvaliacao: Number(nota.value) }
    })
  } catch (e) {
    erro.value = e.status === 403
      ? 'O agente nao tem permissao: autorize o agente no interruptor acima e tente de novo.'
      : e.message
  } finally {
    carregando.value = false
    await carregarAuditoria()
  }
}

async function carregarAuditoria() {
  try {
    auditoria.value = await chamar(`/api/alunos/${alunoSelecionado.value}/auditoria-agente`)
  } catch (e) {
    erro.value = erro.value || e.message
  }
}

function dataHora(iso) {
  return new Date(iso).toLocaleString('pt-BR')
}
</script>

<template>
  <div class="af">
    <header>
      <h1>Agente de orientacao</h1>
      <p class="descricao">
        RF04/RNF03 - o agente so acessa seus dados com a sua autorizacao. Todo acesso (permitido ou negado) fica na auditoria.
      </p>
    </header>

    <section class="cartao">
      <div class="formulario">
        <CampoAluno />
      </div>
      <label class="interruptor" style="margin-top: 16px">
        <input
          type="checkbox"
          :checked="consentimento === true"
          @change="alterarConsentimento($event.target.checked)"
        />
        Autorizo o agente a usar meus dados
        <span class="meta">
          ({{ consentimento === null ? 'nao alterado nesta tela - padrao: negado' : consentimento ? 'autorizado' : 'negado' }})
        </span>
      </label>
    </section>

    <section class="cartao">
      <form class="formulario" @submit.prevent="pedirOrientacao">
        <div class="campo" style="flex: 2">
          <label for="objetivo">Objetivo</label>
          <input id="objetivo" v-model="objetivo" maxlength="500" />
        </div>
        <div class="campo">
          <label for="nota-agente">Nota (0 a 10)</label>
          <input id="nota-agente" v-model.number="nota" type="number" min="0" max="10" step="0.5" />
        </div>
        <button class="acao" :disabled="carregando">{{ carregando ? 'Pensando...' : 'Pedir orientacao' }}</button>
      </form>
    </section>

    <p v-if="erro" class="erro">{{ erro }}</p>

    <section v-if="orientacao" class="cartao">
      <div class="linha-titulo">
        <h2>Plano</h2>
        <SeloOrigem :degradado="orientacao.degradado" />
      </div>
      <p class="texto">{{ orientacao.plano }}</p>
      <h2 style="margin-top: 18px">Passos do agente</h2>
      <ul class="lista">
        <li v-for="(p, i) in orientacao.passos" :key="i">{{ p }}</li>
      </ul>
    </section>

    <section class="cartao">
      <div class="linha-titulo">
        <h2>Auditoria</h2>
        <button class="acao" @click="carregarAuditoria">Atualizar</button>
      </div>
      <div v-if="auditoria.length" class="tabela-rolagem">
        <table>
          <thead>
            <tr><th>Quando</th><th>Ferramenta</th><th>Permitido</th><th>Motivo</th></tr>
          </thead>
          <tbody>
            <tr v-for="(r, i) in auditoria" :key="i">
              <td>{{ dataHora(r.em) }}</td>
              <td>{{ r.ferramenta }}</td>
              <td :class="r.permitido ? 'status-CONCLUIDO' : 'status-FALHOU'">{{ r.permitido ? 'sim' : 'nao' }}</td>
              <td>{{ r.motivo }}</td>
            </tr>
          </tbody>
        </table>
      </div>
      <p v-else class="vazio">Nenhum acesso registrado para este aluno.</p>
    </section>
  </div>
</template>
