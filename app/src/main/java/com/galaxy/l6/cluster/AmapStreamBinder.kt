package com.galaxy.l6.cluster

import android.content.Context
import android.content.Intent
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.view.SurfaceHolder
import android.view.SurfaceView

class AmapStreamBinder(private val context: Context) {

    private var virtualDisplay: VirtualDisplay? = null

    fun bindToSurfaceView(surfaceView: SurfaceView) {
        surfaceView.holder.addCallback(object : SurfaceHolder.Callback {
            override fun surfaceCreated(holder: SurfaceHolder) {
                val width = surfaceView.width
                val height = surfaceView.height
                val density = context.resources.displayMetrics.densityDpi

                val dm = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
                virtualDisplay = dm.createVirtualDisplay(
                    "GalaxyL6_Cluster_Nav",
                    width,
                    height,
                    density,
                    holder.surface,
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_PUBLIC or DisplayManager.VIRTUAL_DISPLAY_FLAG_PRESENTATION
                )

                val displayId = virtualDisplay?.display?.displayId ?: return
                val intent = Intent("AUTONAVI_STANDARD_BROADCAST_RECV").apply {
                    putExtra("KEY_TYPE", 10040)
                    putExtra("DISPLAY_ID", displayId)
                    putExtra("WIDTH", width)
                    putExtra("HEIGHT", height)
                }
                context.sendBroadcast(intent)
            }

            override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {}

            override fun surfaceDestroyed(holder: SurfaceHolder) {
                virtualDisplay?.release()
                virtualDisplay = null
            }
        })
    }
}
