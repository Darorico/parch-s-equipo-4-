# Justificación del estilo: Peer-to-Peer

## El estilo
En P2P no hay un servidor central. Cada computadora (peer) es cliente y servidor a la vez: escucha conexiones y se
conecta a los demás. La información (por ejemplo, el registro de un jugador) se difunde a todos los peers, y cada uno
guarda su propia copia del estado de la sala.

## Escenarios de calidad y cómo los atiende P2P

| # | Atributo | Escenario | Cómo lo atiende P2P |
|---|---|---|---|
| EC-1 | Disponibilidad | Si un jugador cierra la aplicación o pierde la conexión durante la sala de espera, los demás siguen conectados y la sala no se cae. Si pasa durante la partida, la partida sigue con los que quedan: sus fichas salen del tablero y su turno se salta (CU-04). | No hay un punto único de falla: si se va un peer, solo se pierde su conexión y el resto sigue. El subsistema de comunicacion avisa que peer se fue (`IOyentePeers.peerSalio`) y la partida lo saca del juego. |
| EC-2 | Rendimiento | Cuando un jugador se registra, los demás peers lo ven en la lista en menos de 1 segundo dentro de la misma red local. | El mensaje va directo de peer a peer, sin pasar por un intermediario. |
| EC-3 | Modificabilidad | Cambiar la implementación del subsistema Sala (mock → real) o la forma de comunicarse (sockets → otra) solo requiere modificar la fábrica. | La red es su propio subsistema: Sala y Partida solo conocen `IFachadaComunicacion` (modulo `InterfacesComunicacion`); la implementacion con sockets (`ComunicacionP2P`) solo la conoce `FabricaComunicacion`. La presentación solo conoce `IFachadaSala` e `IFachadaPartida`. |

## Riesgo principal del estilo y cómo lo resolvemos
**Consistencia sin autoridad central.** Como no hay servidor que decida, dos peers podrían registrar el mismo color
(o el mismo nombre) casi al mismo tiempo y cada uno creer que es suyo.

En el Hito 2B la regla quedó implementada en el subsistema Sala:

- **Cada registro lleva su hora y su origen.** Viaja con la hora del registro en milisegundos y un identificador del
  peer donde se hizo (`RegistroRed`).
- **Cada peer guarda todas las solicitudes.** La sala no solo guarda a los jugadores aceptados, sino todas las
  solicitudes que conoce, propias y de otros peers (`Sala`).
- **Todos aplican la misma regla.** Las solicitudes se ordenan de la más antigua a la más nueva (si empatan en la hora,
  por nombre en orden alfabético y después por peer) y se aceptan en ese orden si su nombre y su color están libres y
  hay lugar. Como todos tienen las mismas solicitudes y aplican la misma regla, **todos llegan a la misma sala sin
  importar en qué orden les llegaron los mensajes**.
- **El que pierde se entera.** Si un jugador de esta computadora pierde su lugar, la pantalla le muestra el mensaje
  del flujo alterno A2 (nombre) o A3 (color) para que se registre otra vez.

**Limitación conocida:** la regla usa la hora de cada computadora. Si sus relojes están muy desfasados, puede ganar un
registro que en realidad se hizo después; aun así, todos los peers eligen al mismo ganador, así que la sala nunca queda
distinta entre ellos.

## Prototipo
`ComunicacionP2P/PruebaP2P`: dos computadoras se conectan y se mandan mensajes de texto en ambos sentidos
(capturas en el Word).

## Comunicación P2P en el CU-01 (Hito 2B)
El prototipo se conectó al subsistema Sala. Las clases nuevas son internas del subsistema: la presentación sigue usando
solo `IFachadaSala` y la interfaz de la fachada no cambió.

- **`RegistroRed`:** el registro de un jugador tal como viaja entre peers (nombre, color, avatar, hora y peer de origen).
- **`SincronizadorSala`:** une la sala con la red. Publica los registros hechos aquí y aplica los que llegan de otros
  peers. Cada registro se procesa una sola vez. (En el proyecto final el reenvio paso al subsistema de comunicacion,
  ver abajo.)
- **Sincronización al conectarse:** cuando un peer se conecta (por ejemplo, uno que arrancó tarde), recibe todos los
  registros que ya existían.
- **Pantalla de registro:** revisa la sala cada medio segundo y se actualiza sola cuando llega un jugador de otra
  computadora.

La red se configura al arrancar la aplicación con opciones de la máquina virtual (VM Options en NetBeans); solo la
fábrica (`FabricaSala`) las lee:

- PC 1: `-Dparchis.puerto=5000`
- PC 2: `-Dparchis.puerto=5000 -Dparchis.peers=<IP de la PC 1>:5000`

Sin estas opciones la sala funciona sola, sin red.

**Pruebas:** el módulo Sala tiene pruebas automáticas (`SalaTest`, `SincronizacionP2PTest`) que conectan varias salas
por P2P en la misma computadora y comprueban que el registro llega a los demás, que el que se conecta tarde recibe a
los que ya estaban y que, cuando dos registros chocan, todas las salas se quedan con el más antiguo. La evidencia entre
dos computadoras se entrega con las capturas del CU-01.

## Subsistema de comunicacion (proyecto final)
En el Hito 2B cada subsistema hablaba con el `Peer` por su cuenta: `SincronizadorSala` y `SincronizadorPartida`
repetian la misma logica (reenviar los mensajes, ignorar los repetidos y mandar lo ya conocido al que llega tarde) y los
dos dependian de la clase `Peer`. Para el proyecto final la comunicacion es un subsistema mas, con su fachada, que
sirve para **todos los eventos del juego**:

| Modulo | Que tiene | Quien lo conoce |
|---|---|---|
| `InterfacesComunicacion` | `IFachadaComunicacion`, `Evento`, `IOyenteEventos`, `IOyentePeers` | Sala, Partida y las fabricas |
| `ComunicacionP2P` | `FachadaComunicacion` (implementacion con sockets), `Peer`, `Mensaje` | Solo `FabricaComunicacion` |

- **Publicar y suscribirse (Observer).** Cada subsistema publica eventos de un tipo y se suscribe a los tipos que le
  interesan. Tipos actuales: `SALA_REGISTRO`, `SALA_LISTO`, `SALA_INICIO` (Sala) y `PARTIDA`, `PARTIDA_JUGADOR`,
  `PARTIDA_SALIR` (Partida).
- **Cada evento llega una vez a todos.** Cada evento lleva el id del peer que lo publico y un numero de secuencia. Un
  peer reenvia los eventos nuevos (asi llegan aunque los peers no esten conectados directo) e ignora los que ya conoce.
- **Historial.** El peer que se conecta tarde recibe todos los eventos que ya pasaron, y el subsistema que se suscribe
  tarde (por ejemplo, la partida, que se crea cuando se abre el tablero) recibe los que ya habian llegado. Esto
  reemplaza el mensaje `PARTIDA;PEDIR` que usaba la partida.
- **Salidas.** Cada conexion empieza con un saludo con el id del peer. Cuando se cae la ultima conexion con un peer, el
  subsistema avisa a los `IOyentePeers` que ese peer se fue. Esto es lo que usa el CU-04.
- **Una sola red.** `FabricaSala` crea la comunicacion con `FabricaComunicacion` (lee `-Dparchis.puerto` y
  `-Dparchis.peers`, igual que antes) y `FabricaPartida` le pasa a la partida la misma comunicacion que usa la sala.

## CU-04 Abandonar partida en red
Un jugador sale de la partida cuando presiona "Abandonar partida" (o cierra la ventana y confirma) o cuando su
computadora se desconecta. En los dos casos sus fichas se quitan del tablero y su turno se salta; si solo queda un
jugador, ese jugador gana.

**Riesgo del estilo.** Sin servidor, cada computadora podria quitar las fichas en un momento distinto de la partida
(por ejemplo, una antes y otra despues de una tirada). Como quitar fichas abre barreras y cambia que fichas se pueden
mover, las computadoras terminarian con tableros distintos.

**Como lo resolvemos.**
- **Primero es una solicitud.** El que abandona publica `PARTIDA_SALIR` con su color. Si se desconecta sin avisar, la
  publica la computadora que noto la desconexion (sabe de quien es porque cada jugador publica `PARTIDA_JUGADOR` al abrir
  el tablero). La solicitud no cambia el tablero.
- **El abandono es un evento numerado.** Las tiradas y los movimientos ya eran eventos numerados que solo crea el
  jugador en turno, y todos los aplican en el orden de su numero. El abandono es un evento mas (`ABANDONO`): cuando le
  llega la solicitud, el jugador en turno crea el evento con el siguiente numero. Si el que esta en turno es justo el que
  se va, lo crea el siguiente jugador que sigue en la partida. Asi todas las computadoras quitan las fichas en el mismo
  punto de la partida y siguen viendo el mismo tablero.
- **Repetidos.** Si varias computadoras notan la misma desconexion, o el jugador avisa y despues se desconecta, el
  abandono se aplica una sola vez.

**Limitaciones conocidas.**
- Si se va la computadora a la que todos se conectaron (la que no tiene `-Dparchis.peers`), los demas pierden el camino
  entre ellos. Para evitarlo, cada computadora puede poner en `-Dparchis.peers` a todas las que arrancaron antes que
  ella.
- Si un jugador se desconecta justo despues de mover y su ultimo movimiento no alcanzo a llegar a nadie, el abandono
  puede quedar numerado antes que ese movimiento en alguna computadora. Es poco probable porque el movimiento sale antes
  de que se cierre la conexion.

**Pruebas:** `FachadaComunicacionTest` (modulo `ComunicacionP2P`), `AbandonarPartidaTest` (reglas sin red) y
`AbandonarPartidaRedTest` (abandono voluntario, en turno, con dos jugadores y por desconexion, con varias partidas
conectadas por P2P en la misma computadora).
