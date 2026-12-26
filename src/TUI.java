import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Objects;
import java.util.Scanner;

public class TUI {
    private final Scanner sc;
    private final PrintStream out;

    public TUI() {
        this(System.in, System.out, charsetConsola());
    }

    public TUI(InputStream in, PrintStream out) {
        this(in, out, StandardCharsets.UTF_8);
    }

    private TUI(InputStream in, PrintStream out, Charset charset) {
        this.sc = new Scanner(Objects.requireNonNull(in, "L'entrada no pot ser nul·la."), charset);
        this.out = Objects.requireNonNull(out, "La sortida no pot ser nul·la.");
    }

    private static Charset charsetConsola() {
        return System.console() != null ? System.console().charset() : StandardCharsets.UTF_8;
    }

    private Integer llegirEnter(String prompt) {
        while (true) {
            out.print(prompt);
            if (!sc.hasNextLine()) {
                out.println();
                return null;
            }
            String linia = sc.nextLine().trim();
            try {
                return Integer.parseInt(linia);
            } catch (NumberFormatException e) {
                mostrarMissatgeError("Introdueix un número enter vàlid.");
            }
        }
    }

    public boolean demanarConfirmacio(String missatge) {
        while (true) {
            out.print(missatge + " (s/n): ");
            if (!sc.hasNextLine()) {
                out.println();
                return false;
            }
            String resposta = sc.nextLine().trim().toLowerCase(Locale.ROOT);
            if (resposta.equals("s") || resposta.equals("si") || resposta.equals("sí")) {
                return true;
            }
            if (resposta.equals("n") || resposta.equals("no")) {
                return false;
            }
            mostrarMissatgeError("Respon amb 's' (sí) o 'n' (no).");
        }
    }

    public int mostrarMenu() {
        while (true) {
            out.println("\n=== TRES EN RATLLA ===");
            out.println("1. Nova partida");
            out.println("2. Carregar / Gestionar partides");
            out.println("3. Configuració");
            out.println("4. Sortir");
            Integer opcio = llegirEnter("Selecciona una opció (1-4): ");
            if (opcio == null) {
                return 4;
            }
            if (opcio >= 1 && opcio <= 4) {
                return opcio;
            }
            mostrarMissatgeError("Introdueix un valor entre 1 i 4.");
        }
    }

    public void mostrarTaulell(char[][] taulell, int torn) {
        mostrarTaulell(taulell, torn, false, ModeJoc.PVP, null);
    }

    public void mostrarTaulell(char[][] taulell, int torn, boolean partidaAcabada, ModeJoc mode, int[][] liniaGuanyadora) {
        int mida = taulell.length;
        int ampleFila = String.valueOf(mida - 1).length();

        out.println("\nTaulell (" + mida + "x" + mida + "):");

        StringBuilder capcalera = new StringBuilder();
        capcalera.append(" ".repeat(ampleFila + 2));
        for (int j = 0; j < mida; j++) {
            String etiq = String.valueOf(j);
            if (etiq.length() == 1) {
                capcalera.append(' ').append(etiq).append("  ");
            } else {
                capcalera.append(' ').append(etiq).append(' ');
            }
        }
        out.println(capcalera);

        String separador = " ".repeat(ampleFila + 1) + "+" + "---+".repeat(mida);
        out.println(separador);

        for (int i = 0; i < mida; i++) {
            StringBuilder fila = new StringBuilder();
            fila.append(String.format("%" + ampleFila + "d |", i));
            for (int j = 0; j < taulell[i].length; j++) {
                char casella = taulell[i][j];
                if (esCasellaGuanyadora(i, j, liniaGuanyadora)) {
                    fila.append('*').append(casella).append('*');
                } else {
                    fila.append(' ').append(casella).append(' ');
                }
                fila.append('|');
            }
            out.println(fila);
            out.println(separador);
        }

        if (!partidaAcabada) {
            if (torn % 2 == 0) {
                if (mode != null && mode.esContraIA()) {
                    out.println("Torn de la màquina (O)...");
                } else {
                    out.println("Torn del jugador 2 (O)");
                }
            } else {
                out.println("Torn del jugador 1 (X)");
            }
        }
    }

    private boolean esCasellaGuanyadora(int fila, int columna, int[][] liniaGuanyadora) {
        if (liniaGuanyadora == null) {
            return false;
        }
        for (int[] pos : liniaGuanyadora) {
            if (pos[0] == fila && pos[1] == columna) {
                return true;
            }
        }
        return false;
    }

    public int[] recollirJugada(int midaTaulell) {
        int maxIdx = midaTaulell - 1;
        out.println("Coords: 0-" + maxIdx + " | -1: guardar i sortir | -2: abandonar sense guardar");

        Integer fila = llegirEnter("Introdueix la fila (0-" + maxIdx + "): ");
        if (fila == null || fila == -2) {
            return new int[]{-2, -2};
        }
        if (fila == -1) {
            return new int[]{-1, -1};
        }

        Integer columna = llegirEnter("Introdueix la columna (0-" + maxIdx + "): ");
        if (columna == null || columna == -2) {
            return new int[]{-2, -2};
        }
        if (columna == -1) {
            return new int[]{-1, -1};
        }

        return new int[]{fila, columna};
    }

    public int mostrarMenuPartidesGuardades() {
        while (true) {
            out.println("\nPartides guardades:");
            out.println("1. Carregar una partida");
            out.println("2. Eliminar una partida");
            out.println("3. Eliminar totes les partides");
            out.println("4. Tornar enrere");
            Integer opcio = llegirEnter("Selecciona una opció (1-4): ");
            if (opcio == null) {
                return 4;
            }
            if (opcio >= 1 && opcio <= 4) {
                return opcio;
            }
            mostrarMissatgeError("Introdueix un valor entre 1 i 4.");
        }
    }

    public int mostrarPartidesGuardades(String[] partidesGuardades, String accio) {
        out.println("\nLlista de partides guardades (" + accio + "):");
        for (int i = 0; i < partidesGuardades.length; i++) {
            out.println((i + 1) + ". " + partidesGuardades[i]);
        }
        out.println("0. Tornar enrere");

        while (true) {
            Integer seleccio = llegirEnter("Selecciona una partida (0-" + partidesGuardades.length + "): ");
            if (seleccio == null || seleccio == 0) {
                return -1;
            }
            if (seleccio >= 1 && seleccio <= partidesGuardades.length) {
                return seleccio - 1;
            }
            mostrarMissatgeError("Introdueix un número entre 0 i " + partidesGuardades.length + ".");
        }
    }

    public int mostrarMenuConfiguracio(int midaActual, ModeJoc modeActual) {
        while (true) {
            out.println("\nConfiguració actual:");
            out.println("- Mida del taulell: " + midaActual + "x" + midaActual);
            out.println("- Mode de joc: " + modeActual.getDescripcio());
            out.println("1. Canviar mida del taulell (" + Joc.MIDA_MINIMA + "-" + Joc.MIDA_MAXIMA + ")");
            out.println("2. Canviar mode de joc");
            out.println("3. Restaurar configuració predeterminada");
            out.println("4. Tornar enrere");

            Integer opcio = llegirEnter("Selecciona una opció (1-4): ");
            if (opcio == null) {
                return 4;
            }
            if (opcio >= 1 && opcio <= 4) {
                return opcio;
            }
            mostrarMissatgeError("Introdueix un valor entre 1 i 4.");
        }
    }

    public int demanarNovaMida() {
        while (true) {
            Integer mida = llegirEnter("Introdueix la nova mida del taulell ("
                    + Joc.MIDA_MINIMA + "-" + Joc.MIDA_MAXIMA + ", 0 per cancel·lar): ");
            if (mida == null || mida == 0) {
                return -1;
            }
            if (Joc.esMidaValida(mida)) {
                return mida;
            }
            mostrarMissatgeError("La mida ha de ser entre " + Joc.MIDA_MINIMA + " i " + Joc.MIDA_MAXIMA + ".");
        }
    }

    public ModeJoc demanarModeJoc() {
        ModeJoc[] modes = ModeJoc.values();
        out.println("\nModes de joc:");
        for (int i = 0; i < modes.length; i++) {
            out.println((i + 1) + ". " + modes[i].getDescripcio());
        }
        out.println("0. Tornar enrere");

        while (true) {
            Integer seleccio = llegirEnter("Selecciona un mode (0-" + modes.length + "): ");
            if (seleccio == null || seleccio == 0) {
                return null;
            }
            if (seleccio >= 1 && seleccio <= modes.length) {
                return modes[seleccio - 1];
            }
            mostrarMissatgeError("Introdueix un número entre 0 i " + modes.length + ".");
        }
    }

    public void mostrarJugadaIA(int fila, int columna) {
        out.println("La màquina (O) juga a (" + fila + ", " + columna + ").");
    }

    public void fiDePartida(int guanyador, ModeJoc mode) {
        if (guanyador == 0) {
            out.println("Empat!");
        } else if (guanyador == 1) {
            out.println("El jugador 1 (X) ha guanyat!");
        } else if (mode != null && mode.esContraIA()) {
            out.println("La màquina (O) ha guanyat!");
        } else {
            out.println("El jugador 2 (O) ha guanyat!");
        }
    }

    public void mostrarMarcador(int v1, int v2, int empats) {
        out.println("Marcador -> Jugador 1 (X): " + v1 + " | Jugador 2 / IA (O): " + v2 + " | Empats: " + empats);
    }

    public void mostrarMissatge(String missatge) {
        out.println(missatge);
    }

    public void mostrarMissatgeError(String missatge) {
        out.println("[ERROR] " + missatge);
    }
}
