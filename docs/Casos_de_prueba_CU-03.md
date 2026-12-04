# Casos de prueba del CU-03 Lanzar dado y mover ficha

Se prueban con dos o tres computadoras en red (o varias instancias en la misma computadora, cada una en su puerto),
con la partida ya iniciada (CU-02).

Reglas que se prueban: una ficha sale de su casa solo con un 5; con un 6 se vuelve a tirar, hasta tres seises
seguidos; a la meta se entra con el numero exacto; caer sobre una ficha rival la manda a su casa; dos fichas del
mismo color en una casilla forman una barrera que ninguna rival puede pasar ni ocupar.

Para los casos que dependen de un valor del dado (5, 6, tres seises) se repite la tirada hasta que salga ese valor.
Las reglas tambien se prueban con valores fijos en las pruebas automaticas (al final).

| ID | Caso | Pasos | Resultado esperado |
|---|---|---|---|
| CP-03-01 | Solo tira el jugador en turno | Al iniciar, revisar el boton "Lanzar dado" en todas las computadoras. | Solo esta habilitado en la computadora del jugador en turno, que ve "Es tu turno". Las demas ven "Turno de [nombre]" y su fila de jugador marcada con "- turno". |
| CP-03-02 | Lanzar el dado | El jugador en turno presiona "Lanzar dado". | El dado muestra un valor de 1 a 6. En todas las computadoras se ve el mismo valor y el mensaje "[nombre] saco [valor]." |
| CP-03-03 | Sin fichas que mover | Con todas sus fichas en casa, el jugador saca un valor distinto de 5 y de 6. | El mensaje dice "[nombre] saco [valor] y no puede mover." y el turno pasa solo al siguiente jugador, en todas las computadoras. |
| CP-03-04 | Sacar una ficha con un 5 | El jugador saca un 5 con fichas en casa. | Sus fichas que pueden moverse quedan marcadas con un recuadro punteado y aparece "Haz clic en una de tus fichas marcadas para moverla.". Al hacer clic en una, sale a su casilla de salida. Mensaje: "[nombre] saco su ficha [n] de la casa." El turno pasa. |
| CP-03-05 | Mover una ficha | Con una ficha en el recorrido, el jugador saca un valor y hace clic en esa ficha. | La ficha avanza tantas casillas como dice el dado, en todas las computadoras. Mensaje: "[nombre] movio su ficha [n]." |
| CP-03-06 | Elegir una ficha que no se mueve | Despues de tirar, hacer clic en una ficha propia que no esta marcada. | No pasa nada: solo las fichas marcadas responden al clic. El jugador sigue pudiendo elegir una ficha marcada. |
| CP-03-07 | Con un 6 vuelve a tirar | El jugador saca un 6 y mueve una ficha. | No pasa el turno: el boton "Lanzar dado" se habilita otra vez para el mismo jugador. Si saca 6 y no puede mover, el mensaje dice "... y no puede mover. Vuelve a tirar." |
| CP-03-08 | Tercer seis seguido | El jugador saca tres seises seguidos. | Despues de mover con el tercer 6, el turno pasa al siguiente jugador. |
| CP-03-09 | Capturar una ficha rival | El jugador cae justo en la casilla donde hay una ficha de otro color. | La ficha rival regresa a su casa en todas las computadoras. Mensaje: "[nombre] movio su ficha [n] y mando a su casa la ficha [m] de [rival]." |
| CP-03-10 | Barrera | Un jugador tiene dos fichas en la misma casilla; otro jugador saca un valor con el que pasaria por esa casilla o caeria en ella. | La ficha del rival no queda marcada (no se puede mover). Si ninguna de sus fichas se puede mover, el turno pasa. Las fichas del mismo color que la barrera si pueden pasar. |
| CP-03-11 | Entrar a la meta | Con una ficha en su pasillo, el jugador saca justo lo que le falta para la meta y la mueve. | La ficha entra a la meta y el contador de su fila sube ("En meta 1 / 4"). Mensaje: "[nombre] metio su ficha [n] a la meta." |
| CP-03-12 | Pasarse de la meta | Con una ficha en su pasillo, el jugador saca mas de lo que le falta para la meta. | Esa ficha no queda marcada y no se puede mover. |
| CP-03-13 | Los turnos dan la vuelta | Jugar varias rondas con 3 o 4 jugadores. | Los turnos siguen el orden que mostro la sala de espera (rojo, verde, amarillo, azul) y despues del ultimo vuelve al primero. |
| CP-03-14 | Las computadoras quedan iguales | Despues de varias tiradas, comparar el tablero en todas las computadoras. | Todas muestran las mismas fichas en las mismas casillas, el mismo turno y el mismo ultimo mensaje. |

Pruebas automaticas: `PartidaTest` y `TableroTest` (reglas del dado, turnos, salida con 5, seises, capturas, barreras
y meta) y `FachadaPartidaTest` (fichas marcadas, eventos fuera de orden y que la tirada y el movimiento lleguen a la
otra computadora), todas en el modulo `Partida`.

## Ejecucion

Fecha: 3 de diciembre de 2026. Se corrieron tres copias del juego en la misma computadora (puertos 5000, 5001 y 5002,
conectadas por P2P), con los jugadores Daniel (rojo), Ilse (amarillo) y Luis (azul). En las capturas, de izquierda a
derecha: la computadora de Daniel, la de Luis y la de Ilse.

| ID | Resultado | Resultado obtenido | Evidencia |
|---|---|---|---|
| CP-03-01 | Paso | Solo Daniel (primer turno) tiene "Lanzar dado" habilitado; Luis e Ilse ven "Turno de Daniel". | [CP-03-01.png](evidencia/CP-03-01.png) |
| CP-03-02 | Paso | Daniel saca 4; las tres computadoras muestran el 4 y "Daniel saco 4 y no puede mover." | [CP-03-02_03.png](evidencia/CP-03-02_03.png) |
| CP-03-03 | Paso | Con sus fichas en casa y un 4, el turno pasa solo a Ilse. | [CP-03-02_03.png](evidencia/CP-03-02_03.png) |
| CP-03-04 | Paso | Ilse saca 5: sus 4 fichas quedan marcadas. Al elegir la 1, sale de la casa: "Ilse saco su ficha 1 de la casa." | [CP-03-04_a_fichas_marcadas.png](evidencia/CP-03-04_a_fichas_marcadas.png), [CP-03-04_b_ficha_sale.png](evidencia/CP-03-04_b_ficha_sale.png) |
| CP-03-05 | Paso | Ilse saca 1 y mueve su ficha: "Ilse movio su ficha 1." en las tres computadoras. | [CP-03-05_14.png](evidencia/CP-03-05_14.png) |
| CP-03-06 | Paso | Ilse saca 1 y hace clic en su ficha 2 (en casa, sin marcar): no pasa nada y sigue esperando que elija la ficha marcada. | [CP-03-06.png](evidencia/CP-03-06.png) |
| CP-03-07 | Paso | Ilse saca 6 sin fichas que mover: "Ilse saco 6 y no puede mover. Vuelve a tirar." y sigue en su turno. | [CP-03-07.png](evidencia/CP-03-07.png) |
| CP-03-08 | Paso (prueba automatica) | En la partida no salieron tres seises seguidos. Lo cubre `PartidaTest.despuesDelTercerSeisSeguidoElTurnoPasa`. | [pruebas_automaticas_Partida.txt](evidencia/pruebas_automaticas_Partida.txt) |
| CP-03-09 | Paso (prueba automatica) | En la partida ninguna ficha cayo sobre una rival. Lo cubren `TableroTest.siCaeSobreUnaRivalEstaRegresaASuCasa` y `alSalirCapturaALaRivalQueEsteEnSuSalida`. | [pruebas_automaticas_Partida.txt](evidencia/pruebas_automaticas_Partida.txt) |
| CP-03-10 | Paso (prueba automatica) | Daniel formo una barrera con sus fichas 1 y 2 en su salida, pero ninguna rival llego a ella antes de que la deshiciera (no hay captura). Lo cubren `TableroTest.unaRivalNoPuedePasarPorLaBarrera`, `unaRivalNoPuedeCaerEnLaBarrera` y `unaFichaPuedePasarPorUnaBarreraDeSuColor`. | [pruebas_automaticas_Partida.txt](evidencia/pruebas_automaticas_Partida.txt) |
| CP-03-11 | Paso (prueba automatica) | En la partida ninguna ficha llego a la meta. Lo cubre `TableroTest.entraALaMetaConElNumeroExacto`. | [pruebas_automaticas_Partida.txt](evidencia/pruebas_automaticas_Partida.txt) |
| CP-03-12 | Paso (prueba automatica) | Lo cubre `TableroTest.siSePasaDeLaMetaNoSePuedeMover`. | [pruebas_automaticas_Partida.txt](evidencia/pruebas_automaticas_Partida.txt) |
| CP-03-13 | Paso | El orden fue Daniel, Ilse, Luis y de nuevo Daniel, el mismo que mostro la sala de espera. | [CP-03-02_03.png](evidencia/CP-03-02_03.png), [CP-03-05_14.png](evidencia/CP-03-05_14.png), [CP-03-04_b_ficha_sale.png](evidencia/CP-03-04_b_ficha_sale.png) |
| CP-03-14 | Paso | Despues de varias tiradas las tres computadoras muestran las mismas fichas, turno y mensaje. | [CP-03-05_14.png](evidencia/CP-03-05_14.png) |
