package dev.ravens.hotbar_addon.client.compat;

import dev.ravens.hotbar_addon.client.BaseModBridge;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.fml.ModList;

public final class ResourceProviderResolver {

    private static ManaProvider ironsProvider;
    private static ManaProvider arsProvider;
    private static ManaProvider rpgManaProvider;
    private static ManaProvider manaAttributesProvider;

    private static StaminaProvider paraglidersProvider;
    private static StaminaProvider staminaAttributesProvider;

    private ResourceProviderResolver() {}

    public static ManaProvider resolveActiveManaProvider(Player player) {
        if (player == null) return null;

        String behavior = BaseModBridge.getManaBehaviorName();
        if (behavior != null && !"OFF".equals(behavior)) {
            ManaProvider selected = switch (behavior) {
                case "IRONS_SPELLBOOKS" -> getIronsProvider();
                case "ARS_NOUVEAU" -> getArsProvider();
                case "RPG_MANA" -> getRpgManaProvider();
                case "MANA_ATTRIBUTES" -> getManaAttributesProvider();
                default -> null;
            };
            return isUsableManaProvider(selected, player) ? selected : null;
        }

        ManaProvider candidate = getIronsProvider();
        if (isUsableManaProvider(candidate, player)) return candidate;

        candidate = getArsProvider();
        if (isUsableManaProvider(candidate, player)) return candidate;

        candidate = getRpgManaProvider();
        if (isUsableManaProvider(candidate, player)) return candidate;

        candidate = getManaAttributesProvider();
        if (isUsableManaProvider(candidate, player)) return candidate;

        return null;
    }

    public static boolean isManaModActive(String modId, Player player) {
        ManaProvider active = resolveActiveManaProvider(player);
        return active != null && modId.equals(active.modId());
    }

    public static StaminaProvider resolveActiveStaminaProvider(Player player) {
        if (player == null) return null;

        String behavior = BaseModBridge.getStaminaBehaviorName();
        if ("PARAGLIDERS".equals(behavior)) {
            StaminaProvider p = getParaglidersProvider();
            return isUsableStaminaProvider(p, player) ? p : null;
        }
        if ("STAMINA_ATTRIBUTES".equals(behavior)) {
            StaminaProvider p = getStaminaAttributesProvider();
            if (isUsableStaminaProvider(p, player)) return p;
            StaminaProvider para = getParaglidersProvider();
            return isUsableStaminaProvider(para, player) ? para : null;
        }
        if ("OFF".equals(behavior)) {
            StaminaProvider attrs = getStaminaAttributesProvider();
            if (isUsableStaminaProvider(attrs, player)) return attrs;
            StaminaProvider para = getParaglidersProvider();
            if (isUsableStaminaProvider(para, player)) return para;
            return FoodStaminaProvider.INSTANCE;
        }

        return FoodStaminaProvider.INSTANCE;
    }

    public static boolean isStaminaModActive(String modId, Player player) {
        StaminaProvider active = resolveActiveStaminaProvider(player);
        return active != null && modId.equals(active.modId());
    }

    private static boolean isUsableManaProvider(ManaProvider provider, Player player) {
        return provider != null && provider.getMaxMana(player) > 0.0f;
    }

    private static boolean isUsableStaminaProvider(StaminaProvider provider, Player player) {
        return provider != null && provider.getMaxStamina(player) > 0.0f;
    }

    private static ManaProvider getIronsProvider() {
        if (!ModList.get().isLoaded(IronsSpellbooksBridge.MOD_ID)) return null;
        if (ironsProvider == null) ironsProvider = new IronsSpellbooksBridge();
        return ironsProvider;
    }

    private static ManaProvider getArsProvider() {
        if (!ModList.get().isLoaded(ArsNouveauBridge.MOD_ID)) return null;
        if (arsProvider == null) arsProvider = new ArsNouveauBridge();
        return arsProvider;
    }

    private static ManaProvider getRpgManaProvider() {
        if (!ModList.get().isLoaded(RpgManaBridge.MOD_ID)) return null;
        if (rpgManaProvider == null) rpgManaProvider = new RpgManaBridge();
        return rpgManaProvider;
    }

    private static ManaProvider getManaAttributesProvider() {
        if (!ModList.get().isLoaded(ManaAttributesBridge.MOD_ID)) return null;
        if (manaAttributesProvider == null) manaAttributesProvider = new ManaAttributesBridge();
        return manaAttributesProvider;
    }

    private static StaminaProvider getParaglidersProvider() {
        if (!ModList.get().isLoaded(ParaglidersBridge.MOD_ID)) return null;
        if (paraglidersProvider == null) paraglidersProvider = new ParaglidersBridge();
        return paraglidersProvider;
    }

    private static StaminaProvider getStaminaAttributesProvider() {
        if (!ModList.get().isLoaded(StaminaAttributesBridge.MOD_ID)) return null;
        if (staminaAttributesProvider == null) staminaAttributesProvider = new StaminaAttributesBridge();
        return staminaAttributesProvider;
    }
}
