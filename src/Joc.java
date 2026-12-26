import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Stream;

public class Joc {
    public static final char CASELLA_BUIDA = '-';
    public static final char SIMBOL_JUGADOR_1 = 'X';
    public static final char SIMBOL_JUGADOR_2 = 'O';
    public static final int MIDA_MINIMA = 3;
    public static final int MIDA_MAXIMA = 10;
    public static final int MIDA_PREDETERMINADA = 3;
    public static final int LONGITUD_VICTORIA = 3;
    public static final String FITXER_CONFIG_PREDETERMINAT = "config";
    public static final String DIRECTORI_PARTIDES_PREDETERMINAT = "savedgames";
    public static final long MAX_MIDA_FITXER_BYTES = 64L * 1024;

    private static final DateTimeFormatter FORMAT_DATA_FITXER = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    private static final String PREFIX_MODE = "MODE:";
    private static final int[][] DIRECCIONS = {
            {0, 1},  // Horitzontal
            {1, 0},  // Vertical
            {1, 1},  // Diagonal principal
            {1, -1}  // Diagonal secundària
    };

    private char[][] taulell;
    private int torn;
    private int midaTaulell = MIDA_PREDETERMINADA;
    private ModeJoc modeJoc = ModeJoc.PVP;
    private ModeJoc modePartidaActual = ModeJoc.PVP;
    private boolean partidaAcabada;
    private int guanyador;
    private int[][] liniaGuanyadora;
    private String partidaCarregadaNom;
    private int victoriesJugador1;
    private int victoriesJugador2;
    private int empats;

    private final Path fitxerConfig;
    private final Path directoriPartides;

    public Joc() {
        this(Path.of(FITXER_CONFIG_PREDETERMINAT), Path.of(DIRECTORI_PARTIDES_PREDETERMINAT));
    }

    public Joc(Path fitxerConfig, Path directoriPartides) {
        this.fitxerConfig = Objects.requireNonNull(fitxerConfig, "La ruta de configuració no pot ser nul·la.");
        this.directoriPartides = Objects.requireNonNull(directoriPartides, "La ruta de partides no pot ser nul·la.");
    }

    public char[][] getTaulell() {
        if (taulell == null) {
            return null;
        }
        char[][] copia = new char[taulell.length][];
        for (int i = 0; i < taulell.length; i++) {
            copia[i] = Arrays.copyOf(taulell[i], taulell[i].length);
        }
        return copia;
    }

    public int getTorn() {
        return torn;
    }

    public int getMidaTaulell() {
        return midaTaulell;
    }

    public int getMidaTaulellActual() {
        return taulell != null ? taulell.length : midaTaulell;
    }

    public ModeJoc getModeJoc() {
        return modeJoc;
    }

    public ModeJoc getModePartidaActual() {
        return modePartidaActual;
    }

    public boolean isPartidaAcabada() {
        return partidaAcabada;
    }

    public int getGuanyador() {
        return guanyador;
    }

    public int[][] getLiniaGuanyadora() {
        if (liniaGuanyadora == null) {
            return null;
        }
        int[][] copia = new int[liniaGuanyadora.length][];
        for (int i = 0; i < liniaGuanyadora.length; i++) {
            copia[i] = Arrays.copyOf(liniaGuanyadora[i], liniaGuanyadora[i].length);
        }
        return copia;
    }

    public String getPartidaCarregadaNom() {
        return partidaCarregadaNom;
    }

    public char getSimbolActual() {
        return (torn % 2 == 0) ? SIMBOL_JUGADOR_2 : SIMBOL_JUGADOR_1;
    }

    public int getJugadorActual() {
        return (torn % 2 == 0) ? 2 : 1;
    }

    public boolean esTornIA() {
        return taulell != null && !partidaAcabada && modePartidaActual.esContraIA() && getJugadorActual() == 2;
    }

    public int getVictoriesJugador1() {
        return victoriesJugador1;
    }

    public int getVictoriesJugador2() {
        return victoriesJugador2;
    }

    public int getEmpats() {
        return empats;
    }

    public static boolean esMidaValida(int mida) {
        return mida >= MIDA_MINIMA && mida <= MIDA_MAXIMA;
    }

    public boolean esPosicioValida(int fila, int columna) {
        return taulell != null
                && fila >= 0
                && fila < taulell.length
                && columna >= 0
                && columna < taulell[fila].length;
    }

    public boolean taulellPle() {
        if (taulell == null) {
            return false;
        }
        return taulellPle(taulell);
    }

    private boolean taulellPle(char[][] tauler) {
        for (char[] fila : tauler) {
            for (char casella : fila) {
                if (casella == CASELLA_BUIDA) {
                    return false;
                }
            }
        }
        return true;
    }

    public boolean esEmpat() {
        return partidaAcabada && guanyador == 0;
    }

    public void setMidaTaulell(int mida) {
        if (!esMidaValida(mida)) {
            throw new IllegalArgumentException("La mida del taulell ha d'estar entre " + MIDA_MINIMA + " i " + MIDA_MAXIMA + ".");
        }
        this.midaTaulell = mida;
    }

    public void setModeJoc(ModeJoc mode) {
        this.modeJoc = Objects.requireNonNull(mode, "El mode de joc no pot ser nul.");
    }

    public void novaPartida() {
        novaPartida(midaTaulell);
    }

    public void novaPartida(int mida) {
        if (!esMidaValida(mida)) {
            throw new IllegalArgumentException("La mida del taulell ha d'estar entre " + MIDA_MINIMA + " i " + MIDA_MAXIMA + ".");
        }
        taulell = new char[mida][mida];
        for (int i = 0; i < mida; i++) {
            Arrays.fill(taulell[i], CASELLA_BUIDA);
        }
        torn = 1;
        partidaAcabada = false;
        guanyador = 0;
        liniaGuanyadora = null;
        modePartidaActual = modeJoc;
        partidaCarregadaNom = null;
    }

    public ResultatJugada jugar(int fila, int columna) {
        if (taulell == null) {
            return ResultatJugada.PARTIDA_NO_INICIADA;
        }
        if (partidaAcabada) {
            return ResultatJugada.PARTIDA_ACABADA;
        }
        if (!esPosicioValida(fila, columna)) {
            return ResultatJugada.FORA_DE_RANG;
        }
        if (taulell[fila][columna] != CASELLA_BUIDA) {
            return ResultatJugada.CASELLA_OCUPADA;
        }

        char simbol = getSimbolActual();
        taulell[fila][columna] = simbol;

        int[][] linia = trobarLiniaGuanyadora(taulell, fila, columna);
        if (linia != null) {
            liniaGuanyadora = linia;
            guanyador = (simbol == SIMBOL_JUGADOR_1) ? 1 : 2;
            partidaAcabada = true;
            if (guanyador == 1) {
                victoriesJugador1++;
            } else {
                victoriesJugador2++;
            }
        } else if (taulellPle(taulell)) {
            guanyador = 0;
            partidaAcabada = true;
            empats++;
        }

        torn++;
        return ResultatJugada.OK;
    }

    public boolean jugadaGuanyadora(int fila, int columna) {
        if (taulell == null || !esPosicioValida(fila, columna)) {
            return false;
        }
        if (taulell[fila][columna] == CASELLA_BUIDA) {
            return false;
        }
        return trobarLiniaGuanyadora(taulell, fila, columna) != null;
    }

    private int[][] trobarLiniaGuanyadora(char[][] tauler, int fila, int columna) {
        char simbol = tauler[fila][columna];
        if (simbol == CASELLA_BUIDA) {
            return null;
        }
        int mida = tauler.length;
        for (int[] dir : DIRECCIONS) {
            int dr = dir[0];
            int dc = dir[1];
            for (int offset = -(LONGITUD_VICTORIA - 1); offset <= 0; offset++) {
                int r0 = fila + offset * dr;
                int c0 = columna + offset * dc;
                int r1 = r0 + dr;
                int c1 = c0 + dc;
                int r2 = r0 + 2 * dr;
                int c2 = c0 + 2 * dc;
                if (estaDins(r0, c0, mida) && estaDins(r2, c2, mida)
                        && tauler[r0][c0] == simbol
                        && tauler[r1][c1] == simbol
                        && tauler[r2][c2] == simbol) {
                    return new int[][]{{r0, c0}, {r1, c1}, {r2, c2}};
                }
            }
        }
        return null;
    }

    private int[][] trobarLiniaGuanyadoraGlobal(char[][] tauler) {
        int mida = tauler.length;
        for (int i = 0; i < mida; i++) {
            for (int j = 0; j < mida; j++) {
                if (tauler[i][j] != CASELLA_BUIDA) {
                    int[][] linia = trobarLiniaGuanyadora(tauler, i, j);
                    if (linia != null) {
                        return linia;
                    }
                }
            }
        }
        return null;
    }

    private boolean estaDins(int fila, int columna, int mida) {
        return fila >= 0 && fila < mida && columna >= 0 && columna < mida;
    }

    public int[] calcularJugadaIA() {
        if (taulell == null || partidaAcabada || taulellPle(taulell)) {
            return null;
        }

        if (modePartidaActual == ModeJoc.PVC_FACIL) {
            return calcularJugadaAleatoria();
        }

        char simbolIA = getSimbolActual();
        char simbolRival = (simbolIA == SIMBOL_JUGADOR_1) ? SIMBOL_JUGADOR_2 : SIMBOL_JUGADOR_1;

        if (taulell.length == MIDA_MINIMA) {
            return calcularJugadaMinimax(simbolIA, simbolRival);
        }
        return calcularJugadaHeuristica(simbolIA, simbolRival);
    }

    public int[] jugarIA() {
        int[] jugada = calcularJugadaIA();
        if (jugada != null) {
            jugar(jugada[0], jugada[1]);
        }
        return jugada;
    }

    private int[] calcularJugadaAleatoria() {
        List<int[]> buides = obtenirCasellesBuides();
        int idx = ThreadLocalRandom.current().nextInt(buides.size());
        return buides.get(idx);
    }

    private List<int[]> obtenirCasellesBuides() {
        List<int[]> buides = new ArrayList<>();
        for (int i = 0; i < taulell.length; i++) {
            for (int j = 0; j < taulell[i].length; j++) {
                if (taulell[i][j] == CASELLA_BUIDA) {
                    buides.add(new int[]{i, j});
                }
            }
        }
        return buides;
    }

    private int[] calcularJugadaMinimax(char simbolIA, char simbolRival) {
        int millorValor = Integer.MIN_VALUE;
        int[] millorJugada = null;

        for (int i = 0; i < taulell.length; i++) {
            for (int j = 0; j < taulell[i].length; j++) {
                if (taulell[i][j] == CASELLA_BUIDA) {
                    taulell[i][j] = simbolIA;
                    int valor;
                    try {
                        valor = minimax(false, 1, Integer.MIN_VALUE, Integer.MAX_VALUE, simbolIA, simbolRival, i, j);
                    } finally {
                        taulell[i][j] = CASELLA_BUIDA;
                    }
                    if (valor > millorValor) {
                        millorValor = valor;
                        millorJugada = new int[]{i, j};
                    }
                }
            }
        }
        return millorJugada;
    }

    private int minimax(boolean esMaximizant, int profunditat, int alfa, int beta,
                        char simbolIA, char simbolRival, int ultimaFila, int ultimaColumna) {
        if (trobarLiniaGuanyadora(taulell, ultimaFila, ultimaColumna) != null) {
            return esMaximizant ? (profunditat - 10) : (10 - profunditat);
        }
        if (taulellPle(taulell)) {
            return 0;
        }

        int millor = esMaximizant ? Integer.MIN_VALUE : Integer.MAX_VALUE;
        char simbolActual = esMaximizant ? simbolIA : simbolRival;

        for (int i = 0; i < taulell.length; i++) {
            for (int j = 0; j < taulell[i].length; j++) {
                if (taulell[i][j] == CASELLA_BUIDA) {
                    taulell[i][j] = simbolActual;
                    int valor;
                    try {
                        valor = minimax(!esMaximizant, profunditat + 1, alfa, beta, simbolIA, simbolRival, i, j);
                    } finally {
                        taulell[i][j] = CASELLA_BUIDA;
                    }

                    if (esMaximizant) {
                        millor = Math.max(millor, valor);
                        alfa = Math.max(alfa, millor);
                    } else {
                        millor = Math.min(millor, valor);
                        beta = Math.min(beta, millor);
                    }

                    if (beta <= alfa) {
                        return millor;
                    }
                }
            }
        }
        return millor;
    }

    private int[] calcularJugadaHeuristica(char simbolIA, char simbolRival) {
        int[] victoria = trobarJugadaImmediata(simbolIA);
        if (victoria != null) {
            return victoria;
        }

        int[] bloqueig = trobarJugadaImmediata(simbolRival);
        if (bloqueig != null) {
            return bloqueig;
        }

        int mida = taulell.length;
        double centre = (mida - 1) / 2.0;
        int millorPuntuacio = Integer.MIN_VALUE;
        int[] millorJugada = null;

        for (int i = 0; i < mida; i++) {
            for (int j = 0; j < mida; j++) {
                if (taulell[i][j] != CASELLA_BUIDA) {
                    continue;
                }
                int puntuacio = avaluarCasella(i, j, simbolIA, simbolRival, centre);
                if (puntuacio > millorPuntuacio) {
                    millorPuntuacio = puntuacio;
                    millorJugada = new int[]{i, j};
                }
            }
        }
        return millorJugada;
    }

    private int[] trobarJugadaImmediata(char simbol) {
        int mida = taulell.length;
        for (int i = 0; i < mida; i++) {
            for (int j = 0; j < mida; j++) {
                if (taulell[i][j] == CASELLA_BUIDA) {
                    taulell[i][j] = simbol;
                    boolean guanya;
                    try {
                        guanya = trobarLiniaGuanyadora(taulell, i, j) != null;
                    } finally {
                        taulell[i][j] = CASELLA_BUIDA;
                    }
                    if (guanya) {
                        return new int[]{i, j};
                    }
                }
            }
        }
        return null;
    }

    private int avaluarCasella(int fila, int columna, char simbolIA, char simbolRival, double centre) {
        int mida = taulell.length;
        int puntuacio = 0;

        List<Integer> amenacesIA = new ArrayList<>();
        List<Integer> amenacesRival = new ArrayList<>();

        for (int[] dir : DIRECCIONS) {
            int dr = dir[0];
            int dc = dir[1];
            for (int offset = -(LONGITUD_VICTORIA - 1); offset <= 0; offset++) {
                int r0 = fila + offset * dr;
                int c0 = columna + offset * dc;
                int r2 = r0 + 2 * dr;
                int c2 = c0 + 2 * dc;
                if (!estaDins(r0, c0, mida) || !estaDins(r2, c2, mida)) {
                    continue;
                }

                int comptIA = 0;
                int comptRival = 0;
                int altraBuida = -1;

                for (int k = 0; k < LONGITUD_VICTORIA; k++) {
                    int r = r0 + k * dr;
                    int c = c0 + k * dc;
                    if (r == fila && c == columna) {
                        continue;
                    }
                    char casella = taulell[r][c];
                    if (casella == simbolIA) {
                        comptIA++;
                    } else if (casella == simbolRival) {
                        comptRival++;
                    } else {
                        altraBuida = r * mida + c;
                    }
                }

                if (comptIA == 1 && comptRival == 0 && altraBuida != -1) {
                    if (!amenacesIA.contains(altraBuida)) {
                        amenacesIA.add(altraBuida);
                    }
                    puntuacio += 25;
                } else if (comptRival == 1 && comptIA == 0 && altraBuida != -1) {
                    if (!amenacesRival.contains(altraBuida)) {
                        amenacesRival.add(altraBuida);
                    }
                    puntuacio += 15;
                } else if (comptIA == 0 && comptRival == 0) {
                    puntuacio += 10;
                }
            }
        }

        if (amenacesIA.size() >= 2) {
            puntuacio += 10000 + amenacesIA.size() * 1000;
        } else if (amenacesIA.size() == 1) {
            puntuacio += 500;
        }

        if (amenacesRival.size() >= 2) {
            puntuacio += 8000 + amenacesRival.size() * 1000;
        } else if (amenacesRival.size() == 1) {
            puntuacio += 400;
        }

        double distanciaCentre = Math.abs(fila - centre) + Math.abs(columna - centre);
        puntuacio += (int) Math.round((mida - distanciaCentre) * 2);

        return puntuacio;
    }

    public void guardarConfiguracio(int mida) throws IOException {
        guardarConfiguracio(mida, this.modeJoc);
    }

    public void guardarConfiguracio(int mida, ModeJoc mode) throws IOException {
        if (!esMidaValida(mida)) {
            throw new IllegalArgumentException("La mida del taulell ha d'estar entre " + MIDA_MINIMA + " i " + MIDA_MAXIMA + ".");
        }
        Objects.requireNonNull(mode, "El mode de joc no pot ser nul.");

        Path pare = fitxerConfig.getParent();
        if (pare != null) {
            Files.createDirectories(pare);
        }

        String contingut = "mida=" + mida + "\nmode=" + mode.name() + "\n";
        Files.writeString(fitxerConfig, contingut, StandardCharsets.UTF_8);

        this.midaTaulell = mida;
        this.modeJoc = mode;
    }

    public void restaurarConfiguracioPredeterminada() throws IOException {
        guardarConfiguracio(MIDA_PREDETERMINADA, ModeJoc.PVP);
    }

    public void carregarConfiguracio() throws IOException {
        if (!Files.exists(fitxerConfig)) {
            return;
        }
        if (Files.size(fitxerConfig) > MAX_MIDA_FITXER_BYTES) {
            throw new IOException("El fitxer supera la mida màxima permesa (64 KB).");
        }

        String contingut = Files.readString(fitxerConfig, StandardCharsets.UTF_8).trim();
        if (contingut.isEmpty()) {
            throw new IOException("El fitxer de configuració està buit.");
        }

        Integer novaMida = null;
        ModeJoc nouMode = this.modeJoc;

        if (!contingut.contains("=") && !contingut.contains("\n")) {
            try {
                novaMida = Integer.parseInt(contingut);
            } catch (NumberFormatException e) {
                throw new IOException("Format de configuració invàlid: " + contingut, e);
            }
        } else {
            String[] linies = contingut.split("\\R");
            for (String linia : linies) {
                String neta = linia.trim();
                if (neta.isEmpty() || neta.startsWith("#")) {
                    continue;
                }
                int sep = neta.indexOf('=');
                if (sep <= 0) {
                    throw new IOException("Línia de configuració invàlida: " + neta);
                }
                String clau = neta.substring(0, sep).trim();
                String valor = neta.substring(sep + 1).trim();
                switch (clau) {
                    case "mida" -> {
                        try {
                            novaMida = Integer.parseInt(valor);
                        } catch (NumberFormatException e) {
                            throw new IOException("Valor de mida invàlid a la configuració: " + valor, e);
                        }
                    }
                    case "mode" -> {
                        try {
                            nouMode = ModeJoc.valueOf(valor);
                        } catch (IllegalArgumentException e) {
                            throw new IOException("Mode de joc invàlid a la configuració: " + valor, e);
                        }
                    }
                    default -> throw new IOException("Clau de configuració desconeguda: " + clau);
                }
            }
        }

        if (novaMida == null || !esMidaValida(novaMida)) {
            throw new IOException("La mida del taulell a la configuració ha d'estar entre " + MIDA_MINIMA + " i " + MIDA_MAXIMA + ".");
        }

        this.midaTaulell = novaMida;
        this.modeJoc = nouMode;
    }

    public String guardarPartida() throws IOException {
        if (taulell == null) {
            throw new IllegalStateException("No hi ha cap partida iniciada per guardar.");
        }
        if (partidaAcabada) {
            throw new IllegalStateException("No es pot guardar una partida acabada.");
        }

        Files.createDirectories(directoriPartides);

        String base = LocalDateTime.now().format(FORMAT_DATA_FITXER);
        String nomFitxer = base + ".txt";
        Path desti = directoriPartides.resolve(nomFitxer);
        int sufix = 1;
        while (Files.exists(desti)) {
            nomFitxer = base + "_" + sufix + ".txt";
            desti = directoriPartides.resolve(nomFitxer);
            sufix++;
        }

        StringBuilder sb = new StringBuilder();
        sb.append(torn).append('\n');
        for (char[] fila : taulell) {
            for (int j = 0; j < fila.length; j++) {
                if (j > 0) {
                    sb.append(' ');
                }
                sb.append(fila[j]);
            }
            sb.append('\n');
        }
        sb.append(PREFIX_MODE).append(modePartidaActual.name()).append('\n');

        Files.writeString(desti, sb.toString(), StandardCharsets.UTF_8);
        return nomFitxer;
    }

    public String[] llistarPartidesGuardades() throws IOException {
        if (!Files.exists(directoriPartides)) {
            return new String[0];
        }
        if (!Files.isDirectory(directoriPartides)) {
            throw new IOException("La ruta de partides guardades no és un directori.");
        }

        try (Stream<Path> stream = Files.list(directoriPartides)) {
            return stream
                    .filter(Files::isRegularFile)
                    .map(p -> p.getFileName().toString())
                    .filter(nom -> nom.endsWith(".txt"))
                    .sorted(Comparator.reverseOrder())
                    .toArray(String[]::new);
        }
    }

    private Path resoldreFitxerPartida(String nomPartida) throws IOException {
        if (nomPartida == null || nomPartida.isBlank()) {
            throw new IOException("El nom de la partida no és vàlid.");
        }
        Path base = directoriPartides.toAbsolutePath().normalize();
        Path fitxer = base.resolve(nomPartida).normalize();
        if (!fitxer.startsWith(base) || fitxer.equals(base) || !base.equals(fitxer.getParent())) {
            throw new IOException("Ruta de partida no permesa: " + nomPartida);
        }
        return fitxer;
    }

    public void carregarPartida(String nomPartida) throws IOException {
        Path fitxer = resoldreFitxerPartida(nomPartida);
        if (!Files.isRegularFile(fitxer)) {
            throw new IOException("No existeix la partida guardada: " + nomPartida);
        }
        if (Files.size(fitxer) > MAX_MIDA_FITXER_BYTES) {
            throw new IOException("El fitxer supera la mida màxima permesa (64 KB).");
        }

        List<String> lines = new ArrayList<>(Files.readAllLines(fitxer, StandardCharsets.UTF_8));
        while (!lines.isEmpty() && lines.get(lines.size() - 1).trim().isEmpty()) {
            lines.remove(lines.size() - 1);
        }

        if (lines.size() < 1 + MIDA_MINIMA) {
            throw new IOException("El fitxer de la partida està incomplet o corrupte.");
        }

        int tornLlegit;
        try {
            tornLlegit = Integer.parseInt(lines.get(0).trim());
        } catch (NumberFormatException e) {
            throw new IOException("El torn guardat no és vàlid.", e);
        }
        if (tornLlegit <= 0) {
            throw new IOException("El torn guardat ha de ser positiu.");
        }

        ModeJoc modeCarregat = ModeJoc.PVP;
        int finalTaulell = lines.size();
        String ultimaLinia = lines.get(lines.size() - 1).trim();
        if (ultimaLinia.startsWith(PREFIX_MODE)) {
            String valorMode = ultimaLinia.substring(PREFIX_MODE.length()).trim();
            try {
                modeCarregat = ModeJoc.valueOf(valorMode);
            } catch (IllegalArgumentException e) {
                throw new IOException("El mode guardat no és vàlid: " + valorMode, e);
            }
            finalTaulell = lines.size() - 1;
        }

        int mida = finalTaulell - 1;
        if (!esMidaValida(mida)) {
            throw new IOException("La mida del taulell guardat (" + mida + ") està fora de rang.");
        }

        char[][] nouTaulell = new char[mida][mida];
        int comptX = 0;
        int comptO = 0;

        for (int i = 0; i < mida; i++) {
            String rowLine = lines.get(i + 1).trim();
            String[] row = rowLine.split("\\s+");
            if (row.length != mida) {
                throw new IOException("La fila " + i + " del taulell guardat no té " + mida + " columnes.");
            }
            for (int j = 0; j < mida; j++) {
                if (row[j].length() != 1) {
                    throw new IOException("Casella invàlida a la posició (" + i + ", " + j + ").");
                }
                char c = row[j].charAt(0);
                if (c != CASELLA_BUIDA && c != SIMBOL_JUGADOR_1 && c != SIMBOL_JUGADOR_2) {
                    throw new IOException("Símbol invàlid '" + c + "' a la posició (" + i + ", " + j + ").");
                }
                nouTaulell[i][j] = c;
                if (c == SIMBOL_JUGADOR_1) {
                    comptX++;
                } else if (c == SIMBOL_JUGADOR_2) {
                    comptO++;
                }
            }
        }

        if (Math.abs(comptX - comptO) > 1) {
            throw new IOException("El nombre de fitxes al taulell guardat no és coherent.");
        }

        int pecesPosades = comptX + comptO;
        int nouTorn;
        if (tornLlegit >= pecesPosades + 1) {
            nouTorn = tornLlegit;
        } else {
            nouTorn = pecesPosades + 1;
            if (nouTorn % 2 != tornLlegit % 2) {
                nouTorn++;
            }
        }

        int[][] linia = trobarLiniaGuanyadoraGlobal(nouTaulell);
        boolean acabada = false;
        int nouGuanyador = 0;
        if (linia != null) {
            char simbolGuanyador = nouTaulell[linia[0][0]][linia[0][1]];
            nouGuanyador = (simbolGuanyador == SIMBOL_JUGADOR_1) ? 1 : 2;
            acabada = true;
        } else if (taulellPle(nouTaulell)) {
            nouGuanyador = 0;
            acabada = true;
        }

        this.taulell = nouTaulell;
        this.torn = nouTorn;
        this.modePartidaActual = modeCarregat;
        this.liniaGuanyadora = linia;
        this.guanyador = nouGuanyador;
        this.partidaAcabada = acabada;
        this.partidaCarregadaNom = fitxer.getFileName().toString();
    }

    public boolean eliminarPartida(String nomPartida) throws IOException {
        Path fitxer = resoldreFitxerPartida(nomPartida);
        boolean eliminat = Files.deleteIfExists(fitxer);
        if (eliminat && fitxer.getFileName().toString().equals(partidaCarregadaNom)) {
            partidaCarregadaNom = null;
        }
        return eliminat;
    }

    public int eliminarTotesLesPartides() throws IOException {
        String[] partides = llistarPartidesGuardades();
        int eliminades = 0;
        for (String nom : partides) {
            if (eliminarPartida(nom)) {
                eliminades++;
            }
        }
        return eliminades;
    }
}
