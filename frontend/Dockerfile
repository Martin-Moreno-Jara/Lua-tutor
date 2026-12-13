# Frontend: compila con Vite y sirve el resultado con nginx, que además reenvía /api al backend.
# Contexto de construcción: la raíz del repo (lo hace docker-compose.yaml), porque `npm run build`
# comprueba tipos también en las pruebas, que importan las fixtures de shared/fixtures.

FROM node:22-alpine AS build
WORKDIR /app/frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
COPY shared/ /app/shared/
RUN npm run build

FROM nginx:1.27-alpine
COPY frontend/nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/frontend/dist /usr/share/nginx/html
EXPOSE 80
