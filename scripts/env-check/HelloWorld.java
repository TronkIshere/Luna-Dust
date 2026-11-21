// Toolchain check only (docs/DEVELOPMENT_ENVIRONMENT.md). Not backend code; the build tool is chosen by ADR-08.
public class HelloWorld {
    public static void main(String[] args) {
        System.out.println("Hello, Luna Dust (Java " + System.getProperty("java.version") + ")");
    }
}
