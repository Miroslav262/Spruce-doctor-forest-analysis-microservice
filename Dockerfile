
FROM maven:3.9-eclipse-temurin-21 AS builder

WORKDIR /app

COPY pom.xml .

RUN mvn -B dependency:go-offline

COPY src ./src

RUN mvn -B clean package -DskipTests


FROM tomcat:11.0-jre21-temurin-noble

RUN rm -rf /usr/local/tomcat/webapps/*

COPY context.xml /usr/local/tomcat/conf/context.xml

COPY --from=builder \
   /app/target/spruce-doctor.war \
   /usr/local/tomcat/webapps/ROOT.war

EXPOSE 8080

CMD ["catalina.sh", "run"]
