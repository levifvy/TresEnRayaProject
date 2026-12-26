import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;

public class TestRunner {
    @FunctionalInterface
    public interface TestCase {
        void run() throws Exception;
    }

    @FunctionalInterface
    public interface ThrowingRunnable {
        void run() throws Exception;
    }

    @FunctionalInterface
    public interface TempDirAction {
        void run(Path tempDir) throws Exception;
    }

    private int passats = 0;
    private int fallats = 0;

    public static void main(String[] args) {
        TestRunner runner = new TestRunner();
        JocTest.executar(runner);
        TUITest.executar(runner);
        MainIntegrationTest.executar(runner);

        System.out.println("\n=== RESUM DE TESTS ===");
        System.out.println("Total executats: " + (runner.passats + runner.fallats));
        System.out.println("Passats: " + runner.passats);
        System.out.println("Fallats: " + runner.fallats);

        if (runner.fallats > 0) {
            System.exit(1);
        }
    }

    public void test(String nom, TestCase cas) {
        try {
            cas.run();
            passats++;
            System.out.println("[OK]   " + nom);
        } catch (Throwable t) {
            fallats++;
            System.out.println("[FAIL] " + nom + " -> " + t.getMessage());
            t.printStackTrace(System.out);
        }
    }

    public static void withTempDir(TempDirAction action) throws Exception {
        Path tempDir = Files.createTempDirectory("tresenraya_test_");
        try {
            action.run(tempDir);
        } finally {
            esborrarRecursivament(tempDir);
        }
    }

    private static void esborrarRecursivament(Path dir) throws IOException {
        if (!Files.exists(dir)) {
            return;
        }
        try (Stream<Path> stream = Files.walk(dir)) {
            for (Path p : stream.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(p);
            }
        }
    }

    public static void assertTrue(boolean condicio, String missatge) {
        if (!condicio) {
            throw new AssertionError(missatge);
        }
    }

    public static void assertFalse(boolean condicio, String missatge) {
        assertTrue(!condicio, missatge);
    }

    public static void assertEquals(Object esperat, Object actual, String missatge) {
        if (esperat == null ? actual != null : !esperat.equals(actual)) {
            throw new AssertionError(missatge + " (esperat: " + esperat + ", actual: " + actual + ")");
        }
    }

    public static void assertEquals(int esperat, int actual, String missatge) {
        if (esperat != actual) {
            throw new AssertionError(missatge + " (esperat: " + esperat + ", actual: " + actual + ")");
        }
    }

    public static void assertNull(Object actual, String missatge) {
        if (actual != null) {
            throw new AssertionError(missatge + " (esperat: null, actual: " + actual + ")");
        }
    }

    public static void assertNotNull(Object actual, String missatge) {
        if (actual == null) {
            throw new AssertionError(missatge + " (esperat no nul)");
        }
    }

    public static void assertArrayEquals(int[] esperat, int[] actual, String missatge) {
        if (esperat.length != actual.length) {
            throw new AssertionError(missatge + " (longitud esperada: " + esperat.length + ", actual: " + actual.length + ")");
        }
        for (int i = 0; i < esperat.length; i++) {
            if (esperat[i] != actual[i]) {
                throw new AssertionError(missatge + " (índex " + i + " esperat: " + esperat[i] + ", actual: " + actual[i] + ")");
            }
        }
    }

    public static <T extends Throwable> void assertThrows(Class<T> tipus, ThrowingRunnable accio, String missatge) {
        try {
            accio.run();
        } catch (Throwable t) {
            if (tipus.isInstance(t)) {
                return;
            }
            throw new AssertionError(missatge + " (excepció esperada: " + tipus.getSimpleName()
                    + ", obtinguda: " + t.getClass().getSimpleName() + ": " + t.getMessage() + ")");
        }
        throw new AssertionError(missatge + " (no s'ha llançat " + tipus.getSimpleName() + ")");
    }
}
