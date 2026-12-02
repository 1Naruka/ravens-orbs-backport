package dev.ravens.hotbar_addon.client.orb;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.ravens.hotbar_addon.AddonConfig;
import dev.ravens.hotbar_addon.OrbType;
import dev.ravens.hotbar_addon.client.anim.AnimationMetadata;
import dev.ravens.hotbar_addon.client.anim.AnimationMetadataCache;
import dev.ravens.hotbar_addon.client.anim.NineSliceRenderer;
import dev.ravens.hotbar_addon.client.anim.OrbRenderUtil;
import dev.ravens.hotbar_addon.client.anim.OrbTickHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public abstract class AbstractOrbRenderer {

    private static final float CHUNK_HOLD_ALPHA = 0.5f;
    private static final long CHUNK_DIM_DURATION = 120L;
    private static final long CHUNK_DRAIN_DELAY = 450L;
    private static final float CHUNK_DRAIN_ROWS_PER_MS = 30.0f / 1000.0f;
    private static final long CHUNK_MAX_LIFETIME = 30_000L;
    private static final float FILL_ROWS_PER_MS = 40.0f / 1000.0f;
    private static final long FILL_MAX_STEP_GAP = 250L;
    private static final float FLOW_MAX_AMPLITUDE = 1.5f;
    private static final float FLOW_REFERENCE_WIDTH = 23.0f;
    protected static final int MAX_FADING_CHUNKS = 16;

    private boolean barSetVisible = true;
    private long barDisabledStartTime = 0L;
    private float lastValue = -1.0f;
    private long fullValueStartTime = 0L;
    private float currentTicks = 0.0f;

    private final List<FadingChunk> fadingChunks = new ArrayList<>();
    private float previousValue = -1.0f;
    private float previousMax = -1.0f;

    private float displayedFillPx = -1.0f;
    private long lastFillUpdateTime = 0L;
    private int liveFillEdgePx = 0;

    protected static final class FadingChunk {
        float startValue;
        final float endValue;
        final float denominatorAtCreation;
        final long creationTime;
        final ResourceLocation texture;
        final int animOffset;
        boolean drained;

        FadingChunk(float startValue, float endValue, float denominatorAtCreation,
                    ResourceLocation texture, int animOffset) {
            this.startValue = startValue;
            this.endValue = endValue;
            this.denominatorAtCreation = denominatorAtCreation;
            this.creationTime = System.currentTimeMillis();
            this.texture = texture;
            this.animOffset = animOffset;
        }

        float getAlpha() {
            long elapsed = System.currentTimeMillis() - creationTime;
            if (elapsed >= CHUNK_DIM_DURATION) return CHUNK_HOLD_ALPHA;
            return 1.0f - (1.0f - CHUNK_HOLD_ALPHA) * (elapsed / (float) CHUNK_DIM_DURATION);
        }

        int drainedRows() {
            long drainElapsed = System.currentTimeMillis() - creationTime - CHUNK_DRAIN_DELAY;
            return drainElapsed <= 0 ? 0 : (int) (drainElapsed * CHUNK_DRAIN_ROWS_PER_MS);
        }

        boolean isExpired() {
            return drained || (System.currentTimeMillis() - creationTime) > CHUNK_MAX_LIFETIME;
        }
    }

    public abstract OrbType orbType();

    protected abstract OrbConfig config();

    protected abstract ResourceLocation backgroundTexture();

    protected abstract ResourceLocation foregroundTexture();

    protected abstract ResourceLocation barTexture(Player player, float current, float max);

    protected abstract ResourceLocation previewBarTexture();

    protected abstract AnimationMetadata.AnimationData barAnimation();

    protected abstract AnimationMetadata.ScalingInfo backgroundScaling();

    protected abstract AnimationMetadata.ScalingInfo foregroundScaling();

    protected abstract float currentValue(Player player);

    protected abstract float maxValue(Player player);

    protected boolean shouldRender(Player player) {
        Minecraft mc = Minecraft.getInstance();
        return mc.gameMode != null && mc.gameMode.canHurtPlayer();
    }

    protected boolean shouldFadeWhenFull(Player player, float current, float max) {
        return switch (config().barVisibility()) {
            case ALWAYS -> false;
            case NEVER -> true;
            case SMART_FADE -> smartFadeTrigger(player, current, max);
        };
    }

    protected boolean smartFadeTrigger(Player player, float current, float max) {
        return current >= max;
    }

    protected float effectiveBarMax(Player player, float current, float max) {
        return max;
    }

    protected int leadingFillOffset(Player player, float current, float max, OrbConfig.ScreenRect barRect) {
        return 0;
    }

    protected void renderBetweenBarAndForeground(GuiGraphics graphics, Player player,
                                                 float current, float max, OrbConfig.ScreenRect barRect,
                                                 int animOffset, AnimationMetadata.AnimationData animData) {}

    protected void renderBarOverlays(GuiGraphics graphics, Player player,
                                     float current, float max, OrbConfig.ScreenRect barRect, float alpha) {}

    protected void renderBackgroundOverlays(GuiGraphics graphics, Player player,
                                            OrbConfig.ScreenRect complexRect, float alpha) {}

    protected void renderAuxiliaryText(GuiGraphics graphics, Player player, float alpha) {}

    protected void renderPreviewExtras(GuiGraphics graphics, OrbConfig.ScreenRect complexRect, OrbConfig.ScreenRect barRect) {}

    protected boolean shouldRenderText(float current, float max) {
        return switch (config().textBehavior()) {
            case NEVER -> false;
            case ALWAYS -> true;
            case WHEN_NOT_FULL -> {
                boolean isFull = current >= max;
                if (isFull) {
                    if (lastValue < max || lastValue == -1.0f) {
                        fullValueStartTime = System.currentTimeMillis();
                    }
                    lastValue = current;
                    yield (System.currentTimeMillis() - fullValueStartTime) < OrbRenderUtil.textDisplayDuration();
                }
                lastValue = current;
                yield true;
            }
        };
    }

    public final void render(GuiGraphics graphics, Player player, float partialTick) {
        if (player == null || !shouldRender(player)) return;

        OrbConfig cfg = config();
        float current = currentValue(player);
        float max = maxValue(player);

        updateChunkTracking(player, current, max, partialTick);

        boolean alwaysVisible = cfg.barVisibility() == OrbConfig.BarVisibility.ALWAYS;
        boolean shouldFade = !alwaysVisible && shouldFadeWhenFull(player, current, max);
        setVisibility(!shouldFade);

        long offDuration = OrbRenderUtil.FADE_HOLD_DURATION + OrbRenderUtil.BAR_FADEOUT_DURATION;
        if (!alwaysVisible && !isVisible() && (System.currentTimeMillis() - barDisabledStartTime) > offDuration) {
            return;
        }

        float alpha = alwaysVisible ? 1.0f : currentAlpha();
        if (alpha <= 0.001f) return;
        int tint = OrbRenderUtil.whiteWithAlpha(alpha);

        OrbConfig.ScreenRect complexRect = getComplexRect(cfg);

        graphics.pose().pushPose();
        try {
            if (cfg.enableBackground()) {
                OrbConfig.ScreenRect bgRect = getBackgroundRect(complexRect, cfg);
                ResourceLocation bgTex = backgroundTexture();
                AnimationMetadata.TextureDimensions bgDims = AnimationMetadataCache.getTextureDimensions(bgTex);
                NineSliceRenderer.renderWithScaling(graphics, bgTex, backgroundScaling(),
                        bgRect.x(), bgRect.y(), bgRect.width(), bgRect.height(),
                        bgDims.width, bgDims.height, tint);
            }

            AnimationMetadata.AnimationData animData = barAnimation();
            float ticks = player.tickCount + partialTick;
            this.currentTicks = ticks;
            int animOffset = AnimationMetadata.calculateAnimationOffset(animData, ticks);

            OrbConfig.ScreenRect barRect = getBarRect(complexRect, cfg);
            boolean rightAnchored = cfg.anchor().side() == OrbConfig.AnchorSide.RIGHT;

            renderBaseBar(graphics, player, current, max, barRect, animOffset, rightAnchored, animData, cfg, tint);
            renderFadingChunks(graphics, player, barRect, current, max, rightAnchored, alpha, animData, cfg);
            renderBetweenBarAndForeground(graphics, player, current, max, barRect, animOffset, animData);
            renderBarOverlays(graphics, player, current, max, barRect, alpha);

            if (cfg.enableForeground()) {
                OrbConfig.ScreenRect fgRect = getForegroundRect(complexRect, cfg);
                ResourceLocation fgTex = foregroundTexture();
                AnimationMetadata.TextureDimensions fgDims = AnimationMetadataCache.getTextureDimensions(fgTex);
                NineSliceRenderer.renderWithScaling(graphics, fgTex, foregroundScaling(),
                        fgRect.x(), fgRect.y(), fgRect.width(), fgRect.height(),
                        fgDims.width, fgDims.height, tint);
            }

            renderBackgroundOverlays(graphics, player, complexRect, alpha);
        } finally {
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
            RenderSystem.disableBlend();
            graphics.pose().popPose();
        }
    }

    public final void renderTextOverlay(GuiGraphics graphics, Player player) {
        if (player == null || !shouldRender(player)) return;

        OrbConfig cfg = config();
        float current = currentValue(player);
        float max = maxValue(player);

        boolean alwaysVisible = cfg.barVisibility() == OrbConfig.BarVisibility.ALWAYS;
        long offDuration = OrbRenderUtil.FADE_HOLD_DURATION + OrbRenderUtil.BAR_FADEOUT_DURATION;
        if (!alwaysVisible && !isVisible() && (System.currentTimeMillis() - barDisabledStartTime) > offDuration) {
            return;
        }

        float alpha = alwaysVisible ? 1.0f : currentAlpha();
        if (alpha <= 0.001f) return;

        if (shouldRenderText(current, max)) {
            renderText(graphics, current, max, alpha, cfg);
        }
        renderAuxiliaryText(graphics, player, alpha);
    }

    public final OrbConfig.ScreenRect getBounds(int userOffsetX, int userOffsetY) {
        return getComplexRect(config(), userOffsetX, userOffsetY);
    }

    public final void renderPreview(GuiGraphics graphics, int userOffsetX, int userOffsetY, float ticks) {
        OrbConfig cfg = config();
        OrbConfig.ScreenRect complexRect = getComplexRect(cfg, userOffsetX, userOffsetY);
        int tint = 0xFFFFFFFF;
        float savedTicks = this.currentTicks;
        this.currentTicks = ticks;

        graphics.pose().pushPose();
        try {
            if (cfg.enableBackground()) {
                OrbConfig.ScreenRect bgRect = getBackgroundRect(complexRect, cfg);
                ResourceLocation bgTex = backgroundTexture();
                AnimationMetadata.TextureDimensions bgDims = AnimationMetadataCache.getTextureDimensions(bgTex);
                NineSliceRenderer.renderWithScaling(graphics, bgTex, backgroundScaling(),
                        bgRect.x(), bgRect.y(), bgRect.width(), bgRect.height(),
                        bgDims.width, bgDims.height, tint);
            }

            AnimationMetadata.AnimationData animData = barAnimation();
            int animOffset = AnimationMetadata.calculateAnimationOffset(animData, ticks);
            OrbConfig.ScreenRect barRect = getBarRect(complexRect, cfg);
            boolean vertical = cfg.fillDirection() == OrbConfig.FillDirection.VERTICAL;
            boolean rightAnchored = cfg.anchor().side() == OrbConfig.AnchorSide.RIGHT;
            int span = vertical ? barRect.height() : barRect.width();
            int previewFill = Math.max(1, Math.round(span * 0.75f));

            paintFillSpan(graphics, previewBarTexture(), barRect, vertical, rightAnchored, animOffset,
                    animData.textureWidth, animData.textureHeight,
                    0, previewFill, false, vertical, tint);

            renderPreviewExtras(graphics, complexRect, barRect);

            if (cfg.enableForeground()) {
                OrbConfig.ScreenRect fgRect = getForegroundRect(complexRect, cfg);
                ResourceLocation fgTex = foregroundTexture();
                AnimationMetadata.TextureDimensions fgDims = AnimationMetadataCache.getTextureDimensions(fgTex);
                NineSliceRenderer.renderWithScaling(graphics, fgTex, foregroundScaling(),
                        fgRect.x(), fgRect.y(), fgRect.width(), fgRect.height(),
                        fgDims.width, fgDims.height, tint);
            }
        } finally {
            this.currentTicks = savedTicks;
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
            RenderSystem.disableBlend();
            graphics.pose().popPose();
        }
    }

    protected final OrbConfig.ScreenRect getComplexRect(OrbConfig cfg) {
        OrbType type = orbType();
        return getComplexRect(cfg, AddonConfig.getOrbOffsetX(type), AddonConfig.getOrbOffsetY(type));
    }

    protected final OrbConfig.ScreenRect getComplexRect(OrbConfig cfg, int extraX, int extraY) {
        OrbConfig.Position base = cfg.anchor().resolve().offset(cfg.totalXOffset() + extraX, cfg.totalYOffset() + extraY);
        return new OrbConfig.ScreenRect(base.x(), base.y(), cfg.backgroundWidth(), cfg.backgroundHeight());
    }

    private static OrbConfig.ScreenRect getBackgroundRect(OrbConfig.ScreenRect complex, OrbConfig cfg) {
        return new OrbConfig.ScreenRect(
                complex.x() + cfg.backgroundXOffset(), complex.y() + cfg.backgroundYOffset(),
                cfg.backgroundWidth(), cfg.backgroundHeight());
    }

    private static OrbConfig.ScreenRect getBarRect(OrbConfig.ScreenRect complex, OrbConfig cfg) {
        return new OrbConfig.ScreenRect(
                complex.x() + cfg.barXOffset(), complex.y() + cfg.barYOffset(),
                cfg.barWidth(), cfg.barHeight());
    }

    private static OrbConfig.ScreenRect getForegroundRect(OrbConfig.ScreenRect complex, OrbConfig cfg) {
        return new OrbConfig.ScreenRect(
                complex.x() + cfg.overlayXOffset(), complex.y() + cfg.overlayYOffset(),
                cfg.overlayWidth(), cfg.overlayHeight());
    }

    private static OrbConfig.ScreenRect getTextRect(OrbConfig.ScreenRect complex, OrbConfig cfg) {
        return new OrbConfig.ScreenRect(
                complex.x() + cfg.textXOffset(), complex.y() + cfg.textYOffset(),
                cfg.textWidth(), cfg.textHeight());
    }

    protected final int restorePreviewWidth(Player player, float current, float max,
                                            float restoreAmount, OrbConfig.ScreenRect barRect) {
        if (restoreAmount <= 0.0f || max <= 0.0f) return 0;
        float denom = effectiveBarMax(player, current, max);
        if (denom <= 0.0f) return 0;
        float clampedRestore = Math.max(0.0f, Math.min(restoreAmount, max - current));
        if (clampedRestore <= 0.0f) return 0;
        float fillRatio = Math.max(0.0f, Math.min(1.0f, current / denom));
        float restoreRatio = clampedRestore / denom;
        int span = config().fillDirection() == OrbConfig.FillDirection.VERTICAL ? barRect.height() : barRect.width();
        int filled = (int) (span * fillRatio);
        int combined = (int) (span * (fillRatio + restoreRatio));
        return combined - filled;
    }

    protected final void renderRestorePreviewChunk(GuiGraphics graphics, Player player,
                                                   float current, float max, float restoreAmount,
                                                   OrbConfig.ScreenRect barRect, int animOffset,
                                                   AnimationMetadata.AnimationData animData) {
        int restoreSize = restorePreviewWidth(player, current, max, restoreAmount, barRect);
        if (restoreSize <= 0) return;
        OrbConfig cfg = config();
        float denom = effectiveBarMax(player, current, max);
        int leadingOffset = leadingFillOffset(player, current, max, barRect);
        float pulse = 0.5f + (OrbTickHandler.getOverlayFlashAlpha() * 0.5f);
        int tint = OrbRenderUtil.whiteWithAlpha(pulse * currentAlpha());
        ResourceLocation texture = barTexture(player, current, max);

        if (cfg.fillDirection() == OrbConfig.FillDirection.VERTICAL) {
            paintFillSpan(graphics, texture, barRect, true, false, animOffset,
                    animData.textureWidth, animData.textureHeight,
                    liveFillEdgePx, liveFillEdgePx + restoreSize, true, true, tint);
            return;
        }

        int filled = (int) (barRect.width() * Math.max(0.0f, Math.min(1.0f, current / denom)));
        boolean rightAnchored = cfg.anchor().side() == OrbConfig.AnchorSide.RIGHT;
        int x;
        int u;
        if (rightAnchored) {
            x = barRect.x() + barRect.width() - filled - restoreSize - leadingOffset;
            u = barRect.width() - filled - restoreSize - leadingOffset;
        } else {
            x = barRect.x() + leadingOffset + filled;
            u = leadingOffset + filled;
        }
        blitTinted(graphics, texture, x, barRect.y(), u, animOffset,
                restoreSize, barRect.height(), animData.textureWidth, animData.textureHeight, tint);
    }

    private void renderBaseBar(GuiGraphics graphics, Player player, float current, float max,
                               OrbConfig.ScreenRect barRect, int animOffset, boolean rightAnchored,
                               AnimationMetadata.AnimationData animData, OrbConfig cfg, int tint) {
        ResourceLocation tex = barTexture(player, current, max);
        float denom = effectiveBarMax(player, current, max);
        float ratio = (denom <= 0.0f) ? 0.0f : Math.max(0.0f, Math.min(1.0f, current / denom));
        int leadingOffset = leadingFillOffset(player, current, max, barRect);
        boolean vertical = cfg.fillDirection() == OrbConfig.FillDirection.VERTICAL;
        int span = vertical ? barRect.height() : barRect.width();

        int filled = (int) (span * ratio);
        if (filled <= 0 && current > 0.0f) filled = 1;
        int targetEdge = filled <= 0 ? leadingOffset : leadingOffset + filled;
        liveFillEdgePx = stepDisplayedFill(targetEdge);
        if (liveFillEdgePx <= leadingOffset) return;

        paintFillSpan(graphics, tex, barRect, vertical, rightAnchored, animOffset,
                animData.textureWidth, animData.textureHeight,
                leadingOffset, liveFillEdgePx, false, true, tint);
    }

    private int stepDisplayedFill(int targetEdge) {
        long now = System.currentTimeMillis();
        long gap = now - lastFillUpdateTime;
        lastFillUpdateTime = now;
        if (displayedFillPx < 0.0f || targetEdge <= displayedFillPx || gap > FILL_MAX_STEP_GAP) {
            displayedFillPx = targetEdge;
        } else {
            displayedFillPx = Math.min(targetEdge, displayedFillPx + gap * FILL_ROWS_PER_MS);
        }
        return (int) displayedFillPx;
    }

    protected final void paintFillSpan(GuiGraphics graphics, ResourceLocation texture, OrbConfig.ScreenRect barRect,
                                       boolean vertical, boolean rightAnchored, int animOffset,
                                       int textureWidth, int textureHeight, int fromPx, int toPx,
                                       boolean flowingFrom, boolean flowingTo, int tint) {
        int span = vertical ? barRect.height() : barRect.width();
        if (!vertical || (!flowingFrom && !flowingTo)) {
            blitSpanRun(graphics, texture, barRect, vertical, rightAnchored, animOffset, textureWidth, textureHeight,
                    0, vertical ? barRect.width() : barRect.height(),
                    Math.max(0, fromPx), Math.min(span, toPx), tint);
            return;
        }

        int lanes = barRect.width();
        int runStart = 0;
        int runLo = 0;
        int runHi = 0;
        for (int lane = 0; lane <= lanes; lane++) {
            int lo = 0;
            int hi = 0;
            if (lane < lanes) {
                lo = Math.max(0, fromPx + (flowingFrom ? flowOffset(lane, lanes, fromPx, span) : 0));
                hi = Math.min(span, toPx + (flowingTo ? flowOffset(lane, lanes, toPx, span) : 0));
            }
            if (lane > 0 && (lane == lanes || lo != runLo || hi != runHi)) {
                blitSpanRun(graphics, texture, barRect, true, rightAnchored, animOffset, textureWidth, textureHeight,
                        runStart, lane - runStart, runLo, runHi, tint);
                runStart = lane;
            }
            runLo = lo;
            runHi = hi;
        }
    }

    private static void blitSpanRun(GuiGraphics graphics, ResourceLocation texture, OrbConfig.ScreenRect barRect,
                                    boolean vertical, boolean rightAnchored, int animOffset,
                                    int textureWidth, int textureHeight,
                                    int laneStart, int laneCount, int lo, int hi, int tint) {
        int length = hi - lo;
        if (length <= 0 || laneCount <= 0) return;
        if (vertical) {
            int fromTop = barRect.height() - hi;
            blitTinted(graphics, texture, barRect.x() + laneStart, barRect.y() + fromTop,
                    laneStart, animOffset + fromTop, laneCount, length, textureWidth, textureHeight, tint);
            return;
        }
        int u = rightAnchored ? barRect.width() - hi : lo;
        blitTinted(graphics, texture, barRect.x() + u, barRect.y() + laneStart,
                u, animOffset + laneStart, length, laneCount, textureWidth, textureHeight, tint);
    }

    protected static void blitTinted(GuiGraphics graphics, ResourceLocation texture, int x, int y,
                                     int u, int v, int width, int height,
                                     int textureWidth, int textureHeight, int tint) {
        if (width <= 0 || height <= 0) return;
        float a = ((tint >> 24) & 0xFF) / 255.0f;
        float r = ((tint >> 16) & 0xFF) / 255.0f;
        float g = ((tint >> 8) & 0xFF) / 255.0f;
        float b = (tint & 0xFF) / 255.0f;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(r, g, b, a);
        try {
            graphics.blit(texture, x, y, u, v, width, height, textureWidth, textureHeight);
        } finally {
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
            RenderSystem.disableBlend();
        }
    }

    private int flowOffset(int lane, int lanes, int edgePx, int span) {
        float amplitude = Math.min(FLOW_MAX_AMPLITUDE, Math.min(edgePx, span - edgePx));
        if (amplitude <= 0.0f) return 0;
        float x = lane * (FLOW_REFERENCE_WIDTH / (float) Math.max(1, lanes));
        float t = currentTicks;
        float wave = 0.6f * (float) Math.sin(x * 0.35f + t * 0.22f)
                + 0.4f * (float) Math.sin(x * 0.83f - t * 0.31f);
        return Math.round(amplitude * wave);
    }

    private void updateChunkTracking(Player player, float current, float max, float partialTick) {
        Iterator<FadingChunk> it = fadingChunks.iterator();
        while (it.hasNext()) {
            FadingChunk chunk = it.next();
            if (chunk.isExpired() || current >= chunk.endValue) it.remove();
        }
        if (previousValue > 0.0f && current < previousValue && previousMax == max) {
            float chunkStart = Math.max(0.0f, current);
            float denomAtCreation = effectiveBarMax(player, current, max);
            ResourceLocation texture = barTexture(player, current, max);
            FadingChunk newest = fadingChunks.isEmpty() ? null : fadingChunks.get(fadingChunks.size() - 1);
            if (newest != null && newest.denominatorAtCreation == denomAtCreation && newest.texture.equals(texture)) {
                newest.startValue = Math.min(newest.startValue, chunkStart);
            } else {
                if (fadingChunks.size() >= MAX_FADING_CHUNKS) fadingChunks.remove(0);
                int animOffset = AnimationMetadata.calculateAnimationOffset(barAnimation(), player.tickCount + partialTick);
                fadingChunks.add(new FadingChunk(chunkStart, previousValue, denomAtCreation, texture, animOffset));
            }
        }
        previousValue = current;
        previousMax = max;
    }

    private void renderFadingChunks(GuiGraphics graphics, Player player, OrbConfig.ScreenRect barRect,
                                    float current, float max, boolean rightAnchored, float parentAlpha,
                                    AnimationMetadata.AnimationData animData, OrbConfig cfg) {
        paintFadingChunks(graphics, fadingChunks, barRect, rightAnchored,
                leadingFillOffset(player, current, max, barRect), liveFillEdgePx, true,
                parentAlpha, animData, cfg);
    }

    protected final void paintFadingChunks(GuiGraphics graphics, List<FadingChunk> chunks,
                                           OrbConfig.ScreenRect barRect, boolean rightAnchored, int zoneOffset,
                                           float parentAlpha, AnimationMetadata.AnimationData animData,
                                           OrbConfig cfg) {
        paintFadingChunks(graphics, chunks, barRect, rightAnchored, zoneOffset, 0, false,
                parentAlpha, animData, cfg);
    }

    private void paintFadingChunks(GuiGraphics graphics, List<FadingChunk> chunks,
                                   OrbConfig.ScreenRect barRect, boolean rightAnchored, int zoneOffset,
                                   int floorPx, boolean flowingEdges, float parentAlpha,
                                   AnimationMetadata.AnimationData animData, OrbConfig cfg) {
        if (chunks.isEmpty()) return;
        boolean vertical = cfg.fillDirection() == OrbConfig.FillDirection.VERTICAL;
        int span = vertical ? barRect.height() : barRect.width();
        for (FadingChunk chunk : chunks) {
            float denom = chunk.denominatorAtCreation;
            if (denom <= 0.0f) continue;
            float startRatio = Math.max(0.0f, Math.min(1.0f, chunk.startValue / denom));
            float endRatio = Math.max(0.0f, Math.min(1.0f, chunk.endValue / denom));
            int bottom = Math.max(floorPx, zoneOffset + (int) (span * startRatio));
            int top = zoneOffset + (int) (span * endRatio) - chunk.drainedRows();
            if (top <= bottom) {
                chunk.drained = true;
                continue;
            }
            float a = chunk.getAlpha() * parentAlpha;
            if (a <= 0.0f) continue;
            paintFillSpan(graphics, chunk.texture, barRect, vertical, rightAnchored, chunk.animOffset,
                    animData.textureWidth, animData.textureHeight, bottom, top,
                    flowingEdges, flowingEdges, OrbRenderUtil.whiteWithAlpha(a));
        }
    }

    private void renderText(GuiGraphics graphics, float current, float max, float barAlpha, OrbConfig cfg) {
        OrbConfig.ScreenRect textRect = getTextRect(getComplexRect(cfg), cfg);
        int textX = textRect.x() + (textRect.width() / 2);
        int textY = textRect.y() + (textRect.height() / 2);
        int baseColor = cfg.textColor() & 0xFFFFFF;
        int alpha = Math.max(10, Math.min(255, (int) (cfg.textOpacity() * barAlpha)));
        int color = (alpha << 24) | baseColor;

        OrbConfig.HorizontalAlignment alignment = cfg.textAlign();
        int baseX = switch (alignment) {
            case CENTER -> textX;
            case RIGHT -> textRect.x() + textRect.width();
            case LEFT -> textRect.x();
        };

        float visibleFraction = textVisibleFraction(current, max, cfg);
        OrbRenderUtil.renderText(current, max, graphics, baseX, textY, cfg.textScale(), color, alignment, visibleFraction);
    }

    private float textVisibleFraction(float current, float max, OrbConfig cfg) {
        if (cfg.textBehavior() == OrbConfig.TextBehavior.WHEN_NOT_FULL && current >= max) {
            long elapsed = System.currentTimeMillis() - fullValueStartTime;
            if (elapsed <= OrbRenderUtil.FADE_HOLD_DURATION) return 1.0f;
            long fadeElapsed = elapsed - OrbRenderUtil.FADE_HOLD_DURATION;
            return Math.max(0.0f, 1.0f - (fadeElapsed / (float) OrbRenderUtil.TEXT_FADEOUT_DURATION));
        }
        return 1.0f;
    }

    private void setVisibility(boolean visible) {
        if (barSetVisible != visible) {
            if (!visible) barDisabledStartTime = System.currentTimeMillis();
            barSetVisible = visible;
        }
    }

    private boolean isVisible() {
        return barSetVisible;
    }

    protected final float currentTicks() {
        return currentTicks;
    }

    public final float currentAlpha() {
        if (isVisible()) return 1.0f;
        long elapsed = System.currentTimeMillis() - barDisabledStartTime;
        if (elapsed < OrbRenderUtil.FADE_HOLD_DURATION) return 1.0f;
        long fadeElapsed = elapsed - OrbRenderUtil.FADE_HOLD_DURATION;
        if (fadeElapsed >= OrbRenderUtil.BAR_FADEOUT_DURATION) return 0.0f;
        return Math.max(0.0f, 1.0f - (fadeElapsed / (float) OrbRenderUtil.BAR_FADEOUT_DURATION));
    }
}
