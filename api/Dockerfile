FROM eclipse-temurin:21-jdk AS construccion
WORKDIR /app
COPY . .
RUN sed -i 's/\r$//' gradlew && chmod +x gradlew && ./gradlew installDist --no-daemon

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=construccion /app/build/install/hogarea-api ./
ENV PORT=8080
EXPOSE 8080
CMD ["bin/hogarea-api"]
