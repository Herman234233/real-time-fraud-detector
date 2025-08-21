# ---------- stage 1 prepare for jar----------
FROM maven:3.9.6-eclipse-temurin-17-alpine AS builder
WORKDIR /src

# avoid download dependencies everytime
COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src

# speed up，remove this if not necessary
RUN mkdir -p /root/.m2 && \
   printf '<settings><mirrors><mirror><id>aliyun</id><mirrorOf>*</mirrorOf><url>https://maven.aliyun.com/repository/public</url></mirror></mirrors></settings>' > /root/.m2/settings.xml

RUN mvn -B package -DskipTests

# ---------- stage 2 : build running image ----------
FROM eclipse-temurin:17-jre-alpine
ENV TZ=Asia/Shanghai \
    JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -XX:+UseG1GC"

# add non-root user
RUN addgroup -g 1000 app && adduser -u 1000 -G app -s /bin/sh -D app

WORKDIR /app
COPY --from=builder /src/target/real-time-fraud-detector-0.0.1-SNAPSHOT.jar app.jar
RUN chown app:app /app/app.jar
USER 1000

EXPOSE 8080
ENTRYPOINT ["sh","-c","java $JAVA_OPTS -jar app.jar"]