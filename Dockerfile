# syntax=docker/dockerfile:1

# ---------- Stage 1: build the Spring Boot jar inside Docker ----------
# Gradle 8.13 matches gradle/wrapper/gradle-wrapper.properties.
FROM gradle:8.13-jdk21 AS build
WORKDIR /workspace

# Build scripts first, so dependencies are cached and only
# re-downloaded when the build files change.
COPY settings.gradle build.gradle ./
RUN gradle --no-daemon dependencies > /dev/null

COPY src ./src
# bootJar produces only the runnable jar (no -plain.jar) and skips tests.
RUN gradle --no-daemon bootJar && \
    cp build/libs/*.jar /workspace/app.jar

# ---------- Stage 2: runtime image ----------
FROM eclipse-temurin:21-jre

# ffmpeg/ffprobe for trimming and splitting, python3 to run yt-dlp.
RUN apt-get update && \
    apt-get install -y --no-install-recommends ffmpeg python3 curl ca-certificates && \
    rm -rf /var/lib/apt/lists/*

# yt-dlp (official release, works on amd64 and arm64).
RUN curl -fsSL https://github.com/yt-dlp/yt-dlp/releases/latest/download/yt-dlp \
        -o /usr/local/bin/yt-dlp && \
    chmod 755 /usr/local/bin/yt-dlp && \
    yt-dlp --version

# Deno, the JavaScript runtime yt-dlp needs for YouTube.
COPY --from=denoland/deno:bin /deno /usr/local/bin/deno

# Run as a normal user, not root.
RUN useradd --create-home --shell /usr/sbin/nologin app
USER app
WORKDIR /app

COPY --from=build /workspace/app.jar app.jar

# Linux tool locations; these override the Windows paths in application.yml.
ENV FFMPEG_PATH=/usr/bin/ffmpeg \
    FFMPEG_PROBEPATH=/usr/bin/ffprobe \
    FFMPEG_YTDLPPATH=/usr/local/bin/yt-dlp \
    FFMPEG_DENOPATH=/usr/local/bin/deno \
    JAVA_OPTS=""

EXPOSE 8080

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
