FROM python:3.12-slim
WORKDIR /srv
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
COPY app ./app
# dataset do modelo de classificacao (AF / RF02); o modelo e treinado na primeira subida
COPY data ./data
# documentos institucionais da base do RAG (AF / RF03)
COPY documentos ./documentos
EXPOSE 8000
CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8000"]
