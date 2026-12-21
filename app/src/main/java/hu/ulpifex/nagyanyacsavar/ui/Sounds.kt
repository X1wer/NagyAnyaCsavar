package hu.ulpifex.nagyanyacsavar.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import hu.ulpifex.nagyanyacsavar.R

/** The short sound effects, played through the media volume. */
class Sounds(context: Context) {
    enum class Effect(val resource: Int) {
        LIFT(R.raw.lift),
        PLACE(R.raw.place),
        DONE(R.raw.done),
        WRONG(R.raw.wrong),
        WIN(R.raw.win),
    }

    private val pool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val ids = Effect.entries.associateWith { pool.load(context, it.resource, 1) }

    var enabled = true

    fun play(effect: Effect) {
        if (enabled) pool.play(ids.getValue(effect), 1f, 1f, 1, 0, 1f)
    }

    fun release() = pool.release()
}
