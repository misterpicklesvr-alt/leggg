package dev.legendary;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public enum Weapon {

    DAWNBREAKER("dawnbreaker", Material.NETHERITE_SWORD, "Dawnbreaker", NamedTextColor.GOLD,
            new String[]{" N ", "GSG", " B "},
            Map.of('N', Material.NETHER_STAR, 'G', Material.GOLD_BLOCK,
                    'S', Material.NETHERITE_SWORD, 'B', Material.BLAZE_ROD),
            List.of("Forged from the first sunrise.",
                    "Combo: each consecutive hit deals +1 damage (max +10).",
                    "Combo resets after 3 seconds without hitting.",
                    "Passive: +6 damage and fire against the undead.",
                    "Right-click: Holy Burst (heal + burn nearby undead), 20s cooldown."),
            new Object[]{Enchantment.SHARPNESS, 5, Enchantment.LOOTING, 4, Enchantment.SWEEPING_EDGE, 3});

    private final String id;
    private final Material material;
    private final String displayName;
    private final TextColor color;
    private final String[] shape;
    private final Map<Character, Material> ingredients;
    private final List<String> lore;
    private final Object[] enchants;

    Weapon(String id, Material material, String displayName, TextColor color, String[] shape,
           Map<Character, Material> ingredients, List<String> lore, Object[] enchants) {
        this.id = id;
        this.material = material;
        this.displayName = displayName;
        this.color = color;
        this.shape = shape;
        this.ingredients = ingredients;
        this.lore = lore;
        this.enchants = enchants;
    }

    public String id() { return id; }
    public String[] shape() { return shape; }
    public Map<Character, Material> ingredients() { return new LinkedHashMap<>(ingredients); }

    public static final NamespacedKey ID_KEY = new NamespacedKey("legendary", "weapon_id");

    public ItemStack create() {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();

        meta.displayName(Component.text(displayName, color, TextDecoration.BOLD)
                .decoration(TextDecoration.ITALIC, false));

        List<Component> loreLines = new ArrayList<>();
        loreLines.add(Component.text("Legendary Weapon", NamedTextColor.GOLD)
                .decoration(TextDecoration.ITALIC, false));
        loreLines.add(Component.empty());
        for (int i = 0; i < lore.size(); i++) {
            loreLines.add(Component.text(lore.get(i), i == 0 ? NamedTextColor.GRAY : NamedTextColor.YELLOW)
                    .decoration(TextDecoration.ITALIC, i == 0));
        }
        meta.lore(loreLines);

        for (int i = 0; i < enchants.length; i += 2) {
            meta.addEnchant((Enchantment) enchants[i], (Integer) enchants[i + 1], true);
        }
        meta.setUnbreakable(true);
        meta.addItemFlags(ItemFlag.HIDE_UNBREAKABLE);
        meta.setItemModel(new NamespacedKey("legendary", id)); // custom texture via resource pack
        meta.getPersistentDataContainer().set(ID_KEY, PersistentDataType.STRING, id);

        item.setItemMeta(meta);
        return item;
    }

    public static Weapon fromItem(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        String stored = item.getItemMeta().getPersistentDataContainer().get(ID_KEY, PersistentDataType.STRING);
        if (stored == null) return null;
        for (Weapon w : values()) {
            if (w.id.equals(stored)) return w;
        }
        return null;
    }

    public static Weapon fromId(String id) {
        for (Weapon w : values()) {
            if (w.id.equalsIgnoreCase(id)) return w;
        }
        return null;
    }
}
