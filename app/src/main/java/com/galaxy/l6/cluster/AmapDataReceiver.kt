package com.galaxy.l6.cluster

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import org.json.JSONObject

data class NavFusionData(
    val roadLimitSpeed: Int = 0,
    val trafficLightColor: String = "NONE",
    val trafficLightSec: Int = 0,
    val nextRoadName: String = "",
    val segRemainDis: Int = 0,
    val turnIconType: Int = 0
)

class AmapDataReceiver(private val onDataUpdate: (NavFusionData) -> Unit) : BroadcastReceiver() {

    private var currentData = NavFusionData()

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != "AUTONAVI_STANDARD_BROADCAST_SEND") return
        val keyType = intent.getIntExtra("KEY_TYPE", -1)

        when (keyType) {
            10001 -> {
                val cameraSpeed = intent.getIntExtra("CAMERA_SPEED", 0)
                val limitSpeed = intent.getIntExtra("LIMITED_SPEED", 0)
                val finalLimit = if (cameraSpeed > 0) cameraSpeed else limitSpeed

                val nextRoad = intent.getStringExtra("NEXT_ROAD_NAME") ?: ""
                val remainDis = intent.getIntExtra("SEG_REMAIN_DIS", 0)
                val icon = intent.getIntExtra("ICON", 0)

                val extraJson = intent.getStringExtra("EXTRA_DATA")
                var tlColor = currentData.trafficLightColor
                var tlSec = currentData.trafficLightSec

                if (!extraJson.isNullOrEmpty()) {
                    try {
                        val json = JSONObject(extraJson)
                        if (json.has("trafficLight")) {
                            val tl = json.getJSONObject("trafficLight")
                            tlColor = when (tl.optInt("status")) {
                                1 -> "RED"
                                2 -> "GREEN"
                                3 -> "YELLOW"
                                else -> "NONE"
                            }
                            tlSec = tl.optInt("remainTime", 0)
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }

                currentData = currentData.copy(
                    roadLimitSpeed = finalLimit,
                    trafficLightColor = tlColor,
                    trafficLightSec = tlSec,
                    nextRoadName = nextRoad,
                    segRemainDis = remainDis,
                    turnIconType = icon
                )
                onDataUpdate(currentData)
            }

            13011 -> {
                val status = intent.getIntExtra("TRAFFIC_LIGHT_STATUS", 0)
                val remainSec = intent.getIntExtra("TRAFFIC_LIGHT_TIME", 0)
                val color = when (status) {
                    1 -> "RED"
                    2 -> "GREEN"
                    3 -> "YELLOW"
                    else -> "NONE"
                }
                currentData = currentData.copy(
                    trafficLightColor = color,
                    trafficLightSec = remainSec
                )
                onDataUpdate(currentData)
            }
        }
    }
}
