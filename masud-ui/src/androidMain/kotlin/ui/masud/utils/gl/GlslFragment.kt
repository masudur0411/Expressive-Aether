// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

package ui.masud.utils.gl

private val lineComment = Regex("""//[^\r\n]*""")
private val childUniform = Regex("""\buniform\s+shader\s+(\w+)\s*;""")
private val skiaToken = Regex("""\b(?:half[234]?|float[234]|main)\b""")

/**
 * 只转换库内着色器用到的 SkSL 语法。颜色由宿主按 sRGB 传入，纹理第 0 行对应 Compose 顶边。
 * 用显式 LOD 读取离屏图层，玻璃各层在同一张图集内，由共享的 levelS 计算取样位置。
 */
internal fun glslFragment(source: String): String {
    val code = source.replace(lineComment, "").replace("layout(color)", "")
    val child = childUniform.findAll(code).map { it.groupValues[1] }.toList()
    require(child.size <= 1)
    val body = if (child.isEmpty()) {
        code
    } else {
        code.replace(childUniform, "").replace("${child.single()}.eval", "masudSample")
    }
    return buildString(body.length + 512) {
        appendLine("#version 300 es")
        appendLine("precision highp float;")
        appendLine("precision highp int;")
        appendLine("uniform vec2 masudOrigin;")
        appendLine("uniform float masudWindowHeight;")
        appendLine("out vec4 masudResult;")
        if (child.isNotEmpty()) {
            appendLine("uniform highp sampler2D masudInput;")
            appendLine("uniform vec2 masudSize;")
            appendLine("vec4 masudSample(vec2 p) { return textureLod(masudInput, p / masudSize, 0.0); }")
        }
        appendLine(
            body.replace(skiaToken) {
                when (it.value) {
                    "main" -> "masudMain"
                    "half" -> "float"
                    else -> "vec${it.value.last()}"
                }
            },
        )
        // EGL 窗口的第 0 行在底部，离屏纹理的第 0 行在顶部。
        appendLine("void main() {")
        appendLine("    vec2 p = gl_FragCoord.xy;")
        appendLine("    if (masudWindowHeight > 0.0) p.y = masudWindowHeight - p.y;")
        appendLine("    masudResult = masudMain(p + masudOrigin);")
        appendLine("}")
    }
}
