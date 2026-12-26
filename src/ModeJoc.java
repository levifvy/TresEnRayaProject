public enum ModeJoc {
    PVP("2 Jugadors (Humà vs Humà)"),
    PVC_FACIL("1 Jugador vs IA (Fàcil)"),
    PVC_DIFICIL("1 Jugador vs IA (Difícil)");

    private final String descripcio;

    ModeJoc(String descripcio) {
        this.descripcio = descripcio;
    }

    public String getDescripcio() {
        return descripcio;
    }

    public boolean esContraIA() {
        return this != PVP;
    }
}
