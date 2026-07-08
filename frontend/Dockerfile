# NEXT_PUBLIC_* variables are inlined into the client bundle at *build*
# time, but they only ever need to resolve on the browser running on the
# host machine (not inside this container) - since docker-compose maps
# each backend service to the same port on the host that the browser
# already targets, the compiled-in defaults in src/lib/config.ts
# (http://localhost:8080, etc.) are correct as-is without passing build args.
FROM node:22-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm ci
COPY . .
RUN npm run build

FROM node:22-alpine
WORKDIR /app
ENV NODE_ENV=production
COPY --from=build /app/public ./public
COPY --from=build /app/.next ./.next
COPY --from=build /app/node_modules ./node_modules
COPY --from=build /app/package.json ./package.json
EXPOSE 3000
CMD ["npm", "start"]
