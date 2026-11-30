package io.github.nemynew.expressiveweather.ui.rear

import android.os.Process
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.system.exitProcess

/**
 * GitHub 版専用：Shizuku の特権プロセス（UID 2000 shell または UID 0 root）内で動作する UserService。
 * 背面ディスプレイ (display 1 等) へのキーイベント送信・Activity 起動・最前面状態監視を実行する。
 */
class ShizukuRearUserService : IShizukuRearService.Stub() {

    override fun destroy() {
        exitProcess(0)
    }

    override fun getUid(): Int = Process.myUid()

    override fun exec(command: String?): String {
        if (command.isNullOrBlank()) return ""
        return try {
            val process = Runtime.getRuntime().exec(arrayOf("sh", "-c", command))
            val stdout = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText() }
            val stderr = BufferedReader(InputStreamReader(process.errorStream)).use { it.readText() }
            process.waitFor()
            if (stdout.isNotBlank()) stdout else stderr
        } catch (e: Exception) {
            "ERR: ${e.message}"
        }
    }
}
