package org.im.polyloader.mixins;

import arc.assets.AssetDescriptor;
import arc.assets.AssetLoaderParameters;
import arc.assets.AssetManager;
import arc.struct.Seq;
import arc.util.Log;
import org.im.polyloader.mixinsHelper.IAssetManagerDataProvider;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AssetManager.class)
public abstract class AssetManagerMixin implements IAssetManagerDataProvider {
    @Shadow @Final Seq<AssetDescriptor<?>> loadQueue;
    @Shadow int toLoad;
    @Shadow public abstract boolean update();
    @Shadow public abstract int getLoadedAssets();
    @Shadow public abstract AssetDescriptor<?> getCurrentLoading();

    @Override
    public Seq<AssetDescriptor<?>> polyloader$getLoadQueue() {
        return loadQueue;
    }
    @Override
    public boolean polyloader$loadNResources(int n) {
        final int loaded = getLoadedAssets();
        boolean result = false;
        int iterations = 0;
        while (iterations < 1_000_000) {
            iterations++;
            AssetDescriptor<?> currentAsset = getCurrentLoading();
            result = update();
            if ((getLoadedAssets() - loaded >= n) || toLoad == 0 || result) {
                if (currentAsset != null)
                    Log.info("[Polyloader] Bound resource: @.\n\tTotal resource count: @", currentAsset.fileName, getLoadedAssets());
                return result;
            }
        }
        Log.info("[Polyloader] Stuck on updating resource @", getCurrentLoading().fileName);
        return result;
    }
    @Inject(method = "load(Ljava/lang/String;Ljava/lang/Class;Larc/assets/AssetLoaderParameters;)Larc/assets/AssetDescriptor;",
    at = @At("HEAD"))
    public synchronized <T> void load(String fileName, Class<T> type, AssetLoaderParameters<T> parameter, CallbackInfoReturnable<AssetDescriptor<T>> cir) {
        Log.info("Loading asset: " + fileName);
    }
}
