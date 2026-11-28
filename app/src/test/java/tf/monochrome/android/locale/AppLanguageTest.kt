package tf.monochrome.android.locale

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AppLanguageTest {
    @Test
    fun `Russian is the only supported application language`() {
        assertEquals(listOf(AppLanguage.Option("ru", "Русский")), AppLanguage.OPTIONS)
        assertEquals("ru", AppLanguage.matchOption("ru"))
        assertEquals("ru", AppLanguage.matchOption("en-US"))
        assertEquals("ru", AppLanguage.matchOption("de"))
        assertEquals("ru", AppLanguage.matchOption(""))
    }

    @Test
    fun `Russian translation resources are present`() {
        assertTrue(File("src/main/res/values-ru/strings.xml").isFile)
    }
}