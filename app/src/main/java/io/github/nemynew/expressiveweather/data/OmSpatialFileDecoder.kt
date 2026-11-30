package io.github.nemynew.expressiveweather.data

import kotlin.math.min

/**
 * Open-Meteo `.om` v3 空間データファイルから `wind_u_component_10m` / `wind_v_component_10m` を
 * 純粋 Kotlin（ネイティブライブラリ不要）で高速デコードするデコーダ。
 *
 * AWS Open Data S3 上の気象庁 MSM 5km メッシュ（505×481 = 242,905 地点、0.05°×0.0625°）を
 * 2 回の HTTP Range リクエスト（末尾メタ 10KB + u/v 圧縮データ約 198KB）のみで取得・展開できる。
 */
internal object OmSpatialFileDecoder {
    private const val TRAILER_SIZE = 24
    private const val LUT_CHUNK_COUNT = 64
    private const val COMPRESSION_PFOR_DELTA2D_INT16 = 0

    data class OmVariableHeader(
        val name: String,
        val rows: Int,
        val cols: Int,
        val chunkRows: Int,
        val chunkCols: Int,
        val scaleFactor: Float,
        val addOffset: Float,
        val lutOffset: Long,
        val lutSize: Int
    )

    data class OmWindMeta(
        val rows: Int,
        val cols: Int,
        val uHeader: OmVariableHeader,
        val vHeader: OmVariableHeader,
        val lutRangeStart: Long,
        val lutRangeEndExclusive: Long
    )

    data class OmVariableLayout(
        val name: String,
        val rows: Int,
        val cols: Int,
        val chunkRows: Int,
        val chunkCols: Int,
        val scaleFactor: Float,
        val addOffset: Float,
        val chunkOffsets: LongArray
    )

    data class OmWindRangePlan(
        val rows: Int,
        val cols: Int,
        val uLayout: OmVariableLayout,
        val vLayout: OmVariableLayout,
        val rangeStart: Long,
        val rangeEndExclusive: Long
    )

    data class OmWindSubGridPlan(
        val fullRows: Int,
        val fullCols: Int,
        val rowStart: Int,
        val rowEndExclusive: Int,
        val colStart: Int,
        val colEndExclusive: Int,
        val uLayout: OmVariableLayout,
        val vLayout: OmVariableLayout,
        val uRangeStart: Long,
        val uRangeEndExclusive: Long,
        val vRangeStart: Long,
        val vRangeEndExclusive: Long
    ) {
        val outRows: Int get() = rowEndExclusive - rowStart
        val outCols: Int get() = colEndExclusive - colStart
        val combinedStart: Long get() = min(uRangeStart, vRangeStart)
        val combinedEndExclusive: Long get() = kotlin.math.max(uRangeEndExclusive, vRangeEndExclusive)
    }

    data class OmMultiVarMeta(
        val rows: Int,
        val cols: Int,
        val headers: Map<String, OmVariableHeader>,
        val lutRangeStart: Long,
        val lutRangeEndExclusive: Long
    )

    data class OmMultiVarSubGridPlan(
        val fullRows: Int,
        val fullCols: Int,
        val rowStart: Int,
        val rowEndExclusive: Int,
        val colStart: Int,
        val colEndExclusive: Int,
        val layouts: Map<String, OmVariableLayout>,
        val ranges: Map<String, Pair<Long, Long>>
    ) {
        val outRows: Int get() = rowEndExclusive - rowStart
        val outCols: Int get() = colEndExclusive - colStart
        val combinedStart: Long get() = ranges.values.minOf { it.first }
        val combinedEndExclusive: Long get() = ranges.values.maxOf { it.second }
    }

    /**
     * ファイル末尾バッファから任意の変数セット（例: CAMS の pm2_5, pm10, ozone 等）のヘッダを解析する。
     */
    fun parseTailMetaForVariables(
        tailBytes: ByteArray,
        fileTotalLength: Long,
        variableNames: Set<String>
    ): OmMultiVarMeta? {
        if (variableNames.isEmpty() || tailBytes.size < TRAILER_SIZE || fileTotalLength < tailBytes.size) return null
        val tailBaseOffset = fileTotalLength - tailBytes.size
        val trailerPos = tailBytes.size - TRAILER_SIZE

        if (tailBytes[trailerPos] != 'O'.code.toByte() ||
            tailBytes[trailerPos + 1] != 'M'.code.toByte() ||
            (tailBytes[trailerPos + 2].toInt() and 0xFF) != 3
        ) {
            return null
        }

        val rootOffset = readU64LE(tailBytes, trailerPos + 8)
        val rootSize = readU64LE(tailBytes, trailerPos + 16).toInt()
        val rootLocal = (rootOffset - tailBaseOffset).toInt()
        if (rootLocal < 0 || rootSize < 8 || rootLocal + rootSize > tailBytes.size) return null

        val childCount = readU32LE(tailBytes, rootLocal + 4)
        if (childCount <= 0 || childCount > 512) return null
        val sizesPos = rootLocal + 8
        val offsetsPos = sizesPos + childCount * 8
        if (offsetsPos + childCount * 8 > rootLocal + rootSize) return null

        val found = LinkedHashMap<String, OmVariableHeader>()

        for (i in 0 until childCount) {
            val childSize = readU64LE(tailBytes, sizesPos + i * 8).toInt()
            val childOffset = readU64LE(tailBytes, offsetsPos + i * 8)
            val local = (childOffset - tailBaseOffset).toInt()
            if (local < 0 || childSize < 40 || local + childSize > tailBytes.size) continue

            val dataType = tailBytes[local].toInt() and 0xFF
            val compression = tailBytes[local + 1].toInt() and 0xFF
            val nameSize = readU16LE(tailBytes, local + 2)
            val varChildren = readU32LE(tailBytes, local + 4)
            if (dataType < 12 || compression != COMPRESSION_PFOR_DELTA2D_INT16) continue
            if (nameSize <= 0 || nameSize > childSize) continue

            val name = String(tailBytes, local + childSize - nameSize, nameSize, Charsets.UTF_8)
            if (name !in variableNames) continue

            val lutSize = readU64LE(tailBytes, local + 8).toInt()
            val lutOffset = readU64LE(tailBytes, local + 16)
            val dimCount = readU64LE(tailBytes, local + 24).toInt()
            if (dimCount != 2 || lutSize <= 0 || lutOffset < 0L) continue
            val scaleFactor = Float.fromBits(readU32LE(tailBytes, local + 32))
            val addOffset = Float.fromBits(readU32LE(tailBytes, local + 36))

            val dimsPos = local + 40 + varChildren * 16
            if (dimsPos + 32 > local + childSize) continue
            val rows = readU64LE(tailBytes, dimsPos).toInt()
            val cols = readU64LE(tailBytes, dimsPos + 8).toInt()
            val chunkRows = readU64LE(tailBytes, dimsPos + 16).toInt()
            val chunkCols = readU64LE(tailBytes, dimsPos + 24).toInt()
            if (rows <= 0 || cols <= 0 || chunkRows <= 0 || chunkCols <= 0) continue

            found[name] = OmVariableHeader(
                name = name,
                rows = rows,
                cols = cols,
                chunkRows = chunkRows,
                chunkCols = chunkCols,
                scaleFactor = scaleFactor,
                addOffset = addOffset,
                lutOffset = lutOffset,
                lutSize = lutSize
            )
        }

        if (found.isEmpty()) return null
        val first = found.values.first()
        if (found.values.any { it.rows != first.rows || it.cols != first.cols }) return null

        val lutStart = found.values.minOf { it.lutOffset }
        val lutEnd = found.values.maxOf { it.lutOffset + it.lutSize }
        if (lutEnd <= lutStart || lutEnd - lutStart > 512 * 1024L) return null

        return OmMultiVarMeta(
            rows = first.rows,
            cols = first.cols,
            headers = found,
            lutRangeStart = lutStart,
            lutRangeEndExclusive = lutEnd
        )
    }

    /**
     * 複数変数向けのサブグリッド取得プランを生成する。
     */
    fun buildMultiVarSubGridPlan(
        meta: OmMultiVarMeta,
        lutBytes: ByteArray,
        lutBytesBaseOffset: Long,
        rowStart: Int = 0,
        rowEndExclusive: Int = meta.rows,
        colStart: Int = 0,
        colEndExclusive: Int = meta.cols
    ): OmMultiVarSubGridPlan? {
        val r0 = rowStart.coerceIn(0, meta.rows - 1)
        val r1 = rowEndExclusive.coerceIn(r0 + 1, meta.rows)
        val c0 = colStart.coerceIn(0, meta.cols - 1)
        val c1 = colEndExclusive.coerceIn(c0 + 1, meta.cols)

        val layouts = LinkedHashMap<String, OmVariableLayout>(meta.headers.size)
        val ranges = LinkedHashMap<String, Pair<Long, Long>>(meta.headers.size)
        for ((name, header) in meta.headers) {
            val layout = decodeVariableLayout(header, lutBytes, lutBytesBaseOffset) ?: continue
            val range = computeByteRangeForWindow(layout, r0, r1, c0, c1) ?: continue
            if (range.second - range.first > 6 * 1024 * 1024L) continue
            layouts[name] = layout
            ranges[name] = range
        }
        if (layouts.isEmpty()) return null

        return OmMultiVarSubGridPlan(
            fullRows = meta.rows,
            fullCols = meta.cols,
            rowStart = r0,
            rowEndExclusive = r1,
            colStart = c0,
            colEndExclusive = c1,
            layouts = layouts,
            ranges = ranges
        )
    }

    /**
     * 指定変数のサブグリッドを物理値 FloatArray に展開する（欠損値 32767 は Float.NaN）。
     */
    fun decodeVariableSubGridFloats(
        layout: OmVariableLayout,
        rangeBytes: ByteArray,
        rangeStart: Long,
        rowStart: Int,
        rowEndExclusive: Int,
        colStart: Int,
        colEndExclusive: Int
    ): FloatArray? {
        val rows = layout.rows
        val cols = layout.cols
        val outRows = rowEndExclusive - rowStart
        val outCols = colEndExclusive - colStart
        val chunkRows = layout.chunkRows
        val chunkCols = layout.chunkCols
        val cChunks = (cols + chunkCols - 1) / chunkCols
        val cr0 = rowStart / chunkRows
        val cr1 = (rowEndExclusive - 1) / chunkRows
        val cc0 = colStart / chunkCols
        val cc1 = (colEndExclusive - 1) / chunkCols

        val out = FloatArray(outRows * outCols)
        val chunkBuf = IntArray(chunkRows * chunkCols)
        val invScale = if (layout.scaleFactor != 0f) 1f / layout.scaleFactor else 1f
        val addOffset = layout.addOffset

        for (cr in cr0..cr1) {
            val r0 = cr * chunkRows
            val r1 = min(r0 + chunkRows, rows)
            val h = r1 - r0
            val copyR0 = kotlin.math.max(r0, rowStart)
            val copyR1 = min(r1, rowEndExclusive)
            for (cc in cc0..cc1) {
                val c0 = cc * chunkCols
                val c1 = min(c0 + chunkCols, cols)
                val w = c1 - c0
                val count = h * w
                val ci = cr * cChunks + cc

                val startAbs = layout.chunkOffsets[ci]
                val endAbs = layout.chunkOffsets[ci + 1]
                val localStart = (startAbs - rangeStart).toInt()
                val localLen = (endAbs - startAbs).toInt()
                if (localStart < 0 || localLen <= 0 || localStart + localLen > rangeBytes.size) return null

                if (!pforDecode16Zigzag(rangeBytes, localStart, localLen, count, chunkBuf)) return null

                for (rr in 1 until h) {
                    val rowOff = rr * w
                    val prevOff = (rr - 1) * w
                    for (cc2 in 0 until w) {
                        val sum = (chunkBuf[rowOff + cc2] + chunkBuf[prevOff + cc2]).toShort().toInt()
                        chunkBuf[rowOff + cc2] = sum
                    }
                }

                val copyC0 = kotlin.math.max(c0, colStart)
                val copyC1 = min(c1, colEndExclusive)
                for (absR in copyR0 until copyR1) {
                    val rr = absR - r0
                    val dstRow = (absR - rowStart) * outCols + (copyC0 - colStart)
                    val srcRow = rr * w + (copyC0 - c0)
                    val span = copyC1 - copyC0
                    for (k in 0 until span) {
                        val raw = chunkBuf[srcRow + k]
                        out[dstRow + k] = if (raw == 32767) {
                            Float.NaN
                        } else {
                            (raw * invScale) - addOffset
                        }
                    }
                }
            }
        }
        return out
    }

    /**
     * ファイル末尾バッファ（例: 最後の 16〜32KB）から Trailer・ルート・u/v 変数ヘッダを解析する。
     * LUT が末尾バッファ内に収まらない大規模モデル（ECMWF / ICON-EU 等）でも確実にヘッダを取得できる。
     */
    fun parseTailMetaForWind(tailBytes: ByteArray, fileTotalLength: Long): OmWindMeta? {
        if (tailBytes.size < TRAILER_SIZE || fileTotalLength < tailBytes.size) return null
        val tailBaseOffset = fileTotalLength - tailBytes.size
        val trailerPos = tailBytes.size - TRAILER_SIZE

        if (tailBytes[trailerPos] != 'O'.code.toByte() ||
            tailBytes[trailerPos + 1] != 'M'.code.toByte() ||
            (tailBytes[trailerPos + 2].toInt() and 0xFF) != 3
        ) {
            return null
        }

        val rootOffset = readU64LE(tailBytes, trailerPos + 8)
        val rootSize = readU64LE(tailBytes, trailerPos + 16).toInt()
        val rootLocal = (rootOffset - tailBaseOffset).toInt()
        if (rootLocal < 0 || rootSize < 8 || rootLocal + rootSize > tailBytes.size) return null

        val childCount = readU32LE(tailBytes, rootLocal + 4)
        if (childCount <= 0 || childCount > 512) return null
        val sizesPos = rootLocal + 8
        val offsetsPos = sizesPos + childCount * 8
        if (offsetsPos + childCount * 8 > rootLocal + rootSize) return null

        var uHeader: OmVariableHeader? = null
        var vHeader: OmVariableHeader? = null

        for (i in 0 until childCount) {
            val childSize = readU64LE(tailBytes, sizesPos + i * 8).toInt()
            val childOffset = readU64LE(tailBytes, offsetsPos + i * 8)
            val local = (childOffset - tailBaseOffset).toInt()
            if (local < 0 || childSize < 40 || local + childSize > tailBytes.size) continue

            val dataType = tailBytes[local].toInt() and 0xFF
            val compression = tailBytes[local + 1].toInt() and 0xFF
            val nameSize = readU16LE(tailBytes, local + 2)
            val varChildren = readU32LE(tailBytes, local + 4)
            if (dataType < 12 || compression != COMPRESSION_PFOR_DELTA2D_INT16) continue
            if (nameSize <= 0 || nameSize > childSize) continue

            val name = String(tailBytes, local + childSize - nameSize, nameSize, Charsets.UTF_8)
            if (name != "wind_u_component_10m" && name != "wind_v_component_10m") continue

            val lutSize = readU64LE(tailBytes, local + 8).toInt()
            val lutOffset = readU64LE(tailBytes, local + 16)
            val dimCount = readU64LE(tailBytes, local + 24).toInt()
            if (dimCount != 2 || lutSize <= 0 || lutOffset < 0L) continue
            val scaleFactor = Float.fromBits(readU32LE(tailBytes, local + 32))
            val addOffset = Float.fromBits(readU32LE(tailBytes, local + 36))

            val dimsPos = local + 40 + varChildren * 16
            if (dimsPos + 32 > local + childSize) continue
            val rows = readU64LE(tailBytes, dimsPos).toInt()
            val cols = readU64LE(tailBytes, dimsPos + 8).toInt()
            val chunkRows = readU64LE(tailBytes, dimsPos + 16).toInt()
            val chunkCols = readU64LE(tailBytes, dimsPos + 24).toInt()
            if (rows <= 0 || cols <= 0 || chunkRows <= 0 || chunkCols <= 0) continue

            val header = OmVariableHeader(
                name = name,
                rows = rows,
                cols = cols,
                chunkRows = chunkRows,
                chunkCols = chunkCols,
                scaleFactor = scaleFactor,
                addOffset = addOffset,
                lutOffset = lutOffset,
                lutSize = lutSize
            )
            if (name == "wind_u_component_10m") uHeader = header else vHeader = header
        }

        val u = uHeader ?: return null
        val v = vHeader ?: return null
        if (u.rows != v.rows || u.cols != v.cols) return null

        val lutStart = min(u.lutOffset, v.lutOffset)
        val lutEnd = kotlin.math.max(u.lutOffset + u.lutSize, v.lutOffset + v.lutSize)
        if (lutEnd <= lutStart || lutEnd - lutStart > 512 * 1024L) return null

        return OmWindMeta(
            rows = u.rows,
            cols = u.cols,
            uHeader = u,
            vHeader = v,
            lutRangeStart = lutStart,
            lutRangeEndExclusive = lutEnd
        )
    }

    /**
     * LUT バイト列をデコードし、指定された行・列ウィンドウ [rowStart, rowEndExclusive) × [colStart, colEndExclusive)
     * だけを復号するための最小バイト範囲プランを生成する。
     */
    fun buildSubGridPlan(
        meta: OmWindMeta,
        lutBytes: ByteArray,
        lutBytesBaseOffset: Long,
        rowStart: Int = 0,
        rowEndExclusive: Int = meta.rows,
        colStart: Int = 0,
        colEndExclusive: Int = meta.cols
    ): OmWindSubGridPlan? {
        val r0 = rowStart.coerceIn(0, meta.rows - 1)
        val r1 = rowEndExclusive.coerceIn(r0 + 1, meta.rows)
        val c0 = colStart.coerceIn(0, meta.cols - 1)
        val c1 = colEndExclusive.coerceIn(c0 + 1, meta.cols)

        val uLayout = decodeVariableLayout(meta.uHeader, lutBytes, lutBytesBaseOffset) ?: return null
        val vLayout = decodeVariableLayout(meta.vHeader, lutBytes, lutBytesBaseOffset) ?: return null

        val (uStart, uEnd) = computeByteRangeForWindow(uLayout, r0, r1, c0, c1) ?: return null
        val (vStart, vEnd) = computeByteRangeForWindow(vLayout, r0, r1, c0, c1) ?: return null
        if (uEnd - uStart > 6 * 1024 * 1024L || vEnd - vStart > 6 * 1024 * 1024L) return null

        return OmWindSubGridPlan(
            fullRows = meta.rows,
            fullCols = meta.cols,
            rowStart = r0,
            rowEndExclusive = r1,
            colStart = c0,
            colEndExclusive = c1,
            uLayout = uLayout,
            vLayout = vLayout,
            uRangeStart = uStart,
            uRangeEndExclusive = uEnd,
            vRangeStart = vStart,
            vRangeEndExclusive = vEnd
        )
    }

    private fun decodeVariableLayout(
        header: OmVariableHeader,
        lutBytes: ByteArray,
        lutBytesBaseOffset: Long
    ): OmVariableLayout? {
        val lutLocal = (header.lutOffset - lutBytesBaseOffset).toInt()
        if (lutLocal < 0 || lutLocal + header.lutSize > lutBytes.size) return null
        val rChunks = (header.rows + header.chunkRows - 1) / header.chunkRows
        val cChunks = (header.cols + header.chunkCols - 1) / header.chunkCols
        val totalChunks = rChunks * cChunks
        val offsets = decodeLut64(lutBytes, lutLocal, header.lutSize, totalChunks) ?: return null
        return OmVariableLayout(
            name = header.name,
            rows = header.rows,
            cols = header.cols,
            chunkRows = header.chunkRows,
            chunkCols = header.chunkCols,
            scaleFactor = header.scaleFactor,
            addOffset = header.addOffset,
            chunkOffsets = offsets
        )
    }

    private fun computeByteRangeForWindow(
        layout: OmVariableLayout,
        rowStart: Int,
        rowEndExclusive: Int,
        colStart: Int,
        colEndExclusive: Int
    ): Pair<Long, Long>? {
        val cChunks = (layout.cols + layout.chunkCols - 1) / layout.chunkCols
        val cr0 = rowStart / layout.chunkRows
        val cr1 = (rowEndExclusive - 1) / layout.chunkRows
        val cc0 = colStart / layout.chunkCols
        val cc1 = (colEndExclusive - 1) / layout.chunkCols
        val firstChunk = cr0 * cChunks + cc0
        val lastChunk = cr1 * cChunks + cc1
        if (firstChunk < 0 || lastChunk + 1 >= layout.chunkOffsets.size) return null
        val start = layout.chunkOffsets[firstChunk]
        val end = layout.chunkOffsets[lastChunk + 1]
        if (end <= start) return null
        return start to end
    }

    /**
     * ファイル末尾バッファ（例: 最後の 12KB）から Trailer・ルート・u/v メタデータ・LUT を解析し、
     * 1 回の HTTP Range 取得で読み出せる u/v 圧縮データ範囲を返す。
     */
    fun parseTailForWind(tailBytes: ByteArray, fileTotalLength: Long): OmWindRangePlan? {
        val meta = parseTailMetaForWind(tailBytes, fileTotalLength) ?: return null
        val tailBaseOffset = fileTotalLength - tailBytes.size
        val sub = buildSubGridPlan(meta, tailBytes, tailBaseOffset) ?: return null
        val rangeStart = sub.combinedStart
        val rangeEnd = sub.combinedEndExclusive
        if (rangeEnd <= rangeStart || rangeEnd - rangeStart > 4 * 1024 * 1024L) return null

        return OmWindRangePlan(
            rows = sub.fullRows,
            cols = sub.fullCols,
            uLayout = sub.uLayout,
            vLayout = sub.vLayout,
            rangeStart = rangeStart,
            rangeEndExclusive = rangeEnd
        )
    }

    /**
     * 取得済み圧縮バイト列から全格子点の (uDeciMs, vDeciMs) を 0.1 m/s 固定小数点 ShortArray へ展開する。
     */
    fun decodeWindDeciMs(
        plan: OmWindRangePlan,
        rangeBytes: ByteArray
    ): Pair<ShortArray, ShortArray>? {
        val uArr = decodeVariableSubGridDeciMs(
            layout = plan.uLayout,
            rangeBytes = rangeBytes,
            rangeStart = plan.rangeStart,
            rowStart = 0,
            rowEndExclusive = plan.rows,
            colStart = 0,
            colEndExclusive = plan.cols
        ) ?: return null
        val vArr = decodeVariableSubGridDeciMs(
            layout = plan.vLayout,
            rangeBytes = rangeBytes,
            rangeStart = plan.rangeStart,
            rowStart = 0,
            rowEndExclusive = plan.rows,
            colStart = 0,
            colEndExclusive = plan.cols
        ) ?: return null
        return uArr to vArr
    }

    /**
     * サブグリッドプランに基づき、対象チャンクのみを高速復号して (uDeciMs, vDeciMs) を返す。
     */
    fun decodeSubGridWindDeciMs(
        plan: OmWindSubGridPlan,
        uBytes: ByteArray,
        uBytesBaseOffset: Long,
        vBytes: ByteArray,
        vBytesBaseOffset: Long
    ): Pair<ShortArray, ShortArray>? {
        val uArr = decodeVariableSubGridDeciMs(
            layout = plan.uLayout,
            rangeBytes = uBytes,
            rangeStart = uBytesBaseOffset,
            rowStart = plan.rowStart,
            rowEndExclusive = plan.rowEndExclusive,
            colStart = plan.colStart,
            colEndExclusive = plan.colEndExclusive
        ) ?: return null
        val vArr = decodeVariableSubGridDeciMs(
            layout = plan.vLayout,
            rangeBytes = vBytes,
            rangeStart = vBytesBaseOffset,
            rowStart = plan.rowStart,
            rowEndExclusive = plan.rowEndExclusive,
            colStart = plan.colStart,
            colEndExclusive = plan.colEndExclusive
        ) ?: return null
        return uArr to vArr
    }

    private fun decodeVariableSubGridDeciMs(
        layout: OmVariableLayout,
        rangeBytes: ByteArray,
        rangeStart: Long,
        rowStart: Int,
        rowEndExclusive: Int,
        colStart: Int,
        colEndExclusive: Int
    ): ShortArray? {
        val rows = layout.rows
        val cols = layout.cols
        val outRows = rowEndExclusive - rowStart
        val outCols = colEndExclusive - colStart
        val chunkRows = layout.chunkRows
        val chunkCols = layout.chunkCols
        val cChunks = (cols + chunkCols - 1) / chunkCols
        val cr0 = rowStart / chunkRows
        val cr1 = (rowEndExclusive - 1) / chunkRows
        val cc0 = colStart / chunkCols
        val cc1 = (colEndExclusive - 1) / chunkCols

        val out = ShortArray(outRows * outCols)
        val chunkBuf = IntArray(chunkRows * chunkCols)
        val isExactDeciScale = kotlin.math.abs(layout.scaleFactor - 10f) < 1e-4f && kotlin.math.abs(layout.addOffset) < 1e-4f
        val invScale = if (layout.scaleFactor != 0f) 10f / layout.scaleFactor else 1f
        val addDeci = layout.addOffset * 10f

        for (cr in cr0..cr1) {
            val r0 = cr * chunkRows
            val r1 = min(r0 + chunkRows, rows)
            val h = r1 - r0
            val copyR0 = kotlin.math.max(r0, rowStart)
            val copyR1 = min(r1, rowEndExclusive)
            for (cc in cc0..cc1) {
                val c0 = cc * chunkCols
                val c1 = min(c0 + chunkCols, cols)
                val w = c1 - c0
                val count = h * w
                val ci = cr * cChunks + cc

                val startAbs = layout.chunkOffsets[ci]
                val endAbs = layout.chunkOffsets[ci + 1]
                val localStart = (startAbs - rangeStart).toInt()
                val localLen = (endAbs - startAbs).toInt()
                if (localStart < 0 || localLen <= 0 || localStart + localLen > rangeBytes.size) return null

                if (!pforDecode16Zigzag(rangeBytes, localStart, localLen, count, chunkBuf)) return null

                // 2D デルタ復号（行方向累積和、16-bit 符号付きラップアラウンド）
                for (rr in 1 until h) {
                    val rowOff = rr * w
                    val prevOff = (rr - 1) * w
                    for (cc2 in 0 until w) {
                        val sum = (chunkBuf[rowOff + cc2] + chunkBuf[prevOff + cc2]).toShort().toInt()
                        chunkBuf[rowOff + cc2] = sum
                    }
                }

                val copyC0 = kotlin.math.max(c0, colStart)
                val copyC1 = min(c1, colEndExclusive)
                for (absR in copyR0 until copyR1) {
                    val rr = absR - r0
                    val dstRow = (absR - rowStart) * outCols + (copyC0 - colStart)
                    val srcRow = rr * w + (copyC0 - c0)
                    val span = copyC1 - copyC0
                    for (k in 0 until span) {
                        val raw = chunkBuf[srcRow + k]
                        out[dstRow + k] = if (raw == 32767) {
                            0
                        } else if (isExactDeciScale) {
                            raw.toShort()
                        } else {
                            ((raw * invScale) - addDeci).toInt().coerceIn(-32000, 32000).toShort()
                        }
                    }
                }
            }
        }
        return out
    }

    internal fun decodeLut64(
        buf: ByteArray,
        lutOffset: Int,
        lutSize: Int,
        totalChunks: Int
    ): LongArray? {
        val totalEntries = totalChunks + 1
        val nLutChunks = (totalEntries + LUT_CHUNK_COUNT - 1) / LUT_CHUNK_COUNT
        if (nLutChunks <= 0 || lutSize < nLutChunks) return null
        val lutChunkLen = lutSize / nLutChunks
        val result = LongArray(totalEntries)
        var outPos = 0

        for (lc in 0 until nLutChunks) {
            val count = min((lc + 1) * LUT_CHUNK_COUNT, totalEntries) - lc * LUT_CHUNK_COUNT
            val start = lutOffset + lc * lutChunkLen
            val decoded = pforDecode64Delta(buf, start, lutChunkLen, count) ?: return null
            System.arraycopy(decoded, 0, result, outPos, count)
            outPos += count
        }
        return result
    }

    /**
     * 16-bit ZigZag Delta PFor デコーダ（`om_pfor_decode(bits=16, zigzag=true)` 互換）
     */
    internal fun pforDecode16Zigzag(
        buf: ByteArray,
        offset: Int,
        length: Int,
        count: Int,
        out: IntArray
    ): Boolean {
        if (count <= 0) return true
        val endLimit = offset + length
        if (endLimit > buf.size) return false

        val seedPair = readSeed(buf, offset, endLimit, 16) ?: return false
        var start = seedPair.first.toInt() and 0xFFFF
        var pos = seedPair.second
        out[0] = start.toShort().toInt()
        var outIdx = 1
        var rem = count - 1

        val blockVals = IntArray(128)
        val exVals = IntArray(128)
        val exIdx = IntArray(128)

        while (rem > 0) {
            val n = min(128, rem)
            if (pos >= endLimit) return false
            val hdr = buf[pos++].toInt() and 0xFF
            val b = hdr and 63

            if ((hdr and 0xC0) == 0xC0) {
                val nb = (b + 7) / 8
                if (pos + nb > endLimit) return false
                var u = 0
                for (k in 0 until nb) u = u or ((buf[pos + k].toInt() and 0xFF) shl (8 * k))
                pos += nb
                if (b < 16) u = u and ((1 shl b) - 1)
                for (i in 0 until n) blockVals[i] = u
            } else if ((hdr and 0x40) == 0) {
                if ((hdr and 0x80) != 0) {
                    if (pos >= endLimit) return false
                    val bx = buf[pos++].toInt() and 0xFF
                    val bmBytes = (n + 7) / 8
                    if (pos + bmBytes > endLimit) return false
                    var exCount = 0
                    for (i in 0 until n) {
                        if (((buf[pos + (i ushr 3)].toInt() ushr (i and 7)) and 1) != 0) {
                            exIdx[exCount++] = i
                        }
                    }
                    pos += bmBytes
                    pos = bitUnpackScalarInt(buf, pos, endLimit, exCount, bx, exVals)
                    if (pos < 0) return false
                    pos = if (n == 128) {
                        bitUnpack128v16(buf, pos, endLimit, b, blockVals)
                    } else {
                        bitUnpackScalarInt(buf, pos, endLimit, n, b, blockVals)
                    }
                    if (pos < 0) return false
                    for (k in 0 until exCount) {
                        val idx = exIdx[k]
                        blockVals[idx] = (blockVals[idx] + (exVals[k] shl b)) and 0xFFFF
                    }
                } else {
                    pos = if (n == 128) {
                        bitUnpack128v16(buf, pos, endLimit, b, blockVals)
                    } else {
                        bitUnpackScalarInt(buf, pos, endLimit, n, b, blockVals)
                    }
                    if (pos < 0) return false
                }
            } else {
                if (pos >= endLimit) return false
                val bx = buf[pos++].toInt() and 0xFF
                pos = if (n == 128) {
                    bitUnpack128v16(buf, pos, endLimit, b, blockVals)
                } else {
                    bitUnpackScalarInt(buf, pos, endLimit, n, b, blockVals)
                }
                if (pos < 0) return false
                pos = vbDecodeInt(buf, pos, endLimit, bx, 16, exVals)
                if (pos < 0 || pos + bx > endLimit) return false
                for (k in 0 until bx) {
                    val pIdx = buf[pos + k].toInt() and 0xFF
                    if (pIdx >= n) return false
                    blockVals[pIdx] = (blockVals[pIdx] or (exVals[k] shl b)) and 0xFFFF
                }
                pos += bx
            }

            for (i in 0 until n) {
                val u = blockVals[i]
                val dz = (u ushr 1) xor -(u and 1)
                start = (start + dz) and 0xFFFF
                out[outIdx++] = start.toShort().toInt()
            }
            rem -= n
        }
        return true
    }

    /**
     * 64-bit Delta PFor デコーダ（`om_pfor_decode(bits=64, zigzag=false)` 互換、LUT 展開用）
     */
    internal fun pforDecode64Delta(
        buf: ByteArray,
        offset: Int,
        length: Int,
        count: Int
    ): LongArray? {
        if (count <= 0) return LongArray(0)
        val endLimit = offset + length
        if (endLimit > buf.size) return null

        val seedPair = readSeed(buf, offset, endLimit, 64) ?: return null
        var start = seedPair.first
        var pos = seedPair.second
        val out = LongArray(count)
        out[0] = start
        var outIdx = 1
        var rem = count - 1

        val blockVals = LongArray(128)
        val exVals = LongArray(128)
        val exIdx = IntArray(128)

        while (rem > 0) {
            val n = min(128, rem)
            if (pos >= endLimit) return null
            val hdr = buf[pos++].toInt() and 0xFF
            var b = hdr and 63

            if ((hdr and 0xC0) == 0xC0) {
                if (b == 63) b = 64
                val nb = (b + 7) / 8
                if (pos + nb > endLimit) return null
                var u = 0L
                for (k in 0 until nb) u = u or ((buf[pos + k].toLong() and 0xFFL) shl (8 * k))
                pos += nb
                if (b < 64) u = u and ((1L shl b) - 1L)
                for (i in 0 until n) blockVals[i] = u
            } else if ((hdr and 0x40) == 0) {
                if ((hdr and 0x80) != 0) {
                    if (pos >= endLimit) return null
                    val bx = buf[pos++].toInt() and 0xFF
                    val bmBytes = (n + 7) / 8
                    if (pos + bmBytes > endLimit) return null
                    var exCount = 0
                    for (i in 0 until n) {
                        if (((buf[pos + (i ushr 3)].toInt() ushr (i and 7)) and 1) != 0) {
                            exIdx[exCount++] = i
                        }
                    }
                    pos += bmBytes
                    pos = bitUnpackScalarLong(buf, pos, endLimit, exCount, bx, exVals)
                    if (pos < 0) return null
                    pos = bitUnpackScalarLong(buf, pos, endLimit, n, b, blockVals)
                    if (pos < 0) return null
                    for (k in 0 until exCount) {
                        val idx = exIdx[k]
                        blockVals[idx] = blockVals[idx] + (exVals[k] shl b)
                    }
                } else {
                    if (b == 63) b = 64
                    pos = bitUnpackScalarLong(buf, pos, endLimit, n, b, blockVals)
                    if (pos < 0) return null
                }
            } else {
                if (pos >= endLimit) return null
                val bx = buf[pos++].toInt() and 0xFF
                pos = bitUnpackScalarLong(buf, pos, endLimit, n, b, blockVals)
                if (pos < 0) return null
                pos = vbDecodeLong(buf, pos, endLimit, bx, exVals)
                if (pos < 0 || pos + bx > endLimit) return null
                for (k in 0 until bx) {
                    val pIdx = buf[pos + k].toInt() and 0xFF
                    if (pIdx >= n) return null
                    blockVals[pIdx] = blockVals[pIdx] or (exVals[k] shl b)
                }
                pos += bx
            }

            for (i in 0 until n) {
                start += blockVals[i]
                out[outIdx++] = start
            }
            rem -= n
        }
        return out
    }

    private fun readSeed(buf: ByteArray, pos: Int, endLimit: Int, bits: Int): Pair<Long, Int>? {
        if (pos >= endLimit) return null
        val h = buf[pos].toInt() and 0xFF
        var bytes = 1
        if (bits != 8) {
            var mask = 128
            while (mask != 0 && (h and mask) != 0) {
                bytes++
                mask = mask ushr 1
            }
            if (bits < 64 && bytes > 5) return null
        }
        if (pos + bytes > endLimit) return null
        val v: Long = when {
            bytes == 1 -> h.toLong()
            bytes == 2 || bytes == 4 || bytes == 8 -> {
                var acc = (h and (255 ushr bytes)).toLong()
                for (i in 1 until bytes) acc = (acc shl 8) or (buf[pos + i].toLong() and 0xFFL)
                acc
            }
            bytes == 7 -> {
                var acc = ((h and 1).toLong() shl 48) or
                    ((buf[pos + 1].toLong() and 0xFFL) shl 32) or
                    ((buf[pos + 2].toLong() and 0xFFL) shl 40)
                for (i in 0 until 4) acc = acc or ((buf[pos + 3 + i].toLong() and 0xFFL) shl (8 * i))
                acc
            }
            bytes == 6 -> {
                var acc = ((((h and 3) shl 8) or (buf[pos + 1].toInt() and 0xFF)).toLong() shl 32)
                for (i in 0 until 4) acc = acc or ((buf[pos + 2 + i].toLong() and 0xFFL) shl (8 * i))
                acc
            }
            else -> {
                var acc = 0L
                for (i in 1 until bytes) acc = acc or ((buf[pos + i].toLong() and 0xFFL) shl (8 * (i - 1)))
                if (bytes < 9) {
                    acc = acc or ((h and (255 ushr bytes)).toLong() shl (8 * (bytes - 1)))
                }
                acc
            }
        }
        return v to (pos + bytes)
    }

    private fun bitUnpack128v16(
        buf: ByteArray,
        pos: Int,
        endLimit: Int,
        b: Int,
        out: IntArray
    ): Int {
        if (b == 0) {
            for (i in 0 until 128) out[i] = 0
            return pos
        }
        val bytesNeeded = 16 * b
        if (pos + bytesNeeded > endLimit) return -1
        val mask = (1 shl b) - 1

        // 8 並列 16-bit レーンを 64-bit スライディングビットバッファで高速展開
        for (lane in 0 until 8) {
            var wordIdx = 0
            var acc = 0L
            var accBits = 0
            for (j in 0 until 16) {
                while (accBits < b) {
                    val off = pos + ((wordIdx * 8 + lane) shl 1)
                    val u16 = ((buf[off].toInt() and 0xFF) or ((buf[off + 1].toInt() and 0xFF) shl 8)).toLong()
                    acc = acc or (u16 shl accBits)
                    accBits += 16
                    wordIdx++
                }
                out[(j shl 3) + lane] = (acc.toInt() and mask)
                acc = acc ushr b
                accBits -= b
            }
        }
        return pos + bytesNeeded
    }

    private fun bitUnpackScalarInt(
        buf: ByteArray,
        pos: Int,
        endLimit: Int,
        n: Int,
        b: Int,
        out: IntArray
    ): Int {
        if (b == 0) {
            for (i in 0 until n) out[i] = 0
            return pos
        }
        val bytesNeeded = (n * b + 7) / 8
        if (pos + bytesNeeded > endLimit) return -1
        val mask = if (b >= 32) -1 else (1 shl b) - 1
        var bitPos = 0
        for (i in 0 until n) {
            val byteIdx = pos + (bitPos ushr 3)
            val shift = bitPos and 7
            val need = (shift + b + 7) ushr 3
            var v = 0L
            for (k in 0 until need) {
                v = v or ((buf[byteIdx + k].toLong() and 0xFFL) shl (8 * k))
            }
            out[i] = ((v ushr shift).toInt()) and mask
            bitPos += b
        }
        return pos + bytesNeeded
    }

    private fun bitUnpackScalarLong(
        buf: ByteArray,
        pos: Int,
        endLimit: Int,
        n: Int,
        b: Int,
        out: LongArray
    ): Int {
        if (b == 0) {
            for (i in 0 until n) out[i] = 0L
            return pos
        }
        val bytesNeeded = (n * b + 7) / 8
        if (pos + bytesNeeded > endLimit) return -1
        val mask = if (b >= 64) -1L else (1L shl b) - 1L
        var bitPos = 0
        for (i in 0 until n) {
            val byteIdx = pos + (bitPos ushr 3)
            val shift = bitPos and 7
            var v = 0L
            var bitsRead = 0
            var k = 0
            while (bitsRead < b) {
                val cur = buf[byteIdx + k].toLong() and 0xFFL
                if (k == 0) {
                    v = cur ushr shift
                    bitsRead = 8 - shift
                } else {
                    v = v or (cur shl bitsRead)
                    bitsRead += 8
                }
                k++
            }
            out[i] = v and mask
            bitPos += b
        }
        return pos + bytesNeeded
    }

    private fun vbDecodeInt(
        buf: ByteArray,
        startPos: Int,
        endLimit: Int,
        count: Int,
        bits: Int,
        out: IntArray
    ): Int {
        var pos = startPos
        if (pos >= endLimit) return -1
        if ((buf[pos].toInt() and 0xFF) == 255) {
            pos++
            val nb = bits / 8
            if (pos + count * nb > endLimit) return -1
            for (i in 0 until count) {
                var v = 0
                for (k in 0 until nb) v = v or ((buf[pos + k].toInt() and 0xFF) shl (8 * k))
                pos += nb
                out[i] = v
            }
            return pos
        }
        for (i in 0 until count) {
            if (pos >= endLimit) return -1
            val x = buf[pos++].toInt() and 0xFF
            out[i] = when {
                x < 177 -> x
                x < 241 -> {
                    if (pos >= endLimit) return -1
                    val b1 = buf[pos++].toInt() and 0xFF
                    ((x shl 8) + b1) + (177 - (177 shl 8))
                }
                x < 249 -> {
                    if (pos + 2 > endLimit) return -1
                    val lo = (buf[pos].toInt() and 0xFF) or ((buf[pos + 1].toInt() and 0xFF) shl 8)
                    pos += 2
                    lo + ((x - 241) shl 16) + 16561
                }
                else -> {
                    val nb = 3 + (x - 249)
                    if (nb > 4 || pos + nb > endLimit) return -1
                    var v = 0
                    for (k in 0 until nb) v = v or ((buf[pos + k].toInt() and 0xFF) shl (8 * k))
                    pos += nb
                    v
                }
            }
        }
        return pos
    }

    private fun vbDecodeLong(
        buf: ByteArray,
        startPos: Int,
        endLimit: Int,
        count: Int,
        out: LongArray
    ): Int {
        var pos = startPos
        if (pos >= endLimit) return -1
        if ((buf[pos].toInt() and 0xFF) == 255) {
            pos++
            if (pos + count * 8 > endLimit) return -1
            for (i in 0 until count) {
                out[i] = readU64LE(buf, pos)
                pos += 8
            }
            return pos
        }
        for (i in 0 until count) {
            if (pos >= endLimit) return -1
            val x = buf[pos++].toInt() and 0xFF
            out[i] = when {
                x < 177 -> x.toLong()
                x < 241 -> {
                    if (pos >= endLimit) return -1
                    val b1 = buf[pos++].toInt() and 0xFF
                    (((x shl 8) + b1) + (177 - (177 shl 8))).toLong()
                }
                x < 249 -> {
                    if (pos + 2 > endLimit) return -1
                    val lo = (buf[pos].toInt() and 0xFF) or ((buf[pos + 1].toInt() and 0xFF) shl 8)
                    pos += 2
                    (lo + ((x - 241) shl 16) + 16561).toLong()
                }
                else -> {
                    val nb = 3 + (x - 249)
                    if (nb > 8 || pos + nb > endLimit) return -1
                    var v = 0L
                    for (k in 0 until nb) v = v or ((buf[pos + k].toLong() and 0xFFL) shl (8 * k))
                    pos += nb
                    v
                }
            }
        }
        return pos
    }

    private fun readU16LE(b: ByteArray, off: Int): Int =
        (b[off].toInt() and 0xFF) or ((b[off + 1].toInt() and 0xFF) shl 8)

    private fun readU32LE(b: ByteArray, off: Int): Int =
        (b[off].toInt() and 0xFF) or
            ((b[off + 1].toInt() and 0xFF) shl 8) or
            ((b[off + 2].toInt() and 0xFF) shl 16) or
            ((b[off + 3].toInt() and 0xFF) shl 24)

    private fun readU64LE(b: ByteArray, off: Int): Long =
        (b[off].toLong() and 0xFFL) or
            ((b[off + 1].toLong() and 0xFFL) shl 8) or
            ((b[off + 2].toLong() and 0xFFL) shl 16) or
            ((b[off + 3].toLong() and 0xFFL) shl 24) or
            ((b[off + 4].toLong() and 0xFFL) shl 32) or
            ((b[off + 5].toLong() and 0xFFL) shl 40) or
            ((b[off + 6].toLong() and 0xFFL) shl 48) or
            ((b[off + 7].toLong() and 0xFFL) shl 56)
}
