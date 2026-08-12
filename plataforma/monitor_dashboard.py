#!/usr/bin/env python3
"""
IMU SafeGuard - Python Remote Central Monitor & Dashboard Client
===============================================================
Este script simula uma central remota de monitoramento que se conecta ao broker MQTT,
escuta os alertas de violação, status do alarme e telemetria do dispositivo IMU SafeGuard,
e também permite enviar comandos remotos ("ARM" ou "DISARM").

Pré-requisito: pip install paho-mqtt
"""

import json
import sys
import time
import paho.mqtt.client as mqtt

BROKER_HOST = "broker.hivemq.com"
BROKER_PORT = 1883
DEVICE_ID = "imu_safeguard_rpi01"

TOPIC_STATUS = f"safeguard/{DEVICE_ID}/status"
TOPIC_ALERT = f"safeguard/{DEVICE_ID}/alert"
TOPIC_TELEMETRY = f"safeguard/{DEVICE_ID}/telemetry"
TOPIC_COMMAND = f"safeguard/{DEVICE_ID}/command"

def on_connect(client, userdata, flags, rc):
    if rc == 0:
        print(f"✅ Conectado ao Broker MQTT: {BROKER_HOST}:{BROKER_PORT}")
        client.subscribe([(TOPIC_STATUS, 1), (TOPIC_ALERT, 1), (TOPIC_TELEMETRY, 0)])
        print(f"📡 Inscrito nos tópicos do dispositivo [{DEVICE_ID}]")
        print("--------------------------------------------------")
        print("Digite 'arm' para armar o alarme remotamente.")
        print("Digite 'disarm' para desarmar o alarme remotamente.")
        print("Digite 'q' para sair.")
        print("--------------------------------------------------\n")
    else:
        print(f"❌ Falha ao conectar ao Broker MQTT (Código: {rc})")

def on_message(client, userdata, msg):
    try:
        payload = json.loads(msg.payload.decode('utf-8'))
        topic = msg.topic

        if topic == TOPIC_ALERT:
            print("\n🚨 [ALERTA DE INTRUSÃO DETECTADO!]")
            print(f"   - Dispositivo: {payload.get('device_id')}")
            print(f"   - Causa da Violação: {payload.get('cause')}")
            metrics = payload.get('metrics', {})
            print(f"   - ΔPitch: {metrics.get('delta_pitch')}° | ΔRoll: {metrics.get('delta_roll')}° | ΔYaw: {metrics.get('delta_yaw')}°")
            print(f"   - ΔAceleração: {metrics.get('delta_accel_g')} g\n")

        elif topic == TOPIC_STATUS:
            print(f"ℹ️  [STATUS]: Dispositivo {payload.get('device_id')} -> {payload.get('status')}")

        elif topic == TOPIC_TELEMETRY:
            pitch = payload.get('pitch', 0.0)
            roll = payload.get('roll', 0.0)
            yaw = payload.get('yaw', 0.0)
            print(f"📊 Telemetria: Pitch={pitch:.1f}° | Roll={roll:.1f}° | Yaw={yaw:.1f}°", end="\r")

    except Exception as e:
        print(f"📩 Mensagem recebida em {msg.topic}: {msg.payload.decode('utf-8')}")

def main():
    client = mqtt.Client(client_id="IMU_Central_Dashboard")
    client.on_connect = on_connect
    client.on_message = on_message

    try:
        client.connect(BROKER_HOST, BROKER_PORT, 60)
    except Exception as e:
        print(f"Erro ao conectar: {e}")
        return

    client.loop_start()

    while True:
        try:
            cmd = input().strip().lower()
            if cmd in ["arm", "armado"]:
                client.publish(TOPIC_COMMAND, "ARM", qos=1)
                print(f"📤 Comando enviado: ARM -> {TOPIC_COMMAND}")
            elif cmd in ["disarm", "desarmado"]:
                client.publish(TOPIC_COMMAND, "DISARM", qos=1)
                print(f"📤 Comando enviado: DISARM -> {TOPIC_COMMAND}")
            elif cmd in ["q", "quit", "exit"]:
                break
        except KeyboardInterrupt:
            break

    client.loop_stop()
    client.disconnect()
    print("\nDesconectado da Central de Monitoramento.")

if __name__ == "__main__":
    main()
