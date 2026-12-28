# Media

Spring Boot 4 / Java 25 application with session-based Spring Security authentication,
Thymeleaf user management, Oracle Free persistence and Flyway migrations.

## First start

Run all commands from the project root. Java 25 and Docker Desktop with Linux
containers are required for the application and Oracle respectively.

1. Copy the environment template:

   ```powershell
   Copy-Item .env.example .env
   ```

2. Edit `.env` and replace all three example passwords. 

3. Initialize and start Oracle:

   ```powershell
   compose_run.cmd
   ```

4. Start the application:

   ```powershell
   mvn spring-boot:run
   ```

5. Open <http://localhost:8080> and sign in using `INITIAL_USER_USERNAME` and `INITIAL_USER_PASSWORD` from `.env`.
