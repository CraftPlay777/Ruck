# RUCK

Juego 3D de mundo abierto para Android de gama baja (ARM32, 2 GB de RAM, OpenGL ES 2.0).

Paquete: com.craftplay777.ruck

## Versión 0.4.1 (beta)
Ciudad Rechaña de 1232 x 808 m generada por código.

- Centro (oeste): calles de asfalto, edificios bajos (1 a 5 pisos) de varias formas (caja, podio con torre, en L, casa-comercio con techo a dos aguas), separados entre sí, con lotes baldíos, pasajes, estacionamientos y playones de cemento, plaza con fuente, iglesia y parque con laguna
- Muros negros de 12 m en el borde del mapa
- Avenida doble en el medio, con cantero, árboles y faroles
- Barrio (este):
  - calles de tierra colorada con cunetas y puentes de madera o cemento
  - veredas de tierra con 1 m de cemento al medio y postes de luz
  - casas de ladrillo a la vista o con revoque, techos de chapa
  - alambrados y muros entre casas, lagunas en algunas cuadras
  - plaza, parque, canchas de tierra, estadio y kioscos
- Chunks de 100 m que se cargan y descargan según la distancia, culling y niebla
- Colisiones con edificios, casas, cercos, muros, árboles y mobiliario
- La altura del piso cambia: cuneta, vereda, puente y laguna
- Minimapa con colores por tipo de manzana

## Compilar
Al subir a GitHub, Actions genera el APK en la pestaña Actions > Build APK > Artifacts (Ruck-debug).
