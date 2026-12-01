<script setup>
// Selo que mostra se a resposta veio da IA ou do modo degradado (fallback)
defineProps({
  degradado: { type: Boolean, required: true },
  origem: { type: String, default: '' }
})
</script>

<template>
  <span class="selo" :class="{ degradado }" :title="origem">
    {{ degradado ? 'degradado' : 'IA' }}<template v-if="origem"> · {{ origem }}</template>
  </span>
</template>
