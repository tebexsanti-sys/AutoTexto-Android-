# AutoTexto Android

Aplicación Android nativa que adapta funciones de AutoTexto.

## Funciones incluidas
- Plantilla de mensaje con `{nombre}` y `{hoy}`.
- Contactos por línea con limpieza y eliminación de duplicados.
- Prefijo internacional configurable.
- Pausa configurable entre contactos.
- Progreso, siguiente contacto y reinicio.
- Apertura de WhatsApp con el mensaje precompletado.
- Burbuja flotante movible.
- Guardado local de la configuración.

## Uso
1. Escribí el mensaje y agregá contactos como `Laura, 1155550000`.
2. Configurá el prefijo internacional si hace falta.
3. Tocá **Preparar mensaje**.
4. Revisá y enviá manualmente desde WhatsApp.
5. Volvé a AutoTexto para avanzar al siguiente contacto.

La aplicación no pulsa el botón Enviar ni automatiza envíos masivos. El usuario revisa y confirma cada mensaje.

## Compilación
El workflow de GitHub Actions compila el APK de depuración al hacer push o al ejecutarse manualmente. El APK queda como artifact de la ejecución.

**Estado de verificación:** el código fue subido al repositorio, pero todavía no se ha confirmado una compilación exitosa ni probado en un dispositivo físico.
