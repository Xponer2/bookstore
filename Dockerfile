# Етап 1: збираємо jar у контейнері з Maven і Java 21
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
# Спершу лише pom.xml: залежності кешуються окремим шаром і не качаються заново, якщо змінився тільки код
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src ./src
# Тести вже пройшли на етапі test конвеєра
RUN mvn -B package -DskipTests

# Етап 2: у фінальному образі лише JRE і готовий jar
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
