# Maven dockerfiles available from https://github.com/carlossg/docker-maven
FROM maven:3.9-eclipse-temurin-25

# Metric-compatible substitutes for the standard-14 PDF fonts (Liberation Sans, Serif and Mono for Helvetica,
# Times and Courier), which PDFBox uses to rasterize the JPGs. Without them it draws all three with its bundled
# LiberationSans, so Times and Courier text comes out as spaced-out sans.
RUN apt-get update \
    && apt-get install -y --no-install-recommends fonts-liberation \
    && rm -rf /var/lib/apt/lists/*

# set work directory
WORKDIR /ssd_gen

# Pre-fetch everything Maven and Quarkus need, so this layer is reused while pom.xml is unchanged:
# - dependency:go-offline: the build plugins and their dependencies
# - quarkus:go-offline: the application dependencies for the build, tests and dev mode
# - quarkus:dev with the JVM option -version: resolves the dev mode launcher's own classpath, then the
#   launched JVM prints its version and exits, so dev mode ends instead of serving
COPY pom.xml /ssd_gen
RUN mvn -B org.apache.maven.plugins:maven-dependency-plugin:3.11.0:go-offline quarkus:go-offline \
    && mvn -B quarkus:dev -Djvm.args=-version -Dquarkus.analytics.disabled=true

# freq changing files are added below
COPY . /ssd_gen

# use this to run the api server. Dev mode listens on localhost only unless quarkus.http.host is set.
# maven.test.skip: dev mode compiles the test sources without pom.xml's testExcludes, and the excluded
# launchers don't compile
CMD ["mvn", "quarkus:dev", "-Dquarkus.http.host=0.0.0.0", "-Dquarkus.analytics.disabled=true", "-Dmaven.test.skip=true"]
