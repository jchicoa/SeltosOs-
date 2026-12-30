package com.jchicoa.seltosos.obd

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.bluetooth.BluetoothAdapter
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbManager
import android.os.Build
import com.hoho.android.usbserial.driver.UsbSerialPort
import com.hoho.android.usbserial.driver.UsbSerialProber
import com.jchicoa.seltosos.model.ObdSample
import com.jchicoa.seltosos.telemetry.Obd2PidParser
import com.jchicoa.seltosos.telemetry.SeltosTelemetryRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.util.UUID

/**
 * Transportes ELM327 adicionales al BLE existente:
 * Bluetooth clásico (SPP), Wi-Fi (socket TCP) y USB serie
 * (CH340 / FTDI / PL2303 / CP2102 vía usb-serial-for-android).
 * Todos alimentan el mismo repositorio de telemetría e historial.
 */
interface ElmChannel {
    suspend fun write(command: String)
    /** Lee hasta el prompt '>' del ELM327 o agota el timeout. */
    suspend fun readUntilPrompt(timeoutMs: Long = 1500L): String
    fun close()
}

private class StreamElmChannel(
    private val input: InputStream,
    private val output: OutputStream,
    private val onClose: () -> Unit
) : ElmChannel {
    override suspend fun write(command: String) = withContext(Dispatchers.IO) {
        output.write((command + "\r").toByteArray(Charsets.US_ASCII))
        output.flush()
    }

    override suspend fun readUntilPrompt(timeoutMs: Long): String = withContext(Dispatchers.IO) {
        val sb = StringBuilder()
        val deadline = System.currentTimeMillis() + timeoutMs
        val buffer = ByteArray(256)
        while (System.currentTimeMillis() < deadline) {
            if (input.available() > 0) {
                val read = input.read(buffer)
                if (read > 0) {
                    sb.append(String(buffer, 0, read, Charsets.US_ASCII))
                    if (sb.contains('>')) break
                }
            } else {
                delay(25L)
            }
        }
        sb.toString()
    }

    override fun close() = onClose()
}

object Elm327Transports {

    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    /** Bluetooth clásico: usa el primer ELM327 emparejado (OBD/ELM en el nombre). */
    @SuppressLint("MissingPermission")
    suspend fun connectClassicBluetooth(context: Context): ElmChannel? = withContext(Dispatchers.IO) {
        val adapter = BluetoothAdapter.getDefaultAdapter() ?: return@withContext null
        val device = adapter.bondedDevices?.firstOrNull { bonded ->
            val name = bonded.name.orEmpty().uppercase()
            name.contains("OBD") || name.contains("ELM") || name.contains("VLINK")
        } ?: adapter.bondedDevices?.firstOrNull() ?: return@withContext null
        runCatching {
            adapter.cancelDiscovery()
            val socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
            socket.connect()
            StreamElmChannel(socket.inputStream, socket.outputStream) {
                runCatching { socket.close() }
            }
        }.getOrNull()
    }

    /** Wi-Fi ELM327 típico: 192.168.0.10:35000 (configurable en Ajustes). */
    suspend fun connectWifi(host: String, port: Int): ElmChannel? = withContext(Dispatchers.IO) {
        runCatching {
            val socket = Socket()
            socket.connect(InetSocketAddress(host, port), 4000)
            socket.tcpNoDelay = true
            StreamElmChannel(socket.getInputStream(), socket.getOutputStream()) {
                runCatching { socket.close() }
            }
        }.getOrNull()
    }

    /**
     * USB serie: pide permiso USB si hace falta y abre el primer puerto
     * CH340/FTDI/PL2303/CP2102 detectado a 38400 baudios (ELM327).
     */
    suspend fun connectUsbSerial(context: Context): ElmChannel? {
        val usbManager = context.getSystemService(Context.USB_SERVICE) as? UsbManager
            ?: return null
        val driver = UsbSerialProber.getDefaultProber().findAllDrivers(usbManager)
            .firstOrNull() ?: return null
        val device = driver.device
        if (!usbManager.hasPermission(device)) {
            requestUsbPermission(context, usbManager, device)
            return null // el usuario reintenta tras conceder el permiso
        }
        val connection = usbManager.openDevice(device) ?: return null
        val port = driver.ports.firstOrNull() ?: return null
        return withContext(Dispatchers.IO) {
            runCatching {
                port.open(connection)
                port.setParameters(
                    38400,
                    UsbSerialPort.DATABITS_8,
                    UsbSerialPort.STOPBITS_1,
                    UsbSerialPort.PARITY_NONE
                )
                UsbElmChannel(port)
            }.getOrNull()
        }
    }

    private fun requestUsbPermission(
        context: Context,
        usbManager: UsbManager,
        device: android.hardware.usb.UsbDevice
    ) {
        val action = "com.jchicoa.seltosos.USB_PERMISSION"
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_MUTABLE
        } else {
            0
        }
        val intent = PendingIntent.getBroadcast(
            context, 0, Intent(action).setPackage(context.packageName), flags
        )
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, received: Intent) {
                if (received.action == action) {
                    runCatching { ctx.unregisterReceiver(this) }
                }
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, IntentFilter(action), Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(receiver, IntentFilter(action))
        }
        usbManager.requestPermission(device, intent)
    }
}

private class UsbElmChannel(private val port: UsbSerialPort) : ElmChannel {
    override suspend fun write(command: String) = withContext(Dispatchers.IO) {
        port.write((command + "\r").toByteArray(Charsets.US_ASCII), 1000)
    }

    override suspend fun readUntilPrompt(timeoutMs: Long): String = withContext(Dispatchers.IO) {
        val sb = StringBuilder()
        val deadline = System.currentTimeMillis() + timeoutMs
        val buffer = ByteArray(256)
        while (System.currentTimeMillis() < deadline) {
            val read = runCatching { port.read(buffer, 200) }.getOrDefault(0)
            if (read > 0) {
                sb.append(String(buffer, 0, read, Charsets.US_ASCII))
                if (sb.contains('>')) break
            }
        }
        sb.toString()
    }

    override fun close() {
        runCatching { port.close() }
    }
}

/**
 * Sesión ELM327 sobre cualquier transporte: inicializa (ATZ/ATE0/ATL0/ATSP0),
 * sondea PIDs (RPM, refrigerante, velocidad, carga, MAF, voltaje) y puede
 * leer DTC con el modo 03.
 */
class Elm327Session(
    private val channel: ElmChannel,
    private val transportLabel: String,
    private val onDtcCodes: (List<String>) -> Unit
) {
    private var job: Job? = null

    fun start(scope: CoroutineScope) {
        job?.cancel()
        job = scope.launch(Dispatchers.IO) {
            runCatching {
                listOf("ATZ", "ATE0", "ATL0", "ATS0", "ATH0", "ATSP0").forEach { cmd ->
                    channel.write(cmd)
                    channel.readUntilPrompt(1200L)
                }
                SeltosTelemetryRepository.updateObd {
                    it.copy(
                        connected = true,
                        connecting = false,
                        demoMode = false,
                        deviceName = "ELM327 $transportLabel",
                        statusNote = "Conectado vía $transportLabel"
                    )
                }
                val pids = listOf("010C", "0105", "010D", "0104", "0110", "0111", "010F", "ATRV")
                while (isActive) {
                    for (pid in pids) {
                        if (!isActive) break
                        channel.write(pid)
                        val response = channel.readUntilPrompt(900L)
                        if (response.isNotBlank()) {
                            val updated = Obd2PidParser.parseResponse(
                                response, SeltosTelemetryRepository.obd.value
                            )
                            SeltosTelemetryRepository.updateObd { updated }
                        }
                        delay(60L)
                    }
                    val obd = SeltosTelemetryRepository.obd.value
                    SeltosTelemetryRepository.appendObdSample(
                        ObdSample(
                            timestampMs = System.currentTimeMillis(),
                            rpm = obd.rpm,
                            coolantTempC = obd.coolantTempC,
                            batteryVoltage = obd.batteryVoltage,
                            engineLoadPct = obd.engineLoadPct,
                            fuelEconomyLPer100Km = obd.fuelEconomyLPer100Km,
                            speedKmh = obd.speedKmh
                        )
                    )
                    delay(250L)
                }
            }.onFailure {
                SeltosTelemetryRepository.updateObd {
                    it.copy(connected = false, statusNote = "ELM327 $transportLabel desconectado")
                }
            }
        }
    }

    suspend fun readDtcCodes() = withContext(Dispatchers.IO) {
        runCatching {
            channel.write("03")
            val response = channel.readUntilPrompt(2500L)
            onDtcCodes(DtcDatabase.parseMode03Response(response))
        }
    }

    fun stop() {
        job?.cancel()
        job = null
        channel.close()
        SeltosTelemetryRepository.updateObd {
            it.copy(connected = false, connecting = false, statusNote = "OBD-II")
        }
    }
}
