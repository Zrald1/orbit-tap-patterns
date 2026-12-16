package com.example.orbittap.realtime

import android.os.Handler
import android.os.Looper
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject

private const val DEFAULT_SERVER_URL = "wss://phil.reviewerforyou.online/orbit-ws"

data class OrbitPlayer(
    val name: String,
    val country: String,
    val online: Boolean = false,
    val bestScore: Int = 0,
    val bestLevel: Int = 1,
)

data class OrbitMatchProgress(
    val level: Int = 1,
    val score: Int = 0,
    val shield: Boolean = true,
    val step: Int = 0,
    val activeTile: Int = -1,
)

class OrbitRealtimeClient(
    private val serverUrl: String = DEFAULT_SERVER_URL,
) {
    interface Listener {
        fun onConnected(player: OrbitPlayer) {}
        fun onDisconnected(reason: String) {}
        fun onRoster(players: List<OrbitPlayer>, friends: List<OrbitPlayer>) {}
        fun onMatchWaiting() {}
        fun onMatchFound(matchId: String, opponent: OrbitPlayer, startAt: Long, serverNow: Long, source: String) {}
        fun onMatchResumed(matchId: String, opponent: OrbitPlayer, youProgress: OrbitMatchProgress, opponentProgress: OrbitMatchProgress, opponentOnline: Boolean) {}
        fun onOpponentDisconnected(matchId: String, player: OrbitPlayer, reconnectDeadline: Long, graceSeconds: Int) {}
        fun onOpponentReconnected(matchId: String, player: OrbitPlayer) {}
        fun onOpponentProgress(matchId: String, level: Int, score: Int, shield: Boolean, step: Int, activeTile: Int) {}
        fun onMatchResult(matchId: String, winner: String, winnerKey: String, reason: String) {}
        fun onChallengeReceived(challengeId: String, from: OrbitPlayer) {}
        fun onChallengeSent(challengeId: String, to: OrbitPlayer) {}
        fun onChallengeDeclined(by: OrbitPlayer) {}
        fun onFriendAdded(friend: OrbitPlayer) {}
        fun onError(code: String, message: String) {}
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val httpClient = OkHttpClient.Builder()
        .pingInterval(20, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    private var webSocket: WebSocket? = null
    private var listener: Listener? = null
    private var intentionalClose = false
    private var pendingName = ""
    private var pendingCountry = ""
    private val pendingMessages = mutableListOf<String>()
    private var reconnectAttempts = 0
    private var connectionGeneration = 0
    @Volatile private var socketOpen = false

    fun setListener(nextListener: Listener?) {
        listener = nextListener
    }

    fun connect(name: String, country: String) {
        pendingName = name.trim()
        pendingCountry = country.trim().ifEmpty { "Unknown" }
        intentionalClose = false
        reconnectAttempts = 0
        openSocket()
    }

    private fun openSocket() {
        if (pendingName.isEmpty()) return
        connectionGeneration += 1
        socketOpen = false
        webSocket?.close(1000, "reconnecting")
        val request = Request.Builder().url(serverUrl).build()
        webSocket = httpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(socket: WebSocket, response: Response) {
                socketOpen = true
                reconnectAttempts = 0
                sendJson(JSONObject()
                    .put("type", "hello")
                    .put("name", pendingName)
                    .put("country", pendingCountry))
                flushPending()
            }

            override fun onMessage(socket: WebSocket, text: String) {
                try {
                    handleMessage(JSONObject(text))
                } catch (error: Exception) {
                    post { listener?.onError("bad_server_message", error.message ?: "Invalid server message") }
                }
            }

            override fun onClosing(socket: WebSocket, code: Int, reason: String) {
                socket.close(code, reason)
            }

            override fun onClosed(socket: WebSocket, code: Int, reason: String) {
                socketOpen = false
                post { listener?.onDisconnected(reason.ifEmpty { "Connection closed" }) }
                scheduleReconnect()
            }

            override fun onFailure(socket: WebSocket, t: Throwable, response: Response?) {
                socketOpen = false
                post { listener?.onDisconnected(t.message ?: "Connection failed") }
                scheduleReconnect()
            }
        })
    }

    private fun scheduleReconnect() {
        if (intentionalClose || pendingName.isEmpty()) return
        val generation = connectionGeneration
        val delayMs = (1200L * (1L shl reconnectAttempts.coerceAtMost(3))).coerceAtMost(8000L)
        reconnectAttempts += 1
        mainHandler.postDelayed({
            if (!intentionalClose && !socketOpen && generation == connectionGeneration) {
                openSocket()
            }
        }, delayMs)
    }

    fun requestRoster() = sendType("roster")
    fun findMatch() = sendType("find_match")
    fun cancelMatchmaking() = sendType("cancel_matchmaking")

    fun addFriend(name: String) {
        sendJson(JSONObject().put("type", "add_friend").put("name", name))
    }

    fun challenge(name: String) {
        sendJson(JSONObject().put("type", "challenge").put("name", name))
    }

    fun challengeResponse(challengeId: String, accept: Boolean) {
        sendJson(JSONObject()
            .put("type", "challenge_response")
            .put("challengeId", challengeId)
            .put("accept", accept))
    }

    fun sendProgress(matchId: String, level: Int, score: Int, shield: Boolean, step: Int, activeTile: Int) {
        if (matchId.isEmpty()) return
        sendJson(JSONObject()
            .put("type", "progress")
            .put("matchId", matchId)
            .put("level", level)
            .put("score", score)
            .put("shield", shield)
            .put("step", step)
            .put("activeTile", activeTile))
    }

    fun sendEliminated(matchId: String, level: Int, score: Int) {
        if (matchId.isEmpty()) return
        sendJson(JSONObject()
            .put("type", "eliminated")
            .put("matchId", matchId)
            .put("level", level)
            .put("score", score))
    }

    fun leaveMatch(matchId: String) {
        if (matchId.isEmpty()) return
        sendJson(JSONObject().put("type", "leave_match").put("matchId", matchId))
    }

    fun close() {
        intentionalClose = true
        webSocket?.close(1000, "client closing")
        webSocket = null
    }

    private fun sendType(type: String) {
        sendJson(JSONObject().put("type", type))
    }

    private fun sendJson(payload: JSONObject) {
        val socket = webSocket
        val text = payload.toString()
        if (socket == null || !socketOpen) {
            synchronized(pendingMessages) {
                if (pendingMessages.size < 100) pendingMessages.add(text)
            }
            return
        }
        socket.send(text)
    }

    private fun flushPending() {
        val socket = webSocket ?: return
        val queued = synchronized(pendingMessages) {
            pendingMessages.toList().also { pendingMessages.clear() }
        }
        if (socketOpen) queued.forEach { socket.send(it) }
    }

    private fun handleMessage(message: JSONObject) {
        when (message.optString("type")) {
            "hello_ok" -> post { listener?.onConnected(parsePlayer(message.optJSONObject("player"))) }
            "roster" -> {
                val players = parsePlayers(message.optJSONArray("players"))
                val friends = parsePlayers(message.optJSONArray("friends"))
                post { listener?.onRoster(players, friends) }
            }
            "match_waiting" -> post { listener?.onMatchWaiting() }
            "match_found" -> post {
                listener?.onMatchFound(
                    message.optString("matchId"),
                    parsePlayer(message.optJSONObject("opponent")),
                    message.optLong("startAt"),
                    message.optLong("serverNow"),
                    message.optString("source", "quick"),
                )
            }
            "match_resumed" -> post {
                listener?.onMatchResumed(
                    message.optString("matchId"),
                    parsePlayer(message.optJSONObject("opponent")),
                    parseProgress(message.optJSONObject("youProgress")),
                    parseProgress(message.optJSONObject("opponentProgress")),
                    message.optBoolean("opponentOnline", false),
                )
            }
            "opponent_disconnected" -> post {
                listener?.onOpponentDisconnected(
                    message.optString("matchId"),
                    parsePlayer(message.optJSONObject("player")),
                    message.optLong("reconnectDeadline"),
                    message.optInt("graceSeconds", 60),
                )
            }
            "opponent_reconnected" -> post {
                listener?.onOpponentReconnected(
                    message.optString("matchId"),
                    parsePlayer(message.optJSONObject("player")),
                )
            }
            "opponent_progress" -> post {
                listener?.onOpponentProgress(
                    message.optString("matchId"),
                    message.optInt("level", 1),
                    message.optInt("score", 0),
                    message.optBoolean("shield", true),
                    message.optInt("step", 0),
                    message.optInt("activeTile", -1),
                )
            }
            "match_result" -> post {
                listener?.onMatchResult(
                    message.optString("matchId"),
                    message.optString("winner"),
                    message.optString("winnerKey"),
                    message.optString("reason"),
                )
            }
            "challenge_received" -> post {
                listener?.onChallengeReceived(
                    message.optString("challengeId"),
                    parsePlayer(message.optJSONObject("from")),
                )
            }
            "challenge_sent" -> post {
                listener?.onChallengeSent(
                    message.optString("challengeId"),
                    parsePlayer(message.optJSONObject("to")),
                )
            }
            "challenge_declined" -> post { listener?.onChallengeDeclined(parsePlayer(message.optJSONObject("by"))) }
            "friend_added" -> post { listener?.onFriendAdded(parsePlayer(message.optJSONObject("friend"))) }
            "error" -> post {
                listener?.onError(
                    message.optString("code", "server_error"),
                    message.optString("message", "Server error"),
                )
            }
        }
    }

    private fun parsePlayers(array: JSONArray?): List<OrbitPlayer> {
        if (array == null) return emptyList()
        return buildList {
            for (index in 0 until array.length()) {
                add(parsePlayer(array.optJSONObject(index)))
            }
        }
    }

    private fun parseProgress(obj: JSONObject?): OrbitMatchProgress {
        return OrbitMatchProgress(
            level = obj?.optInt("level", 1) ?: 1,
            score = obj?.optInt("score", 0) ?: 0,
            shield = obj?.optBoolean("shield", true) ?: true,
            step = obj?.optInt("step", 0) ?: 0,
            activeTile = obj?.optInt("activeTile", -1) ?: -1,
        )
    }

    private fun parsePlayer(obj: JSONObject?): OrbitPlayer {
        return OrbitPlayer(
            name = obj?.optString("name", "Player") ?: "Player",
            country = obj?.optString("country", "Unknown") ?: "Unknown",
            online = obj?.optBoolean("online", false) ?: false,
            bestScore = obj?.optInt("bestScore", 0) ?: 0,
            bestLevel = obj?.optInt("bestLevel", 1) ?: 1,
        )
    }

    private fun post(action: () -> Unit) {
        mainHandler.post { action() }
    }
}
