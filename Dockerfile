# syntax=docker/dockerfile:1

FROM clojure:temurin-25-lein AS builder

# Node 26 from NodeSource
RUN apt-get update \
 && apt-get install -y --no-install-recommends ca-certificates curl gnupg \
 && mkdir -p /etc/apt/keyrings \
 && curl -fsSL https://deb.nodesource.com/gpgkey/nodesource-repo.gpg.key \
    | gpg --dearmor -o /etc/apt/keyrings/nodesource.gpg \
 && echo "deb [signed-by=/etc/apt/keyrings/nodesource.gpg] https://deb.nodesource.com/node_26.x nodistro main" \
    > /etc/apt/sources.list.d/nodesource.list \
 && apt-get update \
 && apt-get install -y --no-install-recommends nodejs \
 && rm -rf /var/lib/apt/lists/*

WORKDIR /app

# Dependencies before source files so they stay cached
COPY package.json package-lock.json ./
RUN npm ci
COPY shadow-cljs.edn ./
RUN npx shadow-cljs classpath > /dev/null
COPY project.clj ./
COPY src/cljc/chili_sintagma/version.cljc src/cljc/chili_sintagma/
RUN lein deps

# release JS before uberjar
COPY src src
COPY resources resources
RUN npm run release \
 && lein uberjar


FROM eclipse-temurin:25-jre AS runner

RUN useradd --system --no-create-home app
WORKDIR /app
COPY --from=builder /app/target/uberjar/chili-sintagma.jar app.jar
USER app

# Listen on all interfaces inside the container
# compose.yaml publishes the port only on the host's 127.0.0.1
ENV HOST=0.0.0.0 PORT=3000
EXPOSE 3000
CMD ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]