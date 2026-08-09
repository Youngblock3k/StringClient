package me.stringclient.util.font;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import net.minecraft.client.gl.GpuSampler;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;

import java.util.OptionalDouble;
import java.util.function.Supplier;

public class LinearFilteringBackendTexture extends NativeImageBackedTexture {

    private GpuSampler linearSampler;

    public LinearFilteringBackendTexture(Supplier<String> nameSupplier, NativeImage image) {
        super(nameSupplier, image);
    }

    @Override
    public GpuSampler getSampler() {
        if (linearSampler == null) {
            linearSampler = RenderSystem.getDevice().createSampler(
                    AddressMode.CLAMP_TO_EDGE,
                    AddressMode.CLAMP_TO_EDGE,
                    FilterMode.LINEAR,
                    FilterMode.LINEAR,
                    1,
                    OptionalDouble.empty()
            );
        }
        return linearSampler;
    }

    @Override
    public void close() {
        if (linearSampler != null) linearSampler.close();
        super.close();
    }
}
