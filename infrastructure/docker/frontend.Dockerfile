# Image Caddy : sert le site Scope (fichiers statiques) et redirige /api vers le backend.
# Contexte de build : racine du dépôt.
FROM node:24-alpine AS build
WORKDIR /app
# L'API est servie sur le même domaine que le site : URL de base vide.
ARG VITE_GOOGLE_CLIENT_ID=''
ENV VITE_API_BASE_URL='' VITE_GOOGLE_CLIENT_ID=$VITE_GOOGLE_CLIENT_ID
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci --ignore-scripts
COPY frontend/ .
RUN npm run build:web

FROM caddy:2-alpine
COPY --from=build /app/dist/web /srv
COPY infrastructure/caddy/Caddyfile /etc/caddy/Caddyfile
