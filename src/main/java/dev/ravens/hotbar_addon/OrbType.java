package dev.ravens.hotbar_addon;

public enum OrbType {
    HEALTH("health"),
    STAMINA("stamina"),
    MANA("mana"),
    ARMOR("armor"),
    AIR("air");

    private final String id;

    OrbType(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public String translationKey() {
        return "orb.ravens_hotbar_addon." + id;
    }
}
