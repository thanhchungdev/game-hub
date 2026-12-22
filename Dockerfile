# Build: compile, then cut Java down to the modules the server uses
FROM eclipse-temurin:25-jdk-alpine AS build
WORKDIR /b
COPY src src
RUN find src -name '*.java' > files && javac -encoding UTF-8 -nowarn -d classes @files \
 && jlink --add-modules java.desktop,jdk.crypto.ec --strip-java-debug-attributes --no-header-files --no-man-pages --compress zip-6 --output /jre

FROM alpine:3.22
RUN apk add --no-cache fontconfig ttf-dejavu tzdata && fc-cache -f && adduser -D -u 10001 app && mkdir /data /games && chown app /data
COPY --from=build /jre /jre
COPY --from=build /b/classes /app/classes
COPY web /app/web
USER app
WORKDIR /app
ENV XDG_CACHE_HOME=/tmp DATA_DIR=/data GAMES_DIR=/games WEB_DIR=/app/web PORT=8080 HEAP=384m TZ=Asia/Ho_Chi_Minh
VOLUME /data
EXPOSE 8080
HEALTHCHECK --interval=60s --timeout=10s --start-period=20s CMD wget -qO- http://127.0.0.1:$PORT/health || exit 1
# Small heap, single-thread GC, light JIT: tuned for low memory rather than top speed
CMD exec /jre/bin/java -Xms16m -Xmx$HEAP -Xss256k -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -XX:ReservedCodeCacheSize=48m \
 -XX:+UseCompactObjectHeaders -XX:MinHeapFreeRatio=10 -XX:MaxHeapFreeRatio=25 -XX:+ExitOnOutOfMemoryError \
 -Djava.awt.headless=true -Dfile.encoding=UTF-8 -cp classes web.Server
