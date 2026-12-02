package dev.ravens.hotbar_addon.client.orb;

import net.minecraft.client.Minecraft;

public record OrbConfig(
        int backgroundWidth,
        int backgroundHeight,
        int backgroundXOffset,
        int backgroundYOffset,
        int barWidth,
        int barHeight,
        int barXOffset,
        int barYOffset,
        int overlayWidth,
        int overlayHeight,
        int overlayXOffset,
        int overlayYOffset,
        int textXOffset,
        int textYOffset,
        int textWidth,
        int textHeight,
        float textScale,
        int textColor,
        int textOpacity,
        HorizontalAlignment textAlign,
        int totalXOffset,
        int totalYOffset,
        AnchorPlacement anchor,
        boolean enableBackground,
        boolean enableForeground,
        BarVisibility barVisibility,
        FillDirection fillDirection,
        TextBehavior textBehavior
) {

    public enum FillDirection {
        HORIZONTAL,
        VERTICAL
    }

    public enum HorizontalAlignment {
        LEFT,
        CENTER,
        RIGHT
    }

    public enum BarVisibility {
        ALWAYS,
        SMART_FADE,
        NEVER
    }

    public enum TextBehavior {
        NEVER,
        WHEN_NOT_FULL,
        ALWAYS
    }

    public enum AnchorSide {
        LEFT,
        RIGHT
    }

    public enum AnchorPlacement {
        HEALTH(AnchorSide.LEFT),
        ARMOR(AnchorSide.LEFT),
        HUNGER(AnchorSide.RIGHT),
        AIR(AnchorSide.RIGHT);

        private final AnchorSide side;

        AnchorPlacement(AnchorSide side) {
            this.side = side;
        }

        public AnchorSide side() {
            return side;
        }

        public Position resolve() {
            Minecraft mc = Minecraft.getInstance();
            int screenWidth = mc.getWindow().getGuiScaledWidth();
            int screenHeight = mc.getWindow().getGuiScaledHeight();
            return switch (this) {
                case HEALTH -> new Position((screenWidth / 2) - 91, screenHeight - 40);
                case ARMOR -> new Position((screenWidth / 2) - 91, screenHeight - 40 - 66 - 1);
                case HUNGER -> new Position((screenWidth / 2) + 91, screenHeight - 40);
                case AIR -> new Position((screenWidth / 2) + 91, screenHeight - 40 - 66 - 1);
            };
        }
    }

    public record Position(int x, int y) {
        public Position offset(int dx, int dy) {
            return new Position(x + dx, y + dy);
        }
    }

    public record ScreenRect(int x, int y, int width, int height) {}
}
