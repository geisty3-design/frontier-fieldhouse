package com.chadgeist.frontierfieldhouse.wear.util

import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

data class WearVenueDaylight(
    val venueId: String,
    val shortName: String,
    val dawnHHMM: String,
    val sunriseHHMM: String,
    val sunsetHHMM: String,
    val duskHHMM: String,
    val emsCorridor: String
)

data class WearPolicyVerdict(
    val level: String, // "PASS" | "CAUTION" | "STOP"
    val headline: String,
    val detail: String
)

/**
 * Pure Kotlin zero-dependency ISO/IEC 18004 QR Matrix + NOAA Solar Almanac + 2027 GTSS Referee
 * running 100% offline on Pixel Watch 4.
 */
object WearCommandLogic {

    private data class QrSpec(
        val version: Int,
        val totalCw: Int,
        val ecCwPerBlock: Int,
        val g1Blocks: Int,
        val g1DataCw: Int,
        val g2Blocks: Int,
        val g2DataCw: Int,
        val align: IntArray
    )

    private val QR_SPECS_L = listOf(
        QrSpec(1, 26, 7, 1, 19, 0, 0, intArrayOf()),
        QrSpec(2, 44, 10, 1, 34, 0, 0, intArrayOf(6, 18)),
        QrSpec(3, 70, 15, 1, 55, 0, 0, intArrayOf(6, 22)),
        QrSpec(4, 100, 20, 1, 80, 0, 0, intArrayOf(6, 26)),
        QrSpec(5, 134, 26, 1, 108, 0, 0, intArrayOf(6, 30)),
        QrSpec(6, 172, 18, 2, 68, 0, 0, intArrayOf(6, 34)),
        QrSpec(7, 196, 20, 2, 78, 0, 0, intArrayOf(6, 22, 38)),
        QrSpec(8, 242, 24, 2, 97, 0, 0, intArrayOf(6, 24, 42)),
        QrSpec(9, 292, 30, 2, 116, 0, 0, intArrayOf(6, 26, 46)),
        QrSpec(10, 346, 18, 2, 68, 2, 69, intArrayOf(6, 28, 50))
    )

    private fun gfMul(x: Int, y: Int): Int {
        var z = 0
        for (i in 7 downTo 0) {
            z = (z shl 1) xor ((z ushr 7) * 0x11d)
            z = z xor (((y ushr i) and 1) * x)
        }
        return z
    }

    private fun rsDivisor(degree: Int): IntArray {
        val res = IntArray(degree)
        res[degree - 1] = 1
        var root = 1
        for (i in 0 until degree) {
            for (j in 0 until degree) {
                res[j] = gfMul(res[j], root)
                if (j + 1 < degree) res[j] = res[j] xor res[j + 1]
            }
            root = gfMul(root, 0x02)
        }
        return res
    }

    private fun rsRemainder(data: IntArray, divisor: IntArray): IntArray {
        val res = IntArray(divisor.size)
        for (b in data) {
            val factor = b xor res[0]
            for (k in 0 until res.size - 1) res[k] = res[k + 1]
            res[res.size - 1] = 0
            for (i in divisor.indices) {
                res[i] = res[i] xor gfMul(divisor[i], factor)
            }
        }
        return res
    }

    private fun getBit(x: Int, i: Int): Boolean = ((x ushr i) and 1) != 0

    fun encodeQrMatrix(input: String): Array<BooleanArray> {
        val raw = input.toByteArray(Charsets.UTF_8)
        val maxBytes = 265 // Fits cleanly up to Version 10 for crisp wrist scanning
        val utf8 = if (raw.size > maxBytes) {
            IntArray(maxBytes) { idx -> if (idx < maxBytes - 3) (raw[idx].toInt() and 0xFF) else 46 }
        } else {
            IntArray(raw.size) { raw[it].toInt() and 0xFF }
        }

        val spec = QR_SPECS_L.firstOrNull { s ->
            val cap = s.g1Blocks * s.g1DataCw + s.g2Blocks * s.g2DataCw
            val hdr = 4 + if (s.version <= 9) 8 else 16
            ((cap * 8 - hdr) / 8) >= utf8.size
        } ?: QR_SPECS_L.last()

        val dataCap = spec.g1Blocks * spec.g1DataCw + spec.g2Blocks * spec.g2DataCw
        val bits = ArrayList<Int>(dataCap * 8)
        fun pushBits(value: Int, len: Int) {
            for (i in len - 1 downTo 0) bits.add((value ushr i) and 1)
        }
        pushBits(0b0100, 4)
        pushBits(utf8.size, if (spec.version <= 9) 8 else 16)
        for (b in utf8) pushBits(b, 8)
        pushBits(0, minOf(4, dataCap * 8 - bits.size))
        while (bits.size % 8 != 0) bits.add(0)

        val dataBytes = ArrayList<Int>(dataCap)
        var idx = 0
        while (idx < bits.size) {
            var v = 0
            for (j in 0 until 8) v = (v shl 1) or bits[idx + j]
            dataBytes.add(v)
            idx += 8
        }
        var toggle = true
        while (dataBytes.size < dataCap) {
            dataBytes.add(if (toggle) 0xEC else 0x11)
            toggle = !toggle
        }

        val div = rsDivisor(spec.ecCwPerBlock)
        val dBlocks = ArrayList<IntArray>()
        val eBlocks = ArrayList<IntArray>()
        var off = 0
        repeat(spec.g1Blocks) {
            val blk = IntArray(spec.g1DataCw) { dataBytes[off + it] }
            off += spec.g1DataCw
            dBlocks.add(blk)
            eBlocks.add(rsRemainder(blk, div))
        }
        repeat(spec.g2Blocks) {
            val blk = IntArray(spec.g2DataCw) { dataBytes[off + it] }
            off += spec.g2DataCw
            dBlocks.add(blk)
            eBlocks.add(rsRemainder(blk, div))
        }

        val allCw = ArrayList<Int>(spec.totalCw)
        val maxD = maxOf(spec.g1DataCw, spec.g2DataCw)
        for (i in 0 until maxD) for (blk in dBlocks) if (i < blk.size) allCw.add(blk[i])
        for (i in 0 until spec.ecCwPerBlock) for (blk in eBlocks) allCw.add(blk[i])

        val size = spec.version * 4 + 17
        val modules = Array(size) { BooleanArray(size) }
        val isFunc = Array(size) { BooleanArray(size) }

        fun setFunc(r: Int, c: Int, dark: Boolean) {
            if (r in 0 until size && c in 0 until size) {
                modules[r][c] = dark
                isFunc[r][c] = true
            }
        }
        fun finder(tr: Int, lc: Int) {
            for (dr in -1..7) for (dc in -1..7) {
                val dist = maxOf(abs(dr - 3), abs(dc - 3))
                setFunc(tr + dr, lc + dc, dist != 2 && dist != 4)
            }
        }
        finder(0, 0)
        finder(0, size - 7)
        finder(size - 7, 0)

        for (i in 8 until size - 8) {
            setFunc(6, i, i % 2 == 0)
            setFunc(i, 6, i % 2 == 0)
        }
        val centers = spec.align
        for (i in centers.indices) for (j in centers.indices) {
            if ((i == 0 && j == 0) || (i == 0 && j == centers.lastIndex) || (i == centers.lastIndex && j == 0)) continue
            for (dr in -2..2) for (dc in -2..2) {
                setFunc(centers[i] + dr, centers[j] + dc, maxOf(abs(dr), abs(dc)) != 1)
            }
        }
        setFunc(size - 8, 8, true)

        fun drawFormat(mask: Int) {
            val data = (0b01 shl 3) or mask
            var rem = data
            repeat(10) { rem = (rem shl 1) xor ((rem ushr 9) * 0x537) }
            val fmt = ((data shl 10) or rem) xor 0x5412
            for (i in 0..5) setFunc(i, 8, getBit(fmt, i))
            setFunc(7, 8, getBit(fmt, 6))
            setFunc(8, 8, getBit(fmt, 7))
            setFunc(8, 7, getBit(fmt, 8))
            for (i in 9..14) setFunc(8, 14 - i, getBit(fmt, i))
            for (i in 0..7) setFunc(8, size - 1 - i, getBit(fmt, i))
            for (i in 8..14) setFunc(size - 15 + i, 8, getBit(fmt, i))
        }
        drawFormat(0)

        if (spec.version >= 7) {
            var rem = spec.version
            repeat(12) { rem = (rem shl 1) xor ((rem ushr 11) * 0x1F25) }
            val vb = (spec.version shl 12) or rem
            for (i in 0 until 18) {
                val bit = getBit(vb, i)
                val a = size - 11 + (i % 3)
                val b = i / 3
                setFunc(a, b, bit)
                setFunc(b, a, bit)
            }
        }

        var bitIdx = 0
        val totalBits = allCw.size * 8
        var right = size - 1
        while (right >= 1) {
            if (right == 6) right = 5
            for (vert in 0 until size) {
                for (j in 0..1) {
                    val c = right - j
                    val upward = ((right + 1) and 2) == 0
                    val r = if (upward) size - 1 - vert else vert
                    if (!isFunc[r][c] && bitIdx < totalBits) {
                        val cw = allCw[bitIdx ushr 3]
                        val bit = getBit(cw, 7 - (bitIdx and 7))
                        // Apply mask 0: (r + c) % 2 == 0
                        modules[r][c] = if ((r + c) % 2 == 0) !bit else bit
                        bitIdx++
                    }
                }
            }
            right -= 2
        }
        return modules
    }

    // Offline NOAA Sunrise/Sunset for HMSR, Oley RT, and Fleetwood Park
    fun computeOfflineDaylight(venueId: String, date: LocalDate = LocalDate.now()): WearVenueDaylight {
        val (shortName, coords, ems) = when (venueId) {
            "oley-rt" -> Triple(
                "Oley RT (Christ Lutheran)",
                40.3887 to -75.7921,
                "PA-73 → Oley EMS / Reading Hosp"
            )
            "fleetwood-park" -> Triple(
                "Fleetwood Park (Scout Quest)",
                40.4534 to -75.8174,
                "PA-662 → Fleetwood EMS / Reading Hosp"
            )
            else -> Triple(
                "HMSR (Schuylkill Haven)",
                40.6360 to -76.0265,
                "Health Lodge / Gate → Pottsville EMS"
            )
        }
        val m = date.monthValue
        val isDst = when {
            m < 3 || m > 11 -> false
            m in 4..10 -> true
            m == 3 -> {
                val fd = LocalDate.of(date.year, 3, 1).dayOfWeek.value % 7
                date.dayOfMonth >= (8 + ((7 - fd) % 7))
            }
            else -> {
                val fd = LocalDate.of(date.year, 11, 1).dayOfWeek.value % 7
                date.dayOfMonth < (1 + ((7 - fd) % 7))
            }
        }
        val tz = if (isDst) -4 else -5
        val doy = date.dayOfYear

        fun solar(zenith: Double, rise: Boolean): String {
            val rad = Math.PI / 180.0
            val g = (2.0 * Math.PI / 365.0) * (doy - 1)
            val eq = 229.18 * (0.000075 + 0.001868 * cos(g) - 0.032077 * sin(g) - 0.014615 * cos(2 * g) - 0.040849 * sin(2 * g))
            val decl = 0.006918 - 0.399912 * cos(g) + 0.070257 * sin(g) - 0.006758 * cos(2 * g) + 0.000907 * sin(2 * g) - 0.002697 * cos(3 * g) + 0.00148 * sin(3 * g)
            val cosH = (cos(zenith * rad) / (cos(coords.first * rad) * cos(decl))) - tan(coords.first * rad) * tan(decl)
            val ha = acos(cosH.coerceIn(-1.0, 1.0)) / rad
            val mins = 720.0 - 4.0 * (coords.second + (if (rise) ha else -ha)) - eq + tz * 60.0
            val w = ((mins.roundToInt() % 1440) + 1440) % 1440
            return "${(w / 60).toString().padStart(2, '0')}:${(w % 60).toString().padStart(2, '0')}"
        }

        return WearVenueDaylight(
            venueId = venueId,
            shortName = shortName,
            dawnHHMM = solar(96.0, true),
            sunriseHHMM = solar(90.833, true),
            sunsetHHMM = solar(90.833, false),
            duskHHMM = solar(96.0, false),
            emsCorridor = ems
        )
    }

    // 3-Tap 2027 GTSS & GTA Wrist Referee
    fun evaluateWrist2027Verdict(
        topic: String, // "tenting" | "leadership" | "gta"
        optionA: Boolean,
        optionB: Boolean,
        ageGap: Int = 1
    ): WearPolicyVerdict {
        return when (topic) {
            "tenting" -> {
                // optionA = adultInTent, optionB = isCubParent
                if (optionA) {
                    if (optionB) {
                        WearPolicyVerdict("PASS", "PASS • Cub Parent Exception", "Cub parent/guardian may tent with own child only.")
                    } else {
                        WearPolicyVerdict("STOP", "STOP • Adults Separate", "No adult tents with youth in Scouts BSA (incl. parents).")
                    }
                } else if (ageGap > 2) {
                    WearPolicyVerdict("STOP", "STOP • >2 Yr Age Gap", "Youth tenting requires same gender & <=2 yr gap (or solo).")
                } else {
                    WearPolicyVerdict("PASS", "PASS • Youth Tenting OK", "Same-gender youth within 2-yr window satisfy 2027 GTSS.")
                }
            }
            "leadership" -> {
                // optionA = has2QualifyingUnitLeaders (non-MBC), optionB = overnightFemaleWithoutFemaleLeader
                if (!optionA) {
                    WearPolicyVerdict("STOP", "STOP • Need Two-Deep 21+", "Need 2 reg unit leaders 21+ w/ YPT (MBC-only doesn't count).")
                } else if (optionB) {
                    WearPolicyVerdict("STOP", "STOP • Female 21+ Needed", "Overnight female youth activity requires reg female 21+.")
                } else {
                    WearPolicyVerdict("PASS", "PASS • 2027 Leadership OK", "Daytime female activity needs 2-deep 21+; overnight has female 21+.")
                }
            }
            else -> {
                // optionA = underwayBeforeJan1_2027
                if (optionA) {
                    WearPolicyVerdict("PASS", "PASS • Grandfathered", "GTA 7.0.4.3: Underway pre-Jan 1, 2027 may finish prior reqs.")
                } else {
                    WearPolicyVerdict("CAUTION", "USE 2027 REQS", "Started on/after Jan 1, 2027 uses updated 2027 requirements.")
                }
            }
        }
    }
}
