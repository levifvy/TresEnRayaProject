import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

public class TUITest {
    public static void executar(TestRunner r) {
        r.test("TUI: recuperació davant entrades no numèriques al menú principal", TUITest::testMenuNoNumeric);
        r.test("TUI: recollirJugada (-1 en fila/columna, -2 abandonar, no numèrics i EOF)", TUITest::testRecollirJugada);
        r.test("TUI: configuració i selecció de partides davant errors", TUITest::testConfigIPartides);
        r.test("TUI: renderitzat alineat, línia guanyadora ressaltada i omissió de torn final", TUITest::testRenderitzatTaulell);
        r.test("TUI: missatges de fi de partida", TUITest::testFiDePartida);
    }

    private static TUI crearTUI(String entrada, ByteArrayOutputStream sortida) {
        ByteArrayInputStream in = new ByteArrayInputStream(entrada.getBytes(StandardCharsets.UTF_8));
        PrintStream out = new PrintStream(sortida, true, StandardCharsets.UTF_8);
        return new TUI(in, out);
    }

    private static void testMenuNoNumeric() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        TUI tui = crearTUI("abc\n9\n2\n", out);
        int opcio = tui.mostrarMenu();
        TestRunner.assertEquals(2, opcio, "Ha de recuperar-se i retornar opció 2");
        String text = out.toString(StandardCharsets.UTF_8);
        TestRunner.assertTrue(text.contains("[ERROR]"), "Ha de mostrar missatge d'error");

        // EOF retorna 4 (Sortir) sense llançar excepció
        TUI tuiEof = crearTUI("", new ByteArrayOutputStream());
        TestRunner.assertEquals(4, tuiEof.mostrarMenu(), "EOF al menú principal retorna 4");
    }

    private static void testRecollirJugada() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        // -1 en fila retorna {-1, -1}
        TUI t1 = crearTUI("abc\n-1\n", out);
        TestRunner.assertArrayEquals(new int[]{-1, -1}, t1.recollirJugada(3), "-1 a fila guarda");

        // -1 en columna retorna {-1, -1} (regressió del bug [fila, -1])
        TUI t2 = crearTUI("1\n-1\n", new ByteArrayOutputStream());
        TestRunner.assertArrayEquals(new int[]{-1, -1}, t2.recollirJugada(3), "-1 a columna guarda");

        // -2 retorna {-2, -2}
        TUI t3 = crearTUI("-2\n", new ByteArrayOutputStream());
        TestRunner.assertArrayEquals(new int[]{-2, -2}, t3.recollirJugada(3), "-2 a fila abandona");

        TUI t4 = crearTUI("0\n-2\n", new ByteArrayOutputStream());
        TestRunner.assertArrayEquals(new int[]{-2, -2}, t4.recollirJugada(3), "-2 a columna abandona");

        // EOF retorna {-2, -2}
        TUI t5 = crearTUI("", new ByteArrayOutputStream());
        TestRunner.assertArrayEquals(new int[]{-2, -2}, t5.recollirJugada(3), "EOF abandona sense excepció");

        // Jugada normal després d'error
        TUI t6 = crearTUI("x\n2\ny\n1\n", new ByteArrayOutputStream());
        TestRunner.assertArrayEquals(new int[]{2, 1}, t6.recollirJugada(3), "Jugada normal recuperada");
    }

    private static void testConfigIPartides() {
        TUI tConfig = crearTUI("hola\n0\n3\n", new ByteArrayOutputStream());
        TestRunner.assertEquals(3, tConfig.mostrarMenuConfiguracio(3, ModeJoc.PVP), "Menú configuració");

        TUI tMida = crearTUI("abc\n2\n15\n7\n", new ByteArrayOutputStream());
        TestRunner.assertEquals(7, tMida.demanarNovaMida(), "Demana nova mida vàlida");

        TUI tPartides = crearTUI("z\n99\n2\n", new ByteArrayOutputStream());
        int idx = tPartides.mostrarPartidesGuardades(new String[]{"a.txt", "b.txt"}, "carregar");
        TestRunner.assertEquals(1, idx, "Índex seleccionat 1 (2a partida)");

        TUI tCancel = crearTUI("0\n", new ByteArrayOutputStream());
        TestRunner.assertEquals(-1, tCancel.mostrarPartidesGuardades(new String[]{"a.txt"}, "carregar"), "0 cancel·la");
    }

    private static void testRenderitzatTaulell() {
        char[][] taulell = {
                {'X', 'X', 'X'},
                {'O', 'O', '-'},
                {'-', '-', '-'}
        };
        int[][] linia = {{0, 0}, {0, 1}, {0, 2}};
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        TUI tui = crearTUI("", out);

        tui.mostrarTaulell(taulell, 6, true, ModeJoc.PVP, linia);
        String textAcabat = out.toString(StandardCharsets.UTF_8);
        TestRunner.assertTrue(textAcabat.contains("0   1   2"), "Inclou capçalera de columnes");
        TestRunner.assertTrue(textAcabat.contains("|*X*|*X*|*X*|"), "Ressalta línia guanyadora");
        TestRunner.assertFalse(textAcabat.contains("Torn del jugador"), "No mostra torn quan partida acabada");

        ByteArrayOutputStream outActiu = new ByteArrayOutputStream();
        TUI tuiActiu = crearTUI("", outActiu);
        tuiActiu.mostrarTaulell(taulell, 2, false, ModeJoc.PVC_DIFICIL, null);
        String textActiu = outActiu.toString(StandardCharsets.UTF_8);
        TestRunner.assertTrue(textActiu.contains("Torn de la màquina (O)..."), "Mostra torn de la màquina");
    }

    private static void testFiDePartida() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        TUI tui = crearTUI("", out);
        tui.fiDePartida(0, ModeJoc.PVP);
        tui.fiDePartida(1, ModeJoc.PVP);
        tui.fiDePartida(2, ModeJoc.PVP);
        tui.fiDePartida(2, ModeJoc.PVC_DIFICIL);
        String text = out.toString(StandardCharsets.UTF_8);
        TestRunner.assertTrue(text.contains("Empat!"), "Missatge empat");
        TestRunner.assertTrue(text.contains("El jugador 1 (X) ha guanyat!"), "Missatge J1");
        TestRunner.assertTrue(text.contains("El jugador 2 (O) ha guanyat!"), "Missatge J2");
        TestRunner.assertTrue(text.contains("La màquina (O) ha guanyat!"), "Missatge IA");
    }
}
