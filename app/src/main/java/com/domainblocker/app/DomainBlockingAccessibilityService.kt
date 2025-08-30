package com.domainblocker.app

import android.accessibilityservice.AccessibilityService
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class DomainBlockingAccessibilityService : AccessibilityService() {

    private val blockedDomains = setOf("yahoo.com", "facebook.com", "twitter.com")
    private val handler = android.os.Handler(mainLooper)

    companion object {
        private const val TAG = "BlockingService"
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.d(TAG, "Accessibility Service connected")
    }

    override fun onInterrupt() {
        Log.d(TAG, "Accessibility Service interrupted")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) return

        val blockResult = checkContentChangeBlocking(event)
        val shouldBlock = blockResult.first
        val blockedDomain = blockResult.second

        if (shouldBlock) {
            Log.d(TAG, "Blocked access to $blockedDomain")
            handler.postDelayed({
                performBlocking()
            }, 100)
        }
    }

    private fun checkContentChangeBlocking(event: AccessibilityEvent): Pair<Boolean, String> {
        event.source?.let { source ->
            // Browser url field: Block if any child node class is android.widget.EditText and text contains domain with suffix
            if (event.className == "android.widget.EditText") {
                val text = source.text?.toString() ?: ""
                for (domain in blockedDomains) {
                    if (text.contains(domain, ignoreCase = true)) {
                        Log.d(TAG, "BLOCKING: EditText contains blocked domain: $domain")
                        return Pair(true, domain)
                    }
                }
            }

            // Check child nodes for EditText
            val childEditTextResult = checkChildNodesForEditText(source)
            if (childEditTextResult.first) {
                return childEditTextResult
            }

            // WebView page name: Block if some child node class is android.webkit.WebView and text contains domain name without suffix
            if (event.className == "android.webkit.WebView") {
                val text = source.getChild(0)?.toString()?.lowercase() ?: ""
                Log.d(TAG, "Event text: $text")
                for (domain in blockedDomains) {
                    val domainWithoutSuffix = domain.substringBefore(".")
                    if (text.contains(domainWithoutSuffix, ignoreCase = true)) {
                        Log.d(
                            TAG,
                            "BLOCKING: WebView contains blocked domain name: $domainWithoutSuffix"
                        )
                        return Pair(true, domain)
                    }
                }
            }
        }

        return Pair(false, "")
    }

    private fun checkChildNodesForEditText(node: AccessibilityNodeInfo): Pair<Boolean, String> {
        for (i in 0 until node.childCount) {
            node.getChild(i)?.let { child ->
                if (child.className == "android.widget.EditText") {
                    val text = child.text?.toString() ?: ""
                    for (domain in blockedDomains) {
                        if (text.contains(domain, ignoreCase = true)) {
                            Log.d(TAG, "BLOCKING: Child EditText contains blocked domain: $domain")
                            return Pair(true, domain)
                        }
                    }
                }
                val childResult = checkChildNodesForEditText(child)
                if (childResult.first) {
                    return childResult
                }
            }
        }
        return Pair(false, "")
    }

    private fun performBlocking() {
        performGlobalAction(GLOBAL_ACTION_BACK)
    }
}