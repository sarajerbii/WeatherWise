# ---- Étape 1 : compilation Angular ----
FROM node:22-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm ci
COPY . .
RUN npm run build

# ---- Étape 2 : Nginx (frontend + proxy /api -> api-gateway:8080) ----
FROM nginx:alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/weatherwise-frontend/browser /usr/share/nginx/html
EXPOSE 80
