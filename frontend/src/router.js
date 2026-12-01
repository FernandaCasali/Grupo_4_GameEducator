import { createRouter, createWebHistory } from 'vue-router'
import AlunoDashboard from './components/AlunoDashboard.vue'

// Rotas do front. Nao usar caminhos do gateway (/api, /ia, /swagger-ui, /v3, /actuator, /fallback).
export const rotas = [
  { path: '/', name: 'inicio', component: AlunoDashboard, meta: { titulo: 'Inicio' } },
  { path: '/competencia', name: 'competencia', component: () => import('./views/CompetenciaView.vue'), meta: { titulo: 'Competencia' } },
  { path: '/treinamento', name: 'treinamento', component: () => import('./views/TreinamentoView.vue'), meta: { titulo: 'Treinamento' } },
  { path: '/recomendacao', name: 'recomendacao', component: () => import('./views/RecomendacaoView.vue'), meta: { titulo: 'Recomendacao (RAG)' } },
  { path: '/agente', name: 'agente', component: () => import('./views/AgenteView.vue'), meta: { titulo: 'Agente' } },
  { path: '/feedback', name: 'feedback', component: () => import('./views/FeedbackView.vue'), meta: { titulo: 'Feedback (Spring AI)' } },
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

export const router = createRouter({ history: createWebHistory(), routes: rotas })
