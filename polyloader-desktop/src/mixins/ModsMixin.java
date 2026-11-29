package org.im.polyloader.mixins;

import arc.files.Fi;
import arc.struct.Seq;
import mindustry.core.Platform;
import mindustry.mod.ModClassLoader;
import mindustry.mod.Mods;
import org.im.polyloader.core.Polyloader;
import org.im.polyloader.core.mixin.PolyloaderClassLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import java.net.URL;

@Mixin(Mods.class)
public class ModsMixin {
    @Shadow private ModClassLoader mainLoader;
    @Redirect(
            method = "loadMod",
            at = @At(value = "INVOKE",
                     target = "mindustry/core/Platform.loadJar(Larc/files/Fi;Ljava/lang/ClassLoader;)Ljava/lang/ClassLoader;")
    )
    private ClassLoader redirectLoadJar(Platform instance, Fi jar, ClassLoader parent) throws Exception {
        return new PolyloaderClassLoader(new URL[] {jar.file().toURI().toURL()}, mainLoader, false);
    }

    @ModifyVariable(method = "load()V", at = @At("STORE"), name = "candidates")
    private Seq<Fi> injectCandidates(Seq<Fi> candidates) {
        return new Seq<>(new Fi[] { new Fi(Polyloader.INSTANCE.getPolyloaderCore()) });
    }
}
