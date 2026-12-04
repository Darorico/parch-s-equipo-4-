# Casos de prueba del CU-05 Terminar partida y registrar estadisticas

Se prueban con dos o tres computadoras en red (o varias instancias en la misma computadora, cada una en su puerto),
con MySQL encendido en cada computadora y la partida ya iniciada (CU-02).

Cada computadora guarda en su base solo las estadisticas de su propio jugador (igual que su perfil) y se las manda
a las demas por la red. La tabla `estadisticas` se crea sola la primera vez; tambien esta en `material/parchis_perfil.sql`.

| ID | Caso | Pasos | Resultado esperado |
|---|---|---|---|
| CP-05-01 | Gana quien mete sus 4 fichas | Se juega hasta que un jugador mete sus 4 fichas a la meta. | En todas las computadoras, unos segundos despues de la ultima jugada, se abre la pantalla de fin de partida. Al ganador le dice "Ganaste la partida!" y a los demas "Gano [nombre]", con el motivo "Metio sus 4 fichas a la meta." |
| CP-05-02 | Gana el ultimo que queda | Con 2 jugadores, uno abandona (CU-04). | Al que se queda se le abre la pantalla de fin con "Ganaste la partida!" y el motivo "Fue el unico jugador que quedo en la partida." En la tabla, el otro aparece como "Abandono". |
| CP-05-03 | Se guardan las estadisticas | Terminar una partida. En MySQL: `SELECT * FROM estadisticas;` en cada computadora. | En cada computadora aparece solo su jugador: una partida jugada mas, y una ganada si gano o una abandonada si abandono. |
| CP-05-04 | Se suman a las anteriores | Jugar dos partidas seguidas con el mismo nombre. | En la segunda, la pantalla de fin muestra 2 partidas jugadas para ese jugador, con las ganadas, perdidas y abandonadas de las dos. |
| CP-05-05 | Estadisticas de los demas | Terminar una partida con 3 jugadores. | En la pantalla de fin de cada computadora se ven las estadisticas de los 3 jugadores (las de los otros llegan por la red). Mientras no llegan, sus columnas muestran "--". |
| CP-05-06 | Quien abandona tambien cuenta | Con 3 jugadores, uno abandona y los otros dos terminan la partida. | Su computadora guardo una partida jugada y una abandonada antes de cerrarse; en la tabla de los demas aparece como "Abandono" con sus estadisticas. |
| CP-05-07 | Sin base de datos | Correr con `-Dparchis.sala=mock` y terminar la partida. | La partida termina y se abre la pantalla de fin; las estadisticas muestran "--". El juego no falla. |
| CP-05-08 | Salir | En la pantalla de fin, presionar "Salir" o cerrar la ventana. | La aplicacion se cierra sin preguntar; el resultado ya estaba guardado. |

Pruebas automaticas: `EstadisticasBOTest` y `EstadisticasDAOMySQLTest` (modulo `Perfil`), `TerminarPartidaTest` y
`TerminarPartidaRedTest` (modulo `Partida`).
