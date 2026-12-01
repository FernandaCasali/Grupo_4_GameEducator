<script setup>
import { computed, ref } from 'vue'
import { chamar } from '../api.js'
import { alunoSelecionado } from '../estado.js'
import CampoAluno from '../components/CampoAluno.vue'
import SeloOrigem from '../components/SeloOrigem.vue'

const nota = ref(7)
const resultado = ref(null)
const erro = ref('')
const carregando = ref(false)

// probabilidades em ordem decrescente, para as barras
const barras = computed(() =>
  Object.entries(resultado.value?.probabilidades ?? {})
    .map(([nivel, p]) => ({ nivel, pct: Math.round(p * 1000) / 10 }))
    .sort((a, b) => b.pct - a.pct)
)

async function classificar() {
  carregando.value = true
  erro.value = ''
  resultado.value = null
  try {
    resultado.value = await chamar(`/api/alunos/${alunoSelecionado.value}/competencia`, {
      metodo: 'POST',
      corpo: { notaAvaliacao: Number(nota.value) }
    })
  } catch (e) {
    erro.value = e.message
  } finally {
    carregando.value = false
  }
}
</script>

<template>
  <div class="af">
    <header>
      <h1>Nivel de competencia</h1>
      <p class="descricao">RF01/RF02 - o modelo de ML classifica o colaborador a partir dos dados dele e da nota da avaliacao.</p>
    </header>

    <section class="cartao">
      <form class="formulario" @submit.prevent="classificar">
        <CampoAluno />
        <div class="campo">
          <label for="nota">Nota da avaliacao (0 a 10)</label>
          <input id="nota" v-model.number="nota" type="number" min="0" max="10" step="0.5" />
        </div>
        <button class="acao" :disabled="carregando">{{ carregando ? 'Classificando...' : 'Classificar' }}</button>
      </form>
    </section>

    <p v-if="erro" class="erro">{{ erro }}</p>

    <section v-if="resultado" class="cartao">
      <div class="linha-titulo">
        <h2>Nivel: {{ resultado.nivel }}</h2>
        <SeloOrigem :degradado="resultado.degradado" :origem="resultado.origem" />
      </div>

      <div v-if="barras.length" class="barras">
        <div v-for="b in barras" :key="b.nivel" class="barra">
          <span>{{ b.nivel }}</span>
          <div class="barra-fundo"><div class="barra-valor" :style="{ width: b.pct + '%' }"></div></div>
          <strong>{{ b.pct }}%</strong>
        </div>
      </div>
      <p v-else class="vazio">Sem probabilidades: o modelo de ML estava fora e o nivel veio da regra de negocio.</p>

      <p class="meta">Versao do modelo: {{ resultado.versaoModelo ?? '-' }}</p>
    </section>
  </div>
</template>
