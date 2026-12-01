"""ml-worker (AF / RF05 / RNF02) - consumidor da fila de treinamento.

Fluxo: Core publica {"jobId","seed"} em ml.treinamento.solicitado -> este worker treina o modelo
-> salva no volume compartilhado (o ia-service recarrega sozinho) -> publica o resultado em
ml.treinamento.concluido -> so entao confirma (ACK manual).

Roda em CONTAINER PROPRIO, com CPU e memoria limitadas: o pico do treino nao afeta o Core
nem a inferencia do ia-service (estudo de caso 2, RNF03/RNF04).
"""
from __future__ import annotations

import json
import os
import time
from pathlib import Path

from app.ml import treinar

FILA_SOLICITACOES = "ml.treinamento.solicitado"
FILA_RESULTADOS = "ml.treinamento.concluido"

RAIZ = Path(__file__).resolve().parent.parent
CSV_PATH = Path(os.getenv("DATASET_PATH", RAIZ / "data" / "competencias.csv"))
MODEL_PATH = Path(os.getenv("MODEL_PATH", RAIZ / "modelos" / "classificador.joblib"))


def processar(corpo: bytes, csv_path: Path = CSV_PATH, model_path: Path = MODEL_PATH) -> dict:
    """Treina a partir de uma mensagem da fila. Nunca lanca excecao: falha vira status FALHOU."""
    try:
        pedido = json.loads(corpo)
        job_id = pedido["jobId"]
    except (ValueError, KeyError, TypeError) as erro:
        return {"jobId": None, "status": "FALHOU", "mensagem": f"mensagem invalida: {erro}"}
    try:
        resultado = treinar(csv_path, model_path, seed=int(pedido.get("seed", 42)))
        return {"jobId": job_id, "status": "CONCLUIDO", "versaoModelo": resultado["versao"],
                "acuracia": resultado["acuracia"], "f1Macro": resultado["f1_macro"], "mensagem": None}
    except Exception as erro:  # noqa: BLE001 - qualquer erro de treino vira FALHOU, sem derrubar o worker
        return {"jobId": job_id, "status": "FALHOU", "mensagem": str(erro)}


def conectar(tentativas: int = 30):  # pragma: no cover - depende do RabbitMQ real
    import pika
    parametros = pika.ConnectionParameters(
        host=os.getenv("RABBITMQ_HOST", "localhost"),
        credentials=pika.PlainCredentials(os.getenv("RABBITMQ_USER", "guest"), os.getenv("RABBITMQ_PASS", "guest")),
        heartbeat=600)
    for i in range(tentativas):
        try:
            return pika.BlockingConnection(parametros)
        except pika.exceptions.AMQPConnectionError:
            print(f"RabbitMQ ainda indisponivel (tentativa {i + 1})", flush=True)
            time.sleep(2)
    raise RuntimeError("nao foi possivel conectar ao RabbitMQ")


def main():  # pragma: no cover - laco de consumo, testado manualmente no Docker
    import pika
    canal = conectar().channel()
    canal.queue_declare(queue=FILA_SOLICITACOES, durable=True)
    canal.queue_declare(queue=FILA_RESULTADOS, durable=True)
    canal.basic_qos(prefetch_count=1)  # um treino por vez neste worker

    def ao_receber(ch, metodo, _props, corpo):
        resultado = processar(corpo)
        print(f"treino {resultado['jobId']}: {resultado['status']}", flush=True)
        ch.basic_publish(exchange="", routing_key=FILA_RESULTADOS, body=json.dumps(resultado),
                         properties=pika.BasicProperties(delivery_mode=2, content_type="application/json"))
        ch.basic_ack(delivery_tag=metodo.delivery_tag)  # ACK so depois de salvar o modelo e publicar o resultado

    canal.basic_consume(queue=FILA_SOLICITACOES, on_message_callback=ao_receber)
    print("ml-worker pronto, aguardando treinos", flush=True)
    canal.start_consuming()


if __name__ == "__main__":  # pragma: no cover
    main()
