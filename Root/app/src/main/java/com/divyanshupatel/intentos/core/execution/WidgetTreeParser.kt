package com.divyanshupatel.intentos.core.execution

import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import com.divyanshupatel.intentos.core.util.AppLogger

/**
 * Serializes the AccessibilityNodeInfo tree into compact text that can be sent to Groq API for
 * element grounding.
 *
 * Format per node (one line): [index] ClassName text="visible text" desc="content description"
 * id="view_id" bounds=[L,T,R,B] clickable scroll editable focused
 */
object WidgetTreeParser {

    private const val TAG = "WidgetTree"
    private const val MAX_DEPTH = 15
    private const val MAX_NODES = 150 // Limit to avoid token overflow

    /** Serialize the root node and its descendants into compact text. */
    fun serialize(root: AccessibilityNodeInfo): String {
        val sb = StringBuilder()
        var nodeCount = 0
        sb.appendLine("Package: ${root.packageName}")
        sb.appendLine("---")
        serializeNode(root, 0, sb, mutableListOf(0)) { nodeCount++ }
        AppLogger.d(TAG, "Serialized $nodeCount nodes")
        return sb.toString()
    }

    private fun serializeNode(
            node: AccessibilityNodeInfo,
            depth: Int,
            sb: StringBuilder,
            indexCounter: MutableList<Int>,
            onNode: () -> Unit
    ) {
        if (depth > MAX_DEPTH) return
        if (indexCounter[0] >= MAX_NODES) return

        val index = indexCounter[0]
        indexCounter[0]++
        onNode()

        val indent = "  ".repeat(depth)
        val className = node.className?.toString()?.substringAfterLast('.') ?: "View"
        val text = node.text?.toString()?.take(50) ?: ""
        val desc = node.contentDescription?.toString()?.take(50) ?: ""
        val viewId = node.viewIdResourceName ?: ""

        val bounds = Rect()
        node.getBoundsInScreen(bounds)

        // Build flags
        val flags = buildList {
            if (node.isClickable) add("clickable")
            if (node.isLongClickable) add("longclick")
            if (node.isScrollable) add("scroll")
            if (node.isEditable) add("editable")
            if (node.isCheckable) add("checkable")
            if (node.isChecked) add("checked")
            if (node.isFocused) add("focused")
            if (node.isSelected) add("selected")
            if (!node.isVisibleToUser) add("hidden")
            if (!node.isEnabled) add("disabled")
        }

        // Skip empty non-interactive container nodes to reduce noise
        val isInteractive =
                node.isClickable || node.isEditable || node.isScrollable || node.isCheckable
        val hasContent = text.isNotEmpty() || desc.isNotEmpty()

        if (hasContent || isInteractive) {
            sb.append("$indent[$index] $className")
            if (text.isNotEmpty()) sb.append(" text=\"$text\"")
            if (desc.isNotEmpty()) sb.append(" desc=\"$desc\"")
            if (viewId.isNotEmpty()) sb.append(" id=\"$viewId\"")
            sb.append(" bounds=[${bounds.left},${bounds.top},${bounds.right},${bounds.bottom}]")
            if (flags.isNotEmpty()) sb.append(" ${flags.joinToString(" ")}")
            sb.appendLine()
        }

        // Recurse children
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            serializeNode(child, depth + 1, sb, indexCounter, onNode)
            child.recycle()
        }
    }
}
