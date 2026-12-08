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


## Directorio y presencia (v1)

- `GET /api/v1/users?limit=50` — lista perfiles públicos básicos. Requiere JWT Bearer. Devuelve solo ID, nombre, estado online y última señal conocida; nunca expone correo ni contraseña.
- `WS /api/v1/presence` — conexión WebSocket autenticada con el mismo JWT.
- El servidor envía `{"type":"connected","heartbeatIntervalSeconds":25}` al conectar.
- El cliente debe enviar el texto `heartbeat` cada 25 segundos y recibirá `{"type":"heartbeat_ack"}`.
- Tras 75 segundos sin latidos, el usuario se considera desconectado.
- Al cerrar el WebSocket, el servidor elimina la sesión correspondiente.

Ejemplo de respuesta del directorio:
```json
[
  { "id": 12, "name": "Sol", "online": true, "lastSeen": 1790000000000 }
]
```

La presencia de esta primera versión vive en memoria: si se reinicia el proceso del directorio, todas las sesiones se consideran desconectadas hasta que los teléfonos vuelvan a conectarse. Los perfiles y cuentas sí permanecen en PostgreSQL. El directorio debe estar desplegado en un equipo accesible desde Internet para dar descubrimiento global; los archivos multimedia no se almacenan aquí.
