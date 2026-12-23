package gtnhqol.offscreen.fabric.mixin;

//#if <=1.21.1
import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.offscreen.Offscreen;
import java.util.Map;
//#endif
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
//#if <=1.21.1
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//#endif

/**
 * Up to 1.21.1 vanilla gives each key to one mapping only. The move key is matched against the key event of a screen,
 * so it never needs that place: another mod's mapping of the same key (Physics Mod's F7) gets it back. From 26.1 on
 * every mapping of a key is told, and this mixin does nothing.
 */
@Mixin(KeyMapping.class)
public abstract class KeyMappingMixin {
    //#if <=1.21.1

    @Shadow @Final private static Map<String, KeyMapping> ALL;
    @Shadow @Final private static Map<InputConstants.Key, KeyMapping> MAP;
    @Shadow private InputConstants.Key key;

    /** Before the game looks the key up, so that the other mapping does not miss the first press. */
    @Inject(method = {"click", "set"}, at = @At("HEAD"))
    private static void offscreen$yield(CallbackInfo ci) {
        KeyMapping ours = Offscreen.moveKey;
        if (ours == null) return;
        InputConstants.Key bound = ((KeyMappingMixin) (Object) ours).key;
        if (MAP.get(bound) != ours) return;
        for (KeyMapping other : ALL.values()) {
            if (other != ours && ((KeyMappingMixin) (Object) other).key.equals(bound)) {
                MAP.put(bound, other);
                return;
            }
        }
    }
    //#endif
}
