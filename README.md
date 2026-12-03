## GitHub

[COMP2042-Snake repository](https://github.com/KohCw-Main/COMP2042-Snake)

## Compilation Instructions

### Requirements

- Install JDK 23 or newer. This project uses JavaFX 25.0.1, which requires at least JDK 23. [JavaFX requirements](https://openjfx.io/highlights/25/)
- Use a desktop session to run the game and the JavaFX tests.
- Connect to the internet for the first build. The Maven wrapper downloads Maven and the dependencies declared in `pom.xml`, including JavaFX and JUnit.

### Build and run on Windows

1. Open PowerShell in the project folder containing `pom.xml` and `mvnw.cmd`.
2. Check that Maven is using the correct JDK.

   ```powershell
   .\mvnw.cmd -version
   ```

3. Compile the game and copy its resources to `target/classes`.

   ```powershell
   .\mvnw.cmd compile
   ```

4. Launch the game using the JavaFX Maven plugin.

   ```powershell
   .\mvnw.cmd javafx:run
   ```

5. To run the JUnit suite or build the JAR, use the commands below. The `package` command runs the tests before creating `target/snake-javafx.jar`.

   ```powershell
   .\mvnw.cmd test
   .\mvnw.cmd package
   ```

On macOS or Linux, use `sh ./mvnw` in place of `.\mvnw.cmd`.