import java.io.IOException;
import java.util.Objects;

public class Main {
    private final Joc joc;
    private final TUI tui;

    public Main() {
        this(new Joc(), new TUI());
    }

    public Main(Joc joc, TUI tui) {
        this.joc = Objects.requireNonNull(joc, "El model Joc no pot ser nul.");
        this.tui = Objects.requireNonNull(tui, "La vista TUI no pot ser nul·la.");
    }

    public static void main(String[] args) {
        new Main().executar();
    }

    public void executar() {
        try {
            joc.carregarConfiguracio();
        } catch (IOException e) {
            tui.mostrarMissatgeError("No s'ha pogut carregar la configuració: " + e.getMessage()
                    + " Es faran servir els valors predeterminats.");
        }

        int opcio;
        do {
            opcio = tui.mostrarMenu();
            switch (opcio) {
                case 1 -> novaPartida();
                case 2 -> gestionarPartidesGuardades();
                case 3 -> configuracio();
                case 4 -> sortir();
                default -> opcionNoEsperada();
            }
        } while (opcio != 4);
    }

    private void novaPartida() {
        boolean continuarJugant;
        do {
            joc.novaPartida();
            boolean partidaFinalitzada = jugarPartida();
            continuarJugant = partidaFinalitzada && tui.demanarConfirmacio("Vols jugar una altra partida?");
        } while (continuarJugant);
    }

    private boolean jugarPartida() {
        mostrarEstatTaulell();

        while (!joc.isPartidaAcabada()) {
            if (joc.esTornIA()) {
                int[] jugadaIA = joc.jugarIA();
                if (jugadaIA != null) {
                    tui.mostrarJugadaIA(jugadaIA[0], jugadaIA[1]);
                    mostrarEstatTaulell();
                }
                continue;
            }

            int midaActual = joc.getMidaTaulellActual();
            int[] jugada = tui.recollirJugada(midaActual);

            if (jugada[0] == -1 && jugada[1] == -1) {
                try {
                    String nomFitxer = joc.guardarPartida();
                    tui.mostrarMissatge("Partida guardada correctament com: " + nomFitxer);
                    return false;
                } catch (IOException | IllegalStateException e) {
                    tui.mostrarMissatgeError("No s'ha pogut guardar la partida: " + e.getMessage());
                    continue;
                }
            }

            if (jugada[0] == -2 && jugada[1] == -2) {
                tui.mostrarMissatge("Partida abandonada sense guardar.");
                return false;
            }

            ResultatJugada resultat = joc.jugar(jugada[0], jugada[1]);
            switch (resultat) {
                case OK -> mostrarEstatTaulell();
                case FORA_DE_RANG -> tui.mostrarMissatgeError(
                        "Coordenades fora de rang. Introdueix valors entre 0 i " + (midaActual - 1) + ".");
                case CASELLA_OCUPADA -> tui.mostrarMissatgeError("Aquesta casella ja està ocupada.");
                case PARTIDA_NO_INICIADA -> {
                    tui.mostrarMissatgeError("No hi ha cap partida iniciada.");
                    return false;
                }
                case PARTIDA_ACABADA -> {
                    // El bucle sortirà automàticament en la següent iteració
                }
            }
        }

        tui.fiDePartida(joc.getGuanyador(), joc.getModePartidaActual());
        tui.mostrarMarcador(joc.getVictoriesJugador1(), joc.getVictoriesJugador2(), joc.getEmpats());

        String nomPartidaCarregada = joc.getPartidaCarregadaNom();
        if (nomPartidaCarregada != null
                && tui.demanarConfirmacio("Vols eliminar el fitxer de la partida guardada (" + nomPartidaCarregada + ")?")) {
            try {
                if (joc.eliminarPartida(nomPartidaCarregada)) {
                    tui.mostrarMissatge("Fitxer eliminat: " + nomPartidaCarregada);
                }
            } catch (IOException e) {
                tui.mostrarMissatgeError("No s'ha pogut eliminar la partida: " + e.getMessage());
            }
        }

        return true;
    }

    private void mostrarEstatTaulell() {
        tui.mostrarTaulell(
                joc.getTaulell(),
                joc.getTorn(),
                joc.isPartidaAcabada(),
                joc.getModePartidaActual(),
                joc.getLiniaGuanyadora()
        );
    }

    private void gestionarPartidesGuardades() {
        while (true) {
            String[] partidesGuardades;
            try {
                partidesGuardades = joc.llistarPartidesGuardades();
            } catch (IOException e) {
                tui.mostrarMissatgeError("No s'han pogut llistar les partides guardades: " + e.getMessage());
                return;
            }

            if (partidesGuardades.length == 0) {
                tui.mostrarMissatge("No hi ha partides guardades.");
                return;
            }

            int opcio = tui.mostrarMenuPartidesGuardades();
            switch (opcio) {
                case 1 -> {
                    int idx = tui.mostrarPartidesGuardades(partidesGuardades, "carregar");
                    if (idx >= 0) {
                        try {
                            joc.carregarPartida(partidesGuardades[idx]);
                            tui.mostrarMissatge("Partida carregada: " + partidesGuardades[idx]);
                            jugarPartida();
                            return;
                        } catch (IOException e) {
                            tui.mostrarMissatgeError("No s'ha pogut carregar la partida: " + e.getMessage());
                        }
                    }
                }
                case 2 -> {
                    int idx = tui.mostrarPartidesGuardades(partidesGuardades, "eliminar");
                    if (idx >= 0) {
                        String nom = partidesGuardades[idx];
                        if (tui.demanarConfirmacio("Segur que vols eliminar '" + nom + "'?")) {
                            try {
                                if (joc.eliminarPartida(nom)) {
                                    tui.mostrarMissatge("Partida eliminada: " + nom);
                                } else {
                                    tui.mostrarMissatgeError("No s'ha trobat la partida: " + nom);
                                }
                            } catch (IOException e) {
                                tui.mostrarMissatgeError("No s'ha pogut eliminar la partida: " + e.getMessage());
                            }
                        }
                    }
                }
                case 3 -> {
                    if (tui.demanarConfirmacio("Segur que vols eliminar totes les partides guardades (" + partidesGuardades.length + ")?")) {
                        try {
                            int eliminades = joc.eliminarTotesLesPartides();
                            tui.mostrarMissatge("S'han eliminat " + eliminades + " partides.");
                        } catch (IOException e) {
                            tui.mostrarMissatgeError("No s'han pogut eliminar totes les partides: " + e.getMessage());
                        }
                    }
                }
                case 4 -> {
                    return;
                }
                default -> opcionNoEsperada();
            }
        }
    }

    private void configuracio() {
        while (true) {
            int opcio = tui.mostrarMenuConfiguracio(joc.getMidaTaulell(), joc.getModeJoc());
            switch (opcio) {
                case 1 -> {
                    int novaMida = tui.demanarNovaMida();
                    if (novaMida != -1) {
                        try {
                            joc.guardarConfiguracio(novaMida);
                            tui.mostrarMissatge("Mida del taulell guardada: " + novaMida + "x" + novaMida);
                        } catch (IOException | IllegalArgumentException e) {
                            tui.mostrarMissatgeError("No s'ha pogut guardar la configuració: " + e.getMessage());
                        }
                    }
                }
                case 2 -> {
                    ModeJoc nouMode = tui.demanarModeJoc();
                    if (nouMode != null) {
                        try {
                            joc.guardarConfiguracio(joc.getMidaTaulell(), nouMode);
                            tui.mostrarMissatge("Mode de joc guardat: " + nouMode.getDescripcio());
                        } catch (IOException e) {
                            tui.mostrarMissatgeError("No s'ha pogut guardar la configuració: " + e.getMessage());
                        }
                    }
                }
                case 3 -> {
                    try {
                        joc.restaurarConfiguracioPredeterminada();
                        tui.mostrarMissatge("Configuració restaurada als valors predeterminats ("
                                + Joc.MIDA_PREDETERMINADA + "x" + Joc.MIDA_PREDETERMINADA + ", "
                                + ModeJoc.PVP.getDescripcio() + ").");
                    } catch (IOException e) {
                        tui.mostrarMissatgeError("No s'ha pogut restaurar la configuració: " + e.getMessage());
                    }
                }
                case 4 -> {
                    return;
                }
                default -> opcionNoEsperada();
            }
        }
    }

    private void sortir() {
        int totalPartides = joc.getVictoriesJugador1() + joc.getVictoriesJugador2() + joc.getEmpats();
        if (totalPartides > 0) {
            tui.mostrarMarcador(joc.getVictoriesJugador1(), joc.getVictoriesJugador2(), joc.getEmpats());
        }
        tui.mostrarMissatge("Adéu!");
    }

    private void opcionNoEsperada() {
        tui.mostrarMissatgeError("Introdueix un valor entre 1 i 4.");
    }
}
