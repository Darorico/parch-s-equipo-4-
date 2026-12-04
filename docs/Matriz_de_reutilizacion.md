# Matriz de reutilizacion - Parchis en red (Unidad II), equipo 4

La matriz cruza cada componente (modulo de Maven) con cada caso de uso de la Unidad II. Se armo con el historial de
GitHub (que modulos cambio cada caso de uso) y con el codigo final (que modulos participan en cada caso de uso).

**Simbolos**

| Simbolo | Significado |
|---|---|
| **N** | Nuevo: el caso de uso creo el componente. |
| **E** | Extendido: el caso de uso agrego o cambio codigo del componente. |
| **R** | Reutilizado: el caso de uso usa el componente sin cambiar su codigo. |
| - | El caso de uso no usa el componente. |

## 1. Matriz componente x caso de uso

| Componente (modulo) | Capa | CU-01 Registrarse | CU-02 Iniciar partida | CU-03 Lanzar dado y mover | CU-04 Abandonar | CU-05 Terminar y estadisticas | CU que lo usan |
|---|---|:-:|:-:|:-:|:-:|:-:|:-:|
| PresentacionSala | Presentacion | N | E | E | E | E | 5 |
| FabricarSala | Negocio | N | R | E | E | E | 5 |
| InterfacesSala | Negocio | N | E | - | - | - | 2 |
| SalaMock | Negocio | N | E | - | - | - | 2 |
| Sala | Negocio | N | E | E | E | - | 4 |
| InterfacesPartida | Negocio | - | R | N | E | E | 4 |
| Partida | Negocio | - | R | N | E | E | 4 |
| Perfil | Datos | N | - | - | R | E | 3 |
| InterfacesComunicacion | Comunicacion | R | R | R | N | R | 5 |
| ComunicacionP2P | Comunicacion | N | R | E | E | R | 5 |
| DTOs | Transversal | N | E | E | E | E | 5 |

Notas:

- La matriz describe el codigo final. **R** quiere decir que hoy el caso de uso usa el componente sin haberlo
  cambiado, aunque el componente lo haya creado un caso de uso posterior. Por ejemplo, InterfacesComunicacion
  nacio en el CU-04, al separar el P2P en su propio subsistema, y desde entonces la usan la sala (CU-01 y CU-02) y
  la partida (CU-03 y CU-05).
- CU-02: al iniciar, crea la partida con FabricaPartida (InterfacesPartida y Partida).
- CU-04: el jugador que abandona guarda su resultado con EstadisticasBO (Perfil).
- CU-03 y CU-04 cambiaron Sala para que la partida use la misma red que la sala.
- SalaMock solo participa cuando se corre con `-Dparchis.sala=mock`.

## 2. Resumen por caso de uso

Codigo de produccion (`src/main`) agregado por los commits de cada caso de uso, sin contar pruebas.

| Caso de uso | Responsable | Componentes N | Componentes E | Componentes R | Lineas agregadas | Lineas quitadas |
|---|---|:-:|:-:|:-:|:-:|:-:|
| CU-01 Registrarse y unirse a la sala | Diego | 8 | 0 | 1 | 2532 | 366 |
| CU-02 Iniciar partida | Elmer | 0 | 5 | 5 | 799 | 26 |
| CU-03 Lanzar dado y mover ficha | Daniel | 2 | 5 | 1 | 1473 | 145 |
| CU-04 Abandonar partida | Ilse | 1 | 7 | 1 | 854 | 216 |
| CU-05 Terminar partida y registrar estadisticas | Luis | 0 | 6 | 2 | 725 | 52 |

El CU-01 construyo casi toda la base. Cada caso de uso siguiente reutilizo lo anterior y solo extendio los
componentes de su parte. Por ejemplo, el CU-05 no cambio ni una linea de Sala ni de ComunicacionP2P: sus
estadisticas viajan por la misma IFachadaComunicacion que usan los demas eventos.

## 3. Piezas que se reutilizan entre casos de uso

| Pieza (clase o interfaz) | Componente | CU-01 | CU-02 | CU-03 | CU-04 | CU-05 | Para que se reutiliza |
|---|---|:-:|:-:|:-:|:-:|:-:|---|
| IFachadaComunicacion / FachadaComunicacion, Peer, Mensaje | InterfacesComunicacion, ComunicacionP2P | X | X | X | X | X | Un solo canal P2P para todos los eventos: registro, listo, inicio, jugadas, abandonos y estadisticas. |
| Historial de eventos al suscribirse | ComunicacionP2P | X | X | X | X | X | Quien se conecta o abre una pantalla tarde recibe lo que ya paso. |
| JugadorDTO, ColorFicha | DTOs | X | X | X | X | X | Datos del jugador en todas las capas. |
| AvatarIcono, PaletaFichas | PresentacionSala | X | X | X | X | X | El mismo avatar y los mismos colores en registro, sala, tablero y fin. |
| Navegador, Destino, FabricaPantallas | PresentacionSala | X | X |  |  | X | Cambiar de pantalla sin que las pantallas se conozcan. |
| IFachadaSala, SincronizadorSala, ControlSala | InterfacesSala, Sala, PresentacionSala | X | X |  |  |  | Registro e inicio usan la misma fachada y el mismo sincronizador. |
| IFachadaPartida, FachadaPartida, ControlPartida | InterfacesPartida, Partida, PresentacionSala |  | X | X | X | X | Una fachada para tirar, mover, abandonar y consultar estadisticas. |
| EventoPartida (eventos numerados) y SincronizadorPartida | Partida |  |  | X | X | X | Jugadas (CU-03), abandonos (CU-04) y fin de partida (CU-05) se aplican en el mismo orden en todas las computadoras. |
| Partida, Tablero, Ficha | Partida |  |  | X | X | X | Reglas del juego; el abandono y el ganador usan el mismo modelo. |
| EstadoPartidaDTO | DTOs |  |  | X | X | X | El tablero y la pantalla de fin leen el mismo estado. |
| ConexionBD | Perfil | X |  |  | X | X | Una sola lectura de config.properties para los DAO de perfil y de estadisticas. |
| Patron BO + DAO por interfaz | Perfil | X |  |  | X | X | PerfilBO/IPerfilDAO (CU-01) sirvio de molde para EstadisticasBO/IEstadisticasDAO (CU-05). |
| FabricaSala, FabricaPartida, FabricaComunicacion | FabricarSala | X | X |  |  |  | Solo las fabricas conocen las clases concretas; la presentacion recibe interfaces. |

## 4. Reutilizacion entre entregas

| De | A | Que se reutilizo |
|---|---|---|
| Unidad I (Godot) | Unidad II | Casos de uso, storyboard (pantallas 01 a 05) y modelo de analisis (Partida, Jugador, Ficha, Dado, Tablero). El codigo GDScript no se reutilizo porque la Unidad II es en Java. |
| Hito 2A (mock) | Hito 2B (fachada real) | IFachadaSala no cambio: las mismas pruebas del CU-01 se corrieron contra FachadaSalaMock y contra FachadaSala. |
| Prototipo P2P (Hito 2A) | Subsistema de comunicacion | Peer y Mensaje del prototipo siguen siendo la base de ComunicacionP2P. |
| Perfil (Hito 2B) | CU-05 | El mismo esquema BO + DAO + MySQL y la misma conexion (ConexionBD) para la tabla estadisticas. |
