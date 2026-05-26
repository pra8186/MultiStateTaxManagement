# React + Vite frontend. Multi-stage build:
#   stage 1: node:20-alpine produces the static dist/ via `vite build`
#   stage 2: nginxinc/nginx-unprivileged:1.27-alpine serves dist/ on port 5173
# Vite bakes VITE_* envs into the bundle at build time — they MUST be passed
# as build args, not runtime envs.

# ─── Stage 1: build ─────────────────────────────────────────────────────────
FROM node:20-alpine AS build
WORKDIR /app

# Vite bakes these into the bundle at build time. Provide harmless defaults so
# `docker build` works without --build-arg; CI/compose should override them.
# Empty = same-origin /api (nginx proxies to backend). Override only for cross-origin builds.
ARG VITE_API_BASE_URL=
ARG VITE_GOOGLE_CLIENT_ID=placeholder.apps.googleusercontent.com
ENV VITE_API_BASE_URL=$VITE_API_BASE_URL \
    VITE_GOOGLE_CLIENT_ID=$VITE_GOOGLE_CLIENT_ID

# Cache deps separately from source.
COPY package.json package-lock.json ./
RUN npm ci

# Bring source + configs in. tsconfig*.json are required by `tsc -b` in build.
COPY tsconfig.json tsconfig.node.json vite.config.ts tailwind.config.ts postcss.config.js index.html ./
COPY public ./public
COPY src ./src

RUN npm run build

# ─── Stage 2: runtime ───────────────────────────────────────────────────────
# nginx-unprivileged runs as UID 101 by default — no manual user creation needed.
# It also listens on a non-privileged port by default, so 5173 works without
# any cap_net_bind_service workarounds.
FROM nginxinc/nginx-unprivileged:1.27-alpine AS runtime

# nginx-unprivileged uses busybox httpd but doesn't ship wget/curl. Install
# wget so the HEALTHCHECK can probe /. Must switch to root briefly for apk add.
USER root
RUN apk add --no-cache wget
USER nginx

# Replace the default site with our SPA config (listens on 5173).
COPY --chown=nginx:nginx nginx.conf /etc/nginx/conf.d/default.conf

# Static assets owned by the nginx user.
COPY --from=build --chown=nginx:nginx /app/dist /usr/share/nginx/html

EXPOSE 5173

HEALTHCHECK --interval=30s --timeout=10s --start-period=10s --retries=3 \
  CMD wget --quiet --spider --tries=1 http://localhost:5173/ || exit 1

# Base image already sets a non-root USER and CMD; nothing more to do.
