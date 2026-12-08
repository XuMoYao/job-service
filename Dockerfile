FROM eclipse-temurin:21-jre

ARG WITH_PYTHON=false
RUN if [ "$WITH_PYTHON" = "true" ]; then \
      apt-get update && apt-get install -y --no-install-recommends python3 python3-pip \
      && ln -sf /usr/bin/python3 /usr/local/bin/python \
      && rm -rf /var/lib/apt/lists/*; \
    fi

WORKDIR /app
COPY job-application/target/*.jar app.jar
EXPOSE 8090
ENTRYPOINT ["java", "-jar", "app.jar"]