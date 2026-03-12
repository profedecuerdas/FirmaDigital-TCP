#!/bin/bash

# --- CONFIGURACIÓN ---
IP_CELULAR="172.30.203.106" # <-- RECUERDA VERIFICAR ESTA IP CON LA DE TU CELULAR
FECHA=$(date +"%d-%m-%Y %H:%M")
ID_REGISTRO=$(date +"%s")
MOTIVO="Acta de reunion y compromiso estudiantil"

echo "=========================================================="
echo " INICIANDO FLUJO DE FIRMA DIGITAL"
echo "=========================================================="

# 0. Limpieza del puerto 9000 (mata cualquier proceso zombie previo)
fuser -k 9000/tcp 2>/dev/null || true
pkill -f "nc -l -p 9000" 2>/dev/null || true

# 1. Poner a Netcat a escuchar (se cierra al detectar inactividad)
nc -w 5 -l -p 9000 > firma_${ID_REGISTRO}.png &
PID_NC=$!

# Esperamos a que el puerto abra correctamente
sleep 1

# 2. Disparar el mensaje al celular
echo "Esperando firma en el celular..."
echo "Registro #$ID_REGISTRO | $MOTIVO" | nc -w 2 $IP_CELULAR 8080

# 3. Esperar a que la imagen llegue
wait $PID_NC

# 4. FORZAR ESCRITURA EN DISCO (Evita el Read Error de libpng)
sync
sleep 1

# 5. VALIDACIÓN: Comprobar que la imagen llegó y no pesa 0 bytes
if [ ! -s "firma_${ID_REGISTRO}.png" ]; then
    echo "[ERROR CRÍTICO] La firma llegó vacía (0 bytes) o no se recibió. Revisa tu celular."
    exit 1
fi

echo "¡Firma recibida exitosamente! Tamaño válido."

# 6. Generar el código fuente de LaTeX (.tex)
echo "Generando documento LaTeX..."
cat << TEX_EOF > documento_${ID_REGISTRO}.tex
\documentclass[12pt,letterpaper]{article}
\usepackage[utf8]{inputenc}
\usepackage{graphicx}
\usepackage[margin=2cm]{geometry}

\begin{document}

\begin{center}
    \Large\textbf{Institución Educativa Remigio Antonio Cañarte}\\\\
    \large Registro de Acompañamiento
\end{center}

\vspace{1cm}

\noindent\textbf{Registro No:} $ID_REGISTRO \\\\
\textbf{Fecha:} $FECHA \\\\
\textbf{Motivo:} $MOTIVO \\\\

\vspace{1cm}
\noindent Hago constar que he sido informado de las observaciones y compromisos establecidos en este documento.

\vspace{3cm}

% Aquí inyectamos la imagen PNG
\noindent\includegraphics[width=6cm]{firma_${ID_REGISTRO}.png}
\vspace{0.5cm}

\noindent\rule{6cm}{0.4pt} \\\\
\textbf{Firma del Estudiante / Acudiente}

\end{document}
TEX_EOF

# 7. Compilar el PDF (Modo normal para ver errores si los hay)
echo "Compilando PDF con pdflatex..."
pdflatex -interaction=nonstopmode documento_${ID_REGISTRO}.tex > /dev/null

# 8. Comprobación final y limpieza
if [ -f "documento_${ID_REGISTRO}.pdf" ]; then
    echo "=========================================================="
    echo " ¡ÉXITO TOTAL! Documento generado: documento_${ID_REGISTRO}.pdf"
    echo "=========================================================="
    
    # a) Limpieza de archivos temporales de LaTeX
    rm -f documento_${ID_REGISTRO}.aux documento_${ID_REGISTRO}.log documento_${ID_REGISTRO}.tex
    
    # b) ELIMINAR EL PNG RESIDUAL DE LA FIRMA
    rm -f firma_${ID_REGISTRO}.png
    
    # c) NUEVO: Guardar el registro en nuestra base de datos CSV
    echo "$ID_REGISTRO,\"$FECHA\",\"$MOTIVO\",documento_${ID_REGISTRO}.pdf" >> base_de_datos_firmas.csv

else
    echo "=========================================================="
    echo " [ERROR] Falló la generación del PDF. Revisa el archivo documento_${ID_REGISTRO}.log"
    echo "=========================================================="
fi
