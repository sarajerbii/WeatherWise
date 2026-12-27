# ---- Étape 1 : compilation Angular ----
FROM node:22-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm ci --no-audit --no-fund
COPY . .
# Adresse de Keycloak vue par le navigateur
ARG KEYCLOAK_URL=http://localhost:8180
RUN sed -i "s#http://localhost:8180#${KEYCLOAK_URL}#" src/environments/environment.prod.ts && npm run build

# ---- Étape 2 : Nginx (site + /api vers api-gateway:8088) ----
FROM nginx:alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/weatherwise-frontend/browser /usr/share/nginx/html
EXPOSE 80
