FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S cartati && adduser -S -G cartati cartati
COPY target/acquereur-service-*.jar /app/app.jar
USER cartati
EXPOSE 8083
HEALTHCHECK --interval=20s --timeout=5s --start-period=60s --retries=3 CMD wget -qO- http://127.0.0.1:8083/actuator/health | grep -q '"UP"'
ENTRYPOINT ["java","-jar","/app/app.jar"]
