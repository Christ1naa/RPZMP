"""One-time, explicit source adaptation. Never copies caches or verification results."""
from pathlib import Path
root=Path(__file__).resolve().parents[2]
src=root/'PW06/app/src/main/java/ua/kpi/energyforecast/pw06/data'
dest=root/'RGR/app/src/main/java/ua/kpi/energyforecast/rgr/data'
codec=(src/'ReadingFiles.kt').read_text(encoding='utf-8-sig').split('class EnergyReadingStore')[0].replace('ua.kpi.energyforecast.pw06','ua.kpi.energyforecast.rgr')
codec='\n'.join(line for line in codec.splitlines() if not line.startswith('import java.nio.file.'))+'\n'
(dest/'ReadingFiles.kt').write_text(codec,encoding='utf-8')
text=(src/'AttachmentStore.kt').read_text(encoding='utf-8-sig').replace('ua.kpi.energyforecast.pw06','ua.kpi.energyforecast.rgr')
text='\n'.join(line for line in text.splitlines() if not line.startswith('import java.nio.file.'))+'\n'
text=text.replace('JSONObject(metadataFile.readText())','JSONObject(android.util.AtomicFile(metadataFile).openRead().bufferedReader().use { it.readText() })')
text=text.replace('Files.createTempDirectory(storage().toPath(), ".import-").toFile()', 'File(storage(), ".import-${UUID.randomUUID()}").apply { check(mkdir()) { "Не вдалося створити тимчасовий каталог." } }')
text=text.replace('Files.move(staging.toPath(), File(root, id).toPath(), ATOMIC_MOVE)', 'check(staging.renameTo(File(root, id))) { "Не вдалося зберегти вкладення." }')
start=text.index('        val temporary = Files.createTempFile')
end=text.index('        return updated',start)
text=text[:start]+'''        val atomic = android.util.AtomicFile(File(folder, "metadata.json"))
        val output = atomic.startWrite()
        try {
            output.write(metadata(updated).toByteArray(Charsets.UTF_8))
            atomic.finishWrite(output)
        } catch (e: Exception) {
            atomic.failWrite(output)
            throw e
        }
'''+text[end:]
text=text.replace('    private fun content(attachment: Attachment)', '''    fun export(attachment: Attachment, output: OutputStream) {
        content(attachment).inputStream().use { it.copyTo(output) }
    }

    fun delete(attachment: Attachment) {
        // Same-directory rename hides metadata/content together, then remove known files only.
        val original = File(root, attachment.id)
        val removed = File(root, ".delete-${UUID.randomUUID()}")
        check(original.renameTo(removed)) { "Не вдалося видалити вкладення." }
        photos.evictAll()
        File(removed, "content").delete()
        File(removed, "metadata.json").delete()
        removed.delete()
    }

    private fun content(attachment: Attachment)''')
(dest/'AttachmentStore.kt').write_text(text,encoding='utf-8')
text=(src/'EnergyPdf.kt').read_text(encoding='utf-8-sig').replace('ua.kpi.energyforecast.pw06','ua.kpi.energyforecast.rgr').replace('Практична робота №6','Розрахунково-графічна робота')
text='\n'.join(line for line in text.splitlines() if not line.startswith('import java.nio.file.'))+'\n'
text=text.replace('Files.createTempFile(destination.toPath().parent, "energy-report-", ".pdf")','File.createTempFile("energy-report-", ".pdf", destination.parentFile)')
text=text.replace('Files.newOutputStream(temporary)', 'temporary.outputStream()')
text=text.replace('Files.move(temporary, destination.toPath(), ATOMIC_MOVE, REPLACE_EXISTING)', 'check(temporary.renameTo(destination)) { "Не вдалося зберегти PDF." }')
text=text.replace('Files.deleteIfExists(temporary)', 'temporary.delete()')
(dest/'EnergyPdf.kt').write_text(text,encoding='utf-8')
print('Adapted AttachmentStore/EnergyPdf; API26 java.nio.file removed.')
