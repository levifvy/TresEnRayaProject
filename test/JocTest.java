import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class JocTest {
    public static void executar(TestRunner r) {
        r.test("Joc: creació de partides vàlides i rebuig de mides invàlides", JocTest::testMidesPartida);
        r.test("Joc: validació de coordenades i caselles ocupades", JocTest::testValidacionsJugada);
        r.test("Joc: guanyador correcte per Jugador 1 (X) i Jugador 2 (O)", JocTest::testGuanyadorCorrecte);
        r.test("Joc: jugadaGuanyadora retorna false en casella buida", JocTest::testCasellaBuidaNoGuanya);
        r.test("Joc: detecció de 3 en ratlla en totes direccions (3x3, 5x5 i 10x10)", JocTest::testDireccionsGuanyadores);
        r.test("Joc: empat normal en 3x3", JocTest::testEmpatNormal);
        r.test("Joc: guardar/carregar i completar fins empat sense bucle infinit", JocTest::testGuardarCarregarEmpat);
        r.test("Joc: càrrega de format antic (torn 1/2 i espais finals)", JocTest::testCarregarFormatAntic);
        r.test("Joc: càrrega de partida ja acabada", JocTest::testCarregarPartidaAcabada);
        r.test("Joc: col·lisió de noms en guardar dues partides seguides", JocTest::testColisioNomsGuardar);
        r.test("Joc: protecció contra path traversal", JocTest::testPathTraversal);
        r.test("Joc: càrrega de fitxers corruptes no altera estat actual", JocTest::testFitxersCorruptes);
        r.test("Joc: rebuig de fitxers que superen la mida màxima (64 KB)", JocTest::testLimitMidaFitxers);
        r.test("Joc: configuració (nou format, antic, corrupte i restauració)", JocTest::testConfiguracio);
        r.test("Joc: eliminació individual i massiva de partides", JocTest::testEliminacioPartides);
        r.test("Joc: còpies defensives de taulell i línia guanyadora", JocTest::testCopiesDefensives);
        r.test("Joc: IA fàcil sempre tria casella vàlida", JocTest::testIAFacil);
        r.test("Joc: IA difícil imbatible en 3x3 (exploració exhaustiva)", JocTest::testIADificilImbatible3x3);
        r.test("Joc: IA difícil guanya i bloqueja immediatament en 5x5 i 10x10", JocTest::testIADificilTaulellsGrans);
    }

    private static void testMidesPartida() throws Exception {
        TestRunner.withTempDir(dir -> {
            Joc joc = new Joc(dir.resolve("config"), dir.resolve("savedgames"));

            TestRunner.assertEquals(ResultatJugada.PARTIDA_NO_INICIADA, joc.jugar(0, 0), "No es pot jugar sense iniciar partida");

            for (int mida : new int[]{3, 5, 10}) {
                joc.novaPartida(mida);
                TestRunner.assertEquals(mida, joc.getTaulell().length, "Mida del taulell creada");
                TestRunner.assertEquals(mida, joc.getMidaTaulellActual(), "Mida actual");
                TestRunner.assertEquals(1, joc.getTorn(), "Torn inicial");
                TestRunner.assertEquals(3, joc.getMidaTaulell(), "novaPartida(mida) no sobrescriu mida configurada");
            }

            for (int invalida : new int[]{2, 11, -1, 0}) {
                TestRunner.assertThrows(IllegalArgumentException.class, () -> joc.novaPartida(invalida),
                        "Ha de rebutjar mida invàlida " + invalida);
            }
        });
    }

    private static void testValidacionsJugada() throws Exception {
        TestRunner.withTempDir(dir -> {
            Joc joc = new Joc(dir.resolve("config"), dir.resolve("savedgames"));
            joc.novaPartida(3);

            TestRunner.assertEquals(ResultatJugada.FORA_DE_RANG, joc.jugar(-1, 0), "Fila negativa");
            TestRunner.assertEquals(ResultatJugada.FORA_DE_RANG, joc.jugar(3, 0), "Fila massa gran");
            TestRunner.assertEquals(ResultatJugada.FORA_DE_RANG, joc.jugar(0, -1), "Columna negativa");
            TestRunner.assertEquals(ResultatJugada.FORA_DE_RANG, joc.jugar(0, 3), "Columna massa gran");
            TestRunner.assertEquals(1, joc.getTorn(), "Torn no avança en jugada fora de rang");

            TestRunner.assertEquals(ResultatJugada.OK, joc.jugar(1, 1), "Jugada vàlida");
            TestRunner.assertEquals(2, joc.getTorn(), "Torn avança");

            TestRunner.assertEquals(ResultatJugada.CASELLA_OCUPADA, joc.jugar(1, 1), "Casella ocupada");
            TestRunner.assertEquals(2, joc.getTorn(), "Torn no avança en casella ocupada");
        });
    }

    private static void testGuanyadorCorrecte() throws Exception {
        TestRunner.withTempDir(dir -> {
            Joc joc = new Joc(dir.resolve("config"), dir.resolve("savedgames"));

            // Victoria de Jugador 1 (X)
            joc.novaPartida(3);
            joc.jugar(0, 0); // X
            joc.jugar(1, 0); // O
            joc.jugar(0, 1); // X
            joc.jugar(1, 1); // O
            joc.jugar(0, 2); // X guanya
            TestRunner.assertTrue(joc.isPartidaAcabada(), "Partida acabada per X");
            TestRunner.assertEquals(1, joc.getGuanyador(), "Guanyador ha de ser Jugador 1");
            TestRunner.assertEquals(1, joc.getVictoriesJugador1(), "Marcador J1");
            TestRunner.assertEquals(ResultatJugada.PARTIDA_ACABADA, joc.jugar(2, 2), "No es pot jugar un cop acabada");

            // Victoria de Jugador 2 (O)
            joc.novaPartida(3);
            joc.jugar(0, 0); // X
            joc.jugar(1, 0); // O
            joc.jugar(0, 1); // X
            joc.jugar(1, 1); // O
            joc.jugar(2, 2); // X
            joc.jugar(1, 2); // O guanya
            TestRunner.assertTrue(joc.isPartidaAcabada(), "Partida acabada per O");
            TestRunner.assertEquals(2, joc.getGuanyador(), "Guanyador ha de ser Jugador 2");
            TestRunner.assertEquals(1, joc.getVictoriesJugador2(), "Marcador J2");
        });
    }

    private static void testCasellaBuidaNoGuanya() throws Exception {
        TestRunner.withTempDir(dir -> {
            Joc joc = new Joc(dir.resolve("config"), dir.resolve("savedgames"));
            joc.novaPartida(3);
            TestRunner.assertFalse(joc.jugadaGuanyadora(0, 0), "Casella buida no pot guanyar");
            TestRunner.assertFalse(joc.jugadaGuanyadora(1, 1), "Centre buit no pot guanyar");
            TestRunner.assertFalse(joc.jugadaGuanyadora(-1, 0), "Fora de rang no pot guanyar");
        });
    }

    private static void testDireccionsGuanyadores() throws Exception {
        TestRunner.withTempDir(dir -> {
            Joc joc = new Joc(dir.resolve("config"), dir.resolve("savedgames"));

            // 3x3 vertical
            joc.novaPartida(3);
            joc.jugar(0, 2); joc.jugar(0, 0);
            joc.jugar(1, 2); joc.jugar(1, 0);
            joc.jugar(2, 2);
            TestRunner.assertTrue(joc.isPartidaAcabada() && joc.getGuanyador() == 1, "Vertical 3x3");

            // 3x3 diagonal principal
            joc.novaPartida(3);
            joc.jugar(0, 0); joc.jugar(0, 1);
            joc.jugar(1, 1); joc.jugar(0, 2);
            joc.jugar(2, 2);
            TestRunner.assertTrue(joc.isPartidaAcabada() && joc.getGuanyador() == 1, "Diagonal principal 3x3");

            // 3x3 diagonal secundària
            joc.novaPartida(3);
            joc.jugar(0, 2); joc.jugar(0, 0);
            joc.jugar(1, 1); joc.jugar(0, 1);
            joc.jugar(2, 0);
            TestRunner.assertTrue(joc.isPartidaAcabada() && joc.getGuanyador() == 1, "Diagonal secundària 3x3");

            // 5x5 diagonal no principal
            joc.novaPartida(5);
            joc.jugar(1, 2); joc.jugar(0, 0);
            joc.jugar(2, 3); joc.jugar(0, 1);
            joc.jugar(3, 4);
            TestRunner.assertTrue(joc.isPartidaAcabada() && joc.getGuanyador() == 1, "Diagonal desplaçada 5x5");
            TestRunner.assertNotNull(joc.getLiniaGuanyadora(), "Línia guanyadora present");

            // 10x10 diagonal secundària desplaçada i horitzontal
            joc.novaPartida(10);
            joc.jugar(7, 9); joc.jugar(0, 0);
            joc.jugar(8, 8); joc.jugar(0, 1);
            joc.jugar(9, 7);
            TestRunner.assertTrue(joc.isPartidaAcabada() && joc.getGuanyador() == 1, "Diagonal secundària desplaçada 10x10");

            joc.novaPartida(10);
            joc.jugar(6, 5); joc.jugar(0, 0);
            joc.jugar(6, 6); joc.jugar(0, 1);
            joc.jugar(6, 7);
            TestRunner.assertTrue(joc.isPartidaAcabada() && joc.getGuanyador() == 1, "Horitzontal 10x10");
        });
    }

    private static void testEmpatNormal() throws Exception {
        TestRunner.withTempDir(dir -> {
            Joc joc = new Joc(dir.resolve("config"), dir.resolve("savedgames"));
            joc.novaPartida(3);
            // X X O / O O X / X X O
            joc.jugar(0, 0); // X
            joc.jugar(0, 2); // O
            joc.jugar(0, 1); // X
            joc.jugar(1, 0); // O
            joc.jugar(1, 2); // X
            joc.jugar(1, 1); // O
            joc.jugar(2, 0); // X
            joc.jugar(2, 2); // O
            joc.jugar(2, 1); // X
            TestRunner.assertTrue(joc.isPartidaAcabada(), "Partida acabada en empat");
            TestRunner.assertTrue(joc.esEmpat(), "Ha de ser empat");
            TestRunner.assertEquals(0, joc.getGuanyador(), "Guanyador 0 en empat");
            TestRunner.assertEquals(1, joc.getEmpats(), "Comptador empats");
        });
    }

    private static void testGuardarCarregarEmpat() throws Exception {
        TestRunner.withTempDir(dir -> {
            Joc joc = new Joc(dir.resolve("config"), dir.resolve("savedgames"));
            joc.novaPartida(3);
            joc.jugar(0, 0); // X
            joc.jugar(0, 2); // O
            joc.jugar(0, 1); // X
            joc.jugar(1, 0); // O
            joc.jugar(1, 2); // X
            joc.jugar(1, 1); // O
            joc.jugar(2, 0); // X
            String nom = joc.guardarPartida();

            Joc carregat = new Joc(dir.resolve("config"), dir.resolve("savedgames"));
            carregat.carregarPartida(nom);
            TestRunner.assertEquals(8, carregat.getTorn(), "Torn preservat exacte");
            TestRunner.assertEquals(nom, carregat.getPartidaCarregadaNom(), "Nom partida carregada");

            carregat.jugar(2, 2); // O
            carregat.jugar(2, 1); // X
            TestRunner.assertTrue(carregat.isPartidaAcabada() && carregat.esEmpat(), "Empat detectat després de carregar");
        });
    }

    private static void testCarregarFormatAntic() throws Exception {
        TestRunner.withTempDir(dir -> {
            Path saved = dir.resolve("savedgames");
            Files.createDirectories(saved);
            // Format antic: torn 2 (O), espais finals, sense línia MODE:
            String contingut = "2\n"
                    + "X X O \n"
                    + "O O X \n"
                    + "X - - \n";
            Files.writeString(saved.resolve("legacy.txt"), contingut, StandardCharsets.UTF_8);

            Joc joc = new Joc(dir.resolve("config"), saved);
            joc.carregarPartida("legacy.txt");
            TestRunner.assertEquals(ModeJoc.PVP, joc.getModePartidaActual(), "Mode per defecte PVP");
            TestRunner.assertEquals(8, joc.getTorn(), "Torn recalculat correctament a 8 (O)");
            TestRunner.assertEquals(2, joc.getJugadorActual(), "Jugador actual 2 (O)");

            joc.jugar(2, 2); // O
            joc.jugar(2, 1); // X
            TestRunner.assertTrue(joc.isPartidaAcabada() && joc.esEmpat(), "Empat detectat en format antic");
        });
    }

    private static void testCarregarPartidaAcabada() throws Exception {
        TestRunner.withTempDir(dir -> {
            Path saved = dir.resolve("savedgames");
            Files.createDirectories(saved);
            String contingut = "6\n"
                    + "X X X\n"
                    + "O O -\n"
                    + "- - -\n"
                    + "MODE:PVP\n";
            Files.writeString(saved.resolve("acabada.txt"), contingut, StandardCharsets.UTF_8);

            Joc joc = new Joc(dir.resolve("config"), saved);
            joc.carregarPartida("acabada.txt");
            TestRunner.assertTrue(joc.isPartidaAcabada(), "Detecta partida ja guanyada");
            TestRunner.assertEquals(1, joc.getGuanyador(), "Guanyador X");
            TestRunner.assertNotNull(joc.getLiniaGuanyadora(), "Línia guanyadora detectada");
        });
    }

    private static void testColisioNomsGuardar() throws Exception {
        TestRunner.withTempDir(dir -> {
            Joc joc = new Joc(dir.resolve("config"), dir.resolve("savedgames"));
            joc.novaPartida(3);
            String nom1 = joc.guardarPartida();
            String nom2 = joc.guardarPartida();
            TestRunner.assertFalse(nom1.equals(nom2), "Els fitxers guardats al mateix segon han de tenir noms diferents");
            TestRunner.assertEquals(2, joc.llistarPartidesGuardades().length, "Dues partides guardades");
        });
    }

    private static void testPathTraversal() throws Exception {
        TestRunner.withTempDir(dir -> {
            Path config = dir.resolve("config");
            Files.writeString(config, "mida=3\nmode=PVP\n", StandardCharsets.UTF_8);
            Joc joc = new Joc(config, dir.resolve("savedgames"));

            TestRunner.assertThrows(IOException.class, () -> joc.carregarPartida("../config"),
                    "Ha de bloquejar path traversal en carregar");
            TestRunner.assertThrows(IOException.class, () -> joc.eliminarPartida("../config"),
                    "Ha de bloquejar path traversal en eliminar");
            TestRunner.assertTrue(Files.exists(config), "El fitxer config extern no s'ha d'eliminar");
        });
    }

    private static void testFitxersCorruptes() throws Exception {
        TestRunner.withTempDir(dir -> {
            Path saved = dir.resolve("savedgames");
            Files.createDirectories(saved);
            Files.writeString(saved.resolve("corrupte1.txt"), "abc\n- - -\n- - -\n- - -\n", StandardCharsets.UTF_8);
            Files.writeString(saved.resolve("corrupte2.txt"), "1\nX Z -\n- - -\n- - -\n", StandardCharsets.UTF_8);
            Files.writeString(saved.resolve("corrupte3.txt"), "1\nX X X\n- - -\n- - -\n", StandardCharsets.UTF_8);

            Joc joc = new Joc(dir.resolve("config"), saved);
            joc.novaPartida(4);
            joc.jugar(2, 2);

            for (String nom : new String[]{"corrupte1.txt", "corrupte2.txt", "corrupte3.txt"}) {
                TestRunner.assertThrows(IOException.class, () -> joc.carregarPartida(nom),
                        "Ha de fallar en carregar " + nom);
            }

            TestRunner.assertEquals(4, joc.getMidaTaulellActual(), "L'estat actual no es modifica en error");
            TestRunner.assertEquals(2, joc.getTorn(), "El torn actual no es modifica en error");
            TestRunner.assertEquals('X', joc.getTaulell()[2][2], "El taulell actual no es modifica en error");
        });
    }

    private static void testLimitMidaFitxers() throws Exception {
        TestRunner.withTempDir(dir -> {
            Path config = dir.resolve("config");
            Path saved = dir.resolve("savedgames");
            Files.createDirectories(saved);

            String contingutMassaGran = "1\n" + "X".repeat((int) Joc.MAX_MIDA_FITXER_BYTES + 10);
            Files.writeString(config, contingutMassaGran, StandardCharsets.UTF_8);
            Files.writeString(saved.resolve("gran.txt"), contingutMassaGran, StandardCharsets.UTF_8);

            Joc joc = new Joc(config, saved);
            joc.novaPartida(4);
            joc.jugar(1, 1);

            TestRunner.assertThrows(IOException.class, joc::carregarConfiguracio,
                    "Ha de rebutjar configuració major de 64 KB");
            TestRunner.assertEquals(3, joc.getMidaTaulell(), "Configuració prèvia preservada");

            TestRunner.assertThrows(IOException.class, () -> joc.carregarPartida("gran.txt"),
                    "Ha de rebutjar partida major de 64 KB");
            TestRunner.assertEquals(4, joc.getMidaTaulellActual(), "Partida actual preservada");
            TestRunner.assertEquals('X', joc.getTaulell()[1][1], "Taulell actual preservat");
        });
    }

    private static void testConfiguracio() throws Exception {
        TestRunner.withTempDir(dir -> {
            Path config = dir.resolve("sub/config");
            Joc joc = new Joc(config, dir.resolve("savedgames"));

            joc.guardarConfiguracio(6, ModeJoc.PVC_DIFICIL);
            Joc altre = new Joc(config, dir.resolve("savedgames"));
            altre.carregarConfiguracio();
            TestRunner.assertEquals(6, altre.getMidaTaulell(), "Mida carregada");
            TestRunner.assertEquals(ModeJoc.PVC_DIFICIL, altre.getModeJoc(), "Mode carregat");

            // Format antic d'un sol enter
            Files.writeString(config, "5\n", StandardCharsets.UTF_8);
            Joc legacy = new Joc(config, dir.resolve("savedgames"));
            legacy.carregarConfiguracio();
            TestRunner.assertEquals(5, legacy.getMidaTaulell(), "Format antic mida 5");
            TestRunner.assertEquals(ModeJoc.PVP, legacy.getModeJoc(), "Mode per defecte en format antic");

            // Configuració corrupta i fora de rang
            Files.writeString(config, "99\n", StandardCharsets.UTF_8);
            TestRunner.assertThrows(IOException.class, legacy::carregarConfiguracio, "Fora de rang ha de fallar");
            TestRunner.assertEquals(5, legacy.getMidaTaulell(), "Manté valor previ en error");

            Files.writeString(config, "mode=NO_EXISTEIX\nmida=4\n", StandardCharsets.UTF_8);
            TestRunner.assertThrows(IOException.class, legacy::carregarConfiguracio, "Mode desconegut ha de fallar");

            // Restaurar predeterminada
            legacy.restaurarConfiguracioPredeterminada();
            TestRunner.assertEquals(3, legacy.getMidaTaulell(), "Mida restaurada");
            TestRunner.assertEquals(ModeJoc.PVP, legacy.getModeJoc(), "Mode restaurat");
        });
    }

    private static void testEliminacioPartides() throws Exception {
        TestRunner.withTempDir(dir -> {
            Joc joc = new Joc(dir.resolve("config"), dir.resolve("savedgames"));
            joc.novaPartida(3);
            String p1 = joc.guardarPartida();
            String p2 = joc.guardarPartida();
            String p3 = joc.guardarPartida();

            TestRunner.assertTrue(joc.eliminarPartida(p2), "Elimina p2");
            TestRunner.assertFalse(joc.eliminarPartida(p2), "Segona eliminació retorna false");
            TestRunner.assertEquals(2, joc.llistarPartidesGuardades().length, "Queden 2 partides");

            int eliminades = joc.eliminarTotesLesPartides();
            TestRunner.assertEquals(2, eliminades, "Eliminades les 2 restants");
            TestRunner.assertEquals(0, joc.llistarPartidesGuardades().length, "No queden partides");
            TestRunner.assertTrue(!p1.equals(p3), "Noms diferents");
        });
    }

    private static void testCopiesDefensives() throws Exception {
        TestRunner.withTempDir(dir -> {
            Joc joc = new Joc(dir.resolve("config"), dir.resolve("savedgames"));
            joc.novaPartida(3);
            char[][] copia = joc.getTaulell();
            copia[0][0] = 'Z';
            TestRunner.assertEquals('-', joc.getTaulell()[0][0], "Modificar còpia no altera model");

            joc.jugar(0, 0); joc.jugar(1, 0);
            joc.jugar(0, 1); joc.jugar(1, 1);
            joc.jugar(0, 2);
            int[][] linia = joc.getLiniaGuanyadora();
            linia[0][0] = 99;
            TestRunner.assertEquals(0, joc.getLiniaGuanyadora()[0][0], "Modificar còpia de línia no altera model");
        });
    }

    private static void testIAFacil() throws Exception {
        TestRunner.withTempDir(dir -> {
            Joc joc = new Joc(dir.resolve("config"), dir.resolve("savedgames"));
            joc.setModeJoc(ModeJoc.PVC_FACIL);
            joc.novaPartida(4);
            joc.jugar(1, 1);
            int[] jugadaIA = joc.jugarIA();
            TestRunner.assertNotNull(jugadaIA, "IA retorna jugada");
            TestRunner.assertTrue(joc.esPosicioValida(jugadaIA[0], jugadaIA[1]), "IA juga dins rang");
            TestRunner.assertEquals('O', joc.getTaulell()[jugadaIA[0]][jugadaIA[1]], "IA col·loca O");
        });
    }

    private static void testIADificilImbatible3x3() throws Exception {
        TestRunner.withTempDir(dir -> {
            Joc joc = new Joc(dir.resolve("config"), dir.resolve("savedgames"));
            joc.setModeJoc(ModeJoc.PVC_DIFICIL);
            joc.novaPartida(3);
            explorarTotesRespostesHuma(joc, dir);
        });
    }

    private static void explorarTotesRespostesHuma(Joc estat, Path dir) throws Exception {
        char[][] tauler = estat.getTaulell();
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                if (tauler[i][j] != Joc.CASELLA_BUIDA) {
                    continue;
                }
                Joc branca = clonarEstat(estat, dir);
                branca.jugar(i, j); // Torn humà (X)
                if (branca.isPartidaAcabada()) {
                    TestRunner.assertFalse(branca.getGuanyador() == 1,
                            "El humà (X) no pot guanyar mai contra la IA difícil en 3x3!");
                    continue;
                }
                branca.jugarIA(); // Torn IA (O)
                if (branca.isPartidaAcabada()) {
                    TestRunner.assertFalse(branca.getGuanyador() == 1,
                            "El humà (X) no pot guanyar mai contra la IA difícil en 3x3!");
                    continue;
                }
                explorarTotesRespostesHuma(branca, dir);
            }
        }
    }

    private static Joc clonarEstat(Joc original, Path dir) throws Exception {
        Path tmp = dir.resolve("clone.txt");
        char[][] t = original.getTaulell();
        StringBuilder sb = new StringBuilder();
        sb.append(original.getTorn()).append('\n');
        for (char[] fila : t) {
            sb.append(fila[0]).append(' ').append(fila[1]).append(' ').append(fila[2]).append('\n');
        }
        sb.append("MODE:PVC_DIFICIL\n");
        Files.writeString(tmp, sb.toString(), StandardCharsets.UTF_8);

        Joc copia = new Joc(dir.resolve("config"), dir);
        copia.carregarPartida("clone.txt");
        return copia;
    }

    private static void testIADificilTaulellsGrans() throws Exception {
        TestRunner.withTempDir(dir -> {
            for (int mida : new int[]{5, 10}) {
                // La IA (O) ha de guanyar immediatament si té 2 en ratlla
                Joc guanya = new Joc(dir.resolve("config"), dir.resolve("savedgames"));
                guanya.setModeJoc(ModeJoc.PVC_DIFICIL);
                guanya.novaPartida(mida);
                guanya.jugar(0, 0); // X
                guanya.jugar(2, 1); // O
                guanya.jugar(0, 1); // X
                guanya.jugar(2, 2); // O
                guanya.jugar(mida - 1, mida - 1); // X en cantonada llunyana
                int[] jIA = guanya.jugarIA();
                TestRunner.assertTrue(guanya.isPartidaAcabada() && guanya.getGuanyador() == 2,
                        "IA ha de completar victòria immediata en " + mida + "x" + mida + " (va jugar " + jIA[0] + "," + jIA[1] + ")");

                // La IA (O) ha de bloquejar immediatament si X té 2 en ratlla
                Joc bloqueja = new Joc(dir.resolve("config"), dir.resolve("savedgames"));
                bloqueja.setModeJoc(ModeJoc.PVC_DIFICIL);
                bloqueja.novaPartida(mida);
                bloqueja.jugar(3, 1); // X
                bloqueja.jugar(0, 0); // O
                bloqueja.jugar(3, 2); // X (amenaça (3,0) i (3,3))
                int[] bIA = bloqueja.jugarIA();
                TestRunner.assertTrue((bIA[0] == 3 && (bIA[1] == 0 || bIA[1] == 3)),
                        "IA ha de bloquejar amenaça immediata en " + mida + "x" + mida + " (va jugar " + bIA[0] + "," + bIA[1] + ")");
            }
        });
    }
}
