# soup client

Mod de cliente para Minecraft Java 1.21.11 (Fabric). Sin hacks.

## Usar
- Instala Fabric Loader 0.18.1 o superior, Fabric API para 1.21.11 y el jar de soup client.
- Menú principal propio (paisaje desenfocado, botones redondeados).
- Menú: pausa (Esc) y botón "soup client", abajo a la izquierda.
- "Editar HUD": arrastra para mover, rueda para cambiar el tamaño.
- Zoom: mantén C (se cambia en Opciones > Controles).
- Funciones PvP (apagadas al instalar, se activan en el menú): contador de objetos, recargas de perla y escudo,
  aviso de armadura por debajo del 10 %, saturación, combo y distancia, fuego bajo, escudo bajo.
- Sensibilidad reducida con zoom: opciones del módulo Zoom ("Menos sens.").
- Ajustes guardados en `config/soupclient.json`.

## Compilar
JDK 21 y `./gradlew build` (Windows: `gradlew.bat build`). El jar queda en `build/libs/`.
`./gradlew runClientGameTest` abre el juego y guarda capturas de cada pantalla.

GitHub Actions compila en cada subida (artefacto "soup-client") y deja las capturas
en la rama `capturas`.

La fuente Poppins se incluye bajo la licencia OFL (`assets/soupclient/font/ofl.txt`).
