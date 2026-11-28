package tr.bedwars;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Bed;
import org.bukkit.command.*;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import java.util.*;

public class BedWarsTR extends JavaPlugin implements CommandExecutor, TabCompleter, Listener {

    private final Map<String, Arena> arenalar = new HashMap<>();
    private final Map<UUID, String> seciliEfekt = new HashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getCommand("bw").setExecutor(this);
        getCommand("bw").setTabCompleter(this);
        getCommand("market").setExecutor(this);
        getCommand("market").setTabCompleter(this);
        Bukkit.getPluginManager().registerEvents(this, this);
        arenalariYukle();
        jeneratorDongusu();
    }

    @Override
    public void onDisable() {
        arenalariKaydet();
        for (Arena a : arenalar.values()) a.haritayiSifirla();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String... args) {
        if (!(sender instanceof Player p)) return true;
        List<String> argList = Arrays.asList(args);

        if (cmd.getName().equalsIgnoreCase("market")) {
            if (getOyuncuArenasi(p) != null) marketAc(p);
            return true;
        }
        if (argList.isEmpty()) {
            p.sendMessage("§c/bw olustur, lobi, takim, jenerator, marketkoy, katil, ayril, baslat, efekt");
            return true;
        }

        String alt = argList.get(0).toLowerCase();
        if (alt.equals("olustur") && p.hasPermission("bedwars.admin") && argList.size() >= 2) {
            arenalar.put(argList.get(1).toLowerCase(), new Arena(argList.get(1)));
            arenalariKaydet();
            p.sendMessage("§aArena olusturuldu: " + argList.get(1));
        } else if (alt.equals("lobi") && p.hasPermission("bedwars.admin") && argList.size() >= 2) {
            Arena a = arenalar.get(argList.get(1).toLowerCase());
            if (a != null) { a.beklemeLobisi = p.getLocation(); arenalariKaydet(); p.sendMessage("§aLobi ayarlandi!"); }
        } else if (alt.equals("takim") && p.hasPermission("bedwars.admin") && argList.size() >= 4) {
            Arena a = arenalar.get(argList.get(1).toLowerCase());
            if (a == null) return true;
            Takim t = a.takimlar.get(argList.get(2).toLowerCase());
            if (t == null) return true;
            if (argList.get(3).equalsIgnoreCase("dogus")) { t.dogus = p.getLocation(); p.sendMessage("§aDogus ayarlandi!"); }
            if (argList.get(3).equalsIgnoreCase("yatak")) { t.yatak = p.getLocation().getBlock().getLocation(); p.sendMessage("§aYatak ayarlandi!"); }
            arenalariKaydet();
        } else if (alt.equals("jenerator") && p.hasPermission("bedwars.admin") && argList.size() >= 3) {
            Arena a = arenalar.get(argList.get(1).toLowerCase());
            if (a != null) { a.jeneratorler.add(new Jenerator(argList.get(2).toLowerCase(), p.getLocation())); arenalariKaydet(); p.sendMessage("§aJenerator eklendi!"); }
        } else if (alt.equals("marketkoy") && p.hasPermission("bedwars.admin")) {
            Villager v = (Villager) p.getWorld().spawnEntity(p.getLocation(), EntityType.VILLAGER);
            v.setCustomName("§6§lESYA MARKETI"); v.setCustomNameVisible(true); v.setAI(false); v.setInvulnerable(true);
        } else if (alt.equals("efekt")) efektMenusuAc(p);
        else if (alt.equals("katil") && argList.size() >= 2) {
            Arena a = arenalar.get(argList.get(1).toLowerCase());
            if (a != null) a.oyuncuKatil(p);
        } else if (alt.equals("ayril")) {
            Arena a = getOyuncuArenasi(p);
            if (a != null) a.oyuncuAyril(p);
        } else if (alt.equals("baslat") && p.hasPermission("bedwars.admin")) {
            Arena a = getOyuncuArenasi(p);
            if (a != null) a.oyunuBaslat();
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        if (!(sender instanceof Player p)) return Collections.emptyList();
        if (cmd.getName().equalsIgnoreCase("market")) return Collections.emptyList();
        if (!cmd.getName().equalsIgnoreCase("bw")) return null;

        List<String> oneriler = new ArrayList<>();
        boolean admin = p.hasPermission("bedwars.admin");

        if (args.length == 1) {
            List<String> komutlar = new ArrayList<>(Arrays.asList("katil", "ayril", "efekt"));
            if (admin) {
                komutlar.addAll(Arrays.asList("olustur", "lobi", "takim", "jenerator", "marketkoy", "baslat"));
            }
            for (String k : komutlar) {
                if (k.startsWith(args[0].toLowerCase())) oneriler.add(k);
            }
        } else if (args.length == 2) {
            String alt = args[0].toLowerCase();
            if (alt.equals("katil") || (admin && Arrays.asList("lobi", "takim", "jenerator").contains(alt))) {
                for (String arenaAdi : arenalar.keySet()) {
                    if (arenaAdi.toLowerCase().startsWith(args[1].toLowerCase())) {
                        oneriler.add(arenaAdi);
                    }
                }
            }
        } else if (args.length == 3 && admin) {
            String alt = args[0].toLowerCase();
            if (alt.equals("takim")) {
                Arena a = arenalar.get(args[1].toLowerCase());
                if (a != null) {
                    for (String takimAdi : a.takimlar.keySet()) {
                        if (takimAdi.toLowerCase().startsWith(args[2].toLowerCase())) {
                            oneriler.add(takimAdi);
                        }
                    }
                }
            } else if (alt.equals("jenerator")) {
                for (String tur : Arrays.asList("demir", "altin", "elmas", "zumrut")) {
                    if (tur.startsWith(args[2].toLowerCase())) oneriler.add(tur);
                }
            }
        } else if (args.length == 4 && admin && args[0].equalsIgnoreCase("takim")) {
            for (String secenek : Arrays.asList("dogus", "yatak")) {
                if (secenek.startsWith(args[3].toLowerCase())) oneriler.add(secenek);
            }
        }

        Collections.sort(oneriler);
        return oneriler;
    }
    private void marketAc(Player p) {
        Inventory inv = Bukkit.createInventory(null, 27, "§8BedWars Market");
        inv.setItem(10, urun(Material.WHITE_WOOL, 16, "§f16x Yun", "§74 Demir"));
        inv.setItem(11, urun(Material.END_STONE, 12, "§e12x End Tasi", "§724 Demir"));
        inv.setItem(12, urun(Material.STONE_SWORD, 1, "§7Tas Kilic", "§710 Demir"));
        inv.setItem(13, urun(Material.IRON_SWORD, 1, "§fDemir Kilic", "§77 Altin"));
        inv.setItem(14, urun(Material.GOLDEN_APPLE, 1, "§6Altin Elma", "§73 Altin"));
        inv.setItem(15, urun(Material.FIRE_CHARGE, 1, "§cAtes Topu", "§740 Demir"));
        inv.setItem(16, urun(Material.EGG, 1, "§bKopru Yumurtasi", "§72 Zumrut"));
        inv.setItem(22, urun(Material.TNT, 1, "§4TNT", "§74 Altin"));
        p.openInventory(inv);
    }

    private void efektMenusuAc(Player p) {
        Inventory inv = Bukkit.createInventory(null, 27, "§8Final Kill Efektleri");
        inv.setItem(11, urun(Material.NETHER_STAR, 1, "§bSimsek", "§aSec"));
        inv.setItem(13, urun(Material.REDSTONE_BLOCK, 1, "§4Kan Patlamasi", "§aSec"));
        inv.setItem(15, urun(Material.TOTEM_OF_UNDYING, 1, "§eTotem", "§aSec"));
        p.openInventory(inv);
    }

    private ItemStack urun(Material mat, int m, String ad, String lore) {
        ItemStack i = new ItemStack(mat, m);
        ItemMeta meta = i.getItemMeta();
        meta.setDisplayName(ad);
        meta.setLore(List.of(lore));
        i.setItemMeta(meta);
        return i;
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        String b = e.getView().getTitle();
        if (b.equals("§8Final Kill Efektleri")) {
            e.setCancelled(true);
            if (e.getSlot() == 11) { seciliEfekt.put(p.getUniqueId(), "simsek"); p.sendMessage("§aSimsek secildi!"); p.closeInventory(); }
            if (e.getSlot() == 13) { seciliEfekt.put(p.getUniqueId(), "kan"); p.sendMessage("§aKan secildi!"); p.closeInventory(); }
            if (e.getSlot() == 15) { seciliEfekt.put(p.getUniqueId(), "totem"); p.sendMessage("§aTotem secildi!"); p.closeInventory(); }
        } else if (b.equals("§8BedWars Market")) {
            e.setCancelled(true);
            Arena a = getOyuncuArenasi(p);
            if (a == null) return;
            Takim t = a.getOyuncuTakimi(p);
            Material yun = (t != null) ? t.yun : Material.WHITE_WOOL;
            switch (e.getSlot()) {
                case 10 -> al(p, Material.IRON_INGOT, 4, new ItemStack(yun, 16));
                case 11 -> al(p, Material.IRON_INGOT, 24, new ItemStack(Material.END_STONE, 12));
                case 12 -> al(p, Material.IRON_INGOT, 10, new ItemStack(Material.STONE_SWORD));
                case 13 -> al(p, Material.GOLD_INGOT, 7, new ItemStack(Material.IRON_SWORD));
                case 14 -> al(p, Material.GOLD_INGOT, 3, new ItemStack(Material.GOLDEN_APPLE));
                case 15 -> al(p, Material.IRON_INGOT, 40, urun(Material.FIRE_CHARGE, 1, "§cAtes Topu", "§7Sag tikla!"));
                case 16 -> al(p, Material.EMERALD, 2, urun(Material.EGG, 1, "§bKopru Yumurtasi", "§7Firlat!"));
                case 22 -> al(p, Material.GOLD_INGOT, 4, new ItemStack(Material.TNT));
            }
        }
    }

    private void al(Player p, Material para, int fiyat, ItemStack urun) {
        if (p.getInventory().containsAtLeast(new ItemStack(para), fiyat)) {
            p.getInventory().removeItem(new ItemStack(para, fiyat));
            p.getInventory().addItem(urun);
            p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1.5f);
        } else p.sendMessage("§cYetersiz kaynak!");
    }

    @EventHandler
    public void onVillager(PlayerInteractEntityEvent e) {
        if (e.getRightClicked() instanceof Villager v && v.getCustomName() != null && v.getCustomName().contains("MARKETI")) {
