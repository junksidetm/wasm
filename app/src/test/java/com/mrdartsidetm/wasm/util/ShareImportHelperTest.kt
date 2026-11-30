package com.mrdartsidetm.wasm.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ShareImportHelperTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `single WhatsApp txt file classifies as WHATSAPP_TXT`() {
        val chatFile = tempFolder.newFile("WhatsApp Chat with Alex.txt").apply {
            writeText("12/05/24, 10:15 am - Alex: Hello!\n")
        }

        val result = ShareImportHelper.classifyStagedFiles(listOf(chatFile.name to chatFile))
        assertTrue(result is StagedSharePayload.SingleArchive)
        val single = result as StagedSharePayload.SingleArchive
        assertEquals(DetectedArchivePlatform.WHATSAPP_TXT, single.platform)
        assertEquals("WhatsApp Chat with Alex.txt", single.fileName)
    }

    @Test
    fun `single WhatsApp zip file classifies as WHATSAPP_ZIP`() {
        val zipFile = tempFolder.newFile("WhatsApp Chat with Alex.zip")
        ZipOutputStream(zipFile.outputStream()).use { zos ->
            zos.putNextEntry(ZipEntry("_chat.txt"))
            zos.write("12/05/24, 10:15 am - Alex: Photo\n".toByteArray())
            zos.closeEntry()
            zos.putNextEntry(ZipEntry("IMG-0001.jpg"))
            zos.write(byteArrayOf(1, 2, 3))
            zos.closeEntry()
        }

        val result = ShareImportHelper.classifyStagedFiles(listOf(zipFile.name to zipFile))
        assertTrue(result is StagedSharePayload.SingleArchive)
        val single = result as StagedSharePayload.SingleArchive
        assertEquals(DetectedArchivePlatform.WHATSAPP_ZIP, single.platform)
    }

    @Test
    fun `multi-file WhatsApp share pairs primary txt with media and excludes vcf`() {
        val chatTxt = tempFolder.newFile("WhatsApp Chat with Sam.txt").apply {
            writeText("12/05/24, 10:15 am - Sam: IMG-20240512-WA0001.jpg (file attached)\n")
        }
        val photo = tempFolder.newFile("IMG-20240512-WA0001.jpg").apply { writeBytes(byteArrayOf(10, 20)) }
        val audio = tempFolder.newFile("PTT-20240512-WA0002.opus").apply { writeBytes(byteArrayOf(30, 40)) }
        val vcf = tempFolder.newFile("Contact.vcf").apply { writeText("BEGIN:VCARD") }

        val result = ShareImportHelper.classifyStagedFiles(
            listOf(
                photo.name to photo,
                chatTxt.name to chatTxt,
                vcf.name to vcf,
                audio.name to audio
            )
        )

        assertTrue(result is StagedSharePayload.WhatsAppMultiFile)
        val multi = result as StagedSharePayload.WhatsAppMultiFile
        assertEquals("WhatsApp Chat with Sam.txt", multi.chatFileName)
        assertEquals(listOf("IMG-20240512-WA0001.jpg", "PTT-20240512-WA0002.opus"), multi.mediaFiles.map { it.first })
    }

    @Test
    fun `empty or unrecognized files classify as Unsupported`() {
        assertEquals(StagedSharePayload.Unsupported, ShareImportHelper.classifyStagedFiles(emptyList()))

        val imgOnly = tempFolder.newFile("random.png").apply { writeBytes(byteArrayOf(1, 2)) }
        assertEquals(
            StagedSharePayload.Unsupported,
            ShareImportHelper.classifyStagedFiles(listOf(imgOnly.name to imgOnly))
        )
    }
}
