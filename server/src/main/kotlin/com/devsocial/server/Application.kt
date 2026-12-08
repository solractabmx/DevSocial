package com.devsocial.server

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.websocket.*
import io.ktor.websocket.*
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.mindrot.jbcrypt.BCrypt
import java.sql.Connection
import java.sql.DriverManager
import java.sql.SQLException
import java.time.Instant
import java.util.Date

private val issuer = System.getenv("JWT_ISSUER") ?: "devsocial-api"
private val audience = System.getenv("JWT_AUDIENCE") ?: "devsocial-app"
private val jwtSecret: String by lazy {
    (System.getenv("JWT_SECRET") ?: error("Falta configurar JWT_SECRET"))
        .also { require(it.length >= 32) { "JWT_SECRET debe tener al menos 32 caracteres" } }
}

fun main() {
    embeddedServer(
        Netty,
        port = System.getenv("PORT")?.toIntOrNull() ?: 8080,
        host = "0.0.0.0",
        module = Application::module
    ).start(wait = true)
}

fun Application.module() {
    install(WebSockets)

    install(ContentNegotiation) {
        json(Json { ignoreUnknownKeys = true; isLenient = false })
    }

    val algorithm = Algorithm.HMAC256(jwtSecret)
    val verifier = JWT.require(algorithm)
        .withIssuer(issuer)
        .withAudience(audience)
        .build()

    Database.initialize()

    install(Authentication) {
        jwt("auth-jwt") {
            realm = "DevSocial"
            verifier(verifier)
            validate { credential ->
                val id = credential.payload.subject?.toLongOrNull()
                if (id != null) JWTPrincipal(credential.payload) else null
            }
            challenge { _, _ ->
                call.respond(HttpStatusCode.Unauthorized, ApiMessage("Token inválido o sesión expirada"))
            }
        }
    }

    routing {
        get("/health") {
            call.respond(ApiMessage("DevSocial API en línea"))
        }

        authenticate("auth-jwt") {
            get("/api/v1/users") {
                val limit = call.request.queryParameters["limit"]?.toIntOrNull()?.coerceIn(1, 100) ?: 50
                val users = Database.listPublicUsers(limit).map { user ->
                    PublicUserPresence(
                        id = user.id,
                        name = user.name,
                        online = PresenceRegistry.isOnline(user.id),
                        lastSeen = PresenceRegistry.lastSeen(user.id)
                    )
                }
                call.respond(users)
            }

            webSocket("/api/v1/presence") {
                val principal = call.principal<JWTPrincipal>()
                val userId = principal?.payload?.subject?.toLongOrNull()
                if (userId == null) {
                    close(CloseReason(CloseReason.Codes.VIOLATED_POLICY, "Autenticación requerida"))
                    return@webSocket
                }

                val sessionId = UUID.randomUUID().toString()
                PresenceRegistry.connect(userId, sessionId)
                try {
                    send(Frame.Text("""{"type":"connected","heartbeatIntervalSeconds":25}"""))
                    for (frame in incoming) {
                        if (frame is Frame.Text) {
                            when (frame.readText()) {
                                "heartbeat" -> {
                                    PresenceRegistry.heartbeat(userId, sessionId)
                                    send(Frame.Text("""{"type":"heartbeat_ack"}"""))
                                }
                            }
                        } else if (frame is Frame.Close) {
                            break
                        }
                    }
                } finally {
                    PresenceRegistry.disconnect(userId, sessionId)
                }
            }
        }

        route("/api/v1/auth") {
            post("/register") {
                val request = call.receive<RegisterRequest>()
                val name = request.name.trim()
                val email = request.email.trim().lowercase()
                val password = request.password

                if (name.length !in 2..40) {
                    call.respond(HttpStatusCode.BadRequest, ApiMessage("El nombre debe tener entre 2 y 40 caracteres"))
                    return@post
                }
                if (!EMAIL_REGEX.matches(email)) {
                    call.respond(HttpStatusCode.BadRequest, ApiMessage("Correo electrónico no válido"))
                    return@post
                }
                if (password.length < 8 || password.toByteArray(Charsets.UTF_8).size > 72) {
                    call.respond(HttpStatusCode.BadRequest, ApiMessage("La contraseña debe tener entre 8 y 72 caracteres"))
                    return@post
                }

                try {
                    val user = Database.createUser(name, email, BCrypt.hashpw(password, BCrypt.gensalt(12)))
                    call.respond(HttpStatusCode.Created, authResponse(user, algorithm))
                } catch (e: SQLException) {
                    if (e.sqlState == "23505") {
                        call.respond(HttpStatusCode.Conflict, ApiMessage("Ese correo ya está registrado"))
                    } else {
                        application.log.error("Error al registrar usuario", e)
                        call.respond(HttpStatusCode.InternalServerError, ApiMessage("No se pudo crear la cuenta"))
                    }
                }
            }

            post("/login") {
                val request = call.receive<LoginRequest>()
                val email = request.email.trim().lowercase()
                val user = Database.findUser(email)
                if (user == null || !BCrypt.checkpw(request.password, user.passwordHash)) {
                    call.respond(HttpStatusCode.Unauthorized, ApiMessage("Correo o contraseña incorrectos"))
                    return@post
                }
                call.respond(authResponse(user, algorithm))
            }

            authenticate("auth-jwt") {
                get("/me") {
                    val principal = call.principal<JWTPrincipal>()!!
                    val id = principal.payload.subject!!.toLong()
                    val user = Database.findUser(id)
                    if (user == null) {
                        call.respond(HttpStatusCode.NotFound, ApiMessage("La cuenta ya no existe"))
                    } else {
                        call.respond(UserResponse(user.id, user.name, user.email))
                    }
                }
            }
        }
    }
}

private fun authResponse(user: UserRecord, algorithm: Algorithm): AuthResponse {
    val now = Instant.now()
    val expiresAt = now.plusSeconds(60L * 60L * 24L * 30L)
    val token = JWT.create()
        .withIssuer(issuer)
        .withAudience(audience)
        .withSubject(user.id.toString())
        .withIssuedAt(Date.from(now))
        .withExpiresAt(Date.from(expiresAt))
        .sign(algorithm)
    return AuthResponse(token, UserResponse(user.id, user.name, user.email))
}

private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

@Serializable data class RegisterRequest(val name: String, val email: String, val password: String)
@Serializable data class LoginRequest(val email: String, val password: String)
@Serializable data class UserResponse(val id: Long, val name: String, val email: String)
@Serializable data class AuthResponse(val token: String, val user: UserResponse)
@Serializable data class ApiMessage(val message: String)
@Serializable data class PublicUserPresence(
    val id: Long,
    val name: String,
    val online: Boolean,
    val lastSeen: Long?
)

private data class PresenceEntry(val sessionId: String, val lastHeartbeat: Long)

private object PresenceRegistry {
    private const val ONLINE_TIMEOUT_MS = 75_000L
    private val entries = ConcurrentHashMap<Long, PresenceEntry>()

    fun connect(userId: Long, sessionId: String) {
        entries[userId] = PresenceEntry(sessionId, System.currentTimeMillis())
    }

    fun heartbeat(userId: Long, sessionId: String) {
        entries.computeIfPresent(userId) { _, current ->
            if (current.sessionId == sessionId) PresenceEntry(sessionId, System.currentTimeMillis()) else current
        }
    }

    fun disconnect(userId: Long, sessionId: String) {
        entries.computeIfPresent(userId) { _, current ->
            if (current.sessionId == sessionId) null else current
        }
    }

    fun isOnline(userId: Long): Boolean {
        val entry = entries[userId] ?: return false
        return System.currentTimeMillis() - entry.lastHeartbeat <= ONLINE_TIMEOUT_MS
    }

    fun lastSeen(userId: Long): Long? = entries[userId]?.lastHeartbeat
}

private data class UserRecord(val id: Long, val name: String, val email: String, val passwordHash: String)

private object Database {
    private fun connection(): Connection {
        val url = System.getenv("DATABASE_URL") ?: error("Falta configurar DATABASE_URL")
        val user = System.getenv("DATABASE_USER") ?: ""
        val password = System.getenv("DATABASE_PASSWORD") ?: ""
        return DriverManager.getConnection(url, user, password)
    }

    fun initialize() {
        connection().use { conn ->
            conn.createStatement().use { statement ->
                statement.executeUpdate(
                    """
                    CREATE TABLE IF NOT EXISTS users (
                        id BIGSERIAL PRIMARY KEY,
                        name VARCHAR(40) NOT NULL,
                        email VARCHAR(254) NOT NULL UNIQUE,
                        password_hash VARCHAR(60) NOT NULL,
                        created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
                    )
                    """.trimIndent()
                )
            }
        }
    }

    fun createUser(name: String, email: String, hash: String): UserRecord =
        connection().use { conn ->
            conn.prepareStatement(
                "INSERT INTO users(name, email, password_hash) VALUES (?, ?, ?) RETURNING id, name, email, password_hash"
            ).use { statement ->
                statement.setString(1, name)
                statement.setString(2, email)
                statement.setString(3, hash)
                statement.executeQuery().use { rs ->
                    rs.next()
                    UserRecord(rs.getLong("id"), rs.getString("name"), rs.getString("email"), rs.getString("password_hash"))
                }
            }
        }

    fun listPublicUsers(limit: Int): List<UserRecord> = connection().use { conn ->
        conn.prepareStatement(
            "SELECT id, name, email, password_hash FROM users ORDER BY id DESC LIMIT ?"
        ).use { statement ->
            statement.setInt(1, limit)
            statement.executeQuery().use { rs ->
                buildList {
                    while (rs.next()) {
                        add(UserRecord(rs.getLong("id"), rs.getString("name"), rs.getString("email"), rs.getString("password_hash")))
                    }
                }
            }
        }
    }

    fun findUser(email: String): UserRecord? = connection().use { conn ->
        conn.prepareStatement("SELECT id, name, email, password_hash FROM users WHERE email = ?").use { statement ->
            statement.setString(1, email)
            statement.executeQuery().use { rs ->
                if (rs.next()) UserRecord(rs.getLong("id"), rs.getString("name"), rs.getString("email"), rs.getString("password_hash")) else null
            }
        }
    }

    fun findUser(id: Long): UserRecord? = connection().use { conn ->
        conn.prepareStatement("SELECT id, name, email, password_hash FROM users WHERE id = ?").use { statement ->
            statement.setLong(1, id)
            statement.executeQuery().use { rs ->
                if (rs.next()) UserRecord(rs.getLong("id"), rs.getString("name"), rs.getString("email"), rs.getString("password_hash")) else null
            }
        }
    }
}
