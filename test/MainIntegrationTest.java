import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

public class MainIntegrationTest {
    public static void executar(TestRunner r) {
        r.test("Main: flux complet PvP amb victòria de X i marcador", MainIntegrationTest::testFluxPvPVictoriaX);
        r.test("Main: canviar configuració de 3x3 a 4x4 aplica a la nova partida", MainIntegrationTest::testCanviMidaAplicat);
        r.test("Main: guardar amb -1 en columna, carregar, completar a empat i eliminar fitxer", MainIntegrationTest::testGuardarCarregarEmpatIEliminar);
        r.test("Main: eliminar partida des del menú de gestió", MainIntegrationTest::testEliminarPartidaDesdeMenu);
        r.test("Main: flux complet PvC contra IA difícil", MainIntegrationTest::testFluxPvCIADificil);
    }

    private static String executarMain(Joc joc, String entrada) {
        ByteArrayInputStream in = new ByteArrayInputStream(entrada.getBytes(StandardCharsets.UTF_8));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        TUI tui = new TUI(in, new PrintStream(out, true, StandardCharsets.UTF_8));
        Main main = new Main(joc, tui);
        main.executar();
        return out.toString(StandardCharsets.UTF_8);
    }

    private static void testFluxPvPVictoriaX() throws Exception {
        TestRunner.withTempDir(dir -> {
            Joc joc = new Joc(dir.resolve("config"), dir.resolve("savedgames"));
            String entrada = String.join("\n",
                    "1",
                    "0", "0",
                    "1", "0",
                    "0", "1",
                    "1", "1",
                    "0", "2",
                    "n",
                    "4"
            ) + "\n";

            String sortida = executarMain(joc, entrada);
            TestRunner.assertTrue(sortida.contains("El jugador 1 (X) ha guanyat!"), "Ha de mostrar victòria de X");
            TestRunner.assertTrue(sortida.contains("Jugador 1 (X): 1"), "Ha d'actualitzar marcador");
            TestRunner.assertTrue(sortida.contains("Adéu!"), "Ha de sortir netament");
        });
    }

    private static void testCanviMidaAplicat() throws Exception {
        TestRunner.withTempDir(dir -> {
            Joc joc = new Joc(dir.resolve("config"), dir.resolve("savedgames"));
            String entrada = String.join("\n",
                    "1",   // Nova partida (3x3)
                    "-2",  // Abandonar sense guardar
                    "3",   // Configuració
                    "1",   // Canviar mida
                    "4",   // Nova mida 4x4
                    "4",   // Tornar enrere
                    "1",   // Nova partida (ha de ser 4x4)
                    "-2",  // Abandonar
                    "4"    // Sortir
            ) + "\n";

            String sortida = executarMain(joc, entrada);
            TestRunner.assertTrue(sortida.contains("Taulell (3x3):"), "Primera partida 3x3");
            TestRunner.assertTrue(sortida.contains("Taulell (4x4):"), "Segona partida ha d'aplicar la mida 4x4");
            TestRunner.assertEquals(4, joc.getMidaTaulell(), "Configuració actualitzada a 4");
        });
    }

    private static void testGuardarCarregarEmpatIEliminar() throws Exception {
        TestRunner.withTempDir(dir -> {
            Joc joc = new Joc(dir.resolve("config"), dir.resolve("savedgames"));
            // Deixar 2 caselles lliures, guardar posant -1 a la columna, carregar, empatar i eliminar fitxer
            String entrada = String.join("\n",
                    "1",       // Nova partida
                    "0", "0",  // X
                    "1", "1",  // O
                    "0", "1",  // X
                    "0", "2",  // O
                    "2", "0",  // X
                    "1", "0",  // O
                    "1", "2",  // X
                    "2", "-1", // Guardar posant -1 a columna
                    "2",       // Carregar / Gestionar partides
                    "1",       // Carregar una partida
                    "1",       // Selecciona la 1a
                    "2", "2",  // O
                    "2", "1",  // X -> Empat
                    "s",       // Eliminar fitxer guardat
                    "4"        // Sortir
            ) + "\n";

            String sortida = executarMain(joc, entrada);
            TestRunner.assertTrue(sortida.contains("Partida guardada correctament com:"), "Confirmació de guardat");
            TestRunner.assertTrue(sortida.contains("Empat!"), "Ha de detectar empat després de carregar");
            TestRunner.assertTrue(sortida.contains("Fitxer eliminat:"), "Ha d'eliminar fitxer guardat");
            TestRunner.assertEquals(0, joc.llistarPartidesGuardades().length, "No queden fitxers guardats");
        });
    }

    private static void testEliminarPartidaDesdeMenu() throws Exception {
        TestRunner.withTempDir(dir -> {
            Joc joc = new Joc(dir.resolve("config"), dir.resolve("savedgames"));
            String entrada = String.join("\n",
                    "1",       // Nova partida
                    "0", "0",  // X
                    "-1",      // Guardar i sortir
                    "2",       // Carregar / Gestionar
                    "2",       // Eliminar una partida
                    "1",       // Selecciona la 1a
                    "s",       // Confirma eliminació
                    "4"        // Sortir
            ) + "\n";

            String sortida = executarMain(joc, entrada);
            TestRunner.assertTrue(sortida.contains("Partida eliminada:"), "Confirmació d'eliminació");
            TestRunner.assertTrue(sortida.contains("No hi ha partides guardades."), "Llista buida després d'eliminar");
            TestRunner.assertEquals(0, joc.llistarPartidesGuardades().length, "Directori sense partides");
        });
    }

    private static void testFluxPvCIADificil() throws Exception {
        TestRunner.withTempDir(dir -> {
            // Simulem primer la seqüència exacta contra IA difícil (determinista) per construir entrades vàlides
            Joc simulacio = new Joc(dir.resolve("sim_config"), dir.resolve("sim_saved"));
            simulacio.setModeJoc(ModeJoc.PVC_DIFICIL);
            simulacio.novaPartida(3);

            StringBuilder seq = new StringBuilder("1\n");
            while (!simulacio.isPartidaAcabada()) {
                if (simulacio.esTornIA()) {
                    simulacio.jugarIA();
                    continue;
                }
                char[][] t = simulacio.getTaulell();
                int[] triada = null;
                for (int i = 0; i < 3 && triada == null; i++) {
                    for (int j = 0; j < 3 && triada == null; j++) {
                        if (t[i][j] == Joc.CASELLA_BUIDA) {
                            triada = new int[]{i, j};
                        }
                    }
                }
                seq.append(triada[0]).append('\n').append(triada[1]).append('\n');
                simulacio.jugar(triada[0], triada[1]);
            }
            seq.append("n\n4\n");

            Joc joc = new Joc(dir.resolve("config"), dir.resolve("savedgames"));
            joc.guardarConfiguracio(3, ModeJoc.PVC_DIFICIL);
            String sortida = executarMain(joc, seq.toString());

            TestRunner.assertTrue(joc.isPartidaAcabada(), "La partida PvC ha d'acabar");
            TestRunner.assertTrue(joc.getGuanyador() != 1, "El humà no ha de guanyar contra IA difícil");
            TestRunner.assertTrue(sortida.contains("La màquina (O) juga a ("), "Ha de mostrar jugada de la IA");
            TestRunner.assertTrue(sortida.contains("Empat!") || sortida.contains("La màquina (O) ha guanyat!"),
                    "Resultat coherent contra IA difícil");
        });
    }
}
