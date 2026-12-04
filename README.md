# Parchis en red (Unidad II) - Equipo 4

Parchis de 2 a 4 jugadores, una computadora por jugador, con interfaz en Java Swing. Las computadoras se comunican
con el estilo **peer-to-peer** (sin servidor): cada una tiene su copia de la sala y de la partida y se mandan los
eventos entre ellas. El perfil y las estadisticas de cada jugador se guardan en MySQL, en su propia computadora.

Casos de uso: CU-01 Registrarse y unirse a la sala, CU-02 Iniciar partida, CU-03 Lanzar dado y mover ficha,
CU-04 Abandonar partida y CU-05 Terminar partida y registrar estadisticas.

## Componentes (modulos de Maven)

| Modulo | Que hace |
|---|---|
| `PresentacionSala` | Pantallas en Swing (registro, sala de espera, tablero y fin de partida). Es el ejecutable. |
| `FabricarSala` | Arma las piezas: crea la sala, la partida y la comunicacion segun las opciones de arranque. |
| `InterfacesSala`, `Sala`, `SalaMock` | Registro de jugadores y arranque de la partida (CU-01 y CU-02). |
| `InterfacesPartida`, `Partida` | Reglas del juego, turnos, abandono y fin de partida (CU-03, CU-04 y CU-05). |
| `Perfil` | Perfil y estadisticas del jugador en MySQL. |
| `InterfacesComunicacion`, `ComunicacionP2P` | Subsistema de comunicacion con sockets (estilo P2P). |
| `DTOs` | Datos que comparten los modulos. |

## 1. Requisitos

En cada computadora:

- **JDK 21** o mas nuevo.
- **Apache NetBeans** (trae Maven) o **Maven 3.9**.
- **MySQL 8**.
- Red entre las computadoras: la misma red local o **Tailscale** si estan en casas distintas.
- Permitir Java en el firewall de Windows (la primera vez que se corre, Windows pregunta: elegir "Permitir").

## 2. Configurar MySQL

Cada computadora usa su propia base de datos.

1. Crear la base de datos:

   ```sql
   CREATE DATABASE parchis;
   ```

2. Crear las tablas con el script [`material/parchis_perfil.sql`](material/parchis_perfil.sql) (en MySQL Workbench:
   abrirlo y ejecutarlo con la base `parchis` seleccionada, o desde la terminal):

   ```powershell
   Get-Content material\parchis_perfil.sql | mysql -u root -p parchis
   ```

   Crea las tablas `perfil` y `estadisticas`. La de `estadisticas` tambien la crea el juego si no existe.

3. Copiar [`Config/config.properties.example`](Config/config.properties.example) como `Config/config.properties` y poner
   el usuario y la contrasena de MySQL:

   ```properties
   db.url=jdbc:mysql://localhost:3306/parchis?useSSL=false&serverTimezone=America/Phoenix&allowPublicKeyRetrieval=true
   db.user=root
   db.password=TU_CONTRASENA
   ```

   `config.properties` no se sube a GitHub (esta en `.gitignore`) y tampoco se mete en el `.jar`.

## 3. Compilar

En NetBeans: abrir la carpeta del repositorio (el proyecto padre `ParchisEnRed`), clic derecho > **Clean and Build**.

Desde la terminal:

```powershell
mvn clean package
```

Se genera un `.jar` por modulo en su carpeta `target/`. El que se ejecuta es
`PresentacionSala/target/PresentacionSala-1.0-SNAPSHOT-ejecutable.jar`, que ya trae todos los demas modulos y el
conector de MySQL.

## 4. Arrancar una partida en red

Cada computadora corre una copia del juego con un jugador. Las opciones de red son:

| Opcion | Para que |
|---|---|
| `-Dparchis.puerto=5000` | Puerto donde escucha esta computadora. Sin esta opcion el juego corre sin red. |
| `-Dparchis.peers=IP:5000` | Computadora (o computadoras, separadas por coma) a la que se conecta al arrancar. |

1. Anotar la IP de la **PC 1** (con Tailscale empieza con `100.`; en red local, la que da `ipconfig`).
2. Arrancar primero la **PC 1**:
   - NetBeans: en `PresentacionSala` > Properties > Run > **VM Options**: `-Dparchis.puerto=5000`, y Run.
   - Con el `.jar` (desde la carpeta donde esta `config.properties`, por ejemplo copiarlo junto al `.jar`):

     ```powershell
     java -Dparchis.puerto=5000 -jar PresentacionSala-1.0-SNAPSHOT-ejecutable.jar
     ```

3. Arrancar las demas (**PC 2, 3 y 4**) apuntando a la PC 1:
   - NetBeans, VM Options: `-Dparchis.puerto=5000 -Dparchis.peers=IP_DE_LA_PC_1:5000`
   - Con el `.jar`:

     ```powershell
     java -Dparchis.puerto=5000 -Dparchis.peers=IP_DE_LA_PC_1:5000 -jar PresentacionSala-1.0-SNAPSHOT-ejecutable.jar
     ```

   Basta con conectarse a una computadora que ya este en la sala: los eventos se reenvian a todas.

4. Jugar:
   1. **Registrarse (CU-01):** cada jugador escribe su nombre, elige un color libre y un avatar, y presiona
      "Registrar y entrar a la sala". Los jugadores de las otras computadoras aparecen solos en la sala de espera.
   2. **Iniciar (CU-02):** con al menos 2 jugadores, cada uno presiona "Listo". Cuando todos confirman, la partida
      inicia: se elige al azar quien empieza y los turnos siguen el sentido horario.
   3. **Jugar (CU-03):** el jugador en turno presiona "Lanzar dado" y hace clic en una de sus fichas marcadas.
      Una ficha sale de su casa con un 5; con un 6 se vuelve a tirar.
   4. **Abandonar (CU-04):** boton "Abandonar partida" o cerrar la ventana; se pide confirmacion.
   5. **Terminar (CU-05):** gana quien mete sus 4 fichas a la meta (o el ultimo que queda). Se abre la pantalla de fin
      con el resultado y las estadisticas de todos, y cada computadora guarda las de su jugador en MySQL.

**Probar en una sola computadora:** abrir varias copias, cada una con su puerto, y conectarlas a la primera:

```powershell
java -Dparchis.puerto=5000 -jar PresentacionSala-1.0-SNAPSHOT-ejecutable.jar
```

```powershell
java -Dparchis.puerto=5001 -Dparchis.peers=localhost:5000 -jar PresentacionSala-1.0-SNAPSHOT-ejecutable.jar
```

**Sin MySQL** (solo para ver las pantallas, sin red): `-Dparchis.sala=mock`.

### Problemas comunes

| Mensaje | Que hacer |
|---|---|
| "No se pudo abrir el puerto 5000" | Otra copia del juego ya usa ese puerto: usar otro (`-Dparchis.puerto=5001`). |
| "No se encontro config.properties" / "Faltan db.url, db.user o db.password" | Revisar el paso 2.3. Con el `.jar`, `config.properties` debe estar en la carpeta desde donde se ejecuta. |
| Los jugadores de la otra computadora no aparecen | Revisar la IP y el puerto de `-Dparchis.peers`, que la PC 1 arranco primero, que Tailscale este encendido y que el firewall permita Java. |

## 5. Pruebas automaticas

```powershell
mvn test
```

Las pruebas que usan MySQL leen `Config/config.properties`; si no hay base de datos se saltan en lugar de fallar.

## Documentacion

| Documento | Archivo |
|---|---|
| Justificacion del estilo P2P | [docs/Justificacion_P2P.md](docs/Justificacion_P2P.md) |
| Modelo 4+1 (StarUML) | [docs/Parchis_Equipo4_4+1.mdj](docs/Parchis_Equipo4_4+1.mdj) |
| Matriz de reutilizacion | [docs/Matriz_de_reutilizacion.md](docs/Matriz_de_reutilizacion.md) |
| Casos de prueba CU-01 | [docs/Casos_de_prueba_CU-01.docx](docs/Casos_de_prueba_CU-01.docx), [en red](docs/Casos_de_prueba_en_red_CU-01.docx) |
| Casos de prueba CU-02 | [docs/Casos_de_prueba_CU-02.docx](docs/Casos_de_prueba_CU-02.docx) |
| Casos de prueba CU-03 | [docs/Casos_de_prueba_CU-03.md](docs/Casos_de_prueba_CU-03.md) |
| Casos de prueba CU-04 | [docs/Casos_de_prueba_CU-04.md](docs/Casos_de_prueba_CU-04.md) |
| Casos de prueba CU-05 | [docs/Casos_de_prueba_CU-05.md](docs/Casos_de_prueba_CU-05.md) |
