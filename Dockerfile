FROM eclipse-temurin:21-jdk AS gdal-build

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
    && rm -rf /var/lib/apt/lists/*

ENV JAVA_HOME=/opt/java/openjdk

WORKDIR /build

RUN apt-get update && apt-get install -y --no-install-recommends curl \
    && curl -fL \
       "https://download.osgeo.org/gdal/${GDAL_VERSION}/gdal-${GDAL_VERSION}.tar.gz" \
       -o gdal.tar.gz \
    && tar -xzf gdal.tar.gz \
    && rm gdal.tar.gz \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /build/gdal-${GDAL_VERSION}

RUN cmake -S . -B build \
    -DCMAKE_BUILD_TYPE=Release \
    -DCMAKE_INSTALL_PREFIX=/usr/local \
    -DBUILD_JAVA_BINDINGS=ON \
    -DBUILD_PYTHON_BINDINGS=OFF \
    -DBUILD_CSHARP_BINDINGS=OFF \
    -DBUILD_APPS=OFF \
    -DBUILD_TESTING=OFF \
    && cmake --build build --parallel 2 \
    && cmake --install build \
    && test -n "$(find /usr/local -name 'gdal.jar' -print -quit)" \
    && test -n "$(find /usr/local -name 'libgdalalljni.so' -print -quit)"

FROM maven:3.9-eclipse-temurin-21 AS app-build

WORKDIR /app

COPY pom.xml .
COPY src ./src

RUN mvn clean package -DskipTests

FROM eclipse-temurin:21-jre AS runtime

ARG TOMCAT_VERSION=11.0.21

RUN apt-get update && apt-get install -y --no-install-recommends \
    curl \
    libgdal32 \
    gdal-data \
    && rm -rf /var/lib/apt/lists/*

RUN curl -fL \
    "https://archive.apache.org/dist/tomcat/tomcat-11/v${TOMCAT_VERSION}/bin/apache-tomcat-${TOMCAT_VERSION}.tar.gz" \
    -o /tmp/tomcat.tar.gz \
    && mkdir -p /opt/tomcat \
    && tar -xzf /tmp/tomcat.tar.gz \
       --strip-components=1 \
       -C /opt/tomcat \
    && rm /tmp/tomcat.tar.gz

COPY --from=gdal-build /usr/local /usr/local

RUN ldconfig

ENV LD_LIBRARY_PATH="/usr/local/lib:/usr/local/lib/jni:/usr/local/share/java"

ENV JAVA_OPTS="-Djava.library.path=/usr/local/lib:/usr/local/lib/jni:/usr/local/share/java"

COPY --from=app-build /app/target/*.war \
    /opt/tomcat/webapps/forest-analysis.war

EXPOSE 8080

WORKDIR /opt/tomcat

CMD ["bin/catalina.sh", "run"]
