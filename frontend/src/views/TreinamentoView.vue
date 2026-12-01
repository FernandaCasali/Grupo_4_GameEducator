<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { chamar } from '../api.js'

const INTERVALO_MS = 3000

const treinamentos = ref([])
const erro = ref('')
const enviando = ref(false)
let temporizador = null

const temPendente = computed(() => treinamentos.value.some(t => t.status === 'PENDENTE'))

// os mais recentes primeiro
const ordenados = computed(() =>
  [...treinamentos.value].sort((a, b) => String(b.solicitadoEm).localeCompare(String(a.solicitadoEm)))
)

function percentual(valor) {
  return valor == null ? '-' : (valor * 100).toFixed(1) + '%'
}

function hora(iso) {
  return iso && iso !== 'null' ? new Date(iso).toLocaleTimeString('pt-BR') : '-'
}

async function carregar() {
  try {
    treinamentos.value = await chamar('/api/ml/treinamentos')
    erro.value = ''
  } catch (e) {
    erro.value = e.message
  }
  agendar()
}

// atualiza sozinho a cada 3 s enquanto houver treino PENDENTE
function agendar() {
  clearTimeout(temporizador)
  temporizador = temPendente.value ? setTimeout(carregar, INTERVALO_MS) : null
}

async function treinar() {
  enviando.value = true
  erro.value = ''
  try {
    await chamar('/api/ml/treinamentos', { metodo: 'POST', corpo: {} })
    await carregar()
  } catch (e) {
    erro.value = e.message
  } finally {
    enviando.value = false
  }
}

onMounted(carregar)
onUnmounted(() => clearTimeout(temporizador))
</script>

<template>
  <div class="af">
    <header>
      <h1>Treinamento do modelo</h1>
      <p class="descricao">
        RF05/RNF02 - o pedido vai para a fila (RabbitMQ) e o ml-worker treina fora do Core.
        A lista se atualiza sozinha enquanto houver treino PENDENTE.
      </p>
    </header>

    <section class="cartao">
      <div class="linha-titulo">
        <button class="acao" :disabled="enviando" @click="treinar">{{ enviando ? 'Enviando...' : 'Treinar' }}</button>
        <span v-if="temPendente" class="meta">atualizando a cada 3 s...</span>
      </div>
    </section>

    <p v-if="erro" class="erro">{{ erro }}</p>

    <section class="cartao">
      <h2>Treinamentos</h2>
      <div v-if="ordenados.length" class="tabela-rolagem">
        <table>
          <thead>
            <tr>
              <th>Status</th><th>Solicitado</th><th>Finalizado</th><th>Versao</th><th>Acuracia</th><th>F1</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="t in ordenados" :key="t.id" :title="t.mensagem ?? ''">
              <td :class="'status-' + t.status">{{ t.status }}</td>
              <td>{{ hora(t.solicitadoEm) }}</td>
              <td>{{ hora(t.finalizadoEm) }}</td>
              <td>{{ t.versaoModelo ?? '-' }}</td>
              <td>{{ percentual(t.acuracia) }}</td>
              <td>{{ percentual(t.f1Macro) }}</td>
            </tr>
          </tbody>
        </table>
      </div>
      <p v-else class="vazio">Nenhum treinamento ainda. Clique em "Treinar".</p>
    </section>
  </div>
</template>
