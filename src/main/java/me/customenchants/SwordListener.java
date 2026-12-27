package me.customenchants;

import org.bukkit.attribute.Attribute;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public final class SwordListener implements Listener {
    private final Plugin plugin;
    private final Items items;

    public SwordListener(Plugin plugin, Items items) {
        this.plugin = plugin;
        this.items = items;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK) return;
        if (!(event.getDamager() instanceof Player player)) return;
        if (!(event.getEntity() instanceof LivingEntity target)) return;
        ItemStack sword = player.getInventory().getItemInMainHand();

        int poison = items.level(sword, Enchant.POISON);
        if (poison > 0) {
            target.addPotionEffect(new PotionEffect(PotionEffectType.POISON, 60, poison - 1));
        }

        if (items.level(sword, Enchant.LIGHTNING) > 0
                && ThreadLocalRandom.current().nextDouble(100) < plugin.getConfig().getDouble("lightning.chance")) {
            target.getWorld().strikeLightningEffect(target.getLocation());
            event.setDamage(event.getDamage() + plugin.getConfig().getDouble("lightning.extra-damage"));
        }

        int vampirism = items.level(sword, Enchant.VAMPIRISM);
        if (vampirism > 0) {
            var max = player.getAttribute(Attribute.GENERIC_MAX_HEALTH);
            if (max != null) {
                double heal = event.getFinalDamage() * 0.1 * vampirism;
                player.setHealth(Math.min(max.getValue(), player.getHealth() + heal));
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDeath(EntityDeathEvent event) {
        if (event.getEntity() instanceof Player) return;
        Player killer = event.getEntity().getKiller();
        if (killer == null) return;
        ItemStack sword = killer.getInventory().getItemInMainHand();

        int exp = items.level(sword, Enchant.EXPERIENCE);
        if (exp > 0) {
            event.setDroppedExp((int) Math.round(event.getDroppedExp() * (1 + 0.25 * exp)));
        }

        if (items.level(sword, Enchant.MAGNET) > 0) {
            List<ItemStack> rest = new ArrayList<>();
            for (ItemStack drop : event.getDrops()) {
                if (drop == null || drop.getType().isAir()) continue;
                rest.addAll(killer.getInventory().addItem(drop.clone()).values());
            }
            event.getDrops().clear();
            event.getDrops().addAll(rest);
            killer.giveExp(event.getDroppedExp(), true);
            event.setDroppedExp(0);
        }
    }
}
