========================================================================
IMU SafeGuard - Sistema IoT Embarcado Anti-furto e Monitoramento de Ativos
========================================================================

Autor: Mickael Mendes Mesquita
Disciplina: Projeto Final - Curso Android IoT Embarcado

1. ESTRUTURA DO PROJETO
-----------------------
- /app : Código-fonte completo do aplicativo Android em Kotlin.
- /app/src/main/aidl/com/android/imu_donut/IIMU.aidl : Interface AIDL para comunicação IPC com o serviço nativo AOSP "imu_donut".
- /plataforma/monitor_dashboard.py : Script em Python de Central Remota de Monitoramento MQTT (escuta alertas e envia comandos).
- /midia : Fotos do protótipo, capturas de tela do aplicativo e vídeos demonstrativos.

2. REQUISITOS E DEPENDÊNCIAS
----------------------------
- Placa Embarcada (Raspberry Pi) rodando Android AOSP com o serviço "imu_donut" (IMU 9-DOF).
- Android Studio Ladybug / Jellyfish ou superior.
- Gradle 9.x / Android SDK 36.
- Dependência MQTT: Eclipse Paho MQTT (org.eclipse.paho:org.eclipse.paho.client.mqttv3:1.2.5).

3. COMO EXECUTAR O APLICATIVO ANDROID
--------------------------------------
1. Abra a pasta do projeto no Android Studio.
2. Sincronize as dependências Gradle.
3. Conecte o dispositivo Android Embarcado (ou emulador AOSP) via ADB.
4. Execute o app (Run 'app').
5. Na tela principal, o card "IMU SafeGuard" indicará a conexão com o broker MQTT (broker.hivemq.com) e com o serviço IMU.
6. Clique no botão "🔒 ARMAR ALARME" para armar a vigilância de inclinação e movimento.

4. COMO EXECUTAR A CENTRAL DE MONITORAMENTO REMOTA (PYTHON)
------------------------------------------------------------
1. Instale o paho-mqtt:
   pip install paho-mqtt
2. Execute o script:
   python plataforma/monitor_dashboard.py
3. Ao mover o dispositivo armado, o alerta de intrusão aparecerá instantaneamente no terminal com as métricas de violação.
4. É possível armar/desarmar remotamente digitando 'arm' ou 'disarm' no terminal.
