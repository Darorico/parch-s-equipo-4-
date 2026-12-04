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
