export const CASELLA_BUIDA = '-';
export const SIMBOL_JUGADOR_1 = 'X';
export const SIMBOL_JUGADOR_2 = 'O';
export const MIDA_MINIMA = 3;
export const MIDA_MAXIMA = 10;
export const MIDA_PREDETERMINADA = 3;
export const LONGITUD_VICTORIA = 3;

const PREFIX_MODE = 'MODE:';
const DIRECCIONS = Object.freeze([
    [0, 1],  // Horitzontal
    [1, 0],  // Vertical
    [1, 1],  // Diagonal principal
    [1, -1]  // Diagonal secundària
]);

export const ModeJoc = Object.freeze({
    PVP: 'PVP',
    PVC_FACIL: 'PVC_FACIL',
    PVC_DIFICIL: 'PVC_DIFICIL'
});

export const ResultatJugada = Object.freeze({
    OK: 'OK',
    FORA_DE_RANG: 'FORA_DE_RANG',
    CASELLA_OCUPADA: 'CASELLA_OCUPADA',
    PARTIDA_NO_INICIADA: 'PARTIDA_NO_INICIADA',
    PARTIDA_ACABADA: 'PARTIDA_ACABADA'
});

const MODES_VALIDS = new Set(Object.values(ModeJoc));
const SIMBOLS_VALIDS = new Set([CASELLA_BUIDA, SIMBOL_JUGADOR_1, SIMBOL_JUGADOR_2]);

export function esMidaValida(mida) {
    return Number.isInteger(mida) && mida >= MIDA_MINIMA && mida <= MIDA_MAXIMA;
}

export function esModeValid(mode) {
    return typeof mode === 'string' && MODES_VALIDS.has(mode);
}

export function esModeContraIA(mode) {
    return esModeValid(mode) && mode !== ModeJoc.PVP;
}

export function generarNomFitxer(existents = [], data = new Date()) {
    const pad = (n) => String(n).padStart(2, '0');
    const base = `${data.getFullYear()}${pad(data.getMonth() + 1)}${pad(data.getDate())}_`
        + `${pad(data.getHours())}${pad(data.getMinutes())}${pad(data.getSeconds())}`;
    const ocupats = new Set(existents);
    let nom = `${base}.txt`;
    let sufix = 1;
    while (ocupats.has(nom)) {
        nom = `${base}_${sufix}.txt`;
        sufix += 1;
    }
    return nom;
}

function estaDins(fila, columna, mida) {
    return fila >= 0 && fila < mida && columna >= 0 && columna < mida;
}

function taulellPleIntern(tauler) {
    for (let i = 0; i < tauler.length; i += 1) {
        for (let j = 0; j < tauler[i].length; j += 1) {
            if (tauler[i][j] === CASELLA_BUIDA) {
                return false;
            }
        }
    }
    return true;
}

function trobarLiniaGuanyadoraIntern(tauler, fila, columna) {
    const simbol = tauler[fila][columna];
    if (simbol === CASELLA_BUIDA) {
        return null;
    }
    const mida = tauler.length;
    for (const [dr, dc] of DIRECCIONS) {
        for (let offset = -(LONGITUD_VICTORIA - 1); offset <= 0; offset += 1) {
            const r0 = fila + offset * dr;
            const c0 = columna + offset * dc;
            const r1 = r0 + dr;
            const c1 = c0 + dc;
            const r2 = r0 + 2 * dr;
            const c2 = c0 + 2 * dc;
            if (estaDins(r0, c0, mida) && estaDins(r2, c2, mida)
                && tauler[r0][c0] === simbol
                && tauler[r1][c1] === simbol
                && tauler[r2][c2] === simbol) {
                return [[r0, c0], [r1, c1], [r2, c2]];
            }
        }
    }
    return null;
}

function trobarLiniaGuanyadoraGlobalIntern(tauler) {
    const mida = tauler.length;
    for (let i = 0; i < mida; i += 1) {
        for (let j = 0; j < mida; j += 1) {
            if (tauler[i][j] !== CASELLA_BUIDA) {
                const linia = trobarLiniaGuanyadoraIntern(tauler, i, j);
                if (linia !== null) {
                    return linia;
                }
            }
        }
    }
    return null;
}

export function parsejarPartidaText(contingut) {
    if (typeof contingut !== 'string') {
        throw new Error('El contingut de la partida no és text vàlid.');
    }

    const lines = contingut.replace(/^\uFEFF/, '').split(/\r?\n/);
    while (lines.length > 0 && lines[lines.length - 1].trim() === '') {
        lines.pop();
    }

    if (lines.length < 1 + MIDA_MINIMA) {
        throw new Error('El fitxer de la partida està incomplet o corrupte.');
    }

    const tornText = lines[0].trim();
    if (!/^-?\d+$/.test(tornText)) {
        throw new Error('El torn guardat no és vàlid.');
    }
    const tornLlegit = Number.parseInt(tornText, 10);
    if (!Number.isInteger(tornLlegit) || tornLlegit <= 0) {
        throw new Error('El torn guardat ha de ser positiu.');
    }

    let modeCarregat = ModeJoc.PVP;
    let finalTaulell = lines.length;
    const ultimaLinia = lines[lines.length - 1].trim();
    if (ultimaLinia.startsWith(PREFIX_MODE)) {
        const valorMode = ultimaLinia.slice(PREFIX_MODE.length).trim();
        if (!esModeValid(valorMode)) {
            throw new Error(`El mode guardat no és vàlid: ${valorMode}`);
        }
        modeCarregat = valorMode;
        finalTaulell = lines.length - 1;
    }

    const mida = finalTaulell - 1;
    if (!esMidaValida(mida)) {
        throw new Error(`La mida del taulell guardat (${mida}) està fora de rang (${MIDA_MINIMA}-${MIDA_MAXIMA}).`);
    }

    const nouTaulell = [];
    let comptX = 0;
    let comptO = 0;

    for (let i = 0; i < mida; i += 1) {
        const rowLine = lines[i + 1].trim();
        const row = rowLine === '' ? [] : rowLine.split(/\s+/);
        if (row.length !== mida) {
            throw new Error(`La fila ${i} del taulell guardat no té ${mida} columnes.`);
        }
        const fila = [];
        for (let j = 0; j < mida; j += 1) {
            const token = row[j];
            if (token.length !== 1 || !SIMBOLS_VALIDS.has(token)) {
                throw new Error(`Símbol invàlid '${token}' a la posició (${i}, ${j}).`);
            }
            fila.push(token);
            if (token === SIMBOL_JUGADOR_1) {
                comptX += 1;
            } else if (token === SIMBOL_JUGADOR_2) {
                comptO += 1;
            }
        }
        nouTaulell.push(fila);
    }

    if (Math.abs(comptX - comptO) > 1) {
        throw new Error('El nombre de fitxes al taulell guardat no és coherent.');
    }

    const pecesPosades = comptX + comptO;
    let nouTorn;
    if (tornLlegit >= pecesPosades + 1) {
        nouTorn = tornLlegit;
    } else {
        nouTorn = pecesPosades + 1;
        if (nouTorn % 2 !== tornLlegit % 2) {
            nouTorn += 1;
        }
    }

    const linia = trobarLiniaGuanyadoraGlobalIntern(nouTaulell);
    let acabada = false;
    let nouGuanyador = 0;
    if (linia !== null) {
        const simbolGuanyador = nouTaulell[linia[0][0]][linia[0][1]];
        nouGuanyador = simbolGuanyador === SIMBOL_JUGADOR_1 ? 1 : 2;
        acabada = true;
    } else if (taulellPleIntern(nouTaulell)) {
        nouGuanyador = 0;
        acabada = true;
    }

    return {
        taulell: nouTaulell,
        mida,
        torn: nouTorn,
        modePartidaActual: modeCarregat,
        liniaGuanyadora: linia,
        guanyador: nouGuanyador,
        partidaAcabada: acabada
    };
}

export class JocWeb {
    constructor() {
        this.taulell = null;
        this.torn = 0;
        this.midaTaulell = MIDA_PREDETERMINADA;
        this.modeJoc = ModeJoc.PVP;
        this.modePartidaActual = ModeJoc.PVP;
        this.partidaAcabada = false;
        this.guanyador = 0;
        this.liniaGuanyadora = null;
        this.partidaCarregadaNom = null;
        this.victoriesJugador1 = 0;
        this.victoriesJugador2 = 0;
        this.empats = 0;
    }

    getTaulell() {
        if (this.taulell === null) {
            return null;
        }
        return this.taulell.map((fila) => fila.slice());
    }

    getTorn() {
        return this.torn;
    }

    getMidaTaulell() {
        return this.midaTaulell;
    }

    getMidaTaulellActual() {
        return this.taulell !== null ? this.taulell.length : this.midaTaulell;
    }

    getModeJoc() {
        return this.modeJoc;
    }

    getModePartidaActual() {
        return this.modePartidaActual;
    }

    isPartidaAcabada() {
        return this.partidaAcabada;
    }

    getGuanyador() {
        return this.guanyador;
    }

    getLiniaGuanyadora() {
        if (this.liniaGuanyadora === null) {
            return null;
        }
        return this.liniaGuanyadora.map((pos) => pos.slice());
    }

    getPartidaCarregadaNom() {
        return this.partidaCarregadaNom;
    }

    getSimbolActual() {
        return this.torn % 2 === 0 ? SIMBOL_JUGADOR_2 : SIMBOL_JUGADOR_1;
    }

    getJugadorActual() {
        return this.torn % 2 === 0 ? 2 : 1;
    }

    esTornIA() {
        return this.taulell !== null
            && !this.partidaAcabada
            && esModeContraIA(this.modePartidaActual)
            && this.getJugadorActual() === 2;
    }

    getVictoriesJugador1() {
        return this.victoriesJugador1;
    }

    getVictoriesJugador2() {
        return this.victoriesJugador2;
    }

    getEmpats() {
        return this.empats;
    }

    reiniciarMarcador() {
        this.victoriesJugador1 = 0;
        this.victoriesJugador2 = 0;
        this.empats = 0;
    }

    esPosicioValida(fila, columna) {
        return this.taulell !== null
            && Number.isInteger(fila)
            && Number.isInteger(columna)
            && fila >= 0
            && fila < this.taulell.length
            && columna >= 0
            && columna < this.taulell[fila].length;
    }

    taulellPle() {
        if (this.taulell === null) {
            return false;
        }
        return taulellPleIntern(this.taulell);
    }

    esEmpat() {
        return this.partidaAcabada && this.guanyador === 0;
    }

    setMidaTaulell(mida) {
        if (!esMidaValida(mida)) {
            throw new RangeError(`La mida del taulell ha d'estar entre ${MIDA_MINIMA} i ${MIDA_MAXIMA}.`);
        }
        this.midaTaulell = mida;
    }

    setModeJoc(mode) {
        if (!esModeValid(mode)) {
            throw new TypeError(`Mode de joc invàlid: ${mode}`);
        }
        this.modeJoc = mode;
    }

    restaurarConfiguracioPredeterminada() {
        this.midaTaulell = MIDA_PREDETERMINADA;
        this.modeJoc = ModeJoc.PVP;
    }

    novaPartida(mida = this.midaTaulell) {
        if (!esMidaValida(mida)) {
            throw new RangeError(`La mida del taulell ha d'estar entre ${MIDA_MINIMA} i ${MIDA_MAXIMA}.`);
        }
        this.taulell = Array.from({ length: mida }, () => Array(mida).fill(CASELLA_BUIDA));
        this.torn = 1;
        this.partidaAcabada = false;
        this.guanyador = 0;
        this.liniaGuanyadora = null;
        this.modePartidaActual = this.modeJoc;
        this.partidaCarregadaNom = null;
    }

    jugar(fila, columna) {
        if (this.taulell === null) {
            return ResultatJugada.PARTIDA_NO_INICIADA;
        }
        if (this.partidaAcabada) {
            return ResultatJugada.PARTIDA_ACABADA;
        }
        if (!this.esPosicioValida(fila, columna)) {
            return ResultatJugada.FORA_DE_RANG;
        }
        if (this.taulell[fila][columna] !== CASELLA_BUIDA) {
            return ResultatJugada.CASELLA_OCUPADA;
        }

        const simbol = this.getSimbolActual();
        this.taulell[fila][columna] = simbol;

        const linia = trobarLiniaGuanyadoraIntern(this.taulell, fila, columna);
        if (linia !== null) {
            this.liniaGuanyadora = linia;
            this.guanyador = simbol === SIMBOL_JUGADOR_1 ? 1 : 2;
            this.partidaAcabada = true;
            if (this.guanyador === 1) {
                this.victoriesJugador1 += 1;
            } else {
                this.victoriesJugador2 += 1;
            }
        } else if (taulellPleIntern(this.taulell)) {
            this.guanyador = 0;
            this.partidaAcabada = true;
            this.empats += 1;
        }

        this.torn += 1;
        return ResultatJugada.OK;
    }

    jugadaGuanyadora(fila, columna) {
        if (this.taulell === null || !this.esPosicioValida(fila, columna)) {
            return false;
        }
        if (this.taulell[fila][columna] === CASELLA_BUIDA) {
            return false;
        }
        return trobarLiniaGuanyadoraIntern(this.taulell, fila, columna) !== null;
    }

    calcularJugadaIA() {
        if (this.taulell === null || this.partidaAcabada || taulellPleIntern(this.taulell)) {
            return null;
        }

        if (this.modePartidaActual === ModeJoc.PVC_FACIL) {
            const buides = this._obtenirCasellesBuides();
            const idx = Math.floor(Math.random() * buides.length);
            return buides[idx];
        }

        const simbolIA = this.getSimbolActual();
        const simbolRival = simbolIA === SIMBOL_JUGADOR_1 ? SIMBOL_JUGADOR_2 : SIMBOL_JUGADOR_1;

        if (this.taulell.length === MIDA_MINIMA) {
            return this._calcularJugadaMinimax(simbolIA, simbolRival);
        }
        return this._calcularJugadaHeuristica(simbolIA, simbolRival);
    }

    jugarIA() {
        const jugada = this.calcularJugadaIA();
        if (jugada !== null) {
            this.jugar(jugada[0], jugada[1]);
        }
        return jugada;
    }

    _obtenirCasellesBuides() {
        const buides = [];
        for (let i = 0; i < this.taulell.length; i += 1) {
            for (let j = 0; j < this.taulell[i].length; j += 1) {
                if (this.taulell[i][j] === CASELLA_BUIDA) {
                    buides.push([i, j]);
                }
            }
        }
        return buides;
    }

    _calcularJugadaMinimax(simbolIA, simbolRival) {
        let millorValor = Number.NEGATIVE_INFINITY;
        let millorJugada = null;

        for (let i = 0; i < this.taulell.length; i += 1) {
            for (let j = 0; j < this.taulell[i].length; j += 1) {
                if (this.taulell[i][j] === CASELLA_BUIDA) {
                    this.taulell[i][j] = simbolIA;
                    let valor;
                    try {
                        valor = this._minimax(
                            false,
                            1,
                            Number.NEGATIVE_INFINITY,
                            Number.POSITIVE_INFINITY,
                            simbolIA,
                            simbolRival,
                            i,
                            j
                        );
                    } finally {
                        this.taulell[i][j] = CASELLA_BUIDA;
                    }
                    if (valor > millorValor) {
                        millorValor = valor;
                        millorJugada = [i, j];
                    }
                }
            }
        }
        return millorJugada;
    }

    _minimax(esMaximizant, profunditat, alfa, beta, simbolIA, simbolRival, ultimaFila, ultimaColumna) {
        if (trobarLiniaGuanyadoraIntern(this.taulell, ultimaFila, ultimaColumna) !== null) {
            return esMaximizant ? profunditat - 10 : 10 - profunditat;
        }
        if (taulellPleIntern(this.taulell)) {
            return 0;
        }

        let millor = esMaximizant ? Number.NEGATIVE_INFINITY : Number.POSITIVE_INFINITY;
        const simbolActual = esMaximizant ? simbolIA : simbolRival;

        for (let i = 0; i < this.taulell.length; i += 1) {
            for (let j = 0; j < this.taulell[i].length; j += 1) {
                if (this.taulell[i][j] === CASELLA_BUIDA) {
                    this.taulell[i][j] = simbolActual;
                    let valor;
                    try {
                        valor = this._minimax(
                            !esMaximizant,
                            profunditat + 1,
                            alfa,
                            beta,
                            simbolIA,
                            simbolRival,
                            i,
                            j
                        );
                    } finally {
                        this.taulell[i][j] = CASELLA_BUIDA;
                    }

                    if (esMaximizant) {
                        if (valor > millor) millor = valor;
                        if (millor > alfa) alfa = millor;
                    } else {
                        if (valor < millor) millor = valor;
                        if (millor < beta) beta = millor;
                    }

                    if (beta <= alfa) {
                        return millor;
                    }
                }
            }
        }
        return millor;
    }

    _calcularJugadaHeuristica(simbolIA, simbolRival) {
        const victoria = this._trobarJugadaImmediata(simbolIA);
        if (victoria !== null) {
            return victoria;
        }

        const bloqueig = this._trobarJugadaImmediata(simbolRival);
        if (bloqueig !== null) {
            return bloqueig;
        }

        const mida = this.taulell.length;
        const centre = (mida - 1) / 2.0;
        let millorPuntuacio = Number.NEGATIVE_INFINITY;
        let millorJugada = null;

        for (let i = 0; i < mida; i += 1) {
            for (let j = 0; j < mida; j += 1) {
                if (this.taulell[i][j] !== CASELLA_BUIDA) {
                    continue;
                }
                const puntuacio = this._avaluarCasella(i, j, simbolIA, simbolRival, centre);
                if (puntuacio > millorPuntuacio) {
                    millorPuntuacio = puntuacio;
                    millorJugada = [i, j];
                }
            }
        }
        return millorJugada;
    }

    _trobarJugadaImmediata(simbol) {
        const mida = this.taulell.length;
        for (let i = 0; i < mida; i += 1) {
            for (let j = 0; j < mida; j += 1) {
                if (this.taulell[i][j] === CASELLA_BUIDA) {
                    this.taulell[i][j] = simbol;
                    let guanya;
                    try {
                        guanya = trobarLiniaGuanyadoraIntern(this.taulell, i, j) !== null;
                    } finally {
                        this.taulell[i][j] = CASELLA_BUIDA;
                    }
                    if (guanya) {
                        return [i, j];
                    }
                }
            }
        }
        return null;
    }

    _avaluarCasella(fila, columna, simbolIA, simbolRival, centre) {
        const mida = this.taulell.length;
        let puntuacio = 0;
        const amenacesIA = new Set();
        const amenacesRival = new Set();

        for (const [dr, dc] of DIRECCIONS) {
            for (let offset = -(LONGITUD_VICTORIA - 1); offset <= 0; offset += 1) {
                const r0 = fila + offset * dr;
                const c0 = columna + offset * dc;
                const r2 = r0 + 2 * dr;
                const c2 = c0 + 2 * dc;
                if (!estaDins(r0, c0, mida) || !estaDins(r2, c2, mida)) {
                    continue;
                }

                let comptIA = 0;
                let comptRival = 0;
                let altraBuida = -1;

                for (let k = 0; k < LONGITUD_VICTORIA; k += 1) {
                    const r = r0 + k * dr;
                    const c = c0 + k * dc;
                    if (r === fila && c === columna) {
                        continue;
                    }
                    const casella = this.taulell[r][c];
                    if (casella === simbolIA) {
                        comptIA += 1;
                    } else if (casella === simbolRival) {
                        comptRival += 1;
                    } else {
                        altraBuida = r * mida + c;
                    }
                }

                if (comptIA === 1 && comptRival === 0 && altraBuida !== -1) {
                    amenacesIA.add(altraBuida);
                    puntuacio += 25;
                } else if (comptRival === 1 && comptIA === 0 && altraBuida !== -1) {
                    amenacesRival.add(altraBuida);
                    puntuacio += 15;
                } else if (comptIA === 0 && comptRival === 0) {
                    puntuacio += 10;
                }
            }
        }

        if (amenacesIA.size >= 2) {
            puntuacio += 10000 + amenacesIA.size * 1000;
        } else if (amenacesIA.size === 1) {
            puntuacio += 500;
        }

        if (amenacesRival.size >= 2) {
            puntuacio += 8000 + amenacesRival.size * 1000;
        } else if (amenacesRival.size === 1) {
            puntuacio += 400;
        }

        const distanciaCentre = Math.abs(fila - centre) + Math.abs(columna - centre);
        puntuacio += Math.round((mida - distanciaCentre) * 2);

        return puntuacio;
    }

    serialitzarPartida() {
        if (this.taulell === null) {
            throw new Error('No hi ha cap partida iniciada per guardar.');
        }
        if (this.partidaAcabada) {
            throw new Error('No es pot guardar una partida acabada.');
        }
        const linies = [String(this.torn)];
        for (const fila of this.taulell) {
            linies.push(fila.join(' '));
        }
        linies.push(`${PREFIX_MODE}${this.modePartidaActual}`);
        return `${linies.join('\n')}\n`;
    }

    carregarDesDeText(contingut, nomPartida = null) {
        const estat = parsejarPartidaText(contingut);
        this.taulell = estat.taulell;
        this.torn = estat.torn;
        this.modePartidaActual = estat.modePartidaActual;
        this.liniaGuanyadora = estat.liniaGuanyadora;
        this.guanyador = estat.guanyador;
        this.partidaAcabada = estat.partidaAcabada;
        this.partidaCarregadaNom = nomPartida;
    }

    netejarNomPartidaCarregada(nomPartida = null) {
        if (nomPartida === null || this.partidaCarregadaNom === nomPartida) {
            this.partidaCarregadaNom = null;
        }
    }
}
