package com.mhmdwaelanwr.keyviora

/** Static semantic color tokens from the V2 Figma design.
 * Not yet connected to the existing activity or accessibility overlay.
 */
internal data class MaterialPalette(
    val background: Int,
    val onBackground: Int,
    val surface: Int,
    val onSurfaceVariant: Int,
    val primary: Int,
    val onPrimary: Int,
    val primaryContainer: Int,
    val onPrimaryContainer: Int
) {
    companion object {
        val Light = MaterialPalette(
            0xFFF9F9FF.toInt(), 0xFF191B23.toInt(),
            0xFFE9EDF6.toInt(), 0xFF44474F.toInt(),
            0xFF405FAD.toInt(), 0xFFFFFFFF.toInt(),
            0xFFDCE5FF.toInt(), 0xFF142D63.toInt()
        )
        val Dark = MaterialPalette(
            0xFF141318.toInt(), 0xFFE5E1E9.toInt(),
            0xFF252832.toInt(), 0xFFC5C6D0.toInt(),
            0xFFB1C5FF.toInt(), 0xFF142D63.toInt(),
            0xFF293F78.toInt(), 0xFFDCE5FF.toInt()
        )
    }
}
