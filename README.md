# soup client (Fase 1: proyecto base)

Mod de cliente para Minecraft Java 1.21.11 con Fabric. Sin hacks.

## Requisitos
- JDK 21 (por ejemplo Temurin 21; en Apple Silicon, la versión aarch64).
- Conexión a internet la primera vez: Gradle descarga Minecraft y Fabric.

## Compilar
Desde esta carpeta:

    ./gradlew build          # macOS y Linux
    gradlew.bat build        # Windows

El mod queda en `build/libs/soup-client-0.1.0+mc1.21.11.jar`.
Si macOS o Linux responden "permission denied": `chmod +x gradlew`.

## Probar
Rápido, en el entorno de desarrollo (ya incluye Fabric API):

    ./gradlew runClient

En tu juego: instala Fabric Loader 0.18.1 o superior para 1.21.11 y copia a
`mods/` el jar compilado y Fabric API 0.141.7+1.21.11.

## Qué comprobar
1. El juego llega al menú principal sin errores.
2. Dentro de un mundo aparece "soup client" en naranja, arriba a la izquierda.
3. F1 lo oculta y vuelve a mostrarlo.
4. En el menú de pausa (Esc), abajo a la izquierda, el botón "soup client" abre
   una pantalla provisional; "Hecho" o Esc vuelven a la pausa.
5. El registro (`logs/latest.log`) contiene "soup client cargado".
6. Opcional, con Mod Menu: salen el nombre, el logo y la descripción.

Si algo falla, copia el error de la terminal o el `latest.log`.
