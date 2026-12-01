package com.todoenuno.max
import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import java.io.File
class BackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
 override suspend fun doWork(): Result = try {
  val prefs = File(applicationContext.applicationInfo.dataDir, "shared_prefs")
  val source = File(prefs, "todoenuno.xml")
  if (source.exists()) {
   val dir = File(applicationContext.filesDir, "backups").apply { mkdirs() }
   source.copyTo(File(dir, "todoenuno-${System.currentTimeMillis()}.xml"), overwrite = true)
   dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(5)?.forEach { it.delete() }
  }
  Result.success()
 } catch (_: Exception) { Result.retry() }
}