package com.skyphone.overlay.ui

import android.content.Context
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT

fun Context.guide(next: () -> Unit, finish: () -> Unit) = stack().apply {
    put(stack(false).apply {
        put(label("Skyphone", 21, bold = true).apply { gravity = Gravity.START }, w = 0, weight = 1f)
        put(label("稍后", 16, muted).apply { action(click = finish) }, w = WRAP_CONTENT)
    })
    put(View(context), h = dp(20), weight = 1f)
    put(Brand(context, true), h = dp(if (resources.configuration.screenHeightDp < 510) 136 else 218))
    put(label("按住说话", 30, bold = true), 22)
    put(label("快捷面板启动后，确认屏幕共享，等连接就绪，按住音量减或悬浮按钮说话。首页手动启动为连续语音。", 16, muted), 16)
    put(label("语音和画面将发送至云端，助手能操作手机。松手后画面仍在共享。请在通知或悬浮窗点「停止」后再打开敏感内容。", 15, muted), 14)
    put(View(context), h = dp(32), weight = 1.6f)
    put(button("设置语音控制", true, next))
}
