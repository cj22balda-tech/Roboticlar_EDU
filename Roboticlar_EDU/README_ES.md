# Roboticlar_EDU — versión inicial 1.0

## Contenido
- `app/`: proyecto Android nativo (Java).
- `firmware/Roboticlar_EDU_Arduino_Nano.ino`: programa para Arduino Nano + HC-05 + L298N.
- Módulo Electrónica: permite seleccionar y abrir PDFs con el lector PDF instalado.
- Módulo Robótica: control de movimiento por pulsación, conexión a dispositivos Bluetooth ya emparejados y botones A/B/C/D.

## Requisitos para compilar el APK
1. Android Studio actualizado y JDK 17.
2. Abrir la carpeta `Roboticlar_EDU` en Android Studio.
3. Permitir que Gradle descargue Android Gradle Plugin 8.6.1 y compileSdk 35.
4. Menú Build > Build Bundle(s) / APK(s) > Build APK(s).
5. El APK de prueba quedará en `app/build/outputs/apk/debug/app-debug.apk`.

Este entorno no tiene Android SDK/Gradle instalados; por eso este paquete contiene el proyecto fuente y el firmware, no un APK compilado.

## Primer uso Bluetooth
1. Alimentar el HC-05 y emparejarlo desde Ajustes > Bluetooth del teléfono (PIN habitual: 1234 o 0000; depende de cómo esté configurado el módulo).
2. Abrir Roboticlar_EDU > Robótica > Buscar dispositivos emparejados / conectar.
3. Elegir HC-05. La app informa conexión o desconexión.

La app lista dispositivos emparejados; no realiza un escaneo Bluetooth de dispositivos nuevos. Esto evita pedir permiso de ubicación/escaneo. El emparejamiento inicial se realiza desde Android.

## Protocolo Bluetooth serie
La app envía un carácter por comando:
- `U`: avanzar; `D`: retroceder; `L`: izquierda; `R`: derecha; `S`: detener.
- `A`: buzzer durante 350 ms.
- `C`: alterna LED de derecha.
- `H`: activa/desactiva baliza alternando dos LEDs.
- `B`: reinicio de la interfaz Android; no se envía al Arduino.

## Cableado
- HC-05 TXD -> Nano D10.
- Nano D11 -> divisor de tensión -> HC-05 RXD (no conectar 5 V directo al RX del HC-05).
- GND HC-05, Nano y controlador de motores en común.
- L298N IN1 D2, IN2 D3, IN3 D4, IN4 D5.
- Buzzer D6, LED derecha D7, baliza D8 y D9 (usar resistencias apropiadas para LEDs).
- Para velocidad fija, ENA y ENB del L298N deben estar habilitados. Conectar motores a las salidas del L298N.
- Alimentar motores desde una fuente adecuada al motor; no alimentar motores desde el pin 5V del Nano.

## Confirmación del controlador\nEl proyecto queda configurado para un módulo L298N. Conectar IN1-IN4 según la tabla de pines; mantener ENA y ENB habilitados para velocidad fija.\n\n## Seguridad y pruebas
- Probar primero con las ruedas levantadas y una fuente limitada/protegida.
- Confirmar polaridad/dirección de cada motor; si un lado gira invertido, intercambiar sus cables o invertir su lógica.
- El botón B reinicia la interfaz y cierra la conexión Bluetooth. No reinicia físicamente el Arduino.
- Esta es una versión inicial educativa. La app detiene el movimiento al soltar la flecha y al salir del módulo; aun así, verificar el comportamiento real del controlador y del robot antes de usarlo en el piso.


## Configurar el nombre y la clave Bluetooth solicitados
Nombre del módulo: `Roboticlar_EDU`
Clave solicitada: `roboticlar1105`

La clave se configura en la memoria del HC-05 mediante comandos AT; no se establece desde el sketch normal del robot ni desde la app Android. Se incluye `firmware/HC05_Configurar_PIN.ino` como puente serie para hacerlo desde Arduino IDE.

### Procedimiento
1. Con el robot apagado, cargar temporalmente `HC05_Configurar_PIN.ino` en el Nano.
2. Mantener presionado el pulsador del HC-05 (o llevar KEY/EN a HIGH, según el modelo) y alimentar el módulo para entrar en modo AT. En muchos módulos el LED parpadea lentamente en este modo.
3. Abrir Monitor Serie a 38400 baudios y seleccionar "Ambos NL y CR".
4. Enviar `AT`. Debe responder `OK`.
5. Enviar individualmente:
   - `AT+NAME=Roboticlar_EDU`
   - `AT+PSWD=roboticlar1105`
   - `AT+ROLE=0`
   - `AT+UART=9600,0,0`
6. Verificar con `AT+PSWD?` y `AT+UART?` si el firmware admite esas consultas.
7. Apagar el módulo, soltar el pulsador/dejar KEY bajo y volver a alimentar.
8. Volver a cargar `Roboticlar_EDU_Arduino_Nano.ino` en el Nano.
9. En Android, entrar a Ajustes > Bluetooth, seleccionar `Roboticlar_EDU` y emparejar usando `roboticlar1105`. Después abrir la app y conectar desde Robótica.

**Compatibilidad de clave:** hay distintas versiones y clones de HC-05. Algunas aceptan claves alfanuméricas de hasta 16 caracteres; otras versiones sólo admiten PIN numérico corto. Si el módulo responde `ERROR` al comando `AT+PSWD=roboticlar1105`, esa versión no admite la clave alfanumérica solicitada. No se debe asumir que quedó configurada: consultar `AT+PSWD?` y confirmar el resultado. En ese caso, la alternativa compatible suele ser un PIN numérico de 4 o 6 dígitos, según el firmware.

**Importante:** el Monitor Serie del configurador y el modo AT usan 38400 baudios en la configuración habitual; el enlace normal de datos queda en 9600 baudios para coincidir con `BT.begin(9600)` del programa del robot. Algunos clones entran en modo AT parcial con otra velocidad o secuencia de encendido; consultar la versión del módulo si no responde `OK`.
