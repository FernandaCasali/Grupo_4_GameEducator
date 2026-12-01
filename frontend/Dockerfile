# ---------- Etapa 1: build (Node) ----------
FROM node:20-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
# Endereco da API visto pelo NAVEGADOR (o gateway publicado no host)
ARG VITE_API_URL=http://localhost:8088
ENV VITE_API_URL=$VITE_API_URL
RUN npm run build

# ---------- Etapa 2: runtime (nginx servindo o dist) ----------
FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
