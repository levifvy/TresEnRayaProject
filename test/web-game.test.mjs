import test from 'node:test';
import assert from 'node:assert/strict';
import {
    CASELLA_BUIDA,
    JocWeb,
    ModeJoc,
    ResultatJugada,
    generarNomFitxer
} from '../web/game.js';

test('creació de tablers vàlids (3x3, 5x5, 10x10) i rebuig de mides invàlides', () => {
    const joc = new JocWeb();
    assert.equal(joc.jugar(0, 0), ResultatJugada.PARTIDA_NO_INICIADA);

    for (const mida of [3, 5, 10]) {
        joc.novaPartida(mida);
        assert.equal(joc.getTaulell().length, mida);
        assert.equal(joc.getMidaTaulellActual(), mida);
        assert.equal(joc.getTorn(), 1);
        assert.equal(joc.getMidaTaulell(), 3);
    }

    for (const invalida of [2, 11, -1, 0, 3.5, NaN]) {
        assert.throws(() => joc.novaPartida(invalida), RangeError);
    }
});

test('validació de coordenades fora de rang, casella ocupada i bloqueig post-partida', () => {
    const joc = new JocWeb();
    joc.novaPartida(3);

    assert.equal(joc.jugar(-1, 0), ResultatJugada.FORA_DE_RANG);
    assert.equal(joc.jugar(3, 0), ResultatJugada.FORA_DE_RANG);
    assert.equal(joc.jugar(0, -1), ResultatJugada.FORA_DE_RANG);
    assert.equal(joc.jugar(0, 3), ResultatJugada.FORA_DE_RANG);
    assert.equal(joc.getTorn(), 1);

    assert.equal(joc.jugar(1, 1), ResultatJugada.OK);
    assert.equal(joc.getTorn(), 2);
    assert.equal(joc.jugar(1, 1), ResultatJugada.CASELLA_OCUPADA);
    assert.equal(joc.getTorn(), 2);

    assert.equal(joc.jugadaGuanyadora(0, 0), false);
    assert.equal(joc.jugadaGuanyadora(-1, 0), false);
});

test('victòria en totes direccions (3x3, 5x5 i 10x10) i coordenades exactes', () => {
    const joc = new JocWeb();

    // Horitzontal 3x3 (Jugador 1)
    joc.novaPartida(3);
    joc.jugar(0, 0); joc.jugar(1, 0);
    joc.jugar(0, 1); joc.jugar(1, 1);
    joc.jugar(0, 2);
    assert.equal(joc.isPartidaAcabada(), true);
    assert.equal(joc.getGuanyador(), 1);
    assert.deepEqual(joc.getLiniaGuanyadora(), [[0, 0], [0, 1], [0, 2]]);
    assert.equal(joc.jugar(2, 2), ResultatJugada.PARTIDA_ACABADA);

    // Vertical 3x3 (Jugador 2)
    joc.novaPartida(3);
    joc.jugar(0, 0); joc.jugar(0, 2);
    joc.jugar(1, 0); joc.jugar(1, 2);
    joc.jugar(2, 1); joc.jugar(2, 2);
    assert.equal(joc.getGuanyador(), 2);
    assert.deepEqual(joc.getLiniaGuanyadora(), [[0, 2], [1, 2], [2, 2]]);

    // Diagonal principal 3x3
    joc.novaPartida(3);
    joc.jugar(0, 0); joc.jugar(0, 1);
    joc.jugar(1, 1); joc.jugar(0, 2);
    joc.jugar(2, 2);
    assert.equal(joc.getGuanyador(), 1);
    assert.deepEqual(joc.getLiniaGuanyadora(), [[0, 0], [1, 1], [2, 2]]);

    // Diagonal secundària 3x3
    joc.novaPartida(3);
    joc.jugar(0, 2); joc.jugar(0, 0);
    joc.jugar(1, 1); joc.jugar(0, 1);
    joc.jugar(2, 0);
    assert.equal(joc.getGuanyador(), 1);
    assert.deepEqual(joc.getLiniaGuanyadora(), [[0, 2], [1, 1], [2, 0]]);

    // Diagonal desplaçada en 5x5
    joc.novaPartida(5);
    joc.jugar(1, 2); joc.jugar(0, 0);
    joc.jugar(2, 3); joc.jugar(0, 1);
    joc.jugar(3, 4);
    assert.equal(joc.getGuanyador(), 1);
    assert.deepEqual(joc.getLiniaGuanyadora(), [[1, 2], [2, 3], [3, 4]]);

    // Diagonal secundària desplaçada en 10x10
    joc.novaPartida(10);
    joc.jugar(7, 9); joc.jugar(0, 0);
    joc.jugar(8, 8); joc.jugar(0, 1);
    joc.jugar(9, 7);
    assert.equal(joc.getGuanyador(), 1);
    assert.deepEqual(joc.getLiniaGuanyadora(), [[7, 9], [8, 8], [9, 7]]);
});

test('empat normal i empat després de serialitzar/carregar', () => {
    const joc = new JocWeb();
    joc.novaPartida(3);
    joc.jugar(0, 0); // X
    joc.jugar(0, 2); // O
    joc.jugar(0, 1); // X
    joc.jugar(1, 0); // O
    joc.jugar(1, 2); // X
    joc.jugar(1, 1); // O
    joc.jugar(2, 0); // X

    const serialitzada = joc.serialitzarPartida();
    const carregada = new JocWeb();
    carregada.carregarDesDeText(serialitzada, 'test.txt');
    assert.equal(carregada.getTorn(), 8);
    assert.equal(carregada.getPartidaCarregadaNom(), 'test.txt');

    carregada.jugar(2, 2); // O
    carregada.jugar(2, 1); // X
    assert.equal(carregada.isPartidaAcabada(), true);
    assert.equal(carregada.esEmpat(), true);
    assert.equal(carregada.getGuanyador(), 0);
    assert.equal(carregada.getEmpats(), 1);
});

test('compatibilitat amb format antic de Java (torn 1/2, espais finals, CRLF, sense MODE:)', () => {
    const legacy = '2\r\nX X O \r\nO O X \r\nX - - \r\n\r\n';
    const joc = new JocWeb();
    joc.carregarDesDeText(legacy, 'legacy.txt');
    assert.equal(joc.getModePartidaActual(), ModeJoc.PVP);
    assert.equal(joc.getTorn(), 8);
    assert.equal(joc.getJugadorActual(), 2);

    joc.jugar(2, 2); // O
    joc.jugar(2, 1); // X
    assert.equal(joc.isPartidaAcabada(), true);
    assert.equal(joc.esEmpat(), true);
});

test('rebuig de fitxers corruptes sense alterar estat actual i detecció de partida acabada', () => {
    const joc = new JocWeb();
    joc.novaPartida(4);
    joc.jugar(2, 2);

    for (const bad of [
        'abc\n- - -\n- - -\n- - -\n',
        '1\nX Z -\n- - -\n- - -\n',
        '1\nX X X\n- - -\n- - -\n',
        '1\nX -\n- -\n',
        '1\n- - -\n- - -\n- - -\nMODE:NO_EXISTEIX\n'
    ]) {
        assert.throws(() => joc.carregarDesDeText(bad, 'bad.txt'), Error);
    }

    assert.equal(joc.getMidaTaulellActual(), 4);
    assert.equal(joc.getTorn(), 2);
    assert.equal(joc.getTaulell()[2][2], 'X');

    const acabada = '6\nX X X\nO O -\n- - -\nMODE:PVP\n';
    joc.carregarDesDeText(acabada, 'acabada.txt');
    assert.equal(joc.isPartidaAcabada(), true);
    assert.equal(joc.getGuanyador(), 1);
    assert.deepEqual(joc.getLiniaGuanyadora(), [[0, 0], [0, 1], [0, 2]]);
});

test('generarNomFitxer evita col·lisions en el mateix segon', () => {
    const data = new Date(2026, 11, 26, 10, 20, 30);
    const n1 = generarNomFitxer([], data);
    const n2 = generarNomFitxer([n1], data);
    const n3 = generarNomFitxer([n1, n2], data);
    assert.equal(n1, '20261226_102030.txt');
    assert.equal(n2, '20261226_102030_1.txt');
    assert.equal(n3, '20261226_102030_2.txt');
});

test('IA fàcil sempre tria casella vàlida', () => {
    const joc = new JocWeb();
    joc.setModeJoc(ModeJoc.PVC_FACIL);
    joc.novaPartida(4);
    joc.jugar(1, 1);
    const jugada = joc.jugarIA();
    assert.ok(jugada !== null);
    assert.equal(joc.esPosicioValida(jugada[0], jugada[1]), true);
    assert.equal(joc.getTaulell()[jugada[0]][jugada[1]], 'O');
});

test('IA difícil és imbatible en 3x3 (exploració exhaustiva)', () => {
    const inicial = new JocWeb();
    inicial.setModeJoc(ModeJoc.PVC_DIFICIL);
    inicial.novaPartida(3);

    function explorar(estat) {
        const t = estat.getTaulell();
        for (let i = 0; i < 3; i += 1) {
            for (let j = 0; j < 3; j += 1) {
                if (t[i][j] !== CASELLA_BUIDA) continue;
                const branca = new JocWeb();
                branca.carregarDesDeText(estat.serialitzarPartida());
                branca.jugar(i, j);
                if (branca.isPartidaAcabada()) {
                    assert.notEqual(branca.getGuanyador(), 1, 'El humà (X) no pot guanyar contra IA difícil en 3x3');
                    continue;
                }
                branca.jugarIA();
                if (branca.isPartidaAcabada()) {
                    assert.notEqual(branca.getGuanyador(), 1, 'El humà (X) no pot guanyar contra IA difícil en 3x3');
                    continue;
                }
                explorar(branca);
            }
        }
    }

    explorar(inicial);
});

test('IA difícil guanya i bloqueja immediatament en 5x5 i 10x10', () => {
    for (const mida of [5, 10]) {
        const guanya = new JocWeb();
        guanya.setModeJoc(ModeJoc.PVC_DIFICIL);
        guanya.novaPartida(mida);
        guanya.jugar(0, 0); // X
        guanya.jugar(2, 1); // O
        guanya.jugar(0, 1); // X
        guanya.jugar(2, 2); // O
        guanya.jugar(mida - 1, mida - 1); // X
        guanya.jugarIA();
        assert.equal(guanya.isPartidaAcabada(), true);
        assert.equal(guanya.getGuanyador(), 2);

        const bloqueja = new JocWeb();
        bloqueja.setModeJoc(ModeJoc.PVC_DIFICIL);
        bloqueja.novaPartida(mida);
        bloqueja.jugar(3, 1); // X
        bloqueja.jugar(0, 0); // O
        bloqueja.jugar(3, 2); // X
        const b = bloqueja.jugarIA();
        assert.equal(b[0], 3);
        assert.ok(b[1] === 0 || b[1] === 3);
    }
});

test('còpies defensives de taulell i línia guanyadora', () => {
    const joc = new JocWeb();
    joc.novaPartida(3);
    const t = joc.getTaulell();
    t[0][0] = 'Z';
    assert.equal(joc.getTaulell()[0][0], '-');

    joc.jugar(0, 0); joc.jugar(1, 0);
    joc.jugar(0, 1); joc.jugar(1, 1);
    joc.jugar(0, 2);
    const linia = joc.getLiniaGuanyadora();
    linia[0][0] = 99;
    assert.equal(joc.getLiniaGuanyadora()[0][0], 0);
});
