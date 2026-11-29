# ============================================================
# HostelCare API — Production Multi-Stage Dockerfile
# Hardened, Non-Root, Minimal Attack Surface
# ============================================================

# ── Stage 1: Build & Compile ─────────────────────────────────
FROM node:20-alpine AS builder

WORKDIR /app

# Install build dependencies
RUN apk add --no-cache openssl libc6-compat

# Copy dependency manifests
COPY package*.json ./
COPY prisma ./prisma/

# Install all dependencies (including devDependencies for TypeScript compilation)
RUN npm ci

# Generate Prisma Client (uses dummy URLs at image build time; real Supabase URLs come from runtime env)
RUN DATABASE_URL="postgresql://build:build@localhost:5432/build" \
    DIRECT_URL="postgresql://build:build@localhost:5432/build" \
    npx prisma generate

# Copy source code and config
COPY tsconfig.json .eslintrc.json .prettierrc ./
COPY src ./src

# Compile TypeScript to JavaScript in dist/
RUN npm run build

# Prune devDependencies to keep runtime image slim
RUN npm prune --production

# ── Stage 2: Production Runtime ──────────────────────────────
FROM node:20-alpine AS runner

WORKDIR /app

# Install dumb-init and OpenSSL for Prisma engine
RUN apk add --no-cache dumb-init openssl curl

ENV NODE_ENV=production
ENV PORT=3000

# Create upload directory and set ownership to node user
RUN mkdir -p /app/storage/uploads && chown -R node:node /app

# Copy production artifacts from builder stage
COPY --chown=node:node package*.json ./
COPY --chown=node:node prisma ./prisma
COPY --chown=node:node --from=builder /app/node_modules ./node_modules
COPY --chown=node:node --from=builder /app/dist ./dist

# Drop root privileges — run as unprivileged node user (UID 1000)
USER node

# Health check probe
HEALTHCHECK --interval=15s --timeout=5s --start-period=10s --retries=3 \
  CMD curl -f http://localhost:3000/api/v1/health || exit 1

EXPOSE 3000

# Use dumb-init to properly handle PID 1 signal forwarding (SIGTERM, SIGINT)
ENTRYPOINT ["/usr/bin/dumb-init", "--"]
CMD ["node", "dist/server.js"]
