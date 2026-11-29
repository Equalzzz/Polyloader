package org.im.polyloader.mixins;

import arc.assets.AssetManager;
import mindustry.ClientLauncher;
import mindustry.graphics.LoadRenderer;
import org.im.polyloader.mixinsHelper.IAssetManagerDataProvider;
import org.im.polyloader.mixinsHelper.IPolyLoadingScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ClientLauncher.class)
public class ClientLauncherMixin {
    @Shadow private LoadRenderer loader;
    /// This is used to temporarily pause resource loading on demand (from PolyLoadingScreen)
    /// to achieve smoother animation. This WILL cause slower load time for obv reasons,
    /// but my priorities are making something fancy rather than efficient :D
    @Redirect(method = "update()V",
              at = @At(value = "INVOKE",
                       target = "arc/assets/AssetManager.update (I)Z"))
    public boolean updateAssetsRedirect(AssetManager instance, int millis) {
        if (loader == null)
            return instance.update(millis);
        IPolyLoadingScreen polyloader = (IPolyLoadingScreen) loader;
        if (!polyloader.polyloader$isResourceLoadPaused()) {
            int loadResourceCount = polyloader.polyloader$getDemandedResourceCount();
            if (loadResourceCount != 0)
                return ((IAssetManagerDataProvider) instance).polyloader$loadNResources(loadResourceCount);
            return instance.update(millis);
        }
        return false;
    }

}
