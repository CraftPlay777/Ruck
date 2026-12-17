# RUCK

Juego 3D de mundo abierto para Android de gama baja (ARM32, 2 GB de RAM, OpenGL ES 2.0).

Paquete: com.craftplay777.ruck

## Versión 0.3.0 (beta)
- Ciudad Rechaña de 1232 x 808 m generada por código:
  - Centro (oeste): edificios de 2 a 8 pisos con locales y toldos
  - Avenida doble en el medio, con cantero, árboles y faroles
  - Barrio (este): casas bajas con cerco, portón, techo y jardín
- Chunks de 100 m que se cargan y descargan según la distancia
- Culling por distancia y por campo de visión, niebla para ocultar el límite
- Colisiones con edificios, casas, cercos, árboles y faroles
- La cámara se acerca si queda dentro de un edificio
- Minimapa y nombre de la zona
- Personaje con 4 articulaciones que siempre corre (6 a 10 m/s)

## Compilar
Al subir a GitHub, Actions genera el APK en la pestaña Actions > Build APK > Artifacts (Ruck-debug).
