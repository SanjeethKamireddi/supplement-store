# ---- build ----
FROM node:20-alpine AS build
WORKDIR /app
COPY package.json ./
RUN npm install
COPY . .
# API URL is baked in at build time; override with --build-arg
ARG VITE_API_URL=http://localhost:8080
ARG VITE_FB_API_KEY=
ARG VITE_FB_AUTH_DOMAIN=
ARG VITE_FB_PROJECT_ID=
ARG VITE_FB_APP_ID=
ARG VITE_CLOUDINARY_CLOUD_NAME=
ARG VITE_CLOUDINARY_UPLOAD_PRESET=
ENV VITE_API_URL=$VITE_API_URL \
    VITE_FB_API_KEY=$VITE_FB_API_KEY \
    VITE_FB_AUTH_DOMAIN=$VITE_FB_AUTH_DOMAIN \
    VITE_FB_PROJECT_ID=$VITE_FB_PROJECT_ID \
    VITE_FB_APP_ID=$VITE_FB_APP_ID \
    VITE_CLOUDINARY_CLOUD_NAME=$VITE_CLOUDINARY_CLOUD_NAME \
    VITE_CLOUDINARY_UPLOAD_PRESET=$VITE_CLOUDINARY_UPLOAD_PRESET
RUN npm run build

# ---- serve ----
FROM nginx:alpine
COPY --from=build /app/dist /usr/share/nginx/html
COPY nginx.conf /etc/nginx/conf.d/default.conf
EXPOSE 80
