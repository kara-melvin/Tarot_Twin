package tarottwin

import jdk.jfr.Recording
import jdk.jfr.consumer.RecordedEvent
import jdk.jfr.consumer.RecordedMethod
import jdk.jfr.consumer.RecordingFile
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.channels.SocketChannel
import java.time.Duration
import kotlin.io.path.createTempFile
import kotlin.io.path.deleteExisting
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/** The app never connects to the internet (ADR-0002). */
class PrivacyTest {
    @Test
    fun `opening the app and a Card opens no network connection`() {
        val used = networkUseDuring {
            withRunningApp { app ->
                app.click("The Star")
                waitUntil("the Card is open") { app.sheet("The Star") != null }
                app.settle()
                app.click("Close")
            }
        }

        assertEquals(emptyList(), used)
    }

    /** Without this, the test above would also pass if the watching did not work. */
    @Test
    fun `each way of using the network would be noticed`() {
        val here = InetAddress.getLoopbackAddress()
        ServerSocket(0, 5, here).use { server ->
            val address = InetSocketAddress(here, server.localPort)
            val ways = mapOf(
                "a connection" to { Socket().use { it.connect(address) } },
                "a connection through a channel" to { SocketChannel.open(address).close() },
                "a message without a connection" to { DatagramSocket().use { it.send(DatagramPacket(ByteArray(1), 1, address)) } },
                "waiting for others to connect" to { ServerSocket(0, 5, here).close() },
                "looking up a name" to { InetAddress.getAllByName("localhost"); Unit },
            )
            for ((way, use) in ways) assertNotEquals(emptyList(), networkUseDuring(use), way)
        }
    }
}

/**
 * Every use of the network by anything written in Java or Kotlin while [action] runs, with the code
 * that led to it. Java's own flight recorder does the watching, at the few methods that all of
 * Java's networking passes through.
 */
private fun networkUseDuring(action: () -> Unit): List<String> {
    val file = createTempFile("tarot-twin-network", ".jfr")
    return try {
        Recording().use { recording ->
            recording.enable("jdk.MethodTrace").withStackTrace().withThreshold(Duration.ZERO).with("filter", networkMethods)
            recording.start()
            action()
            recording.stop()
            recording.dump(file)
        }
        RecordingFile.readAllEvents(file).filter { it.eventType.name == "jdk.MethodTrace" }.map(::describe)
    } finally {
        file.deleteExisting()
    }
}

private const val networkMethods =
    "sun.nio.ch.Net::connect;" +
        "sun.nio.ch.Net::bind;" +
        "sun.nio.ch.DatagramChannelImpl::send;" +
        "java.net.InetAddress::getAddressesFromNameService;" +
        "java.net.InetAddress::getHostFromNameService"

private fun describe(event: RecordedEvent): String {
    fun RecordedMethod.inWords() = "${type.name}.$name"
    val callers = event.stackTrace?.frames.orEmpty().joinToString(" < ") { it.method.inWords() }
    return "${event.getValue<RecordedMethod>("method").inWords()} < $callers"
}
