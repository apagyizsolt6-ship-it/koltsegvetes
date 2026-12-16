package hu.koltsegvetes.app

import hu.koltsegvetes.app.data.update.UpdateInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UpdateInfoTest {

    private val hash = "a".repeat(64)

    @Test
    fun readsVersionAndNotes() {
        val info = UpdateInfo.parse(
            "versionCode=10203\nversionName=1.2.3\nsha256=$hash\n\n- Első\n\n- Második = jó\n"
        )
        assertEquals(UpdateInfo(10203, "1.2.3", hash, "- Első\n\n- Második = jó"), info)
    }

    @Test
    fun rejectsDamagedFile() {
        assertNull(UpdateInfo.parse(""))
        assertNull(UpdateInfo.parse("<html>Not found</html>"))
        assertNull(UpdateInfo.parse("versionCode=1\nversionName=../x\nsha256=$hash"))
        assertNull(UpdateInfo.parse("versionCode=1\nversionName=1.2.3\nsha256=abc"))
    }
}
