# Stage 1: Build
FROM gradle:8.5-jdk21 AS build
WORKDIR /app

COPY build.gradle settings.gradle ./
COPY src ./src

# Testele rulează în CI, unde există Docker pentru Testcontainers
RUN gradle bootJar --no-daemon

# Jar-ul despachetat pornește mai repede: Java nu mai citește bibliotecile dintr-o arhivă în altă arhivă
RUN java -Djarmode=tools -jar build/libs/*.jar extract --destination extracted \
    && mv extracted/*.jar extracted/app.jar

# Stage 2: Runtime
FROM eclipse-temurin:21-jre
WORKDIR /app

COPY --from=build /app/extracted ./

EXPOSE 8080

# Pentru planul gratuit Render (0.1 CPU, 512 MB):
#   TieredStopAtLevel=1 - compilare JIT rapidă, pornire mai scurtă
#   MaxRAMPercentage=50 - 256 MB heap, restul rămâne pentru memoria din afara heap-ului
ENTRYPOINT ["java","-XX:TieredStopAtLevel=1","-XX:MaxRAMPercentage=50","-jar","app.jar"]
