package com.divyanshupatel.intentos.core.execution

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.divyanshupatel.intentos.core.util.AppLogger

/**
 * IntentOS Accessibility Service. Reads the widget tree from current screen and performs actions on
 * UI elements.
 *
 * Must be enabled by the user in Settings → Accessibility → IntentOS.
 */
class IntentOSAccessibilityService : AccessibilityService() {

    companion object {
        private const val TAG = "A11yService"

        // Singleton reference so the app can talk to the running service
        @Volatile
        var instance: IntentOSAccessibilityService? = null
            private set

        fun isRunning(): Boolean = instance != null
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        AppLogger.i(TAG, "Accessibility service connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // We don't react to events — we poll the tree when needed
        AppLogger.v(TAG, "Event: type=${event?.eventType}, pkg=${event?.packageName}")
    }

    override fun onInterrupt() {
        AppLogger.w(TAG, "Accessibility service interrupted")
    }

    override fun onDestroy() {
        instance = null
        AppLogger.i(TAG, "Accessibility service destroyed")
        super.onDestroy()
    }

    // ─── Widget Tree ─────────────────────────────────────────

    /**
     * Dump the current screen's widget tree as compact text. Returns null if no root node is
     * available.
     */
    fun dumpWidgetTree(): String? {
        val rootNode = rootInActiveWindow
        if (rootNode == null) {
            AppLogger.w(TAG, "dumpWidgetTree: no root node available")
            return null
        }
        AppLogger.d(TAG, "Dumping widget tree for package: ${rootNode.packageName}")
        val tree = WidgetTreeParser.serialize(rootNode)
        rootNode.recycle()
        AppLogger.v(TAG, "Widget tree length: ${tree.length} chars")
        return tree
    }

    /** Get the current package name shown on screen. */
    fun currentPackage(): String? {
        return rootInActiveWindow?.packageName?.toString()
    }

    // ─── Actions ─────────────────────────────────────────────

    /** Click a node matching the given criteria. Returns true if click was dispatched. */
    fun clickNode(
            text: String? = null,
            contentDescription: String? = null,
            viewId: String? = null,
            className: String? = null
    ): Boolean {
        val root = rootInActiveWindow ?: return false
        val node = findNode(root, text, contentDescription, viewId, className)

        if (node == null) {
            AppLogger.w(
                    TAG,
                    "clickNode: no match for text=$text desc=$contentDescription id=$viewId"
            )
            root.recycle()
            return false
        }

        val result = performClickOnNode(node)
        AppLogger.i(TAG, "clickNode: result=$result for text=${node.text} class=${node.className}")
        node.recycle()
        root.recycle()
        return result
    }

    /** Type text into a node matching the given criteria. */
    fun typeText(
            inputText: String,
            text: String? = null,
            contentDescription: String? = null,
            viewId: String? = null,
            className: String? = null
    ): Boolean {
        val root = rootInActiveWindow ?: return false
        // Find an editable field
        val node =
                findNode(root, text, contentDescription, viewId, className)
                        ?: findFirstEditable(root)

        if (node == null) {
            AppLogger.w(TAG, "typeText: no editable field found")
            root.recycle()
            return false
        }

        // Focus the node
        node.performAction(AccessibilityNodeInfo.ACTION_FOCUS)

        // Set the text
        val args =
                Bundle().apply {
                    putCharSequence(
                            AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                            inputText
                    )
                }
        val result = node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
        AppLogger.i(TAG, "typeText: result=$result, text='$inputText' into ${node.className}")
        node.recycle()
        root.recycle()
        return result
    }

    /** Scroll forward on the current screen. */
    fun scrollForward(): Boolean {
        val root = rootInActiveWindow ?: return false
        val scrollable = findScrollable(root)
        if (scrollable == null) {
            root.recycle()
            return false
        }
        val result = scrollable.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
        AppLogger.d(TAG, "scrollForward: result=$result")
        scrollable.recycle()
        root.recycle()
        return result
    }

    /** Press back button. */
    fun pressBack(): Boolean {
        AppLogger.d(TAG, "Performing global BACK")
        return performGlobalAction(GLOBAL_ACTION_BACK)
    }

    /** Press home button. */
    fun pressHome(): Boolean {
        AppLogger.d(TAG, "Performing global HOME")
        return performGlobalAction(GLOBAL_ACTION_HOME)
    }

    /** Open recent apps. */
    fun openRecents(): Boolean {
        return performGlobalAction(GLOBAL_ACTION_RECENTS)
    }

    /** Tap at specific screen coordinates using gesture. */
    fun tapAt(x: Float, y: Float): Boolean {
        val path = Path().apply { moveTo(x, y) }
        val gesture =
                GestureDescription.Builder()
                        .addStroke(GestureDescription.StrokeDescription(path, 0, 50))
                        .build()
        AppLogger.d(TAG, "Tapping at ($x, $y)")
        return dispatchGesture(gesture, null, null)
    }

    // ─── Node Finding ────────────────────────────────────────

    private fun findNode(
            root: AccessibilityNodeInfo,
            text: String?,
            contentDescription: String?,
            viewId: String?,
            className: String?
    ): AccessibilityNodeInfo? {
        // Try ID first (most precise)
        if (viewId != null) {
            val nodes = root.findAccessibilityNodeInfosByViewId(viewId)
            if (!nodes.isNullOrEmpty()) return nodes[0]
        }

        // Try text match
        if (text != null) {
            val nodes = root.findAccessibilityNodeInfosByText(text)
            if (!nodes.isNullOrEmpty()) {
                // Find clickable one, or the best match
                val clickable =
                        nodes.firstOrNull { it.isClickable }
                                ?: nodes.firstOrNull {
                                    it.text?.toString()?.equals(text, ignoreCase = true) == true
                                }
                                        ?: nodes[0]
                return clickable
            }
        }

        // Try content description via tree walk
        if (contentDescription != null) {
            return walkTree(root) { node ->
                node.contentDescription
                        ?.toString()
                        ?.contains(contentDescription, ignoreCase = true) == true
            }
        }

        // Try className
        if (className != null) {
            return walkTree(root) { node ->
                node.className?.toString()?.contains(className, ignoreCase = true) == true &&
                        node.isClickable
            }
        }

        return null
    }

    private fun findFirstEditable(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        return walkTree(root) { it.isEditable }
    }

    private fun findScrollable(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        return walkTree(root) { it.isScrollable }
    }

    private fun walkTree(
            node: AccessibilityNodeInfo,
            predicate: (AccessibilityNodeInfo) -> Boolean
    ): AccessibilityNodeInfo? {
        if (predicate(node)) return node
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val result = walkTree(child, predicate)
            if (result != null) return result
            child.recycle()
        }
        return null
    }

    private fun performClickOnNode(node: AccessibilityNodeInfo): Boolean {
        // Try clicking the node directly
        if (node.isClickable) {
            return node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        }

        // Walk up to find a clickable parent
        var current = node.parent
        while (current != null) {
            if (current.isClickable) {
                val result = current.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                current.recycle()
                return result
            }
            val parent = current.parent
            current.recycle()
            current = parent
        }

        // Fallback: tap at the center of the node's bounds
        val bounds = Rect()
        node.getBoundsInScreen(bounds)
        return tapAt(bounds.centerX().toFloat(), bounds.centerY().toFloat())
    }
}
