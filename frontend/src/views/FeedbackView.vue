<script setup>
import { ref } from 'vue'
import { chamar } from '../api.js'
import { alunoSelecionado } from '../estado.js'
import CampoAluno from '../components/CampoAluno.vue'
import SeloOrigem from '../components/SeloOrigem.vue'

const nota = ref(8)
const resultado = ref(null)
const erro = ref('')
const carregando = ref(false)

async function gerar() {
  carregando.value = true
  erro.value = ''
  resultado.value = null
  try {
    resultado.value = await chamar(`/api/alunos/${alunoSelecionado.value}/feedback-ia?nota=${Number(nota.value)}`)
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
      <h1>Feedback de desempenho</h1>
      <p class="descricao">
        Gerado no Core com Spring AI (Gemini): pontos fortes e proximos passos a partir dos seus dados e do seu nivel.
      </p>
    </header>

    <section class="cartao">
      <form class="formulario" @submit.prevent="gerar">
        <CampoAluno />
        <div class="campo">
          <label for="nota-feedback">Nota da avaliacao (0 a 10)</label>
          <input id="nota-feedback" v-model.number="nota" type="number" min="0" max="10" step="0.5" />
        </div>
        <button class="acao" :disabled="carregando">{{ carregando ? 'Gerando (ate 20 s)...' : 'Gerar feedback' }}</button>
      </form>
    </section>

    <p v-if="erro" class="erro">{{ erro }}</p>

    <section v-if="resultado" class="cartao">
      <div class="linha-titulo">
        <h2>Nivel: {{ resultado.nivel }}</h2>
        <SeloOrigem :degradado="resultado.degradado" :origem="resultado.origem" />
      </div>
      <p class="texto">{{ resultado.feedback }}</p>
      <p class="meta">Modelo: {{ resultado.modelo ?? 'regra de negocio (sem LLM)' }}</p>
    </section>
  </div>
</template>
