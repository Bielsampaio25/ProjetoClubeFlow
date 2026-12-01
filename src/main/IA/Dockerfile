FROM python:3.11-slim
ENV PYTHONDONTWRITEBYTECODE=1 PYTHONUNBUFFERED=1 PIP_NO_CACHE_DIR=1
WORKDIR /app
COPY suporte/requirements.txt /app/requirements.txt
RUN pip install -r requirements.txt
COPY suporte/SuporteIA.py suporte/manual_clube_flow.pdf /app/suporte/
COPY AnaliseDesempenho/AnaliseDesempenhoIA.py AnaliseDesempenho/Manual_IA_Analise_Desempenho_Clube_Flow.pdf /app/AnaliseDesempenho/
EXPOSE 8000 8001
CMD ["uvicorn", "suporte.SuporteIA:app", "--host", "0.0.0.0", "--port", "8000"]
