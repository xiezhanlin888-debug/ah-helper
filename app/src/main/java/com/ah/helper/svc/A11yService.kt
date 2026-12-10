package com.ah.helper.svc

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.ah.helper.util.Vision

/**
 * 无障碍读取界面文本：比 OCR 快一个数量级，H5/WebView 也能读。
 * 仅采集文本，不做任何点击注入。
 */
class A11yService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED &&
            event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
        ) return

        val sb = StringBuilder()
        collect(rootInActiveWindow, sb, 0)
        if (sb.isNotEmpty()) Vision.ingestText(sb.toString())
    }

    private fun collect(node: AccessibilityNodeInfo?, sb: StringBuilder, depth: Int) {
        node ?: return
        if (depth > 14) return
        node.text?.let { if (it.isNotBlank()) sb.append(it).append(' ') }
        node.contentDescription?.let { if (it.isNotBlank()) sb.append(it).append(' ') }
        for (i in 0 until node.childCount) collect(node.getChild(i), sb, depth + 1)
    }

    override fun onInterrupt() {}

    companion object {
        var instance: A11yService? = null
    }
}
