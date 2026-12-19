/*
  ROBOTICLAR_EDU - Puente para configurar HC-05 desde Arduino IDE
  Cableado temporal:
    HC-05 TXD -> Nano D10
    HC-05 RXD <- Nano D11 (usar divisor de tensión)
    GND común
  AT mode:
    - Mantener pulsado el botón del HC-05 o poner KEY/EN en HIGH
      ANTES de alimentar el módulo.
    - Abrir Monitor Serie a 38400 baudios, "Ambos NL y CR".
    - Enviar AT y comprobar respuesta OK.
  Este sketch NO es el firmware de manejo del robot. Después de configurar
  el módulo, cargar Roboticlar_EDU_Arduino_Nano.ino.
*/
#include <SoftwareSerial.h>
SoftwareSerial HC05(10, 11); // RX, TX

void setup() {
  Serial.begin(38400);
  HC05.begin(38400); // velocidad habitual del modo AT completo
  Serial.println(F("Roboticlar_EDU - Configurador HC-05"));
  Serial.println(F("Monitor Serie: 38400 baudios, Ambos NL y CR."));
  Serial.println(F("Enviar AT; debe responder OK."));
  Serial.println(F("Luego enviar, uno por uno:"));
  Serial.println(F("AT+NAME=Roboticlar_EDU"));
  Serial.println(F("AT+PSWD=roboticlar1105"));
  Serial.println(F("AT+ROLE=0"));
  Serial.println(F("AT+UART=9600,0,0"));
  Serial.println(F("AT+PSWD? para verificar PIN (si el firmware lo admite)."));
}
void loop() {
  while (HC05.available()) Serial.write(HC05.read());
  while (Serial.available()) HC05.write(Serial.read());
}
