FROM python:3.11-slim
ENV PYTHONUNBUFFERED=1 \
    PYTHONDONTWRITEBYTECODE=1 \
    TZ=Asia/Shanghai
WORKDIR /app
COPY requirements.txt /app/crawler/requirements.txt
RUN pip install --no-cache-dir -r /app/crawler/requirements.txt
COPY . /app/crawler
CMD ["python", "-m", "crawler.main"]
