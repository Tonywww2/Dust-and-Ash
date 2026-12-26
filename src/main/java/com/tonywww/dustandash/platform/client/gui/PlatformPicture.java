package com.tonywww.dustandash.platform.client.gui;

import com.mojang.blaze3d.platform.NativeImage;
import com.tonywww.dustandash.platform.PlatformIdentifier;
import net.minecraft.client.Minecraft;
//? if >=26.4 {
/*import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
*///?} else {
import net.minecraft.client.renderer.texture.DynamicTexture;
//?}

/** A picture that the game draws itself, pixel by pixel. The canvas draws it as the texture {@code path}. */
public final class PlatformPicture {
    private final int width;
    private final int height;
    private final NativeImage pixels;
    //? if >=26.4 {
    /*private final TextureResources texture;
    *///?} else {
    private final DynamicTexture texture;
    //?}

    /** Only while the game draws. */
    public PlatformPicture(String path, int width, int height) {
        this.width = width;
        this.height = height;
        this.pixels = new NativeImage(width, height, true);
        var textures = Minecraft.getInstance().getTextureManager();
        //? if <26.1 {
        this.texture = new DynamicTexture(pixels);
        textures.register(PlatformIdentifier.id(path), texture);
        //?}
        //? if >=26.1 && <26.4 {
        /*this.texture = new DynamicTexture(() -> path, pixels);
        textures.register(PlatformIdentifier.id(path), texture);
        *///?}
        //? if >=26.4 {
        /*this.texture = TextureResources.from2dImage(() -> path, pixels);
        textures.registerProvider(PlatformIdentifier.id(path), new ExternalTextureProvider(texture));
        *///?}
    }

    public void clear() {
        pixels.fillRect(0, 0, width, height, 0);
    }

    /** Pixels outside the picture are left out. */
    public void set(int x, int y, int argb) {
        if (x < 0 || y < 0 || x >= width || y >= height) {
            return;
        }
        //? if >=26.1 {
        /*pixels.setPixel(x, y, argb);
        *///?} else {
        pixels.setPixelRGBA(x, y, argb & 0xFF00FF00 | (argb & 0xFF) << 16 | argb >> 16 & 0xFF);
        //?}
    }

    /** Shows what was drawn. */
    public void upload() {
        //? if >=26.4 {
        /*pixels.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), texture.texture());
        *///?} else {
        texture.upload();
        //?}
    }
}
