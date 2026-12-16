package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.ui.util.CollageAspectRatio
import com.example.ui.util.CollageBitmapUtils
import com.example.ui.util.CollageFramePalette
import com.example.ui.util.CollageLayoutMode
import com.example.ui.util.CollageRenderConfig
import com.example.ui.util.CollageShapeStyle
import com.example.widget.PhotoWidgetConfig
import com.example.widget.PhotoWidgetFrameStyle
import com.example.widget.PhotoWidgetPrefs
import com.example.widget.PhotoWidgetSourceMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appName_isGallery() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Gallery", appName)
    }

    @Test
    fun mainActivity_launchesAndOpensCollageStudio() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_tab_photos").assertExists()
        composeRule.onNodeWithTag("nav_tab_albums").assertExists()
        composeRule.onNodeWithTag("nav_tab_favorites").assertExists()
        composeRule.onNodeWithTag("photos_secure_folder_button").assertExists()
        composeRule.onNodeWithTag("import_photos_fab").assertExists()

        composeRule.onNodeWithTag("photos_quick_chips_row")
            .performScrollToNode(hasTestTag("photos_widget_chip"))
        composeRule.onNodeWithTag("photos_widget_chip").assertExists()

        composeRule.onNodeWithTag("photos_quick_chips_row")
            .performScrollToNode(hasTestTag("photos_collage_chip"))
        composeRule.onNodeWithTag("photos_collage_chip").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("collage_save_button").assertExists()
        composeRule.onNodeWithTag("collage_tab_shapes").assertExists()
    }

    @Test
    fun collageBitmapUtils_computesSlotsAndRendersShapes() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val tempFiles = (1..4).map { idx ->
            val file = File(context.cacheDir, "test_collage_$idx.png")
            val bmp = Bitmap.createBitmap(120, 120, Bitmap.Config.ARGB_8888).apply {
                eraseColor(Color.rgb(40 * idx, 80, 200))
            }
            FileOutputStream(file).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            bmp.recycle()
            Uri.fromFile(file).toString()
        }

        CollageLayoutMode.entries.forEach { layout ->
            val slots = CollageBitmapUtils.computeSlots(4, layout)
            assertEquals(4, slots.size)
        }

        val rendered = CollageBitmapUtils.renderCollageBitmap(
            context = context,
            config = CollageRenderConfig(
                photoUris = tempFiles,
                layoutMode = CollageLayoutMode.HEART_CLUSTER,
                shapeStyle = CollageShapeStyle.MIXED,
                aspectRatio = CollageAspectRatio.SQUARE_1_1,
                palette = CollageFramePalette.MIDNIGHT,
                spacingFraction = 0.35f,
                showBorders = true
            ),
            outputBaseSize = 600
        )

        assertNotNull(rendered)
        assertEquals(600, rendered?.width)
        assertEquals(600, rendered?.height)
        rendered?.recycle()
    }

    @Test
    fun photoWidgetPrefs_persistsConfigAndCyclesIndex() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = PhotoWidgetPrefs(context)
        val config = PhotoWidgetConfig(
            sourceMode = PhotoWidgetSourceMode.FAVORITES,
            photoId = 42L,
            frameStyle = PhotoWidgetFrameStyle.POLAROID,
            showCaption = false,
            cycleIndex = 2
        )
        prefs.saveWidgetConfig(101, config)
        val loaded = prefs.getWidgetConfig(101)
        assertEquals(PhotoWidgetSourceMode.FAVORITES, loaded.sourceMode)
        assertEquals(42L, loaded.photoId)
        assertEquals(PhotoWidgetFrameStyle.POLAROID, loaded.frameStyle)
        assertTrue(!loaded.showCaption)
        prefs.incrementCycleIndex(101)
        assertEquals(3, prefs.getWidgetConfig(101).cycleIndex)
    }
}
