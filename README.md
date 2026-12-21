# RUCK

Juego 3D de mundo abierto para Android de gama baja (ARM32, 2 GB de RAM, OpenGL ES 2.0).

Paquete: com.craftplay777.ruck

## Versión 0.7.0 (beta)
- Calles del centro con textura de calle (líneas amarillas y rayas blancas) y algunas calles rotas
- Pisos variados: baldosas en veredas, ornamentos en plaza e iglesia, arena en canchas, barro en lagunas
- Fachadas de fotos de edificios (ladrillo, departamentos, fábrica) y un edificio histórico de 5 pisos
- Locales con fotos (mueblería, portón, ladrillo con puerta verde), puertas de tu hoja de puertas y más ventanas
- Garajes en casas y locales, cajones y pallets en lotes vacíos y kioscos
- Chapas, cemento, pasto y madera con más variantes; metal en faroles, torres y puentes
- tools/hacer_texturas.py ahora recibe 5 carpetas (ver el encabezado del archivo) y escribe AtlasData.java

## Versión 0.6.0 (beta)
- Árboles redondos: copa de hojas con textura (clara u oscura) y tronco con corteza (clara u oscura); 3 formas
- Ventanas con fotos (persianas, arco, vidrio) y ventanas dibujadas, recortadas y adaptadas a casas y edificios
- Puertas en las casas y locales con vidrieras, puerta y cartel (panadería, farmacia, kiosco, etc.)
- Más variedad: ladrillo, chapa, pasto y madera tienen varias texturas que cambian según la manzana
- tools/hacer_texturas.py arma todo a partir de las fotos (y dibuja locales, puertas y carteles)

## Versión 0.5.0 (beta)
- Texturas de fotos reales: asfalto, tierra, cemento, ladrillo, revoque, chapa, pasto y madera (assets/tex)
- Se proyectan solas según la cara (no hacen falta coordenadas UV) y se tiñen con la paleta de cada edificio
- Si el equipo no puede con las texturas, o los FPS bajan de 40 por unos segundos, el juego sigue con colores lisos
- Sin autos en el mapa
- tools/hacer_texturas.py arma las texturas a partir de las fotos originales

## Versión 0.4.1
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
