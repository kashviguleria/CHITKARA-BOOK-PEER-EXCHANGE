
FROM eclipse-temurin:21-jdk

WORKDIR /app

COPY . .

RUN mkdir -p out && javac -cp "lib/mysql-connector-j-26.10.0.jar" -d out src/model/*.java src/dao/*.java src/service/*.java src/Main.java

EXPOSE 8080

CMD ["sh", "-c", "java -cp out:lib/mysql-connector-j-26.10.0.jar Main"]
