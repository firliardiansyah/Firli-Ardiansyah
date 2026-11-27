package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.firli.modulku.domain.DocumentFormat
import com.firli.modulku.utils.FileValidationUtils
import com.firli.modulku.utils.SecurityUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("ModulKu", appName)
    }

    @Test
    fun `document format detects supported extensions and rejects unknown`() {
        assertEquals(DocumentFormat.PDF, DocumentFormat.fromFileNameOrMime("algoritma.pdf", ""))
        assertEquals(DocumentFormat.DOCX, DocumentFormat.fromFileNameOrMime("laporan.docx", ""))
        assertEquals(DocumentFormat.PPTX, DocumentFormat.fromFileNameOrMime("slide.pptx", ""))
        assertEquals(DocumentFormat.JPG, DocumentFormat.fromFileNameOrMime("papan.jpeg", ""))
        assertEquals(DocumentFormat.PNG, DocumentFormat.fromFileNameOrMime("diagram.png", ""))
        assertNull(DocumentFormat.fromFileNameOrMime("malware.exe", "application/octet-stream"))
    }

    @Test
    fun `password hashing and verification works cleanly`() {
        val salt = SecurityUtils.generateSalt()
        val hash = SecurityUtils.hashPassword("Rahasia123", salt)
        assertTrue(SecurityUtils.verifyPassword("Rahasia123", salt, hash))
        assertFalse(SecurityUtils.verifyPassword("SalahBanget", salt, hash))
    }

    @Test
    fun `format file size renders readable units`() {
        assertEquals("512 B", FileValidationUtils.formatFileSize(512))
        assertEquals("1.50 MB", FileValidationUtils.formatFileSize(1572864))
    }
}
