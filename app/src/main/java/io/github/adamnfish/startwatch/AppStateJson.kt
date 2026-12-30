package io.github.adamnfish.startwatch

import org.json.JSONArray
import org.json.JSONObject

fun AppState.toJson(): String = JSONObject()
    .put("stopwatches", JSONArray(stopwatches.map { it.toJson() }))
    .put("savedNames", JSONArray(savedNames))
    .toString()

fun appStateFromJson(json: String): AppState {
    val root = JSONObject(json)
    val stopwatches = root.getJSONArray("stopwatches")
    val names = root.getJSONArray("savedNames")
    return AppState(
        stopwatches = List(stopwatches.length()) { stopwatchFromJson(stopwatches.getJSONObject(it)) },
        savedNames = List(names.length()) { names.getString(it) },
    )
}

private fun Stopwatch.toJson() = JSONObject()
    .put("id", id)
    .put("name", name)
    .put("isLabelled", isLabelled)
    .put("accumulatedMs", accumulatedMs)
    .put("laps", JSONArray(laps))
    .apply {
        runningSince?.let {
            put(
                "runningSince",
                JSONObject()
                    .put("wallMs", it.wallMs)
                    .put("monotonicMs", it.monotonicMs)
                    .put("bootCount", it.bootCount),
            )
        }
    }

private fun stopwatchFromJson(json: JSONObject): Stopwatch {
    val laps = json.getJSONArray("laps")
    return Stopwatch(
        id = json.getString("id"),
        name = json.getString("name"),
        isLabelled = json.getBoolean("isLabelled"),
        accumulatedMs = json.getLong("accumulatedMs"),
        runningSince = json.optJSONObject("runningSince")?.let {
            Moment(it.getLong("wallMs"), it.getLong("monotonicMs"), it.getInt("bootCount"))
        },
        laps = List(laps.length()) { laps.getLong(it) },
    )
}
