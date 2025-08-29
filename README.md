# Bajaj Finserv Health – JAVA Qualifier

Spring Boot solution that:
- Registers a webhook on startup
- Chooses SQL (Q1/Q2) based on regNo last two digits
- Submits SQL to webhook with JWT token

## Build
```bash
mvn clean package
```

## Run
```bash
java -jar target/bfh-java-qualifier-1.0.0.jar
```

## Submission
- GitHub repo: https://github.com/<your-username>/bfh-java-qualifier.git
- JAR link: https://github.com/<your-username>/bfh-java-qualifier/raw/main/target/bfh-java-qualifier-1.0.0.jar
