# Liquid Glass One UI (versión segura)

Cambios frente a la versión anterior:
- Sin el hook global de animaciones, que era lo que tumbaba SystemUI.
- Ámbito: solo Ajustes y SystemUI (sin One UI Home).
- Notificación en gota apagada por defecto (experimental).
- Todos los hooks están dentro de try/catch.
- Corte automático: si un proceso arranca 4 veces en 60 s, el módulo no engancha nada.
- Apagado de emergencia: crea el archivo /data/local/tmp/lg_disable (con root o adb) y reinicia.
- Se desactiva solo si las animaciones del sistema están en cero.

Prueba en orden: primero solo Ajustes; si va bien, añade SystemUI.
Instalación: activa el módulo en LSPosed/Vector, marca el ámbito y reinicia esa app.
