Before you write any Java you need two things: the **JDK** (Java Development Kit), which compiles and runs your code, and an editor that understands Java. In this course we use JDK 21 and IntelliJ IDEA Community Edition, both free.

## 1. Install the JDK

1. Go to adoptium.net and download **Temurin 21 (LTS)** for your operating system.
2. Run the installer and keep the default options. On Windows, tick "Set JAVA_HOME variable".
3. Open a new terminal and check the installation:

```
java -version
```

You should see a line that starts with `openjdk version "21`. If the command is not found, close and reopen the terminal, or restart your computer.

## 2. Install IntelliJ IDEA

Download **IntelliJ IDEA Community Edition** from jetbrains.com and install it. On the welcome screen choose **New Project**, pick **Java**, select the JDK 21 you just installed and use **Maven** as the build system.

## 3. Your first program

Inside `src/main/java`, create a class called `Hello`:

```
public class Hello {
    public static void main(String[] args) {
        System.out.println("Hello, Java");
    }
}
```

Click the green arrow next to `main`. When "Hello, Java" appears in the Run window, your setup works.

## Common problems

- **"No SDK configured"**: open File → Project Structure and choose JDK 21.
- **Red underlines everywhere**: wait for IntelliJ to finish indexing (progress bar at the bottom right).
- **Wrong Java version in the terminal**: an older JDK is first on your PATH; uninstall it or update JAVA_HOME.
