# syntax=docker/dockerfile:1
#
# 计算机学科在线作业系统 —— 多阶段构建
#   阶段 1：Node 构建 Vue 3 前端，产物落到 src/main/resources/static
#   阶段 2：Maven 打包 Spring Boot 4 可执行 jar（前端静态资源已在 classpath 内）
#   阶段 3：精简 JRE 运行时镜像
#

# ---------- 阶段 1：前端构建 ----------
FROM node:22-alpine AS frontend
WORKDIR /workspace/frontend

# 先只拷依赖清单，利用镜像层缓存
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci --no-audit --no-fund

COPY frontend/ ./
# vite.config.js 的 outDir 为 ../src/main/resources/static
RUN npm run build

# ---------- 阶段 2：后端打包 ----------
FROM maven:3.9.9-eclipse-temurin-21 AS backend
WORKDIR /workspace

# 先解析依赖，源码变动时可复用该层
COPY pom.xml ./
RUN mvn -B -q dependency:go-offline || true

COPY src ./src
COPY --from=frontend /workspace/src/main/resources/static ./src/main/resources/static

RUN mvn -B -DskipTests package \
    && cp target/*-1.0.0.jar /workspace/app.jar

# ---------- 阶段 3：运行时 ----------
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# 时区，保证 Jackson 输出的时间与演示预期一致
RUN apk add --no-cache tzdata \
    && cp /usr/share/zoneinfo/Asia/Shanghai /etc/localtime \
    && echo "Asia/Shanghai" > /etc/timezone

COPY --from=backend /workspace/app.jar /app/app.jar

ENV TZ=Asia/Shanghai \
    JAVA_OPTS="-XX:MaxRAMPercentage=75 -Dfile.encoding=UTF-8"

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=40s --retries=3 \
    CMD wget -qO- http://127.0.0.1:8080/api/public/health || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
