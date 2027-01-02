package app.morphe.patches.vk.layout

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patches.vk.shared.Constants.COMPATIBILITY_VK
import com.android.tools.smali.dexlib2.Opcode

private const val SPLASH_CONFIG = "Lcom/vk/splashscreen/api/SplashScreenConfig;"
private const val HAPTIC_TYPE = "Lcom/vk/splashscreen/api/SplashScreenConfig\$HapticType;"

internal object SplashScreenConfigInitFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("J", "I"),
    custom = { method, classDef ->
        classDef.type == SPLASH_CONFIG && method.name == "<init>"
    }
)

@Suppress("unused")
val splashScreenPatch = bytecodePatch(
    name = "Skip startup splash animation",
    description = "Zeroes SplashScreenConfig min/max duration (1400ms -> 0ms) and disables startup splash haptic feedback so VK opens as soon as it is ready.",
    default = true
) {
    compatibleWith(COMPATIBILITY_VK)

    execute {
        val patched = SplashScreenConfigInitFingerprint.methodOrNull?.apply {
            val impl = implementation ?: return@apply
            val returnIndex = impl.instructions.indexOfLast { it.opcode == Opcode.RETURN_VOID }
            if (returnIndex >= 0) {
                addInstructions(
                    returnIndex,
                    """
                        const-wide/16 v0, 0x0
                        iput-wide v0, p0, $SPLASH_CONFIG->a:J
                        iput-wide v0, p0, $SPLASH_CONFIG->b:J
                        sget-object v0, $HAPTIC_TYPE->NONE:$HAPTIC_TYPE
                        iput-object v0, p0, $SPLASH_CONFIG->d:$HAPTIC_TYPE
                    """
                )
            }
        } != null
        println("SplashScreenPatch: patched=$patched")
    }
}
