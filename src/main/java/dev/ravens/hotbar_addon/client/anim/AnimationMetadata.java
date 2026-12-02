package dev.ravens.hotbar_addon.client.anim;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import dev.ravens.hotbar_addon.RavensHotbarAddon;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

public final class AnimationMetadata {

    private AnimationMetadata() {}

    public static final class AnimationData {
        public final int frametime;
        public final int frameHeight;
        public final int totalFrames;
        public final boolean interpolate;
        public final int textureWidth;
        public final int textureHeight;

        public AnimationData(int frametime, int frameHeight, int totalFrames, boolean interpolate,
                             int textureWidth, int textureHeight) {
            this.frametime = Math.max(1, frametime);
            this.frameHeight = Math.max(1, frameHeight);
            this.totalFrames = Math.max(1, totalFrames);
            this.interpolate = interpolate;
            this.textureWidth = Math.max(1, textureWidth);
            this.textureHeight = Math.max(1, textureHeight);
        }
    }

    public static final class TextureDimensions {
        public final int width;
        public final int height;

        public TextureDimensions(int width, int height) {
            this.width = Math.max(1, width);
            this.height = Math.max(1, height);
        }
    }

    public enum ScalingMode {
        NONE,
        STRETCH,
        TILE,
        NINE_SLICE
    }

    public static final class SourceRegion {
        public final int u;
        public final int v;
        public final int width;
        public final int height;

        public SourceRegion(int u, int v, int width, int height) {
            this.u = u;
            this.v = v;
            this.width = width;
            this.height = height;
        }

        public static SourceRegion fullTexture(int width, int height) {
            return new SourceRegion(0, 0, width, height);
        }
    }

    public static final class NineSliceData {
        public final int left;
        public final int right;
        public final int top;
        public final int bottom;
        public final ScalingMode edgeMode;
        public final ScalingMode centerMode;
        public final SourceRegion sourceRegion;

        public NineSliceData(int left, int right, int top, int bottom,
                             ScalingMode edgeMode, ScalingMode centerMode,
                             SourceRegion sourceRegion) {
            this.left = left;
            this.right = right;
            this.top = top;
            this.bottom = bottom;
            this.edgeMode = edgeMode;
            this.centerMode = centerMode;
            this.sourceRegion = sourceRegion;
        }
    }

    public static final class ScalingInfo {
        public final ScalingMode mode;
        public final NineSliceData nineSlice;
        public final SourceRegion sourceRegion;

        private ScalingInfo(ScalingMode mode, NineSliceData nineSlice, SourceRegion sourceRegion) {
            this.mode = mode;
            this.nineSlice = nineSlice;
            this.sourceRegion = sourceRegion;
        }

        public static ScalingInfo none() {
            return new ScalingInfo(ScalingMode.NONE, null, null);
        }

        public static ScalingInfo none(SourceRegion sourceRegion) {
            return new ScalingInfo(ScalingMode.NONE, null, sourceRegion);
        }

        public static ScalingInfo stretch() {
            return new ScalingInfo(ScalingMode.STRETCH, null, null);
        }

        public static ScalingInfo stretch(SourceRegion sourceRegion) {
            return new ScalingInfo(ScalingMode.STRETCH, null, sourceRegion);
        }

        public static ScalingInfo tile() {
            return new ScalingInfo(ScalingMode.TILE, null, null);
        }

        public static ScalingInfo tile(SourceRegion sourceRegion) {
            return new ScalingInfo(ScalingMode.TILE, null, sourceRegion);
        }

        public static ScalingInfo nineSlice(int left, int right, int top, int bottom,
                                            ScalingMode edgeMode, ScalingMode centerMode) {
            return new ScalingInfo(ScalingMode.NINE_SLICE,
                    new NineSliceData(left, right, top, bottom, edgeMode, centerMode, null), null);
        }

        public static ScalingInfo nineSlice(int left, int right, int top, int bottom,
                                            ScalingMode edgeMode, ScalingMode centerMode,
                                            SourceRegion sourceRegion) {
            return new ScalingInfo(ScalingMode.NINE_SLICE,
                    new NineSliceData(left, right, top, bottom, edgeMode, centerMode, sourceRegion), sourceRegion);
        }

        public boolean isNineSlice() {
            return mode == ScalingMode.NINE_SLICE && nineSlice != null;
        }
    }

    public enum TextureType {
        BAR,
        BACKGROUND,
        FOREGROUND,
        OVERLAY_STATIC,
        OVERLAY_ANIMATED
    }

    public static AnimationData loadAnimationData(ResourceManager resourceManager, ResourceLocation textureLocation) {
        ResourceLocation mcmetaLocation = new ResourceLocation(
                textureLocation.getNamespace(),
                textureLocation.getPath() + ".mcmeta"
        );

        TextureDimensions dims = loadTextureDimensions(resourceManager, textureLocation);

        try {
            Optional<Resource> resourceOpt = resourceManager.getResource(mcmetaLocation);
            if (resourceOpt.isEmpty()) {
                return new AnimationData(1, dims.height, 1, false, dims.width, dims.height);
            }

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(resourceOpt.get().open(), StandardCharsets.UTF_8))) {
                JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
                if (!root.has("animation") || !root.get("animation").isJsonObject()) {
                    return new AnimationData(1, dims.height, 1, false, dims.width, dims.height);
                }

                JsonObject animation = root.getAsJsonObject("animation");
                int frametime = animation.has("frametime") ? Math.max(1, animation.get("frametime").getAsInt()) : 2;
                boolean interpolate = animation.has("interpolate") && animation.get("interpolate").getAsBoolean();

                int frameHeight;
                if (animation.has("height")) {
                    frameHeight = Math.max(1, animation.get("height").getAsInt());
                } else if (animation.has("frameHeight")) {
                    frameHeight = Math.max(1, animation.get("frameHeight").getAsInt());
                } else {
                    frameHeight = dims.height;
                }

                int totalFrames = Math.max(1, dims.height / frameHeight);
                return new AnimationData(frametime, frameHeight, totalFrames, interpolate, dims.width, dims.height);
            }
        } catch (Exception e) {
            RavensHotbarAddon.LOGGER.warn("Failed to parse animation .mcmeta for {}", textureLocation, e);
            return new AnimationData(1, dims.height, 1, false, dims.width, dims.height);
        }
    }

    public static TextureDimensions loadTextureDimensions(ResourceManager resourceManager, ResourceLocation textureLocation) {
        try {
            Optional<Resource> resourceOpt = resourceManager.getResource(textureLocation);
            if (resourceOpt.isEmpty()) {
                return new TextureDimensions(64, 66);
            }
            try (InputStream stream = resourceOpt.get().open();
                 NativeImage image = NativeImage.read(stream)) {
                return new TextureDimensions(image.getWidth(), image.getHeight());
            }
        } catch (Exception e) {
            RavensHotbarAddon.LOGGER.warn("Failed to read texture dimensions for {}", textureLocation, e);
            return new TextureDimensions(64, 66);
        }
    }

    public static int calculateAnimationOffset(AnimationData data, float ticks) {
        if (data.totalFrames <= 1) return 0;
        int currentFrame = (int) ((ticks / data.frametime) % data.totalFrames);
        if (currentFrame < 0) currentFrame = 0;
        return currentFrame * data.frameHeight;
    }

    public static ScalingInfo loadScalingInfo(ResourceManager resourceManager,
                                              ResourceLocation textureLocation,
                                              TextureType textureType) {
        ResourceLocation mcmetaLocation = new ResourceLocation(
                textureLocation.getNamespace(),
                textureLocation.getPath() + ".mcmeta"
        );

        try {
            Optional<Resource> resourceOpt = resourceManager.getResource(mcmetaLocation);
            if (resourceOpt.isEmpty()) {
                return getDefaultScaling(textureType);
            }

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(resourceOpt.get().open(), StandardCharsets.UTF_8))) {
                JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();

                if (root.has("dynamic_resource_bars") && root.get("dynamic_resource_bars").isJsonObject()) {
                    JsonObject custom = root.getAsJsonObject("dynamic_resource_bars");
                    if (custom.has("scaling")) {
                        return parseCustomScaling(custom, textureType);
                    }
                }

                if (root.has("gui") && root.get("gui").isJsonObject()) {
                    JsonObject gui = root.getAsJsonObject("gui");
                    if (gui.has("scaling") && gui.get("scaling").isJsonObject()) {
                        JsonObject scaling = gui.getAsJsonObject("scaling");
                        if (scaling.has("type")) {
                            String type = scaling.get("type").getAsString().toLowerCase();
                            return switch (type) {
                                case "none" -> ScalingInfo.none();
                                case "stretch" -> ScalingInfo.stretch();
                                case "tile" -> ScalingInfo.tile();
                                default -> getDefaultScaling(textureType);
                            };
                        }
                    }
                }
            }
        } catch (Exception e) {
            RavensHotbarAddon.LOGGER.warn("Failed to parse scaling .mcmeta for {}", textureLocation, e);
        }

        return getDefaultScaling(textureType);
    }

    private static ScalingInfo parseCustomScaling(JsonObject custom, TextureType textureType) {
        if (custom.get("scaling").isJsonPrimitive()) {
            String scalingStr = custom.get("scaling").getAsString().toLowerCase();
            SourceRegion sourceRegion = custom.has("source") && custom.get("source").isJsonObject()
                    ? parseSourceRegion(custom.getAsJsonObject("source")) : null;
            return switch (scalingStr) {
                case "none" -> sourceRegion != null ? ScalingInfo.none(sourceRegion) : ScalingInfo.none();
                case "tile" -> sourceRegion != null ? ScalingInfo.tile(sourceRegion) : ScalingInfo.tile();
                case "stretch" -> sourceRegion != null ? ScalingInfo.stretch(sourceRegion) : ScalingInfo.stretch();
                default -> getDefaultScaling(textureType);
            };
        }

        if (custom.get("scaling").isJsonObject()) {
            JsonObject scaling = custom.getAsJsonObject("scaling");
            if (scaling.has("type") && "nine_slice".equals(scaling.get("type").getAsString())
                    && scaling.has("left") && scaling.has("right")
                    && scaling.has("top") && scaling.has("bottom")) {
                int left = scaling.get("left").getAsInt();
                int right = scaling.get("right").getAsInt();
                int top = scaling.get("top").getAsInt();
                int bottom = scaling.get("bottom").getAsInt();
                ScalingMode edgeMode = scaling.has("edges") && "tile".equalsIgnoreCase(scaling.get("edges").getAsString())
                        ? ScalingMode.TILE : ScalingMode.STRETCH;
                ScalingMode centerMode = scaling.has("center") && "tile".equalsIgnoreCase(scaling.get("center").getAsString())
                        ? ScalingMode.TILE : ScalingMode.STRETCH;
                SourceRegion sourceRegion = scaling.has("source") && scaling.get("source").isJsonObject()
                        ? parseSourceRegion(scaling.getAsJsonObject("source")) : null;
                return ScalingInfo.nineSlice(left, right, top, bottom, edgeMode, centerMode, sourceRegion);
            }
        }

        return getDefaultScaling(textureType);
    }

    private static SourceRegion parseSourceRegion(JsonObject source) {
        if (source.has("width") && source.has("height")) {
            int u = source.has("u") ? source.get("u").getAsInt() : 0;
            int v = source.has("v") ? source.get("v").getAsInt() : 0;
            return new SourceRegion(u, v, source.get("width").getAsInt(), source.get("height").getAsInt());
        }
        return null;
    }

    private static ScalingInfo getDefaultScaling(TextureType type) {
        return switch (type) {
            case BACKGROUND, FOREGROUND -> ScalingInfo.none();
            case OVERLAY_STATIC, BAR -> ScalingInfo.stretch();
            case OVERLAY_ANIMATED -> ScalingInfo.nineSlice(3, 3, 2, 2, ScalingMode.TILE, ScalingMode.TILE);
        };
    }
}
