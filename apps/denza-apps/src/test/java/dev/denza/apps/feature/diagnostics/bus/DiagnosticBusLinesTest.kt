package dev.denza.apps.feature.diagnostics.bus

import java.io.IOException
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosticBusLinesTest {
    private fun bytes(hex: String) = hex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    private val count = DiagRequest(0x782, bytes("190109"))

    @Test
    fun aRequestIsOneLine() {
        assertEquals("x 7 782 190109 4000", DiagnosticBusLines.request(7, count))
        assertEquals("x 0 7E0 010C0D050B110F 1500", DiagnosticBusLines.request(0, DiagRequest(0x7E0, bytes("010C0D050B110F"), 1_500)))
    }

    @Test
    fun anAnswerCarriesItsBytesFramesAndTiming() {
        val reply = DiagnosticBusLines.reply(count, 7, "a 7 1 38 123456789012 5901FF000000\r\n", atMillis = 99)
        reply as DiagReply.Answer
        assertArrayEquals(bytes("5901FF000000"), reply.uds)
        assertEquals(1, reply.frames)
        assertEquals(38, reply.latencyMs)
        assertEquals(123_456_789_012L, reply.receivedNanos)
        assertEquals(99, reply.atMillis)
        assertNull(reply.nrc)

        val negative = DiagnosticBusLines.reply(count, 8, "a 8 1 12 5 7F1931\n", 0) as DiagReply.Answer
        assertEquals(0x31, negative.nrc)
    }

    @Test
    fun noAnswerAndBusyAreRepliesNotFailures() {
        listOf("3" to 3, "4" to 4, "T" to 0).forEach { (word, result) ->
            val reply = DiagnosticBusLines.reply(count, 1, "n 1 $word 4000 77\n", 0)
            reply as DiagReply.NoReply
            assertEquals(result, reply.gatewayResult)
            assertEquals(4_000, reply.latencyMs)
            assertEquals(77L, reply.receivedNanos)
        }
        val busy = DiagnosticBusLines.reply(count, 2, "n 2 5 3 9\n", 0)
        assertTrue(busy is DiagReply.GatewayBusy)
        assertEquals(3, busy.latencyMs)
    }

    @Test
    fun anythingElseIsAProgramError() {
        listOf(
            "",
            "a 6 1 38 5 5901FF000000", // another seq
            "a 7 1 38 5 5901FF000000\na 7 1 38 5 5901FF000000",
            "a 7 0 38 5 5901FF000000",
            "a 7 17 38 5 5901FF000000",
            "a 7 1 -1 5 5901FF000000",
            "a 7 1 38 -5 5901FF000000",
            "a 7 1 38 5 5901FF00000",
            "a 7 1 38 5 5901ff000000",
            "a 7 1 38 5",
            "n 7 6 4000 5",
            "n 7 3 4000",
            "x 7 782 190109 4000",
            "ok",
        ).forEach { payload ->
            assertThrows(payload, DiagFailure.Refused::class.java) { DiagnosticBusLines.reply(count, 7, payload, 0) }
        }
    }

    @Test
    fun theGapIsOneLineAndItsAnswerTheSameLine() {
        assertEquals("g 20", DiagnosticBusLines.gap(20))
        assertEquals("g 0", DiagnosticBusLines.gap(0))
        assertEquals("g 500", DiagnosticBusLines.gap(500))
        assertThrows(IllegalArgumentException::class.java) { DiagnosticBusLines.gap(501) }
        assertThrows(IllegalArgumentException::class.java) { DiagnosticBusLines.gap(-1) }

        DiagnosticBusLines.gapTook(20, "g 20\r\n")
        listOf("", "g 40", "g 20\ng 20", "ok", "g", "g 020", "n 0 3 20 1", "g 20 ok").forEach { payload ->
            assertThrows(payload, DiagFailure.Refused::class.java) { DiagnosticBusLines.gapTook(20, payload) }
        }
    }

    @Test
    fun theHelperTakesAGapOnlyInItsOwnForm() {
        assertEquals(20, DiagnosticBusMain.gapOf("g 20"))
        assertEquals(0, DiagnosticBusMain.gapOf("g 0"))
        assertEquals(500, DiagnosticBusMain.gapOf("g  500"))
        // Anything else is refused like an unknown line.
        listOf("g", "g 501", "g -1", "g 1000", "g 20 30", "g x", "g 2.5", "gap 20", "G 20", "x 1 7E0 010C 20").forEach {
            assertEquals(it, -1, DiagnosticBusMain.gapOf(it))
        }
        // The app's line is the helper's.
        listOf(0, 20, 40, 80, 100, 500).forEach { assertEquals(it, DiagnosticBusMain.gapOf(DiagnosticBusLines.gap(it))) }
    }

    @Test
    fun theStreamsRefusalCarriesTheHelpersCode() {
        val refusal = DiagnosticBusLines.refusal(IOException("the resident helper refused: err GUARD_PARK gear 3"))
        assertEquals("GUARD_PARK", refusal?.code)
        assertEquals("gear 3", refusal?.why)
        assertEquals("LOCK_BUSY", DiagnosticBusLines.refusal(IOException("the resident helper refused: err LOCK_BUSY"))?.code)

        assertNull(DiagnosticBusLines.refusal(IOException("the resident helper refused: busy")))
        assertNull(DiagnosticBusLines.refusal(IOException("the resident helper's stream closed")))
        assertNull(DiagnosticBusLines.refusal(IOException()))
    }

    @Test
    fun everyCodeHasItsFailure() {
        fun failure(code: String) = DiagnosticBusLines.failure(HelperRefusal(code, "why"))
        listOf("GUARD_PARK", "GUARD_SPEED").forEach {
            assertTrue(it, failure(it) is DiagFailure.NotParked)
        }
        listOf("LOCK_BUSY", "MANAGER_BUSY", "FOREIGN_TRAFFIC").forEach {
            assertTrue(it, failure(it) is DiagFailure.ChannelBusy)
        }
        listOf("FRAME_SHAPE", "TRANSPORT_REJECTED", "HELPER_FAILED").forEach {
            assertTrue(it, failure(it) is DiagFailure.ChannelLost)
        }
        listOf("REFUSED", "WRONG_UID", "SOMETHING_NEW").forEach {
            assertTrue(it, failure(it) is DiagFailure.Refused)
        }
        assertEquals("GUARD_PARK why", failure("GUARD_PARK").message)
    }

    @Test
    fun aShiftOutOfPBetweenTheGearAndTheSpeedIsCaught() {
        fun parked(vararg gears: Int, speed: Float = 0f): String? {
            val g = gears.iterator()
            return DiagnosticBusMain.parked({ g.next() }, { speed.toRawBits() })
        }
        assertNull(parked(1, 1))
        // P when the gear was read, D by the time the speed - still zero, the brake held - was: not parked
        assertEquals("GUARD_PARK gear 3", parked(1, 3))
        assertEquals("GUARD_PARK gear 3", parked(3))
        assertEquals("GUARD_SPEED speed 0.5", parked(1, 1, speed = 0.5f))
    }

    @Test
    fun theEcuAskedLastWithoutAnAnswerIsGivenTimeBeforeItIsAskedAgain() {
        // A `19 01 0D` given up on; the `19 01 09` after it would take its late `59 01` - neither repeats its mask.
        assertEquals(400L, DiagnosticBusMain.drainWait(0x7E0, 0x7E0, 1_000, 600))
        assertEquals(0L, DiagnosticBusMain.drainWait(0x7E0, 0x7E0, 1_000, 1_000))
        // another ECU's late frames carry their own id
        assertEquals(0L, DiagnosticBusMain.drainWait(0x782, 0x7E0, 1_000, 600))
        assertEquals(0L, DiagnosticBusMain.drainWait(0x7E0, -1, 0, 600))
        // the next request's own waits - the reader's and the app's - cover the drain and the longest gap
        assertTrue(DiagnosticBusMain.DRAIN_MS + DiagnosticBusMain.MAX_GAP_MS < DiagnosticBusMain.STALL_MS)
        assertTrue(DiagnosticBusMain.DRAIN_MS < ResidentDiagnosticBus.RESPONSE_GRACE_MS)
    }

    /** The helper puts a whitelisted read on any model's bus: it asks the car for P and 0 km/h, not for its model. */
    @Test
    fun theHelperDoesNotAskWhichModelItIsOn() {
        val helper = java.io.File("src/main/java/dev/denza/apps/feature/diagnostics/bus/DiagnosticBusMain.java").readText()
        assertFalse(helper.contains("persist.sys.AutoType"))
    }

    @Test
    fun theHelperAndTheAppNameTheSameCodes() {
        // Every code the helper can write is one the app maps on purpose, not by the fallback.
        val helper = java.io.File("src/main/java/dev/denza/apps/feature/diagnostics/bus/DiagnosticBusMain.java").readText()
        val written = Regex(""""([A-Z_]{4,}) """).findAll(helper).map { it.groupValues[1] }.toSet()
        assertEquals(
            setOf(
                "REFUSED", "WRONG_UID", "LOCK_BUSY", "HELPER_FAILED", "GUARD_PARK", "GUARD_SPEED",
                "MANAGER_BUSY", "FOREIGN_TRAFFIC", "FRAME_SHAPE", "TRANSPORT_REJECTED",
            ),
            written,
        )
        written.filter { it != "REFUSED" && it != "WRONG_UID" }.forEach {
            assertTrue(it, DiagnosticBusLines.failure(HelperRefusal(it, "")) !is DiagFailure.Refused)
        }
    }
}
