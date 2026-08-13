# 🛡️ IMU SafeGuard — Sistema IoT Embarcado Anti-Furto

> **Curso de Android e Internet das Coisas (IoT)** — Projeto Final  
> **Autor:** Mickael Mendes Mesquita  
> **Tecnologias:** Android AOSP + Kotlin + Jetpack Compose + MVVM + AIDL + MQTT v3.1.1 + Python Central Monitor

---

## 📋 Visão Geral

O **IMU SafeGuard** é uma solução de segurança desenvolvida para rodar em hardware embarcado (Raspberry Pi) sobre a plataforma Android AOSP. O sistema realiza a leitura contínua de uma IMU de 9 eixos via interface IPC Binder AIDL (`imu_donut`), aplica um **Filtro de Kalman** em tempo real para fusão sensorial espacial e monitora tentativas de intrusão, inclinação ou arrasto linear através de uma máquina de estados finitos (`AlarmStateMachine`).

Ao detectar movimentação, o dispositivo dispara alertas visuais locais na interface do aplicativo e envia notificações instantâneas em formato JSON via protocolo **MQTT** para uma Central Remota de Comando desenvolvida em Python.

---

## 🗂️ Estrutura do Repositório

```text
IMU-Android-Raspberry/
├── app/                                  # Aplicativo Android em Kotlin (Jetpack Compose)
│   ├── src/main/aidl/com/android/imu_donut/
│   │   └── IIMU.aidl                     # Interface AIDL para comunicação IPC com serviço AOSP
│   └── src/main/java/com/android/imu_donut/
│       ├── data/                         # IMUClient (AIDL), MqttManager, SensorData
│       ├── domain/                       # AlarmStateMachine, KalmanFilter, ViolationMetrics
│       ├── viewmodel/                    # SensorsViewModel (Gestão de Estado Reativa)
│       └── ui/                           # Interface Compose (Screens, Components, Theme)
├── plataforma/
│   └── monitor_dashboard.py              # Central Remota de Monitoramento MQTT em Python
├── midia/                                # Capturas de tela, fotos da placa e links de vídeos
├── README.md                             # Documentação técnica do repositório
└── Relatorio_Final_IMU_SafeGuard.docx    # Relatório Final de Projeto da Disciplina
```

---

## 🛠️ Requisitos e Dependências

### Hardware & SO
* Placa Embarcada **Raspberry Pi** rodando sistema **Android AOSP** com o serviço nativo `imu_donut` registrado no `ServiceManager`.
* Sensor IMU de 9 eixos (Acelerômetro, Giroscópio, Magnetômetro).

### Ambiente de Desenvolvimento
* Android Studio / Gradle CLI.
* **JDK 17+** & **Android SDK 36** (Min SDK 24).
* **Kotlin 2.0+**

### Central Remota Python
* **Python 3.10+**
* Biblioteca MQTT: `pip install paho-mqtt`

---

## 🚀 Como Executar o Aplicativo Android

1. **Abrir o Projeto**:
   Abra a pasta do projeto no Android Studio.
2. **Sincronizar Gradle**:
   Aguarde a sincronização das dependências do Gradle (`build.gradle.kts`).
3. **Conectar o Dispositivo Embarcado**:
   Conecte o Raspberry Pi rodando Android AOSP via cabo USB/Rede e verifique a conexão ADB:
   ```bash
   adb devices
   ```
4. **Executar o Aplicativo**:
   Clique no botão **Run 'app'** (▶️) ou execute pelo terminal:
   ```bash
   ./gradlew assembleDebug
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
5. **Operação**:
   * O app iniciará na tela `HomeScreen`, exibindo a conexão ativa com a AIDL AOSP e com o broker MQTT (`test.mosquitto.org` / `broker.hivemq.com`).
   * Clique em **`🔒 ARMAR`** para memorizar o vetor neutro do dispositivo.
   * Qualquer alteração de inclinação acima de $8^\circ$ ou movimento de arrasto $> 0.15g$ disparará a intrusão em tempo real.

---

## 🖥️ Como Executar a Central Remota (Python)

1. **Instalar Dependências**:
   ```bash
   pip install paho-mqtt
   ```
2. **Iniciar o Monitor**:
   Na pasta raiz do projeto, execute:
   ```bash
   python plataforma/monitor_dashboard.py
   ```
3. **Interação em Tempo Real**:
   * **Armar Remotamente**: Digite `arm` e aperte Enter.
   * **Desarmar Remotamente**: Digite `disarm` e aperte Enter.
   * **Alternar Telemetria**: Digite `t` para ligar/desligar o streaming de ângulos no terminal.
   * **Alertas**: Quando o Raspberry Pi for movido, o relatório da violação aparecerá destacado instantaneamente no terminal!

---

## 📊 Arquitetura de Comunicação MQTT

Os tópicos utilizados para comunicação bidirecional são:

| Tópico MQTT | Sentido | Descrição |
| :--- | :--- | :--- |
| `safeguard/imu_safeguard_rpi01/status` | Dispositivo $\rightarrow$ Nuvem | Estado de retenção do dispositivo (`ONLINE`, `ARMADO`, `DESARMADO`). |
| `safeguard/imu_safeguard_rpi01/alert` | Dispositivo $\rightarrow$ Nuvem | Alerta imediato em JSON contendo a causa da violação e deltas de eixos. |
| `safeguard/imu_safeguard_rpi01/telemetry` | Dispositivo $\rightarrow$ Nuvem | Streaming periódico de ângulos de Pitch, Roll e Yaw. |
| `safeguard/imu_safeguard_rpi01/command` | Nuvem $\rightarrow$ Dispositivo | Envio de comandos remotos (`ARM` ou `DISARM`). |

---

## 📄 Licença e Entrega

Este projeto foi desenvolvido como **Relatório Final da Disciplina de Projeto Final em Android IoT Embarcado**. Todos os direitos reservados.
