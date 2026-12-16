// Copie este arquivo para o seu app para mostrar atividades na Dynamic Island S26+.
//
// No AndroidManifest.xml do seu app:
//   <uses-permission android:name="com.dynamicisland.s26.permission.POST_ISLAND_ACTIVITY" />
//   <queries><package android:name="com.dynamicisland.s26" /></queries>
//
// A permissão é "dangerous": peça em tempo de execução (ActivityCompat.requestPermissions)
// e ative "API local" nas configurações da Dynamic Island.
package com.dynamicisland.s26.client

import android.app.BroadcastOptions
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build

object IslandClient {
    private const val PACKAGE = "com.dynamicisland.s26"
    const val PERMISSION = "com.dynamicisland.s26.permission.POST_ISLAND_ACTIVITY"

    /**
     * Mostra ou atualiza uma atividade. Reenviar com o mesmo [id] atualiza no lugar.
     * @param progress 0..1, ou null sem barra de progresso.
     * @param durationMs 0 = fica até [dismiss]; no máximo 60 s.
     */
    fun show(
        context: Context,
        id: String,
        title: String,
        subtitle: String = "",
        progress: Float? = null,
        durationMs: Long = 0L,
        icon: Bitmap? = null,
        appLabel: String? = null
    ) {
        val intent = Intent("$PACKAGE.api.SHOW").setPackage(PACKAGE)
            .putExtra("id", id)
            .putExtra("title", title)
            .putExtra("subtitle", subtitle)
            .putExtra("duration_ms", durationMs)
            .putExtra("app_label", appLabel ?: context.applicationInfo.loadLabel(context.packageManager).toString())
        progress?.let { intent.putExtra("progress", it) }
        icon?.let { intent.putExtra("icon_bitmap", it) }
        send(context, intent)
    }

    fun dismiss(context: Context, id: String) {
        send(context, Intent("$PACKAGE.api.DISMISS").setPackage(PACKAGE).putExtra("id", id))
    }

    private fun send(context: Context, intent: Intent) {
        if (Build.VERSION.SDK_INT >= 34) {
            // Permite à ilha separar os ids por app remetente.
            val options = BroadcastOptions.makeBasic().setShareIdentityEnabled(true)
            context.sendBroadcast(intent, null, options.toBundle())
        } else {
            context.sendBroadcast(intent)
        }
    }
}
