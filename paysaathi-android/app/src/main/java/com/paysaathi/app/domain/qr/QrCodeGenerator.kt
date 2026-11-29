package com.paysaathi.app.domain.qr

import java.nio.charset.StandardCharsets

data class QrCodeMatrix(
    val size: Int,
    val modules: BooleanArray,
) {
    operator fun get(x: Int, y: Int): Boolean {
        if (x !in 0 until size || y !in 0 until size) return false
        return modules[y * size + x]
    }

    fun toGrayscaleLuminance(
        quietZoneModules: Int = QrCodeGenerator.DEFAULT_QUIET_ZONE_MODULES,
        moduleSizePx: Int = 6,
    ): RenderedQrImage {
        val safeQuiet = quietZoneModules.coerceAtLeast(QrCodeGenerator.DEFAULT_QUIET_ZONE_MODULES)
        val safeModulePx = moduleSizePx.coerceAtLeast(1)
        val totalModules = size + safeQuiet * 2
        val dimensionPx = totalModules * safeModulePx
        val pixels = ByteArray(dimensionPx * dimensionPx) { 0xFF.toByte() }
        for (y in 0 until size) {
            for (x in 0 until size) {
                if (this[x, y]) {
                    val startX = (x + safeQuiet) * safeModulePx
                    val startY = (y + safeQuiet) * safeModulePx
                    for (dy in 0 until safeModulePx) {
                        val rowOffset = (startY + dy) * dimensionPx + startX
                        for (dx in 0 until safeModulePx) {
                            pixels[rowOffset + dx] = 0x00.toByte()
                        }
                    }
                }
            }
        }
        return RenderedQrImage(
            width = dimensionPx,
            height = dimensionPx,
            quietZoneModules = safeQuiet,
            moduleSizePx = safeModulePx,
            grayscalePixels = pixels,
        )
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is QrCodeMatrix) return false
        return size == other.size && modules.contentEquals(other.modules)
    }

    override fun hashCode(): Int = 31 * size + modules.contentHashCode()
}

data class RenderedQrImage(
    val width: Int,
    val height: Int,
    val quietZoneModules: Int,
    val moduleSizePx: Int,
    val grayscalePixels: ByteArray,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is RenderedQrImage) return false
        return width == other.width &&
            height == other.height &&
            quietZoneModules == other.quietZoneModules &&
            moduleSizePx == other.moduleSizePx &&
            grayscalePixels.contentEquals(other.grayscalePixels)
    }

    override fun hashCode(): Int {
        var result = width
        result = 31 * result + height
        result = 31 * result + quietZoneModules
        result = 31 * result + moduleSizePx
        result = 31 * result + grayscalePixels.contentHashCode()
        return result
    }
}

sealed interface QrCodeGenerationResult {
    data class Success(
        val matrix: QrCodeMatrix,
        val version: Int,
    ) : QrCodeGenerationResult

    data class Error(val message: String) : QrCodeGenerationResult
}

/**
 * Pure-Kotlin, completely offline ISO/IEC 18004 QR Code generator (Byte mode UTF-8,
 * Error Correction Level M, Versions 1..22 supporting up to 779 UTF-8 bytes).
 *
 * Requires zero network access or external libraries.
 */
object QrCodeGenerator {

    const val DEFAULT_QUIET_ZONE_MODULES = 4
    const val MAX_SUPPORTED_UTF8_BYTES = 779
    private const val MODE_BYTE = 0b0100
    private const val EC_LEVEL_M_FORMAT_BITS = 0b00

    private data class VersionEcSpec(
        val version: Int,
        val totalCodewords: Int,
        val ecCodewordsPerBlock: Int,
        val group1Blocks: Int,
        val group1DataCodewords: Int,
        val group2Blocks: Int,
        val group2DataCodewords: Int,
        val remainderBits: Int,
        val alignmentCoords: IntArray,
    ) {
        val totalDataCodewords: Int
            get() = group1Blocks * group1DataCodewords + group2Blocks * group2DataCodewords
    }

    // Exact ISO/IEC 18004 EC Level M specifications for Versions 1..22
    private val VERSION_SPECS = listOf(
        VersionEcSpec(1, 26, 10, 1, 16, 0, 0, 0, intArrayOf()),
        VersionEcSpec(2, 44, 16, 1, 28, 0, 0, 7, intArrayOf(6, 18)),
        VersionEcSpec(3, 70, 26, 1, 44, 0, 0, 7, intArrayOf(6, 22)),
        VersionEcSpec(4, 100, 18, 2, 32, 0, 0, 7, intArrayOf(6, 26)),
        VersionEcSpec(5, 134, 24, 2, 43, 0, 0, 7, intArrayOf(6, 30)),
        VersionEcSpec(6, 172, 16, 4, 27, 0, 0, 7, intArrayOf(6, 34)),
        VersionEcSpec(7, 196, 18, 4, 31, 0, 0, 0, intArrayOf(6, 22, 38)),
        VersionEcSpec(8, 242, 22, 2, 38, 2, 39, 0, intArrayOf(6, 24, 42)),
        VersionEcSpec(9, 292, 22, 3, 36, 2, 37, 0, intArrayOf(6, 26, 46)),
        VersionEcSpec(10, 346, 26, 4, 43, 1, 44, 0, intArrayOf(6, 28, 50)),
        VersionEcSpec(11, 404, 30, 1, 50, 4, 51, 0, intArrayOf(6, 30, 54)),
        VersionEcSpec(12, 466, 22, 6, 36, 2, 37, 0, intArrayOf(6, 32, 58)),
        VersionEcSpec(13, 532, 22, 8, 37, 1, 38, 0, intArrayOf(6, 34, 62)),
        VersionEcSpec(14, 581, 24, 4, 40, 5, 41, 3, intArrayOf(6, 26, 46, 66)),
        VersionEcSpec(15, 655, 24, 5, 41, 5, 42, 3, intArrayOf(6, 26, 48, 70)),
        VersionEcSpec(16, 733, 28, 7, 45, 3, 46, 3, intArrayOf(6, 26, 50, 74)),
        VersionEcSpec(17, 815, 28, 10, 46, 1, 47, 3, intArrayOf(6, 30, 54, 78)),
        VersionEcSpec(18, 901, 26, 9, 43, 4, 44, 3, intArrayOf(6, 30, 56, 82)),
        VersionEcSpec(19, 991, 26, 3, 44, 11, 45, 3, intArrayOf(6, 30, 58, 86)),
        VersionEcSpec(20, 1085, 26, 3, 41, 13, 42, 3, intArrayOf(6, 34, 62, 90)),
        VersionEcSpec(21, 1156, 26, 17, 42, 0, 0, 4, intArrayOf(6, 28, 50, 72, 94)),
        VersionEcSpec(22, 1258, 28, 17, 46, 0, 0, 4, intArrayOf(6, 26, 50, 74, 98)),
    )

    fun generate(content: String): QrCodeGenerationResult {
        if (content.isEmpty()) {
            return QrCodeGenerationResult.Error("Cannot generate a QR code for empty text.")
        }

        val payloadBytes = content.toByteArray(StandardCharsets.UTF_8)
        val spec = selectVersion(payloadBytes.size)
            ?: return QrCodeGenerationResult.Error(
                "Payment details are too long to fit inside a standard UPI QR code."
            )

        val dataCodewords = encodeByteDataCodewords(payloadBytes, spec)
        val finalBitStream = interleaveBlocksAndAppendRemainder(dataCodewords, spec)

        val size = 17 + 4 * spec.version
        val isFunction = BooleanArray(size * size)
        val baseModules = BooleanArray(size * size)

        drawFunctionPatterns(spec, size, baseModules, isFunction)
        placeCodewordBits(finalBitStream, size, baseModules, isFunction)

        // Evaluate all 8 mask patterns and select the lowest ISO/IEC 18004 penalty score
        var bestMask = 0
        var bestPenalty = Int.MAX_VALUE
        var bestModules = baseModules

        for (maskPattern in 0..7) {
            val candidate = baseModules.copyOf()
            applyMaskPattern(maskPattern, size, candidate, isFunction)
            drawFormatBits(maskPattern, size, candidate)
            val penalty = computePenaltyScore(size, candidate)
            if (penalty < bestPenalty) {
                bestPenalty = penalty
                bestMask = maskPattern
                bestModules = candidate
            }
        }

        // Ensure format bits match winning mask (already drawn on bestModules)
        if (bestMask < 0) return QrCodeGenerationResult.Error("QR encoding failed.")

        return QrCodeGenerationResult.Success(
            matrix = QrCodeMatrix(size = size, modules = bestModules),
            version = spec.version,
        )
    }

    private fun selectVersion(byteLength: Int): VersionEcSpec? {
        for (spec in VERSION_SPECS) {
            val charCountBits = if (spec.version <= 9) 8 else 16
            val requiredBits = 4 + charCountBits + byteLength * 8
            if (requiredBits <= spec.totalDataCodewords * 8) {
                return spec
            }
        }
        return null
    }

    private fun encodeByteDataCodewords(payloadBytes: ByteArray, spec: VersionEcSpec): IntArray {
        val totalDataBits = spec.totalDataCodewords * 8
        val bits = BitBuffer()

        // 1. Mode indicator (Byte = 0100)
        bits.appendBits(MODE_BYTE, 4)

        // 2. Character count indicator
        val countBitLen = if (spec.version <= 9) 8 else 16
        bits.appendBits(payloadBytes.size, countBitLen)

        // 3. UTF-8 byte data
        for (b in payloadBytes) {
            bits.appendBits(b.toInt() and 0xFF, 8)
        }

        // 4. Terminator (up to 4 zero bits)
        val terminatorBits = minOf(4, totalDataBits - bits.length)
        bits.appendBits(0, terminatorBits)

        // 5. Pad to byte boundary
        val alignBits = (8 - (bits.length % 8)) % 8
        bits.appendBits(0, alignBits)

        // 6. Alternate pad bytes 0xEC and 0x11
        val result = IntArray(spec.totalDataCodewords)
        val byteCountFromBits = bits.length / 8
        for (i in 0 until byteCountFromBits) {
            result[i] = bits.getByte(i)
        }
        var useEcPad = true
        for (i in byteCountFromBits until spec.totalDataCodewords) {
            result[i] = if (useEcPad) 0xEC else 0x11
            useEcPad = !useEcPad
        }
        return result
    }

    private fun interleaveBlocksAndAppendRemainder(
        dataCodewords: IntArray,
        spec: VersionEcSpec,
    ): BooleanArray {
        val totalBlocks = spec.group1Blocks + spec.group2Blocks
        val dataBlocks = ArrayList<IntArray>(totalBlocks)
        val ecBlocks = ArrayList<IntArray>(totalBlocks)
        val generatorPoly = reedSolomonGenerator(spec.ecCodewordsPerBlock)

        var offset = 0
        repeat(spec.group1Blocks) {
            val block = dataCodewords.copyOfRange(offset, offset + spec.group1DataCodewords)
            offset += spec.group1DataCodewords
            dataBlocks.add(block)
            ecBlocks.add(reedSolomonRemainder(block, generatorPoly))
        }
        repeat(spec.group2Blocks) {
            val block = dataCodewords.copyOfRange(offset, offset + spec.group2DataCodewords)
            offset += spec.group2DataCodewords
            dataBlocks.add(block)
            ecBlocks.add(reedSolomonRemainder(block, generatorPoly))
        }

        val totalBits = spec.totalCodewords * 8 + spec.remainderBits
        val out = BooleanArray(totalBits)
        var bitIdx = 0

        val maxDataBlockLen = maxOf(spec.group1DataCodewords, spec.group2DataCodewords)
        for (col in 0 until maxDataBlockLen) {
            for (block in dataBlocks) {
                if (col < block.size) {
                    val v = block[col]
                    for (b in 7 downTo 0) {
                        out[bitIdx++] = ((v ushr b) and 1) != 0
                    }
                }
            }
        }

        for (col in 0 until spec.ecCodewordsPerBlock) {
            for (ec in ecBlocks) {
                val v = ec[col]
                for (b in 7 downTo 0) {
                    out[bitIdx++] = ((v ushr b) and 1) != 0
                }
            }
        }

        // Remaining bits stay false (0)
        return out
    }

    private fun reedSolomonGenerator(degree: Int): IntArray {
        var poly = IntArray(degree)
        poly[degree - 1] = 1
        var root = 1
        for (i in 0 until degree) {
            for (j in 0 until degree) {
                poly[j] = gfMultiply(poly[j], root)
                if (j + 1 < degree) {
                    poly[j] = poly[j] xor poly[j + 1]
                }
            }
            root = gfMultiply(root, 0x02)
        }
        return poly
    }

    private fun reedSolomonRemainder(data: IntArray, divisor: IntArray): IntArray {
        val result = IntArray(divisor.size)
        for (b in data) {
            val factor = b xor result[0]
            System.arraycopy(result, 1, result, 0, result.size - 1)
            result[result.size - 1] = 0
            for (i in divisor.indices) {
                result[i] = result[i] xor gfMultiply(divisor[i], factor)
            }
        }
        return result
    }

    private fun gfMultiply(a: Int, b: Int): Int {
        var x = a
        var y = b
        var z = 0
        for (i in 7 downTo 0) {
            z = (z shl 1) xor ((z ushr 7) * 0x11D)
            if (((y ushr i) and 1) != 0) {
                z = z xor x
            }
        }
        return z
    }

    private fun drawFunctionPatterns(
        spec: VersionEcSpec,
        size: Int,
        modules: BooleanArray,
        isFunction: BooleanArray,
    ) {
        // Timing patterns
        for (i in 0 until size) {
            val dark = (i % 2) == 0
            setFunctionModule(size, modules, isFunction, 6, i, dark)
            setFunctionModule(size, modules, isFunction, i, 6, dark)
        }

        // Three finder patterns + 1-module white separators
        drawFinderPattern(size, modules, isFunction, 3, 3)
        drawFinderPattern(size, modules, isFunction, size - 4, 3)
        drawFinderPattern(size, modules, isFunction, 3, size - 4)

        // Alignment patterns (skip corners occupied by finder patterns)
        val coords = spec.alignmentCoords
        val n = coords.size
        for (i in 0 until n) {
            for (j in 0 until n) {
                if ((i == 0 && j == 0) || (i == 0 && j == n - 1) || (i == n - 1 && j == 0)) {
                    continue
                }
                drawAlignmentPattern(size, modules, isFunction, coords[i], coords[j])
            }
        }

        // Reserve format information cells (actual bits written after masking)
        for (i in 0..8) {
            if (i != 6) {
                setFunctionModule(size, modules, isFunction, 8, i, false)
                setFunctionModule(size, modules, isFunction, i, 8, false)
            }
        }
        for (i in size - 8 until size) {
            setFunctionModule(size, modules, isFunction, 8, i, false)
            setFunctionModule(size, modules, isFunction, i, 8, false)
        }
        // Dark module always at (8, size - 8)
        setFunctionModule(size, modules, isFunction, 8, size - 8, true)

        // Version info blocks for V >= 7
        if (spec.version >= 7) {
            drawVersionInfo(spec.version, size, modules, isFunction)
        }
    }

    private fun drawFinderPattern(
        size: Int,
        modules: BooleanArray,
        isFunction: BooleanArray,
        cx: Int,
        cy: Int,
    ) {
        for (dy in -4..4) {
            for (dx in -4..4) {
                val x = cx + dx
                val y = cy + dy
                if (x in 0 until size && y in 0 until size) {
                    val dist = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                    val dark = dist != 2 && dist != 4
                    setFunctionModule(size, modules, isFunction, x, y, dark)
                }
            }
        }
    }

    private fun drawAlignmentPattern(
        size: Int,
        modules: BooleanArray,
        isFunction: BooleanArray,
        cx: Int,
        cy: Int,
    ) {
        for (dy in -2..2) {
            for (dx in -2..2) {
                val dist = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                setFunctionModule(size, modules, isFunction, cx + dx, cy + dy, dist != 1)
            }
        }
    }

    private fun drawVersionInfo(
        version: Int,
        size: Int,
        modules: BooleanArray,
        isFunction: BooleanArray,
    ) {
        var rem = version
        for (i in 0 until 12) {
            rem = (rem shl 1) xor ((rem ushr 11) * 0x1F25)
        }
        val bits = (version shl 12) or rem

        for (i in 0 until 18) {
            val bit = ((bits ushr i) and 1) != 0
            val a = size - 11 + (i % 3)
            val b = i / 3
            setFunctionModule(size, modules, isFunction, a, b, bit)
            setFunctionModule(size, modules, isFunction, b, a, bit)
        }
    }

    private fun drawFormatBits(
        mask: Int,
        size: Int,
        modules: BooleanArray,
    ) {
        val data = (EC_LEVEL_M_FORMAT_BITS shl 3) or mask
        var rem = data
        for (i in 0 until 10) {
            rem = (rem shl 1) xor ((rem ushr 9) * 0x537)
        }
        val bits = ((data shl 10) or rem) xor 0x5412

        // First copy: bits 0..5 top-left vertical, 6..8 around (8,8), 9..14 top-left horizontal
        for (i in 0..5) {
            modules[i * size + 8] = getBit(bits, i)
        }
        modules[7 * size + 8] = getBit(bits, 6)
        modules[8 * size + 8] = getBit(bits, 7)
        modules[8 * size + 7] = getBit(bits, 8)
        for (i in 9..14) {
            modules[8 * size + (14 - i)] = getBit(bits, i)
        }

        // Second copy: bits 0..7 top-right horizontal, bits 8..14 bottom-left vertical
        for (i in 0..7) {
            modules[8 * size + (size - 1 - i)] = getBit(bits, i)
        }
        for (i in 8..14) {
            modules[(size - 15 + i) * size + 8] = getBit(bits, i)
        }
        // Always dark module
        modules[(size - 8) * size + 8] = true
    }

    private fun placeCodewordBits(
        dataBits: BooleanArray,
        size: Int,
        modules: BooleanArray,
        isFunction: BooleanArray,
    ) {
        var bitIndex = 0
        var right = size - 1
        while (right >= 1) {
            if (right == 6) right = 5
            for (vert in 0 until size) {
                val upward = ((right + 1) and 2) == 0
                val y = if (upward) size - 1 - vert else vert
                for (j in 0..1) {
                    val x = right - j
                    val idx = y * size + x
                    if (!isFunction[idx] && bitIndex < dataBits.size) {
                        modules[idx] = dataBits[bitIndex++]
                    }
                }
            }
            right -= 2
        }
    }

    private fun applyMaskPattern(
        mask: Int,
        size: Int,
        modules: BooleanArray,
        isFunction: BooleanArray,
    ) {
        for (y in 0 until size) {
            for (x in 0 until size) {
                val idx = y * size + x
                if (isFunction[idx]) continue
                val invert = when (mask) {
                    0 -> (x + y) % 2 == 0
                    1 -> y % 2 == 0
                    2 -> x % 3 == 0
                    3 -> (x + y) % 3 == 0
                    4 -> (x / 3 + y / 2) % 2 == 0
                    5 -> (x * y) % 2 + (x * y) % 3 == 0
                    6 -> ((x * y) % 2 + (x * y) % 3) % 2 == 0
                    7 -> ((x + y) % 2 + (x * y) % 3) % 2 == 0
                    else -> false
                }
                if (invert) {
                    modules[idx] = !modules[idx]
                }
            }
        }
    }

    private fun computePenaltyScore(size: Int, modules: BooleanArray): Int {
        var score = 0

        // Rule 1: 5+ same-colored consecutive modules in rows and columns
        for (y in 0 until size) {
            var runColor = false
            var runLen = 0
            for (x in 0 until size) {
                val color = modules[y * size + x]
                if (color == runColor) {
                    runLen++
                    if (runLen == 5) score += 3 else if (runLen > 5) score += 1
                } else {
                    runColor = color
                    runLen = 1
                }
            }
        }
        for (x in 0 until size) {
            var runColor = false
            var runLen = 0
            for (y in 0 until size) {
                val color = modules[y * size + x]
                if (color == runColor) {
                    runLen++
                    if (runLen == 5) score += 3 else if (runLen > 5) score += 1
                } else {
                    runColor = color
                    runLen = 1
                }
            }
        }

        // Rule 2: 2x2 blocks of same color
        for (y in 0 until size - 1) {
            for (x in 0 until size - 1) {
                val c = modules[y * size + x]
                if (c == modules[y * size + (x + 1)] &&
                    c == modules[(y + 1) * size + x] &&
                    c == modules[(y + 1) * size + (x + 1)]
                ) {
                    score += 3
                }
            }
        }

        // Rule 3: Finder-like 1:1:3:1:1 patterns (with 4 white before or after) in rows & columns
        for (y in 0 until size) {
            for (x in 0..size - 11) {
                if (matchesFinderPenaltyPatternRow(size, modules, x, y)) {
                    score += 40
                }
            }
        }
        for (x in 0 until size) {
            for (y in 0..size - 11) {
                if (matchesFinderPenaltyPatternCol(size, modules, x, y)) {
                    score += 40
                }
            }
        }

        // Rule 4: Proportion of dark modules
        var darkCount = 0
        for (m in modules) {
            if (m) darkCount++
        }
        val total = size * size
        val k = kotlin.math.abs(darkCount * 20 - total * 10) / total
        score += k * 10

        return score
    }

    private fun matchesFinderPenaltyPatternRow(
        size: Int,
        modules: BooleanArray,
        startX: Int,
        y: Int,
    ): Boolean {
        val rowOffset = y * size + startX
        val patternA = booleanArrayOf(true, false, true, true, true, false, true, false, false, false, false)
        val patternB = booleanArrayOf(false, false, false, false, true, false, true, true, true, false, true)
        var matchA = true
        var matchB = true
        for (i in 0 until 11) {
            val v = modules[rowOffset + i]
            if (v != patternA[i]) matchA = false
            if (v != patternB[i]) matchB = false
        }
        return matchA || matchB
    }

    private fun matchesFinderPenaltyPatternCol(
        size: Int,
        modules: BooleanArray,
        x: Int,
        startY: Int,
    ): Boolean {
        val patternA = booleanArrayOf(true, false, true, true, true, false, true, false, false, false, false)
        val patternB = booleanArrayOf(false, false, false, false, true, false, true, true, true, false, true)
        var matchA = true
        var matchB = true
        for (i in 0 until 11) {
            val v = modules[(startY + i) * size + x]
            if (v != patternA[i]) matchA = false
            if (v != patternB[i]) matchB = false
        }
        return matchA || matchB
    }

    private fun setFunctionModule(
        size: Int,
        modules: BooleanArray,
        isFunction: BooleanArray,
        x: Int,
        y: Int,
        isDark: Boolean,
    ) {
        val idx = y * size + x
        modules[idx] = isDark
        isFunction[idx] = true
    }

    private fun getBit(x: Int, bitIndex: Int): Boolean = ((x ushr bitIndex) and 1) != 0

    private class BitBuffer {
        private val bytes = ArrayList<Int>()
        var length: Int = 0
            private set

        fun appendBits(value: Int, bitCount: Int) {
            for (i in bitCount - 1 downTo 0) {
                val bit = (value ushr i) and 1
                val byteIdx = length / 8
                if (byteIdx >= bytes.size) {
                    bytes.add(0)
                }
                if (bit != 0) {
                    val shift = 7 - (length % 8)
                    bytes[byteIdx] = bytes[byteIdx] or (1 shl shift)
                }
                length++
            }
        }

        fun getByte(index: Int): Int = bytes[index]
    }
}
