import {
    CASELLA_BUIDA,
    JocWeb,
    MIDA_PREDETERMINADA,
    ModeJoc,
    ResultatJugada,
    SIMBOL_JUGADOR_1,
    SIMBOL_JUGADOR_2,
    esMidaValida,
    esModeContraIA,
    esModeValid,
    generarNomFitxer,
    parsejarPartidaText
} from './game.js';

const STORAGE_CONFIG_KEY = 'tresenraya_config_v1';
const STORAGE_SAVES_KEY = 'tresenraya_saves_v1';
const STORAGE_LANG_KEY = 'tresenraya_lang_v1';
const AI_DELAY_MS = 280;
const MAX_IMPORT_BYTES = 64 * 1024;

const TEXTS = {
    ca: {
        appTitle: 'Tres en Ratlla',
        pageTitle: 'Tres en Ratlla — 3x3 a 10x10 amb IA i partides guardades',
        subtitle: 'De 3×3 a 10×10 · PvP o IA · Compatible amb Java (.txt)',
        scoreJ1: 'Jugador 1 (X)',
        scoreJ2Pvp: 'Jugador 2 (O)',
        scoreJ2Ai: 'Màquina (O)',
        draws: 'Empats',
        turnJ1: 'Torn del jugador 1 (X)',
        turnJ2: 'Torn del jugador 2 (O)',
        turnAi: 'Torn de la màquina (O)...',
        finished: 'Partida acabada',
        winJ1: 'El jugador 1 (X) ha guanyat!',
        winJ2: 'El jugador 2 (O) ha guanyat!',
        winAi: 'La màquina (O) ha guanyat!',
        draw: 'Empat!',
        rematch: 'Tornar a jugar',
        deleteLoaded: 'Eliminar guardada',
        newGame: 'Nova partida',
        save: 'Guardar',
        exportTxt: 'Descarregar .txt',
        openSaves: 'Partides guardades',
        config: 'Configuració',
        footer: 'Tres en Ratlla · Versió web estàtica interoperable amb els fitxers .txt del projecte Java 21.',
        boardSize: 'Mida del taulell',
        gameMode: 'Mode de joc',
        modeShort: {
            PVP: 'PvP',
            PVC_FACIL: 'IA Fàcil',
            PVC_DIFICIL: 'IA Difícil'
        },
        modeTitle: {
            PVP: '2 Jugadors (Humà vs Humà)',
            PVC_FACIL: '1 Jugador vs IA (Fàcil)',
            PVC_DIFICIL: '1 Jugador vs IA (Difícil)'
        },
        modeDesc: {
            PVP: 'Torns alterns al mateix dispositiu.',
            PVC_FACIL: 'La màquina (O) tria caselles lliures aleatòries.',
            PVC_DIFICIL: 'Minimax imbatible en 3×3 i heurística en 4×4–10×10.'
        },
        resetDefaults: 'Restaurar predeterminats',
        cancel: 'Cancel·lar',
        applyConfig: 'Aplicar i nova partida',
        savesTitle: 'Partides guardades',
        importTxt: 'Importar .txt',
        deleteAll: 'Eliminar totes',
        noSaves: 'No hi ha partides guardades.',
        load: 'Carregar',
        download: 'Descarregar .txt',
        remove: 'Eliminar',
        confirmTitle: 'Confirmació',
        confirm: 'Confirmar',
        turnBadge: (n) => `Torn ${n}`,
        statusDone: 'Acabada',
        cellAria: (r, c, val) => {
            if (val === 'X') return `Fila ${r}, columna ${c}: X`;
            if (val === 'O') return `Fila ${r}, columna ${c}: O`;
            return `Fila ${r}, columna ${c}: buida`;
        },
        toastSaved: (name) => `Partida guardada com ${name}.`,
        toastExported: (name) => `Fitxer descarregat: ${name}.`,
        toastLoaded: (name) => `Partida carregada: ${name}.`,
        toastLoadedFinished: (name) => `Partida carregada (ja estava acabada): ${name}.`,
        toastImported: (name) => `Partida importada correctament: ${name}.`,
        toastDeleted: (name) => `Partida eliminada: ${name}.`,
        toastDeletedAll: (n) => `S'han eliminat ${n} partides.`,
        toastConfigSaved: (mida, mode) => `Configuració guardada: ${mida}×${mida} · ${mode}.`,
        toastConfigReset: 'Configuració restaurada als valors predeterminats.',
        toastCellOccupied: 'Aquesta casella ja està ocupada.',
        toastCannotSaveFinished: 'No es pot guardar una partida acabada.',
        toastImportError: (msg) => `No s'ha pogut importar: ${msg}`,
        toastFileTooLarge: 'El fitxer supera la mida màxima permesa (64 KB).',
        toastSaveError: 'No s\'ha pogut accedir a l\'emmagatzematge del navegador.',
        confirmDeleteOne: (name) => `Segur que vols eliminar la partida "${name}"?`,
        confirmDeleteAll: (n) => `Segur que vols eliminar totes les partides guardades (${n})?`,
        close: 'Tancar',
        boardAria: (mida) => `Taulell de joc de ${mida} per ${mida}`
    },
    es: {
        appTitle: 'Tres en Raya',
        pageTitle: 'Tres en Raya — 3x3 a 10x10 con IA y partidas guardadas',
        subtitle: 'De 3×3 a 10×10 · PvP o IA · Compatible con Java (.txt)',
        scoreJ1: 'Jugador 1 (X)',
        scoreJ2Pvp: 'Jugador 2 (O)',
        scoreJ2Ai: 'Máquina (O)',
        draws: 'Empates',
        turnJ1: 'Turno del jugador 1 (X)',
        turnJ2: 'Turno del jugador 2 (O)',
        turnAi: 'Turno de la máquina (O)...',
        finished: 'Partida terminada',
        winJ1: '¡El jugador 1 (X) ha ganado!',
        winJ2: '¡El jugador 2 (O) ha ganado!',
        winAi: '¡La máquina (O) ha ganado!',
        draw: '¡Empate!',
        rematch: 'Volver a jugar',
        deleteLoaded: 'Eliminar guardada',
        newGame: 'Nueva partida',
        save: 'Guardar',
        exportTxt: 'Descargar .txt',
        openSaves: 'Partidas guardadas',
        config: 'Configuración',
        footer: 'Tres en Raya · Versión web estática interoperable con los archivos .txt del proyecto Java 21.',
        boardSize: 'Tamaño del tablero',
        gameMode: 'Modo de juego',
        modeShort: {
            PVP: 'PvP',
            PVC_FACIL: 'IA Fácil',
            PVC_DIFICIL: 'IA Difícil'
        },
        modeTitle: {
            PVP: '2 Jugadores (Humano vs Humano)',
            PVC_FACIL: '1 Jugador vs IA (Fácil)',
            PVC_DIFICIL: '1 Jugador vs IA (Difícil)'
        },
        modeDesc: {
            PVP: 'Turnos alternos en el mismo dispositivo.',
            PVC_FACIL: 'La máquina (O) elige casillas libres aleatorias.',
            PVC_DIFICIL: 'Minimax imbatible en 3×3 y heurística en 4×4–10×10.'
        },
        resetDefaults: 'Restaurar predeterminados',
        cancel: 'Cancelar',
        applyConfig: 'Aplicar y nueva partida',
        savesTitle: 'Partidas guardadas',
        importTxt: 'Importar .txt',
        deleteAll: 'Eliminar todas',
        noSaves: 'No hay partidas guardadas.',
        load: 'Cargar',
        download: 'Descargar .txt',
        remove: 'Eliminar',
        confirmTitle: 'Confirmación',
        confirm: 'Confirmar',
        turnBadge: (n) => `Turno ${n}`,
        statusDone: 'Terminada',
        cellAria: (r, c, val) => {
            if (val === 'X') return `Fila ${r}, columna ${c}: X`;
            if (val === 'O') return `Fila ${r}, columna ${c}: O`;
            return `Fila ${r}, columna ${c}: vacía`;
        },
        toastSaved: (name) => `Partida guardada como ${name}.`,
        toastExported: (name) => `Archivo descargado: ${name}.`,
        toastLoaded: (name) => `Partida cargada: ${name}.`,
        toastLoadedFinished: (name) => `Partida cargada (ya estaba terminada): ${name}.`,
        toastImported: (name) => `Partida importada correctamente: ${name}.`,
        toastDeleted: (name) => `Partida eliminada: ${name}.`,
        toastDeletedAll: (n) => `Se han eliminado ${n} partidas.`,
        toastConfigSaved: (mida, mode) => `Configuración guardada: ${mida}×${mida} · ${mode}.`,
        toastConfigReset: 'Configuración restaurada a los valores predeterminados.',
        toastCellOccupied: 'Esta casilla ya está ocupada.',
        toastCannotSaveFinished: 'No se puede guardar una partida terminada.',
        toastImportError: (msg) => `No se pudo importar: ${msg}`,
        toastFileTooLarge: 'El archivo supera el tamaño máximo permitido (64 KB).',
        toastSaveError: 'No se pudo acceder al almacenamiento del navegador.',
        confirmDeleteOne: (name) => `¿Seguro que quieres eliminar la partida "${name}"?`,
        confirmDeleteAll: (n) => `¿Seguro que quieres eliminar todas las partidas guardadas (${n})?`,
        close: 'Cerrar',
        boardAria: (mida) => `Tablero de juego de ${mida} por ${mida}`
    }
};

const joc = new JocWeb();
let lang = 'ca';
let aiTimerId = null;
let isAiThinking = false;
let lastPlacedKey = null;
let confirmResolver = null;

const el = {
    appTitle: document.getElementById('app-title'),
    appSubtitle: document.getElementById('app-subtitle'),
    langCa: document.getElementById('lang-ca'),
    langEs: document.getElementById('lang-es'),
    scoreCardJ1: document.getElementById('score-card-j1'),
    scoreCardDraws: document.getElementById('score-card-draws'),
    scoreCardJ2: document.getElementById('score-card-j2'),
    labelJ1: document.getElementById('label-j1'),
    labelDraws: document.getElementById('label-draws'),
    labelJ2: document.getElementById('label-j2'),
    scoreJ1: document.getElementById('score-j1'),
    scoreDraws: document.getElementById('score-draws'),
    scoreJ2: document.getElementById('score-j2'),
    turnBanner: document.getElementById('turn-banner'),
    gameMeta: document.getElementById('game-meta'),
    resultBanner: document.getElementById('result-banner'),
    resultMessage: document.getElementById('result-message'),
    btnRematch: document.getElementById('btn-rematch'),
    btnDeleteLoaded: document.getElementById('btn-delete-loaded'),
    boardFrame: document.getElementById('board-frame'),
    gameBoard: document.getElementById('game-board'),
    btnNewGame: document.getElementById('btn-new-game'),
    btnSaveGame: document.getElementById('btn-save-game'),
    btnExportTxt: document.getElementById('btn-export-txt'),
    btnOpenSaves: document.getElementById('btn-open-saves'),
    labelOpenSaves: document.getElementById('label-open-saves'),
    savesCountBadge: document.getElementById('saves-count-badge'),
    btnOpenConfig: document.getElementById('btn-open-config'),
    footerNote: document.getElementById('footer-note'),
    configDialog: document.getElementById('config-dialog'),
    configForm: document.getElementById('config-form'),
    configTitle: document.getElementById('config-title'),
    btnCloseConfig: document.getElementById('btn-close-config'),
    labelBoardSize: document.getElementById('label-board-size'),
    boardSizeInput: document.getElementById('board-size-input'),
    boardSizeValue: document.getElementById('board-size-value'),
    labelGameMode: document.getElementById('label-game-mode'),
    modePvp: document.getElementById('mode-pvp'),
    modePvpTitle: document.getElementById('mode-pvp-title'),
    modePvpDesc: document.getElementById('mode-pvp-desc'),
    modePvcFacil: document.getElementById('mode-pvc-facil'),
    modePvcFacilTitle: document.getElementById('mode-pvc-facil-title'),
    modePvcFacilDesc: document.getElementById('mode-pvc-facil-desc'),
    modePvcDificil: document.getElementById('mode-pvc-dificil'),
    modePvcDificilTitle: document.getElementById('mode-pvc-dificil-title'),
    modePvcDificilDesc: document.getElementById('mode-pvc-dificil-desc'),
    btnResetConfig: document.getElementById('btn-reset-config'),
    btnCancelConfig: document.getElementById('btn-cancel-config'),
    btnSaveConfig: document.getElementById('btn-save-config'),
    savesDialog: document.getElementById('saves-dialog'),
    savesTitle: document.getElementById('saves-title'),
    btnCloseSaves: document.getElementById('btn-close-saves'),
    inputImportTxt: document.getElementById('input-import-txt'),
    btnImportTxt: document.getElementById('btn-import-txt'),
    btnDeleteAllSaves: document.getElementById('btn-delete-all-saves'),
    savesEmpty: document.getElementById('saves-empty'),
    savesList: document.getElementById('saves-list'),
    confirmDialog: document.getElementById('confirm-dialog'),
    confirmTitle: document.getElementById('confirm-title'),
    confirmMessage: document.getElementById('confirm-message'),
    btnConfirmCancel: document.getElementById('btn-confirm-cancel'),
    btnConfirmAccept: document.getElementById('btn-confirm-accept'),
    toastContainer: document.getElementById('toast-container')
};

function t() {
    return TEXTS[lang];
}

function readStorage(key) {
    try {
        return window.localStorage.getItem(key);
    } catch {
        return null;
    }
}

function writeStorage(key, value) {
    try {
        window.localStorage.setItem(key, value);
        return true;
    } catch {
        showToast(t().toastSaveError, 'error');
        return false;
    }
}

function loadLanguage() {
    const saved = readStorage(STORAGE_LANG_KEY);
    if (saved === 'ca' || saved === 'es') {
        lang = saved;
    }
}

function saveLanguage(nextLang) {
    lang = nextLang;
    writeStorage(STORAGE_LANG_KEY, lang);
    applyTranslations();
    renderAll();
    if (el.savesDialog.open) {
        renderSavesList();
    }
}

function loadConfig() {
    const raw = readStorage(STORAGE_CONFIG_KEY);
    if (!raw) return;
    try {
        const parsed = JSON.parse(raw);
        if (parsed && esMidaValida(parsed.mida)) {
            joc.setMidaTaulell(parsed.mida);
        }
        if (parsed && esModeValid(parsed.mode)) {
            joc.setModeJoc(parsed.mode);
        }
    } catch {
        // Ignorem configuració malmesa i mantenim valors predeterminats
    }
}

function saveConfig() {
    writeStorage(STORAGE_CONFIG_KEY, JSON.stringify({
        mida: joc.getMidaTaulell(),
        mode: joc.getModeJoc()
    }));
}

function loadSaves() {
    const raw = readStorage(STORAGE_SAVES_KEY);
    if (!raw) return [];
    try {
        const parsed = JSON.parse(raw);
        if (!Array.isArray(parsed)) return [];
        return parsed.filter((item) => item && typeof item.name === 'string' && typeof item.content === 'string');
    } catch {
        return [];
    }
}

function writeSaves(saves) {
    return writeStorage(STORAGE_SAVES_KEY, JSON.stringify(saves));
}

function showToast(message, variant = 'info') {
    const toast = document.createElement('div');
    toast.className = `toast${variant === 'error' ? ' toast--error' : variant === 'success' ? ' toast--success' : ''}`;
    toast.textContent = message;
    el.toastContainer.appendChild(toast);
    window.setTimeout(() => {
        toast.style.opacity = '0';
        toast.style.transform = 'translateY(6px)';
        window.setTimeout(() => toast.remove(), 220);
    }, 3200);
}

function askConfirmation(message) {
    el.confirmMessage.textContent = message;
    el.confirmDialog.showModal();
    return new Promise((resolve) => {
        confirmResolver = resolve;
    });
}

function closeConfirm(result) {
    if (el.confirmDialog.open) {
        el.confirmDialog.close();
    }
    if (confirmResolver) {
        const resolve = confirmResolver;
        confirmResolver = null;
        resolve(result);
    }
}

function clearAiTimer() {
    if (aiTimerId !== null) {
        window.clearTimeout(aiTimerId);
        aiTimerId = null;
    }
    isAiThinking = false;
}

function applyTranslations() {
    const tr = t();
    document.documentElement.lang = lang;
    document.title = tr.pageTitle;

    el.appTitle.textContent = tr.appTitle;
    el.appSubtitle.textContent = tr.subtitle;
    el.langCa.classList.toggle('is-active', lang === 'ca');
    el.langCa.setAttribute('aria-pressed', String(lang === 'ca'));
    el.langEs.classList.toggle('is-active', lang === 'es');
    el.langEs.setAttribute('aria-pressed', String(lang === 'es'));

    el.labelJ1.textContent = tr.scoreJ1;
    el.labelDraws.textContent = tr.draws;
    el.labelJ2.textContent = esModeContraIA(joc.getModePartidaActual()) ? tr.scoreJ2Ai : tr.scoreJ2Pvp;

    el.btnRematch.textContent = tr.rematch;
    el.btnDeleteLoaded.textContent = tr.deleteLoaded;
    el.btnNewGame.textContent = tr.newGame;
    el.btnSaveGame.textContent = tr.save;
    el.btnExportTxt.textContent = tr.exportTxt;
    el.labelOpenSaves.textContent = tr.openSaves;
    el.btnOpenConfig.textContent = tr.config;
    el.footerNote.textContent = tr.footer;

    el.configTitle.textContent = tr.config;
    el.btnCloseConfig.setAttribute('aria-label', tr.close);
    el.labelBoardSize.textContent = tr.boardSize;
    el.labelGameMode.textContent = tr.gameMode;
    el.modePvpTitle.textContent = tr.modeTitle.PVP;
    el.modePvpDesc.textContent = tr.modeDesc.PVP;
    el.modePvcFacilTitle.textContent = tr.modeTitle.PVC_FACIL;
    el.modePvcFacilDesc.textContent = tr.modeDesc.PVC_FACIL;
    el.modePvcDificilTitle.textContent = tr.modeTitle.PVC_DIFICIL;
    el.modePvcDificilDesc.textContent = tr.modeDesc.PVC_DIFICIL;
    el.btnResetConfig.textContent = tr.resetDefaults;
    el.btnCancelConfig.textContent = tr.cancel;
    el.btnSaveConfig.textContent = tr.applyConfig;

    el.savesTitle.textContent = tr.savesTitle;
    el.btnCloseSaves.setAttribute('aria-label', tr.close);
    el.btnImportTxt.textContent = tr.importTxt;
    el.btnDeleteAllSaves.textContent = tr.deleteAll;
    el.savesEmpty.textContent = tr.noSaves;

    el.confirmTitle.textContent = tr.confirmTitle;
    el.btnConfirmCancel.textContent = tr.cancel;
    el.btnConfirmAccept.textContent = tr.confirm;
}

function createMarkSvg(simbol) {
    const ns = 'http://www.w3.org/2000/svg';
    const svg = document.createElementNS(ns, 'svg');
    svg.setAttribute('viewBox', '0 0 64 64');
    svg.setAttribute('aria-hidden', 'true');
    svg.classList.add('mark-svg', simbol === SIMBOL_JUGADOR_1 ? 'mark-x' : 'mark-o');

    if (simbol === SIMBOL_JUGADOR_1) {
        const l1 = document.createElementNS(ns, 'line');
        l1.setAttribute('x1', '12');
        l1.setAttribute('y1', '12');
        l1.setAttribute('x2', '52');
        l1.setAttribute('y2', '52');
        l1.classList.add('mark-stroke');

        const l2 = document.createElementNS(ns, 'line');
        l2.setAttribute('x1', '52');
        l2.setAttribute('y1', '12');
        l2.setAttribute('x2', '12');
        l2.setAttribute('y2', '52');
        l2.classList.add('mark-stroke');

        svg.append(l1, l2);
    } else if (simbol === SIMBOL_JUGADOR_2) {
        const circle = document.createElementNS(ns, 'circle');
        circle.setAttribute('cx', '32');
        circle.setAttribute('cy', '32');
        circle.setAttribute('r', '20');
        circle.classList.add('mark-stroke');
        svg.appendChild(circle);
    }
    return svg;
}

function renderAll() {
    const tr = t();
    const taulell = joc.getTaulell();
    const mida = joc.getMidaTaulellActual();
    const acabada = joc.isPartidaAcabada();
    const modeActual = joc.getModePartidaActual();
    const contraIA = esModeContraIA(modeActual);
    const linia = joc.getLiniaGuanyadora();

    const winSet = new Set();
    if (linia) {
        for (const [r, c] of linia) {
            winSet.add(`${r},${c}`);
        }
    }

    el.labelJ2.textContent = contraIA ? tr.scoreJ2Ai : tr.scoreJ2Pvp;
    el.scoreJ1.textContent = String(joc.getVictoriesJugador1());
    el.scoreDraws.textContent = String(joc.getEmpats());
    el.scoreJ2.textContent = String(joc.getVictoriesJugador2());

    const jugadorActual = joc.getJugadorActual();
    el.scoreCardJ1.classList.toggle('is-active', !acabada && jugadorActual === 1);
    el.scoreCardJ2.classList.toggle('is-active', !acabada && jugadorActual === 2);
    el.scoreCardDraws.classList.toggle('is-active', acabada && joc.esEmpat());

    el.gameMeta.textContent = `${mida}×${mida} · ${tr.modeShort[modeActual]}`;

    el.turnBanner.classList.remove('is-turn-x', 'is-turn-o', 'is-finished');
    if (acabada) {
        el.turnBanner.textContent = tr.finished;
        el.turnBanner.classList.add('is-finished');
    } else if (jugadorActual === 1) {
        el.turnBanner.textContent = tr.turnJ1;
        el.turnBanner.classList.add('is-turn-x');
    } else {
        el.turnBanner.textContent = contraIA ? tr.turnAi : tr.turnJ2;
        el.turnBanner.classList.add('is-turn-o');
    }

    if (acabada) {
        const guanyador = joc.getGuanyador();
        el.resultBanner.hidden = false;
        el.resultBanner.classList.toggle('is-draw', guanyador === 0);
        if (guanyador === 0) {
            el.resultMessage.textContent = tr.draw;
        } else if (guanyador === 1) {
            el.resultMessage.textContent = tr.winJ1;
        } else {
            el.resultMessage.textContent = contraIA ? tr.winAi : tr.winJ2;
        }
        const loadedName = joc.getPartidaCarregadaNom();
        const existsInSaves = loadedName !== null && loadSaves().some((item) => item.name === loadedName);
        el.btnDeleteLoaded.hidden = !existsInSaves;
    } else {
        el.resultBanner.hidden = true;
    }

    el.btnSaveGame.disabled = taulell === null || acabada || isAiThinking;
    el.btnExportTxt.disabled = taulell === null || acabada;

    const savesCount = loadSaves().length;
    el.savesCountBadge.textContent = String(savesCount);
    el.savesCountBadge.hidden = savesCount === 0;

    el.boardFrame.dataset.size = String(mida);
    el.boardFrame.style.setProperty('--board-size', String(mida));
    el.gameBoard.setAttribute('aria-label', tr.boardAria(mida));
    el.gameBoard.replaceChildren();

    if (taulell !== null) {
        const corner = document.createElement('span');
        corner.className = 'coord-corner';
        corner.setAttribute('aria-hidden', 'true');
        el.gameBoard.appendChild(corner);

        for (let j = 0; j < mida; j += 1) {
            const colLabel = document.createElement('span');
            colLabel.className = 'coord-label';
            colLabel.setAttribute('aria-hidden', 'true');
            colLabel.textContent = String(j);
            el.gameBoard.appendChild(colLabel);
        }

        for (let i = 0; i < mida; i += 1) {
            const rowLabel = document.createElement('span');
            rowLabel.className = 'coord-label';
            rowLabel.setAttribute('aria-hidden', 'true');
            rowLabel.textContent = String(i);
            el.gameBoard.appendChild(rowLabel);

            for (let j = 0; j < mida; j += 1) {
                const value = taulell[i][j];
                const key = `${i},${j}`;
                const btn = document.createElement('button');
                btn.type = 'button';
                btn.className = 'board-cell';
                btn.dataset.row = String(i);
                btn.dataset.col = String(j);
                btn.setAttribute('role', 'gridcell');
                btn.setAttribute('aria-label', tr.cellAria(i, j, value));

                const isWinningCell = winSet.has(key);
                if (value === SIMBOL_JUGADOR_1) btn.classList.add('is-x');
                if (value === SIMBOL_JUGADOR_2) btn.classList.add('is-o');
                if (isWinningCell) btn.classList.add('is-winning');
                if (acabada && winSet.size > 0 && !isWinningCell) btn.classList.add('is-dimmed');
                if (key === lastPlacedKey) btn.classList.add('is-fresh');

                btn.disabled = acabada || isAiThinking || value !== CASELLA_BUIDA;

                if (value !== CASELLA_BUIDA) {
                    btn.appendChild(createMarkSvg(value));
                }

                btn.addEventListener('click', () => handleCellClick(i, j));
                el.gameBoard.appendChild(btn);
            }
        }
    }
}

function startNewGame() {
    clearAiTimer();
    lastPlacedKey = null;
    joc.novaPartida();
    renderAll();
}

function scheduleAiTurnIfNeeded() {
    if (!joc.esTornIA()) {
        return;
    }
    isAiThinking = true;
    renderAll();
    aiTimerId = window.setTimeout(() => {
        aiTimerId = null;
        isAiThinking = false;
        const move = joc.jugarIA();
        if (move) {
            lastPlacedKey = `${move[0]},${move[1]}`;
        }
        renderAll();
    }, AI_DELAY_MS);
}

function handleCellClick(row, col) {
    if (isAiThinking || joc.isPartidaAcabada() || joc.esTornIA()) {
        return;
    }
    const resultat = joc.jugar(row, col);
    if (resultat === ResultatJugada.CASELLA_OCUPADA) {
        showToast(t().toastCellOccupied, 'error');
        return;
    }
    if (resultat !== ResultatJugada.OK) {
        return;
    }
    lastPlacedKey = `${row},${col}`;
    renderAll();
    scheduleAiTurnIfNeeded();
}

function downloadTextFile(filename, content) {
    const blob = new Blob([content], { type: 'text/plain;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = filename;
    document.body.appendChild(link);
    link.click();
    link.remove();
    window.setTimeout(() => URL.revokeObjectURL(url), 1000);
}

function handleSaveGame() {
    if (joc.isPartidaAcabada()) {
        showToast(t().toastCannotSaveFinished, 'error');
        return;
    }
    try {
        const content = joc.serialitzarPartida();
        const saves = loadSaves();
        const name = generarNomFitxer(saves.map((s) => s.name));
        saves.unshift({ name, content, savedAt: Date.now() });
        if (writeSaves(saves)) {
            showToast(t().toastSaved(name), 'success');
            renderAll();
        }
    } catch (error) {
        showToast(error.message, 'error');
    }
}

function handleExportTxt() {
    if (joc.isPartidaAcabada()) {
        showToast(t().toastCannotSaveFinished, 'error');
        return;
    }
    try {
        const content = joc.serialitzarPartida();
        const name = generarNomFitxer();
        downloadTextFile(name, content);
        showToast(t().toastExported(name), 'success');
    } catch (error) {
        showToast(error.message, 'error');
    }
}

function openConfigDialog() {
    const currentSize = joc.getMidaTaulell();
    el.boardSizeInput.value = String(currentSize);
    el.boardSizeValue.textContent = `${currentSize}×${currentSize}`;

    const mode = joc.getModeJoc();
    el.modePvp.checked = mode === ModeJoc.PVP;
    el.modePvcFacil.checked = mode === ModeJoc.PVC_FACIL;
    el.modePvcDificil.checked = mode === ModeJoc.PVC_DIFICIL;

    el.configDialog.showModal();
}

function getSelectedModeFromForm() {
    if (el.modePvcFacil.checked) return ModeJoc.PVC_FACIL;
    if (el.modePvcDificil.checked) return ModeJoc.PVC_DIFICIL;
    return ModeJoc.PVP;
}

function createMiniBoard(taulell, mida) {
    const grid = document.createElement('div');
    grid.className = 'mini-board';
    grid.style.gridTemplateColumns = `repeat(${mida}, 1fr)`;
    grid.style.gridTemplateRows = `repeat(${mida}, 1fr)`;
    grid.setAttribute('aria-hidden', 'true');
    for (let i = 0; i < mida; i += 1) {
        for (let j = 0; j < mida; j += 1) {
            const cell = document.createElement('span');
            cell.className = 'mini-cell';
            if (taulell[i][j] === SIMBOL_JUGADOR_1) cell.classList.add('is-x');
            if (taulell[i][j] === SIMBOL_JUGADOR_2) cell.classList.add('is-o');
            grid.appendChild(cell);
        }
    }
    return grid;
}

function renderSavesList() {
    const tr = t();
    const saves = loadSaves().sort((a, b) => b.name.localeCompare(a.name));
    el.savesList.replaceChildren();
    el.savesEmpty.hidden = saves.length > 0;
    el.btnDeleteAllSaves.disabled = saves.length === 0;

    for (const item of saves) {
        const li = document.createElement('li');
        li.className = 'save-item';

        let parsed = null;
        try {
            parsed = parsejarPartidaText(item.content);
        } catch {
            parsed = null;
        }

        if (parsed) {
            li.appendChild(createMiniBoard(parsed.taulell, parsed.mida));
        } else {
            const fallback = document.createElement('div');
            fallback.className = 'mini-board';
            li.appendChild(fallback);
        }

        const contentDiv = document.createElement('div');
        contentDiv.className = 'save-content';

        const title = document.createElement('p');
        title.className = 'save-title';
        title.textContent = item.name;
        contentDiv.appendChild(title);

        const meta = document.createElement('p');
        meta.className = 'save-meta';
        if (parsed) {
            const status = parsed.partidaAcabada ? tr.statusDone : tr.turnBadge(parsed.torn);
            meta.textContent = `${parsed.mida}×${parsed.mida} · ${tr.modeShort[parsed.modePartidaActual]} · ${status}`;
        } else {
            meta.textContent = tr.toastImportError('Format invàlid');
        }
        contentDiv.appendChild(meta);

        const actions = document.createElement('div');
        actions.className = 'save-actions';

        const btnLoad = document.createElement('button');
        btnLoad.type = 'button';
        btnLoad.className = 'btn btn--primary btn--sm';
        btnLoad.textContent = tr.load;
        btnLoad.disabled = parsed === null;
        btnLoad.addEventListener('click', () => {
            try {
                clearAiTimer();
                lastPlacedKey = null;
                joc.carregarDesDeText(item.content, item.name);
                el.savesDialog.close();
                renderAll();
                if (joc.isPartidaAcabada()) {
                    showToast(tr.toastLoadedFinished(item.name), 'info');
                } else {
                    showToast(tr.toastLoaded(item.name), 'success');
                    scheduleAiTurnIfNeeded();
                }
            } catch (error) {
                showToast(tr.toastImportError(error.message), 'error');
            }
        });

        const btnDownload = document.createElement('button');
        btnDownload.type = 'button';
        btnDownload.className = 'btn btn--secondary btn--sm';
        btnDownload.textContent = tr.download;
        btnDownload.addEventListener('click', () => {
            downloadTextFile(item.name, item.content);
            showToast(tr.toastExported(item.name), 'success');
        });

        const btnDelete = document.createElement('button');
        btnDelete.type = 'button';
        btnDelete.className = 'btn btn--danger-outline btn--sm';
        btnDelete.textContent = tr.remove;
        btnDelete.addEventListener('click', async () => {
            const confirmed = await askConfirmation(tr.confirmDeleteOne(item.name));
            if (!confirmed) return;
            const remaining = loadSaves().filter((s) => s.name !== item.name);
            writeSaves(remaining);
            joc.netejarNomPartidaCarregada(item.name);
            showToast(tr.toastDeleted(item.name), 'info');
            renderSavesList();
            renderAll();
        });

        actions.append(btnLoad, btnDownload, btnDelete);
        contentDiv.appendChild(actions);
        li.appendChild(contentDiv);
        el.savesList.appendChild(li);
    }
}

function sanitizarNomFitxer(nomOriginal) {
    if (typeof nomOriginal !== 'string') return null;
    const base = nomOriginal.split(/[/\\]/).pop() || '';
    const net = base.replace(/[^A-Za-z0-9._-]/g, '_').replace(/^\.+/, '');
    if (!net) return null;
    const ambExt = net.toLowerCase().endsWith('.txt') ? net : `${net}.txt`;
    if (ambExt.length <= 64) {
        return ambExt;
    }
    return `${ambExt.slice(0, 60)}.txt`;
}

async function handleImportTxtFile(file) {
    if (!file) return;
    const tr = t();
    try {
        if (file.size > MAX_IMPORT_BYTES) {
            throw new Error(tr.toastFileTooLarge);
        }
        const text = await file.text();
        clearAiTimer();
        lastPlacedKey = null;
        // Validem primer sense sobrescriure l'estat si hi ha error
        parsejarPartidaText(text);

        const saves = loadSaves();
        const existingNames = saves.map((s) => s.name);
        const nomSanititzat = sanitizarNomFitxer(file.name);
        const safeName = nomSanititzat && !existingNames.includes(nomSanititzat)
            ? nomSanititzat
            : generarNomFitxer(existingNames);

        saves.unshift({ name: safeName, content: text, savedAt: Date.now() });
        writeSaves(saves);

        joc.carregarDesDeText(text, safeName);
        el.savesDialog.close();
        renderAll();
        if (joc.isPartidaAcabada()) {
            showToast(tr.toastLoadedFinished(safeName), 'info');
        } else {
            showToast(tr.toastImported(safeName), 'success');
            scheduleAiTurnIfNeeded();
        }
    } catch (error) {
        showToast(tr.toastImportError(error.message), 'error');
    } finally {
        el.inputImportTxt.value = '';
    }
}

function setupBackdropDismiss(dialog) {
    dialog.addEventListener('click', (event) => {
        if (event.target === dialog) {
            if (dialog === el.confirmDialog) {
                closeConfirm(false);
            } else {
                dialog.close();
            }
        }
    });
}

function bindEvents() {
    el.langCa.addEventListener('click', () => saveLanguage('ca'));
    el.langEs.addEventListener('click', () => saveLanguage('es'));

    el.btnNewGame.addEventListener('click', startNewGame);
    el.btnRematch.addEventListener('click', startNewGame);
    el.btnSaveGame.addEventListener('click', handleSaveGame);
    el.btnExportTxt.addEventListener('click', handleExportTxt);

    el.btnDeleteLoaded.addEventListener('click', async () => {
        const name = joc.getPartidaCarregadaNom();
        if (!name) return;
        const confirmed = await askConfirmation(t().confirmDeleteOne(name));
        if (!confirmed) return;
        const remaining = loadSaves().filter((s) => s.name !== name);
        writeSaves(remaining);
        joc.netejarNomPartidaCarregada(name);
        showToast(t().toastDeleted(name), 'info');
        renderAll();
    });

    el.btnOpenConfig.addEventListener('click', openConfigDialog);
    el.btnCloseConfig.addEventListener('click', () => el.configDialog.close());
    el.btnCancelConfig.addEventListener('click', () => el.configDialog.close());

    el.boardSizeInput.addEventListener('input', () => {
        const size = Number.parseInt(el.boardSizeInput.value, 10);
        el.boardSizeValue.textContent = `${size}×${size}`;
    });

    el.btnResetConfig.addEventListener('click', () => {
        el.boardSizeInput.value = String(MIDA_PREDETERMINADA);
        el.boardSizeValue.textContent = `${MIDA_PREDETERMINADA}×${MIDA_PREDETERMINADA}`;
        el.modePvp.checked = true;
        joc.restaurarConfiguracioPredeterminada();
        saveConfig();
        showToast(t().toastConfigReset, 'info');
    });

    el.configForm.addEventListener('submit', (event) => {
        event.preventDefault();
        const size = Number.parseInt(el.boardSizeInput.value, 10);
        const mode = getSelectedModeFromForm();
        joc.setMidaTaulell(size);
        joc.setModeJoc(mode);
        saveConfig();
        el.configDialog.close();
        startNewGame();
        showToast(t().toastConfigSaved(size, t().modeShort[mode]), 'success');
    });

    el.btnOpenSaves.addEventListener('click', () => {
        renderSavesList();
        el.savesDialog.showModal();
    });
    el.btnCloseSaves.addEventListener('click', () => el.savesDialog.close());

    el.btnImportTxt.addEventListener('click', () => el.inputImportTxt.click());
    el.inputImportTxt.addEventListener('change', (event) => {
        const file = event.target.files?.[0];
        handleImportTxtFile(file);
    });

    el.btnDeleteAllSaves.addEventListener('click', async () => {
        const saves = loadSaves();
        if (saves.length === 0) return;
        const confirmed = await askConfirmation(t().confirmDeleteAll(saves.length));
        if (!confirmed) return;
        writeSaves([]);
        joc.netejarNomPartidaCarregada(null);
        showToast(t().toastDeletedAll(saves.length), 'info');
        renderSavesList();
        renderAll();
    });

    el.btnConfirmCancel.addEventListener('click', () => closeConfirm(false));
    el.btnConfirmAccept.addEventListener('click', () => closeConfirm(true));
    el.confirmDialog.addEventListener('cancel', (event) => {
        event.preventDefault();
        closeConfirm(false);
    });

    setupBackdropDismiss(el.configDialog);
    setupBackdropDismiss(el.savesDialog);
    setupBackdropDismiss(el.confirmDialog);
}

function init() {
    loadLanguage();
    loadConfig();
    joc.novaPartida();
    applyTranslations();
    bindEvents();
    renderAll();
}

init();
