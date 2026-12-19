/*
  ROBOTICLAR_EDU - Arduino Nano + HC-05 + driver L298N
  HC-05 TX -> D10 (SoftwareSerial RX)
  HC-05 RX <- D11 (SoftwareSerial TX) mediante divisor de tensión
  L298N IN1=D2, IN2=D3, IN3=D4, IN4=D5
  Buzzer=D6, LED derecha=D7, baliza LEDs=D8 y D9
  Dejar ENA y ENB habilitados (jumpers) para velocidad fija.
*/
#include <SoftwareSerial.h>
SoftwareSerial BT(10, 11); // RX, TX

const byte IN1=2, IN2=3, IN3=4, IN4=5;
const byte BUZZER=6, LED_DERECHA=7, BALIZA1=8, BALIZA2=9;
bool ledDerecha=false, baliza=false, fase=false;
unsigned long ultimoParpadeo=0;\nunsigned long ultimoComandoMovimiento=0;\nconst unsigned long TIMEOUT_MOVIMIENTO=800;

void detener() {
  digitalWrite(IN1,LOW); digitalWrite(IN2,LOW);
  digitalWrite(IN3,LOW); digitalWrite(IN4,LOW);
}
void avanzar() {
  digitalWrite(IN1,HIGH); digitalWrite(IN2,LOW);
  digitalWrite(IN3,HIGH); digitalWrite(IN4,LOW);
}
void retroceder() {
  digitalWrite(IN1,LOW); digitalWrite(IN2,HIGH);
  digitalWrite(IN3,LOW); digitalWrite(IN4,HIGH);
}
void izquierda() {
  digitalWrite(IN1,LOW); digitalWrite(IN2,HIGH);
  digitalWrite(IN3,HIGH); digitalWrite(IN4,LOW);
}
void derecha() {
  digitalWrite(IN1,HIGH); digitalWrite(IN2,LOW);
  digitalWrite(IN3,LOW); digitalWrite(IN4,HIGH);
}
void setup() {
  pinMode(IN1,OUTPUT); pinMode(IN2,OUTPUT); pinMode(IN3,OUTPUT); pinMode(IN4,OUTPUT);
  pinMode(BUZZER,OUTPUT); pinMode(LED_DERECHA,OUTPUT);
  pinMode(BALIZA1,OUTPUT); pinMode(BALIZA2,OUTPUT);
  detener();
  digitalWrite(BUZZER,LOW); digitalWrite(LED_DERECHA,LOW);
  digitalWrite(BALIZA1,LOW); digitalWrite(BALIZA2,LOW);
  BT.begin(9600); // velocidad habitual del HC-05
}
void loop() {
  if (BT.available()) {
    char cmd=BT.read();
    switch(cmd) {
      case 'U': avanzar(); break;
      case 'D': retroceder(); break;
      case 'L': izquierda(); break;
      case 'R': derecha(); break;
      case 'S': detener(); break;
      case 'A': tone(BUZZER, 2000, 350); break;
      case 'C':
        ledDerecha=!ledDerecha;
        digitalWrite(LED_DERECHA, ledDerecha ? HIGH : LOW);
        break;
      case 'H':
        baliza=!baliza;
        if(!baliza) { digitalWrite(BALIZA1,LOW); digitalWrite(BALIZA2,LOW); }
        break;
    }
  }
  // Parada de seguridad si dejan de llegar comandos de movimiento.\n  if(ultimoComandoMovimiento!=0 && millis()-ultimoComandoMovimiento>TIMEOUT_MOVIMIENTO) {\n    detener(); ultimoComandoMovimiento=0;\n  }\n  if(baliza && millis()-ultimoParpadeo>=350) {
    ultimoParpadeo=millis(); fase=!fase;
    digitalWrite(BALIZA1, fase ? HIGH : LOW);
    digitalWrite(BALIZA2, fase ? LOW : HIGH);
  }
}
