package com.domainblocker.app

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.os.Build
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class DomainBlockingAccessibilityServiceTest : AccessibilityService() {
    private var eventCounter = 0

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
        eventCounter++
        val eventType = AccessibilityEvent.eventTypeToString(event.eventType)

        Log.d(TAG, "=== EVENT #$eventCounter ===")
        Log.d(TAG, "Event: $eventType")
        Log.d(TAG, "Package: ${event.packageName}")
        Log.d(TAG, "Class: ${event.className}")
        Log.d(TAG, "Event text: ${event.text}")

        // Log the event source (the actual element that triggered the event)
        event.source?.let { source ->
            Log.d(TAG, "Event Source Details:")
            logNodeDetails("  ", source)
            logElementDetails(source)
        }

        // Also log root window for context (but less verbose)
        rootInActiveWindow?.let { root ->
            Log.d(TAG, "Root window: ${root.className} - ${root.packageName}")
        }

        Log.d(TAG, "=== END EVENT #$eventCounter ===")
    }

    private fun logNodeDetails(indent: String, node: AccessibilityNodeInfo?) {
        if (node == null) return

        Log.d(TAG, "${indent}Class: ${node.className}")
        Log.d(TAG, "${indent}Text: '${node.text}'")
        Log.d(TAG, "${indent}Content desc: '${node.contentDescription}'")
        Log.d(TAG, "${indent}Package: ${node.packageName}")
        Log.d(TAG, "${indent}View ID: ${node.viewIdResourceName}")
        Log.d(TAG, "${indent}Error text: '${node.error}'")
        Log.d(TAG, "${indent}Is clickable: ${node.isClickable}, Is focusable: ${node.isFocusable}, Is enabled: ${node.isEnabled}")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Log.d(TAG, "${indent}Hint text: '${node.hintText}'")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            Log.d(TAG, "${indent}Tooltip text: '${node.tooltipText}'")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Log.d(TAG, "${indent}State description: '${node.stateDescription}'")
        }
        // Get bounds for better context
        val bounds = Rect()
        node.getBoundsInScreen(bounds)
        Log.d(TAG, "${indent}Bounds: $bounds")
    }

    private fun logElementDetails(node: AccessibilityNodeInfo) {
        Log.d(TAG, "Element Hierarchy Details:")
        Log.d(TAG, "  Parent Nodes:")
        for (parent in findAllParentNodes(node)) {
            Log.d(TAG, "==> Parent Node Start <==")
            logNodeDetails("    ", parent)
            Log.d(TAG, "==> Parent Node End <==")
        }
        Log.d(TAG, "  Child Nodes:")
        for (child in findAllChildNodes(node)) {
            Log.d(TAG, "==> Child Node Start <==")
            logNodeDetails("    ", child)
            Log.d(TAG, "==> Child Node End <==")
        }
    }

    private fun findAllChildNodes(rootNode: AccessibilityNodeInfo): List<AccessibilityNodeInfo> {
        val nodes = mutableListOf<AccessibilityNodeInfo>()

        fun traverse(node: AccessibilityNodeInfo) {
            // Only add nodes that have meaningful text or content description
            val hasText = !node.text.isNullOrEmpty()
            val hasContentDesc = !node.contentDescription.isNullOrEmpty()
            val hasHintText = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                !node.hintText.isNullOrEmpty()
            } else {
                false
            }
            val hasTooltipText = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                !node.tooltipText.isNullOrEmpty()
            } else {
                false
            }
            val hasStateDesc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                !node.stateDescription.isNullOrEmpty()
            } else {
                false
            }

            if (hasText || hasContentDesc || hasHintText || hasTooltipText || hasStateDesc) {
                nodes.add(node)
            }

            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { child -> traverse(child) }
            }
        }

        traverse(rootNode)
        return nodes
    }

    private fun findAllParentNodes(node: AccessibilityNodeInfo): List<AccessibilityNodeInfo> {
        val parents = mutableListOf<AccessibilityNodeInfo>()
        var currentNode: AccessibilityNodeInfo? = node.parent

        while (currentNode != null) {
            // Only add nodes that have meaningful text or content description
            val hasText = !currentNode.text.isNullOrEmpty()
            val hasContentDesc = !currentNode.contentDescription.isNullOrEmpty()
            val hasHintText = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                !currentNode.hintText.isNullOrEmpty()
            } else {
                false
            }
            val hasTooltipText = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                !currentNode.tooltipText.isNullOrEmpty()
            } else {
                false
            }
            val hasStateDesc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                !currentNode.stateDescription.isNullOrEmpty()
            } else {
                false
            }

            if (hasText || hasContentDesc || hasHintText || hasTooltipText || hasStateDesc) {
                parents.add(currentNode)
            }
            currentNode = currentNode.parent
        }

        return parents
    }
}
