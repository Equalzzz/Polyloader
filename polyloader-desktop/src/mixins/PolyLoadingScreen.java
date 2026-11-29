package org.im.polyloader.mixins;

import arc.Core;
import arc.assets.AssetManager;
import arc.fx.FxProcessor;
import arc.fx.filters.BloomFilter;
import arc.graphics.Color;
import arc.graphics.Texture;
import arc.graphics.g2d.*;
import arc.scene.ui.layout.Scl;
import arc.util.Log;
import arc.util.Time;
import arc.util.Tmp;
import mindustry.graphics.LoadRenderer;
import mindustry.graphics.Pal;
import org.im.polyloader.mixinsHelper.IAssetManagerDataProvider;
import org.im.polyloader.mixinsHelper.IPolyLoadingScreen;
import org.im.polyloader.mixinsHelper.Poly;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LoadRenderer.class)
public class PolyLoadingScreen implements IPolyLoadingScreen {
    @Shadow private int lastLength = -1;
    @Shadow private FxProcessor fx;
    @Shadow private BloomFilter bloom;
    @Shadow private long lastFrameTime;
    @Unique private Poly polyloader$poly;
    @Unique private Thread polyloader$polythread;
    @Unique private int polyloader$assetsToLoad = 1;
    @Unique private int polyloader$previousLoadQueueSize = -1;
    /**
     * @author Isaac Mercer
     * @reason This loading is also cool
     */
    @Overwrite
    public void draw() {
        // Delta-time
        if (lastFrameTime == 0)
            lastFrameTime = Time.millis();
        float dt = Time.timeSinceMillis(lastFrameTime) / 1000f;
        lastFrameTime = Time.millis();

        // Shorthands
        arc.Graphics graphics = Core.graphics;
        AssetManager assets = Core.assets;
        var polyloader$assets = (IAssetManagerDataProvider) assets;
        // POLYLOADER: Check how much space assets take up

        //if (polyloader$poly == null) {
        //    Seq<AssetDescriptor<?>> loadQueue = polyloader$assets.polyloader$getLoadQueue();
        //    Log.info("[Polyloader] Awaiting to load @ assets", loadQueue.size);
        //    for (var asset : loadQueue) {
        //        if (asset.file == null) {
        //            AssetLoader<?, ?> assetLoader = assets.getLoader(asset.type, asset.fileName);
        //            try {
        //                Fi file = assetLoader.resolve(asset.fileName);
        //                Log.info(String.format("[Polyloader] Asset: %s; size: %d", file.absolutePath(), file.length()));
        //            }
        //            catch (Exception ignore) {}
        //        }
        //    }
        //}

        if (fx.getWidth() != graphics.getWidth() || fx.getHeight() != graphics.getHeight())
            fx.resize(graphics.getWidth(), graphics.getHeight());

        bloom.combine.src2int = 0.8f;
        bloom.rebind();
        fx.begin();

        int loadedAssets = assets.getLoadedAssets();
        if (loadedAssets != lastLength) {
            lastLength = loadedAssets;
        }

        if (polyloader$assets.polyloader$getLoadQueue().size != polyloader$previousLoadQueueSize){
            polyloader$previousLoadQueueSize = polyloader$assets.polyloader$getLoadQueue().size;
            Log.info("[Polyloader] Load queue size: @", polyloader$previousLoadQueueSize);
        }

        graphics.clear(Color.black);
        float w = Core.graphics.getWidth(), h = Core.graphics.getHeight(), s = Scl.scl();
        //s = 2f;

        int lightVerts = 20;
        float lightRad = Math.max(w, h)*0.6f;
        float stroke = 5f * s;

        //subtle glow in the middle of bg (behind everything)
        Fill.light(w/2, h/2, lightVerts, lightRad, Tmp.c1.set(Pal.heal).mul(0.1f).a(0.15f), Color.clear);

        float space = s*(60);
        float progress = assets.getProgress();
        int dotw = (int)(w / space)/2 + 1;
        int doth = (int)(h / space)/2 + 1;


        //diagonal stripes on bg
        Draw.color(Pal.accent, Color.black, 0.9f);

        Lines.stroke(stroke);

        for(int cx = -dotw; cx <= dotw; cx++){
            for(int cy = -doth; cy <= doth; cy++){
                float dx = cx * space + w/2f, dy = cy * space + h/2f;
                Lines.poly(dx, dy, 4, space/2f);
            }
        }
        Draw.flush();

        // Create a poly
        if (polyloader$poly == null) {
            assets.load("sprites/sprites.aatls", TextureAtlas.class);
            assets.load("sprites/sprites4.png", Texture.class);
            assets.finishLoadingAsset("sprites/sprites.aatls");
            assets.finishLoadingAsset("sprites/sprites4.png");
            TextureAtlas atlas = assets.get("sprites/sprites.aatls", TextureAtlas.class);
            polyloader$poly = new Poly(new Texture(atlas.getPixmap("unit-poly-full").crop()), w/2 - w/40, h/2 - h/40, 80 * s, 80 * s, 0f);
            polyloader$polythread = new Thread(this::polyloader$updateTask);
            polyloader$polythread.setDaemon(true);
            polyloader$polythread.start();
        }
        polyloader$poly.draw();

        fx.end();
        fx.applyEffects();

        fx.render();
    }

    @Inject(method = "dispose", at = @At("TAIL"))
    public void dispose(CallbackInfo ci) {
        polyloader$polythread.interrupt();
        polyloader$poly.dispose();
        Log.info("[Polyloader] LOADING ENDED");
        Log.info("[Polyloader] Loaded @ assets", Core.assets.getLoadedAssets());
    }
    @Unique
    private void polyloader$updateTask(){
        while(!polyloader$polythread.isInterrupted()) {
            polyloader$poly.update();
        }
    }

    @Override
    public boolean polyloader$isResourceLoadPaused() {
        return false;
    }

    @Override
    public int polyloader$getDemandedResourceCount() {
        return polyloader$assetsToLoad;
    }
}
