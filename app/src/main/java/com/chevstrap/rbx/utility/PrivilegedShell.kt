package com.chevstrap.rbx.utility

import android.content.pm.PackageManager
import android.os.ParcelFileDescriptor
import com.chevstrap.rbx.App
import moe.shizuku.server.IShizukuService
import rikka.shizuku.Shizuku
import java.util.concurrent.TimeUnit

object PrivilegedShell {
    private const val TAG = "PrivilegedShell"
    private const val REQUEST_CODE = 1001

    fun isAvailable(): Boolean {
        return runCatching { Shizuku.pingBinder() }.getOrDefault(false)
    }

    fun isGranted(): Boolean {
        return runCatching {
            isAvailable() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
    }

    fun requestPermission(): Boolean {
        if (!isAvailable() || isGranted()) return false
        return runCatching {
            Shizuku.requestPermission(REQUEST_CODE)
            true
        }.getOrDefault(false)
    }

    fun execBytes(
        command: String,
        timeoutMs: Long
    ): RootShell.RawResult? {
        if (!isGranted()) return null

        var stdout = ByteArray(0)
        var stderr = ByteArray(0)
        var readError: Exception? = null

        val service = try {
            val binder = Shizuku.getBinder() ?: return null
            IShizukuService.Stub.asInterface(binder) ?: return null
        } catch (e: Exception) {
            App.logger.writeException("$TAG::execBytes", e)
            return null
        }

        var input: ParcelFileDescriptor.AutoCloseInputStream? = null
        var error: ParcelFileDescriptor.AutoCloseInputStream? = null
        var output: ParcelFileDescriptor.AutoCloseOutputStream? = null

        try {
            val process = service.newProcess(
                arrayOf("sh", "-c", command),
                null,
                null
            )

            val stdoutStream = ParcelFileDescriptor.AutoCloseInputStream(process.getInputStream())
            val stderrStream = ParcelFileDescriptor.AutoCloseInputStream(process.getErrorStream())
            val stdinStream = ParcelFileDescriptor.AutoCloseOutputStream(process.getOutputStream())

            input = stdoutStream
            error = stderrStream
            output = stdinStream

            val outThread = Thread {
                try {
                    stdout = stdoutStream.readBytes()
                } catch (e: Exception) {
                    readError = e
                }
            }

            val errThread = Thread {
                try {
                    stderr = stderrStream.readBytes()
                } catch (_: Exception) {
                }
            }

            outThread.isDaemon = true
            errThread.isDaemon = true
            outThread.start()
            errThread.start()

            runCatching { stdinStream.close() }

            val finished = process.waitForTimeout(
                timeoutMs,
                TimeUnit.MILLISECONDS.toString()
            )

            if (!finished) {
                runCatching { process.destroy() }
                outThread.join(1000)
                errThread.join(1000)
                throw RuntimeException("Shizuku command timed out after ${timeoutMs}ms: $command")
            }

            outThread.join(5000)
            errThread.join(5000)
            readError?.let { throw it }

            return RootShell.RawResult(process.exitValue(), stdout, stderr)
        } catch (e: Exception) {
            App.logger.writeException("$TAG::execBytes", e)
            return null
        } finally {
            runCatching { input?.close() }
            runCatching { error?.close() }
            runCatching { output?.close() }
        }
    }
}
