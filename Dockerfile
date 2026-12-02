# Build stage: Maven and the JDK make the application. The runtime stage does not contain them.
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /build

# Get the build plugins and the dependencies first. Docker uses this layer again while pom.xml does not change.
COPY pom.xml .
RUN mvn -B org.apache.maven.plugins:maven-dependency-plugin:3.11.0:go-offline quarkus:go-offline

# The sources and the resource bundle src/main/resources/common/ (README, "Download resources"). The bundle goes into
# the jar. Without it, the app starts, but each job fails and the health check reports DOWN.
COPY src/main src/main
RUN mvn -B package -Dmaven.test.skip=true

# Runtime stage: a Java runtime (JRE) on Alpine Linux and the application, without Maven and the sources.
FROM eclipse-temurin:25-jre-alpine

# - font-liberation: metric-compatible substitutes for the standard-14 PDF fonts (Liberation Sans, Serif and Mono for
#   Helvetica, Times and Courier), which PDFBox uses to rasterize the JPGs. Without them it draws all three with its
#   bundled LiberationSans, so Times and Courier text comes out as spaced-out sans.
# - libturbojpeg: libjpeg-turbo with the TurboJPEG 3 API (/usr/lib/libturbojpeg.so.0). It encodes the JPGs, about 6
#   times faster than ImageIO, with the same pixels (README, "Speed and memory").
# - PDFium renders the page images of the jobs that choose it. Alpine has no package for it. The musl build of
#   pdfium-binaries (https://github.com/bblanchon/pdfium-binaries) goes to /usr/local/lib, and its licenses go to
#   /usr/share/licenses/pdfium. To change the version, change the release and the SHA-256 of the two architectures.
# - The documents go to /data/workspaces. The default user (uid 1000) can write there.
RUN apk add --no-cache font-liberation libturbojpeg \
    && case "$(apk --print-arch)" in \
         x86_64) pdfium=x64; sha=9e99b29db7d665e0f437bd3757f5c1c5d927bd730f0cb7b34fe33d541f7c6c08 ;; \
         aarch64) pdfium=arm64; sha=01893124efc5a9e6d8a56666937c4df59a7030d4858e10c03d2cc7e137b50b1a ;; \
         *) echo "No PDFium build for $(apk --print-arch)"; exit 1 ;; \
       esac \
    && wget -q -O /tmp/pdfium.tgz \
         "https://github.com/bblanchon/pdfium-binaries/releases/download/chromium/8193/pdfium-linux-musl-$pdfium.tgz" \
    && echo "$sha  /tmp/pdfium.tgz" | sha256sum -c - \
    && tar --no-same-owner -xzf /tmp/pdfium.tgz -C /usr/local lib/libpdfium.so \
    && mkdir -p /usr/share/licenses/pdfium \
    && tar --no-same-owner -xzf /tmp/pdfium.tgz -C /usr/share/licenses/pdfium LICENSE licenses \
    && rm /tmp/pdfium.tgz \
    && mkdir -p /data/workspaces \
    && chown -R 1000:1000 /data

WORKDIR /app
# The dependencies are in a layer of their own. Docker uses it again when only the application changes.
COPY --from=build /build/target/quarkus-app/lib/ lib/
COPY --from=build /build/target/quarkus-app/*.jar ./
COPY --from=build /build/target/quarkus-app/app/ app/
COPY --from=build /build/target/quarkus-app/quarkus/ quarkus/

# - QUARKUS_HTTP_HOST: listen on all interfaces of the container. Docker can publish a port only in this condition.
#   scripts/run_docker.sh publishes the port on 127.0.0.1 of the host only.
# - FS_GENERATOR_HOME: the documents go to /data/workspaces/<user>. Mount a folder of the host there to keep them.
# - QUARKUS_DATASOURCE_JDBC_URL: the database is in memory, thus each start makes a new database.
# - HOME: Fontconfig and PDFBox write their font caches to the home folder. A user id without an entry in /etc/passwd
#   gets the home folder /, which it cannot write to.
# The app then writes only to /data/workspaces and /tmp. Thus any user id can run it. scripts/run_docker.sh gives the
# user id of the host user, thus the documents belong to that user.
ENV QUARKUS_HTTP_HOST=0.0.0.0 \
    FS_GENERATOR_HOME=/data \
    QUARKUS_DATASOURCE_JDBC_URL="jdbc:h2:mem:generator;DB_CLOSE_DELAY=-1" \
    HOME=/tmp

USER 1000:1000
EXPOSE 9080
# The container is "unhealthy" when /q/health reports DOWN, for example when the image has no resource bundle.
HEALTHCHECK CMD wget -q -O /dev/null http://127.0.0.1:9080/q/health || exit 1
CMD ["java", "-jar", "/app/quarkus-run.jar"]
