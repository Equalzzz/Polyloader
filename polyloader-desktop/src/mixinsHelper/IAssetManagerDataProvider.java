package org.im.polyloader.mixinsHelper;

import arc.assets.AssetDescriptor;
import arc.struct.Seq;

public interface IAssetManagerDataProvider {
    Seq<AssetDescriptor<?>> polyloader$getLoadQueue();
    boolean polyloader$loadNResources(int n);
}
