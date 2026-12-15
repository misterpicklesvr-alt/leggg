package dev.legendary;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.AbstractSkeleton;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Phantom;
import org.bukkit.entity.Player;
import org.bukkit.entity.SkeletonHorse;
import org.bukkit.entity.Wither;
import org.bukkit.entity.Zoglin;
import org.bukkit.entity.Zombie;
import org.bukkit.entity.ZombieHorse;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class WeaponListener implements Listener {

    // ---- Combo settings (change these to tweak balance) ----
    private static final long COMBO_WINDOW_MS = 3000;   // time allowed between hits
    private static final double DAMAGE_PER_COMBO = 1.0; // extra damage per consecutive hit
    private static final int MAX_COMBO_BONUS = 10;      // max bonus steps (=> +10 damage)

    private final LegendaryPlugin plugin;
    private final Map<UUID, Integer> combo = new HashMap<>();
    private final Map<UUID, Long> lastHit = new HashMap<>();
    private final Map<String, Long> cooldowns = new HashMap<>();

    public WeaponListener(LegendaryPlugin plugin) {
        this.plugin = plugin;
    }

    private boolean onCooldown(UUID id, String key, long millis, Player notify) {
        String k = id + ":" + key;
        long now = System.currentTimeMillis();
        Long until = cooldowns.get(k);
        if (until != null && until > now) {
            if (notify != null) {
                notify.sendActionBar(Component.text(
                        "Ready in " + ((until - now) / 1000 + 1) + "s", NamedTextColor.RED));
            }
            return true;
        }
        cooldowns.put(k, now + millis);
        return false;
    }

    private boolean isUndead(Entity e) {
        return e instanceof Zombie || e instanceof AbstractSkeleton || e instanceof Phantom
                || e instanceof Wither || e instanceof ZombieHorse || e instanceof SkeletonHorse
                || e instanceof Zoglin;
    }

    @EventHandler
    public void onHit(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) return;
        if (!(event.getEntity() instanceof LivingEntity victim)) return;
        if (Weapon.fromItem(player.getInventory().getItemInMainHand()) != Weapon.DAWNBREAKER) return;

        UUID id = player.getUniqueId();
        long now = System.currentTimeMillis();

        // Consecutive hit combo
        Long last = lastHit.get(id);
        int count = (last != null && now - last <= COMBO_WINDOW_MS) ? combo.getOrDefault(id, 0) + 1 : 1;
        combo.put(id, count);
        lastHit.put(id, now);

        int steps = Math.min(count - 1, MAX_COMBO_BONUS);
        double bonus = steps * DAMAGE_PER_COMBO;
        double extra = bonus;

        Location loc = victim.getLocation().add(0, 1, 0);

        if (isUndead(victim)) {
            extra += 6;
            victim.setFireTicks(120);
            victim.getWorld().spawnParticle(Particle.FLAME, loc, 20, 0.3, 0.5, 0.3, 0.02);
        }

        if (extra > 0) event.setDamage(event.getDamage() + extra);

        if (steps > 0) {
            victim.getWorld().spawnParticle(Particle.CRIT, loc, 8 + steps * 3, 0.3, 0.5, 0.3, 0.2);
        }

        boolean maxed = steps >= MAX_COMBO_BONUS;
        player.sendActionBar(Component.text(
                "Combo x" + count + "  (+" + (int) bonus + " damage)" + (maxed ? "  MAX" : ""),
                maxed ? NamedTextColor.RED : NamedTextColor.GOLD));
    }

    @EventHandler
    public void onUse(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        if (Weapon.fromItem(player.getInventory().getItemInMainHand()) != Weapon.DAWNBREAKER) return;

        if (onCooldown(player.getUniqueId(), "burst", 20_000, player)) return;

        var attr = player.getAttribute(Attribute.MAX_HEALTH);
        double max = attr != null ? attr.getValue() : 20;
        player.setHealth(Math.min(max, player.getHealth() + 8));

        Location l = player.getLocation().add(0, 1, 0);
        player.getWorld().spawnParticle(Particle.END_ROD, l, 60, 1.2, 0.8, 1.2, 0.05);
        player.getWorld().playSound(l, Sound.BLOCK_BEACON_ACTIVATE, 1f, 1.5f);

        for (Entity e : player.getNearbyEntities(6, 4, 6)) {
            if (isUndead(e)) {
                e.setFireTicks(160);
                ((LivingEntity) e).damage(8, player);
            }
        }
        event.setCancelled(true);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        combo.remove(id);
        lastHit.remove(id);
    }
}
