# FirmaDigital-TCP: Android Signature Server para Linux

Este proyecto convierte un dispositivo Android en una tableta digitalizadora inalámbrica de grado notarial. Utiliza una arquitectura Cliente-Servidor cruda sobre Sockets TCP para comunicarse con un entorno Linux local.



## Arquitectura del Proyecto

1.  **El Servidor (Android):** Una aplicación Android que corre un hilo en segundo plano escuchando el puerto `8080`.
2.  **El Cliente (Linux):** Un script Bash orquestador que utiliza `nc` (Netcat) y `pdflatex`.

## Flujo de Trabajo

1.  El script en Linux abre el puerto `9000` en modo escucha (`nc -l -p 9000`).
2.  Linux dispara un mensaje con el motivo de la firma al puerto `8080` del celular.
3.  La App Android despierta, atrapa la IP emisora y muestra el lienzo de firma (`SignaturePad`).
4.  El usuario firma. Al presionar "Guardar", Android recorta el espacio en blanco, hace el fondo transparente y envía el PNG de vuelta a la IP de Linux por el puerto `9000`.
5.  Linux recibe el PNG, lo inyecta dinámicamente en una plantilla `.tex` y genera un documento PDF profesional.
6.  El script limpia los rastros temporales (borra el PNG) y guarda un registro en `base_de_datos_firmas.csv`.

## Requisitos
* **Android:** Dispositivo conectado a la misma red WiFi que el PC.
* **Linux:** `netcat-openbsd`, `texlive` (para pdflatex), `fuser`.

## Estructura del Repositorio
* `/app`: Código fuente nativo de la aplicación Android en Kotlin.
* `/scripts_linux`: Contiene el orquestador `generar_acta.sh` para usar desde la terminal del PC.
