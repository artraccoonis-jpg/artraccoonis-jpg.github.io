package io.github.artraccoonis.studio.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import io.github.artraccoonis.studio.MainActivity
import io.github.artraccoonis.studio.R
import io.github.artraccoonis.studio.app
import io.github.artraccoonis.studio.data.Art
import io.github.artraccoonis.studio.data.ArtOfDay

class ArtOfDayWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val art = ArtOfDay.pick(context.app.arts.arts.value)
        val bmp = art?.let { loadBitmap(context, it) }
        val label = context.getString(R.string.art_of_day)
        val title = art?.let { a ->
            a.title(context.resources.configuration.locales[0], context.getString(a.category.label))
        }.orEmpty()
        provideContent { Content(context, art, bmp, label, title) }
    }

    @Composable
    private fun Content(context: Context, art: Art?, bmp: Bitmap?, label: String, title: String) {
        val open = Intent(context, MainActivity::class.java)
            .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .apply { art?.let { putExtra(MainActivity.EXTRA_ART, it.id) } }
        Box(
            GlanceModifier
                .fillMaxSize()
                .cornerRadius(22.dp)
                .background(Color(0xFF16131F))
                .clickable(actionStartActivity(open)),
            contentAlignment = Alignment.BottomStart,
        ) {
            if (bmp != null) {
                Image(ImageProvider(bmp), title, GlanceModifier.fillMaxSize(), contentScale = ContentScale.Crop)
            } else {
                Image(ImageProvider(R.drawable.ic_launcher_foreground), null, GlanceModifier.fillMaxSize())
            }
            Column(
                GlanceModifier.fillMaxWidth().background(Color(0x99000000)).padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text("✨ $label", style = TextStyle(color = ColorProvider(Color(0xFFFF8A3D)), fontSize = 11.sp, fontWeight = FontWeight.Bold))
                if (title.isNotEmpty()) Text(title, style = TextStyle(color = ColorProvider(Color.White), fontSize = 14.sp, fontWeight = FontWeight.Medium), maxLines = 1)
            }
        }
    }

    private suspend fun loadBitmap(context: Context, art: Art): Bitmap? {
        for (src in listOf(art.thumbUrl, art.previewAsset)) {
            val r = context.imageLoader.execute(
                ImageRequest.Builder(context).data(src).size(480).allowHardware(false).build(),
            )
            (r as? SuccessResult)?.image?.toBitmap()?.let { return it }
        }
        return null
    }
}

class ArtOfDayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ArtOfDayWidget()
}
