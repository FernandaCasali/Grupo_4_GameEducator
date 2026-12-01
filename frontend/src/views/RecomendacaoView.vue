<script setup>
import { ref } from 'vue'
import { chamar } from '../api.js'
import { alunoSelecionado } from '../estado.js'
import CampoAluno from '../components/CampoAluno.vue'
import SeloOrigem from '../components/SeloOrigem.vue'

const interesses = ref('backend')
const resultado = ref(null)
const erro = ref('')
const carregando = ref(false)

async function recomendar() {
  carregando.value = true
  erro.value = ''
  resultado.value = null
  try {
    const q = encodeURIComponent(interesses.value)
    resultado.value = await chamar(`/api/alunos/${alunoSelecionado.value}/recomendacoes-rag?interesses=${q}`)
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
      <h1>Recomendacao com RAG</h1>
      <p class="descricao">RF03 - busca nos documentos institucionais e gera a recomendacao com o Gemini, citando as fontes.</p>
    </header>

    <section class="cartao">
      <form class="formulario" @submit.prevent="recomendar">
        <CampoAluno />
        <div class="campo">
          <label for="interesses">Interesses</label>
          <input id="interesses" v-model="interesses" placeholder="ex: backend, dados, lideranca" />
        </div>
        <button class="acao" :disabled="carregando">{{ carregando ? 'Gerando...' : 'Recomendar' }}</button>
      </form>
    </section>

    <p v-if="erro" class="erro">{{ erro }}</p>

    <section v-if="resultado" class="cartao">
      <div class="linha-titulo">
        <h2>Recomendacao</h2>
        <SeloOrigem :degradado="resultado.degradado" :origem="resultado.origem" />
      </div>
      <p class="texto">{{ resultado.texto }}</p>
      <p class="meta">Modelo: {{ resultado.modelo ?? 'sem LLM (so trechos)' }}</p>
    </section>

    <section v-if="resultado" class="cartao">
      <h2>Fontes</h2>
      <ul v-if="resultado.fontes.length" class="lista">
        <li v-for="(f, i) in resultado.fontes" :key="i">
          <strong>{{ f.documento }}</strong> <span class="meta">(score {{ f.score.toFixed(2) }})</span>
          <div>{{ f.trecho }}</div>
        </li>
      </ul>
      <p v-else class="vazio">Nenhuma fonte (o servico de IA estava fora).</p>
    </section>
  </div>
</template>
