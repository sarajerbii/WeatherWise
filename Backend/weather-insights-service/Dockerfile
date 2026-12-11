FROM python:3.12-slim
ENV PYTHONDONTWRITEBYTECODE=1 PYTHONUNBUFFERED=1
WORKDIR /app
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
COPY . .
EXPOSE 8000
# Migrations, règles par défaut, puis Gunicorn (rapport §3.2 : Gunicorn sur le port 8000)
CMD ["sh", "-c", "python manage.py migrate --noinput && python manage.py seed_rules && gunicorn config.wsgi:application -c gunicorn.conf.py"]
