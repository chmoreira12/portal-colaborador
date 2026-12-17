FROM eclipse-temurin:21.0.13.1_2-jdk-noble@sha256:43151467884a80872f6b3683c08969a8d07188ce3d0c357da52bb7e931c350c1 AS build

# Temporary CVE-2026-136270 and CVE-2026-150246 remediation until corrected base digests are adopted.
RUN set -eu; \
    installed_packages="$(dpkg-query -W -f='${binary:Package} ${source:Package} ${db:Status-Status}\n')"; \
    glibc_packages="$(printf '%s\n' "$installed_packages" | awk '$2 == "glibc" && $3 == "installed" {print $1}')"; \
    test -n "$glibc_packages"; \
    apt-get update --error-on=any; \
    DEBIAN_FRONTEND=noninteractive apt-get install -y --no-install-recommends --only-upgrade --no-remove $glibc_packages login passwd; \
    DEBIAN_FRONTEND=noninteractive apt-get install -y --no-install-recommends unzip; \
    for package in $glibc_packages; do \
        dpkg --compare-versions "$(dpkg-query -W -f='${Version}' "$package")" ge '2.39-0ubuntu8.13'; \
    done; \
    for package in login passwd; do \
        dpkg --compare-versions "$(dpkg-query -W -f='${Version}' "$package")" ge '1:4.13+dfsg1-4ubuntu3.4'; \
    done; \
    rm -rf /var/lib/apt/lists/*

WORKDIR /workspace
COPY colaborador-service/.mvn/ .mvn/
COPY colaborador-service/mvnw colaborador-service/pom.xml ./
COPY portal-security-common/pom.xml /security-common/pom.xml
COPY portal-security-common/src/ /security-common/src/
RUN ./mvnw -B -f /security-common/pom.xml -DskipTests install
RUN ./mvnw -B dependency:go-offline

COPY colaborador-service/src/ src/
RUN ./mvnw -B -DskipTests package

FROM eclipse-temurin:21.0.13.1_2-jre-noble@sha256:d8c4be3c3bfbb003cf84ce7ad32dd73533cee8f21bd8a0a1f9a38eaddcdfd443 AS runtime

# Temporary CVE-2026-136270 and CVE-2026-150246 remediation until corrected base digests are adopted.
RUN set -eu; \
    installed_packages="$(dpkg-query -W -f='${binary:Package} ${source:Package} ${db:Status-Status}\n')"; \
    glibc_packages="$(printf '%s\n' "$installed_packages" | awk '$2 == "glibc" && $3 == "installed" {print $1}')"; \
    test -n "$glibc_packages"; \
    apt-get update --error-on=any; \
    DEBIAN_FRONTEND=noninteractive apt-get install -y --no-install-recommends --only-upgrade --no-remove $glibc_packages login passwd; \
    for package in $glibc_packages; do \
        dpkg --compare-versions "$(dpkg-query -W -f='${Version}' "$package")" ge '2.39-0ubuntu8.13'; \
    done; \
    for package in login passwd; do \
        dpkg --compare-versions "$(dpkg-query -W -f='${Version}' "$package")" ge '1:4.13+dfsg1-4ubuntu3.4'; \
    done; \
    rm -rf /var/lib/apt/lists/*

RUN groupadd --gid 10001 app \
    && useradd --uid 10001 --gid app --no-create-home --shell /usr/sbin/nologin app
WORKDIR /app
COPY --from=build /workspace/target/colaborador-service-*.jar app.jar

USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
