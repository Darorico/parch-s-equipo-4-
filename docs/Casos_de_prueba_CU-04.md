# Casos de prueba del CU-04 Abandonar partida

Se prueban con dos o tres computadoras en red (o varias instancias en la misma computadora, cada una en su puerto),
con la partida ya iniciada (CU-02).

| ID | Caso | Pasos | Resultado esperado |
|---|---|---|---|
| CP-04-01 | Abandonar sin estar en turno | Con 3 jugadores, el que no esta en turno presiona "Abandonar partida" y confirma. | En todas las computadoras sus fichas salen del tablero y su fila dice "abandono". Su aplicacion se cierra. Cuando le tocaria su turno, pasa al siguiente. |
| CP-04-02 | Abandonar en su turno | Con 3 jugadores, el jugador en turno lanza el dado y, antes de mover, abandona. | El turno pasa al siguiente jugador en todas las computadoras y sus fichas salen del tablero. |
| CP-04-03 | Gana el ultimo que queda | Con 2 jugadores, uno abandona. | Al otro le aparece "Ganaste la partida" y el mensaje dice que gana por ser el unico que queda. |
| CP-04-04 | Cerrar la ventana | El jugador cierra la ventana del tablero con la X. | Pide confirmacion. Si dice que no, sigue jugando; si dice que si, pasa lo mismo que en CP-04-01. |
| CP-04-05 | Desconexion | Con 3 jugadores, se cierra a la fuerza la aplicacion de uno (o se desconecta su red). | Las otras dos computadoras lo sacan de la partida: sus fichas salen del tablero y su turno se salta. |
| CP-04-06 | Cancelar | El jugador presiona "Abandonar partida" y despues "No". | No pasa nada: sigue en la partida. |
| CP-04-07 | Partida terminada | Despues de que alguien gana, un jugador cierra la ventana. | Se cierra sin pedir confirmacion y sin cambiar el resultado. |

Pruebas automaticas: `AbandonarPartidaTest` y `AbandonarPartidaRedTest` (modulo `Partida`) y `FachadaComunicacionTest`
(modulo `ComunicacionP2P`).

## Ejecucion

Fecha: 3 de diciembre de 2026. Se corrieron tres copias del juego en la misma computadora (puertos 5000, 5001 y 5002,
conectadas por P2P) en dos partidas: la primera con Daniel (rojo), Luis (azul) e Ilse (amarillo) y la segunda con
Daniel (rojo), Elmer (azul) y Diego (amarillo). En las capturas, de izquierda a derecha: puerto 5000, 5001 y 5002.

| ID | Resultado | Resultado obtenido | Evidencia |
|---|---|---|---|
| CP-04-01 | Paso | Luis abandona en el turno de Daniel: sus fichas azules salen del tablero en las tres computadoras, su fila dice "abandono" / "Fuera de la partida" y su aplicacion se cierra al aceptar el aviso. | [CP-04-01.png](evidencia/CP-04-01.png) |
| CP-04-02 | Paso | Segunda partida: Diego lanza el dado (saca 6, sigue en su turno) y abandona antes de tirar de nuevo. El turno pasa a Elmer y las fichas amarillas salen del tablero. | [CP-04-02_abandona_en_su_turno.png](evidencia/CP-04-02_abandona_en_su_turno.png) |
| CP-04-03 | Paso | Primera partida: con Luis fuera, Daniel abandona e Ilse queda sola: "Solo queda Ilse: gana la partida." y se abre su pantalla de fin con "Fue el unico jugador que quedo en la partida." | [CP-04-03_gana_la_ultima.png](evidencia/CP-04-03_gana_la_ultima.png) |
| CP-04-04 | Paso | Daniel cierra la ventana del tablero con la X: se pide confirmacion; al decir que si pasa lo mismo que en CP-04-01. | [CP-04-04_cerrar_ventana.png](evidencia/CP-04-04_cerrar_ventana.png) |
| CP-04-05 | Paso (con 2 jugadores) | Segunda partida, con Diego ya fuera: se cerro a la fuerza la aplicacion de Elmer. La computadora de Daniel lo saco de la partida (aparece como "Abandono") y, como Daniel quedo solo, gano. No se probo con 3 jugadores activos. | [CP-04-05_CP-05-04_desconexion_y_acumuladas.png](evidencia/CP-04-05_CP-05-04_desconexion_y_acumuladas.png) |
| CP-04-06 | Paso | Luis presiona "Abandonar partida" y despues "No": sigue en la partida sin cambios. | [CP-04-06_a_confirmacion.png](evidencia/CP-04-06_a_confirmacion.png), [CP-04-06_b_sigue_jugando.png](evidencia/CP-04-06_b_sigue_jugando.png) |
| CP-04-07 | Paso (prueba automatica) | No se ejecuto en pantalla. Lo cubre `AbandonarPartidaTest.abandonarDosVecesOConLaPartidaTerminadaNoHaceNada`. | [pruebas_automaticas_Partida.txt](evidencia/pruebas_automaticas_Partida.txt) |
