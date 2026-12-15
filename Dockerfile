FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /app

COPY pom.xml .
COPY settings.xml .
COPY src ./src

RUN rm -rf target && mvn -s settings.xml -U -B package -DskipTests

FROM tomcat:11-jdk21

RUN rm -rf /usr/local/tomcat/webapps/*

COPY --from=build /app/target/*.war /usr/local/tomcat/webapps/ROOT.war

EXPOSE 8080

CMD ["sh", "-c", "sed -i 's/port=\"8080\"/port=\"${PORT:-8080}\"/g' /usr/local/tomcat/conf/server.xml && catalina.sh run"]