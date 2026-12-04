FROM eclipse-temurin:8-jdk-jammy AS gdal-build

ARG GDAL_VERSION=3.6.2

RUN apt-get update && apt-get install -y --no-install-recommends \
    build-essential \
    cmake \
    swig \
    ant \
    libproj-dev \
    libgeos-dev \
    libtiff-dev \
    libgeotiff-dev \
    libsqlite3-dev \
    libcurl4-openssl-dev \
    libjpeg-dev \
    libpng-dev \
    libexpat1-dev \
    libxml2-dev \
    zlib1g-dev \
    libzstd-dev \
    liblzma-dev \
    libopenjp2-7-dev \
    curl \
    && rm -rf /var/lib/apt/lists/*

ENV JAVA_HOME=/opt/java/openjdk

WORKDIR /build

RUN curl -fL \
    "https://download.osgeo.org/gdal/${GDAL_VERSION}/gdal-${GDAL_VERSION}.tar.gz" \
    -o gdal.tar.gz \
    && tar -xzf gdal.tar.gz \
    && rm gdal.tar.gz

WORKDIR /build/gdal-${GDAL_VERSION}

RUN cmake -S . -B build \
    -DCMAKE_BUILD_TYPE=Release \
    -DCMAKE_POLICY_VERSION_MINIMUM=3.5 \
    -DCMAKE_INSTALL_PREFIX=/usr/local \
    -DBUILD_JAVA_BINDINGS=ON \
    -DBUILD_PYTHON_BINDINGS=OFF \
    -DBUILD_CSHARP_BINDINGS=OFF \
    -DBUILD_APPS=OFF \
    -DBUILD_TESTING=OFF \
    && cmake --build build --parallel 2 \
    && cmake --install build \
    && test -n "$(find /usr/local -name 'gdal-*.jar' -print -quit)" \
    && test -n "$(find /usr/local -name 'libgdalalljni.so' -print -quit)"

FROM maven:3.9-eclipse-temurin-21 AS app-build

WORKDIR /app

COPY pom.xml .
COPY src ./src

RUN mvn clean package -DskipTests

FROM tomcat:11.0.21-jdk21-temurin AS runtime

RUN rm -rf /usr/local/tomcat/webapps/*

COPY --from=gdal-build /usr/local /usr/local

RUN ldconfig

ENV LD_LIBRARY_PATH=/usr/local/lib:/usr/local/lib/jni:/usr/local/share/java
ENV JAVA_OPTS="-Djava.library.path=/usr/local/lib:/usr/local/lib/jni:/usr/local/share/java"
ENV GDAL_DATA=/usr/local/share/gdal

COPY --from=app-build /app/target/spruce-doctor-forest-analysis-0.0.1.war \
    /usr/local/tomcat/webapps/ROOT.war

EXPOSE 8080

CMD ["catalina.sh", "run"]
