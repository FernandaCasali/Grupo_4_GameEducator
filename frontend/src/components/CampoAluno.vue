<script setup>
import { alunoSelecionado } from '../estado.js'
</script>

<template>
  <div class="campo">
    <label for="aluno-id">ID do aluno</label>
    <input id="aluno-id" v-model.number="alunoSelecionado" type="number" min="1" placeholder="ex: 1" />
  </div>
</template>
