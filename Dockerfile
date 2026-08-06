FROM eclipse-temurin:21-jdk

RUN apt-get update && \
    apt-get install -y ffmpeg python3 python3-pip curl && \
    pip3 install --upgrade pip && \
    pip3 install yt-dlp && \
    rm -rf /var/lib/apt/lists/*

WORKDIR /app

COPY build/libs/video-trimmer-*.jar app.jar

EXPOSE 8080

CMD ["java", "-jar", "app.jar"]
