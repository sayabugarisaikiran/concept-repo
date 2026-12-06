# Java standalone · Build a JAR by hand

Use JDK 21 or newer. Run these commands from the `java-standalone` directory. The example starts a small HTTP server using the JDK's built-in `HttpServer`.

## 1. Compile the source

```sh
mkdir -p out/classes
javac -d out/classes src/main/java/Main.java
ls out/classes
```

Look for `Main.class`. It contains JVM bytecode, which the JVM can run or the JAR tool can package directly.

## 2. Run the compiled class

```sh
java -cp out/classes Main
```

Open `http://localhost:8080/`. In iximiuz Labs, open the browser URL for forwarded port 8080. You should see **Java Standalone is running**. Press Ctrl+C to free the port before running the JAR.

## 3. Create and inspect the executable JAR

```sh
jar --create --file out/java-standalone.jar --main-class Main -C out/classes .
jar --list --file out/java-standalone.jar
```

Find `Main.class` and `META-INF/MANIFEST.MF` in the listing. The `--main-class Main` flag writes `Main-Class: Main` to the manifest so the Java launcher knows where to start.

## 4. Run the JAR

```sh
java -jar out/java-standalone.jar
```

Open the same port in your browser, or use `curl -fsS http://localhost:8080/` in another terminal. To use a different port, pass it after the JAR filename. For example, `java -jar out/java-standalone.jar 8081`.

## Classroom exercise

Change the heading in `Main.java` and restart the existing JAR. What appears in the browser? Recompile the source, recreate the JAR, and restart it again. Compare the two results.
