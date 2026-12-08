# Autenticación DevSocial API

## Endpoints

- `GET /health` — estado del servicio.
- `POST /api/v1/auth/register` — crea una cuenta.
- `POST /api/v1/auth/login` — inicia sesión.
- `GET /api/v1/auth/me` — devuelve el usuario autenticado.

Registro:
```json
{ "name": "Sol", "email": "sol@example.com", "password": "una-clave-segura" }
```

Inicio de sesión:
```json
{ "email": "sol@example.com", "password": "una-clave-segura" }
```

Las respuestas de registro e inicio de sesión incluyen `token` y `user`.
Para `/me`, enviar `Authorization: Bearer <token>`.

## Variables de entorno requeridas

- `DATABASE_URL`: URL JDBC PostgreSQL, por ejemplo `jdbc:postgresql://HOST:5432/devsocial`.
- `DATABASE_USER`: usuario de PostgreSQL.
- `DATABASE_PASSWORD`: contraseña de PostgreSQL.
- `JWT_SECRET`: secreto aleatorio de al menos 32 caracteres.
- `PORT`: opcional; predeterminado 8080.
- `JWT_ISSUER` y `JWT_AUDIENCE`: opcionales.

No subas credenciales ni secretos al repositorio. En producción usa HTTPS.
