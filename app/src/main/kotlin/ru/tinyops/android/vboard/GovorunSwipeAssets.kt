package ru.tinyops.android.vboard

import android.content.Context
import android.content.res.AssetManager
import org.pytorch.executorch.Module
import ru.tinyops.android.vboard.core.gesture.govorun.GovorunGestureEngine
import ru.tinyops.android.vboard.core.layout.Language
import java.io.File

/** Opens the model introduced with Govorun's embedded keyboard, pinned to Govorun v2.2.24. */
internal object GovorunSwipeAssets {
    private const val DIRECTORY = "govorun-swipe"
    private const val MODEL = "model_fp32.pte"

    fun isPresent(assets: AssetManager): Boolean = MODEL in assets.list(DIRECTORY).orEmpty()

    fun open(
        context: Context,
        language: Language,
    ): GovorunGestureEngine? {
        if (!isPresent(context.assets)) return null
        val file =
            AssetFiles.extract(
                context,
                "$DIRECTORY/$MODEL",
                File(context.noBackupFilesDir, DIRECTORY),
                "model",
                "pte",
            )
        val module = Module.load(file.path, Module.LOAD_MODE_MMAP)
        return GovorunGestureEngine(language, ExecuTorchGovorunSwipeModel(module))
    }
}
