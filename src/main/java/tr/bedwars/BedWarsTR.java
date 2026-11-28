package tr.bedwars;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Bed;
import org.bukkit.command.*;
import org.bukkit.configuration.ConfigurationSection;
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

    private static final List<String> TUM_RENKLER = Arrays.asList(
            "kirmizi", "mavi", "yesil", "sari", "turuncu", "mor",
            "pembe", "turkuaz", "beyaz", "siyah", "gri", "kahverengi"
    );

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
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String... args) {
        if (!(sender instanceof Player p)) return Collections.emptyList();
        if (cmd.getName().equalsIgnoreCase("market")) return Collections.emptyList();
        if (!cmd.getName().equalsIgnoreCase("bw")) return null;

        List<String> oneriler = new ArrayList<>();
        boolean admin = p.isOp() || p.hasPermission("bedwars.admin");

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
            if (alt.equals("olustur") && admin) {
                oneriler.add("arena1");
            } else if (alt.equals("katil") || (admin && Arrays.asList("lobi", "takim", "jenerator").contains(alt))) {
                if (arenalar.isEmpty()) {
                    oneriler.add("arena1");
                } else {
                    for (String arenaAdi : arenalar.keySet()) {
                        if (arenaAdi.toLowerCase().startsWith(args[1].toLowerCase())) {
                            oneriler.add(arenaAdi);
                        }
                    }
                }
            }
        } else if (args.length == 3 && admin) {
            String alt = args[0].toLowerCase();
            if (alt.equals("takim")) {
                Arena a = arenalar.get(args[1].toLowerCase());
                Collection<String> takimListesi = (a != null) ? a.takimlar.keySet() : TUM_RENKLER;
                for (String takimAdi : takimListesi) {
                    if (takimAdi.toLowerCase().startsWith(args[2].toLowerCase())) {
                        oneriler.add(takimAdi);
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
        if (meta != null) {
            meta.setDisplayName(ad);
            meta.setLore(List.of(lore));
            i.setItemMeta(meta);
        }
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
            e.setCancelled(true);
            if (getOyuncuArenasi(e.getPlayer()) != null) marketAc(e.getPlayer());
        }
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent e) {
        Player p = e.getPlayer();
        Arena a = getOyuncuArenasi(p);
        if (a == null) return;
        Block b = e.getBlock();
        if (b.getBlockData() instanceof Bed) {
            e.setDropItems(false);
            for (Takim t : a.takimlar.values()) {
                if (t.yatak != null && t.yatak.getWorld().equals(b.getWorld()) && t.yatak.distance(b.getLocation()) <= 2.0) {
                    if (t.oyuncular.contains(p.getUniqueId())) {
                        e.setCancelled(true);
                        p.sendMessage("§cKendi yatagini kiramazsin!");
                        return;
                    }
                    if (t.yatakVar) {
                        t.yatakVar = false;
                        a.mesajGonder("§c§lYATAK KIRILDI! §e" + t.ad + " §7takiminin yatagi §b" + p.getName() + " §7tarafindan kirildi!");
                        for (UUID u : t.oyuncular) {
                            Player tp = Bukkit.getPlayer(u);
                            if (tp != null) tp.sendTitle("§cYATAK KIRILDI!", "§7Artik yeniden dogamayacaksin!", 10, 40, 10);
                        }
                    }
                    return;
                }
            }
        } else if (!a.koyulanBloklar.contains(b.getLocation())) {
            e.setCancelled(true);
            p.sendMessage("§cSadece oyuncularin koydugu bloklari kirabilirsin!");
        }
    }

    @EventHandler
    public void onBlockPlace(BlockPlaceEvent e) {
        Arena a = getOyuncuArenasi(e.getPlayer());
        if (a != null) {
            if (!a.basladi) {
                e.setCancelled(true);
            } else {
                a.koyulanBloklar.add(e.getBlock().getLocation());
            }
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        Player p = e.getEntity();
        Arena a = getOyuncuArenasi(p);
        if (a == null || !a.basladi) return;
        e.getDrops().clear();
        Takim t = a.getOyuncuTakimi(p);
        Player katil = p.getKiller();

        if (t != null && !t.yatakVar) {
            if (katil != null) efektOynat(katil, p.getLocation());
            a.mesajGonder("§e" + p.getName() + " §celendi! (FINAL KILL)");
            a.oyuncuAyril(p);
            a.kazananKontrol();
        } else if (t != null && t.dogus != null) {
            Bukkit.getScheduler().runTaskLater(this, () -> {
                p.spigot().respawn();
                p.teleport(t.dogus);
                t.zirhVer(p);
            }, 2L);
        }
    }

    private void efektOynat(Player katil, Location loc) {
        String ef = seciliEfekt.getOrDefault(katil.getUniqueId(), "simsek");
        if (ef.equals("simsek")) loc.getWorld().strikeLightningEffect(loc);
        else if (ef.equals("kan")) loc.getWorld().spawnParticle(Particle.BLOCK, loc.add(0, 1, 0), 30, 0.3, 0.5, 0.3, Material.REDSTONE_BLOCK.createBlockData());
        else if (ef.equals("totem")) loc.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, loc.add(0, 1, 0), 40, 0.5, 0.5, 0.5, 0.2);
    }

    private Arena getOyuncuArenasi(Player p) {
        for (Arena a : arenalar.values()) {
            if (a.oyuncular.contains(p.getUniqueId())) return a;
        }
        return null;
    }

    private void jeneratorDongusu() {
        new BukkitRunnable() {
            int sayac = 0;
            @Override
            public void run() {
                sayac++;
                for (Arena a : arenalar.values()) {
                    if (!a.basladi) continue;
                    for (Jenerator j : a.jeneratorler) {
                        if (j.konum == null || j.konum.getWorld() == null) continue;
                        if (j.tur.equals("demir") && sayac % 2 == 0) j.konum.getWorld().dropItemNaturally(j.konum, new ItemStack(Material.IRON_INGOT));
                        else if (j.tur.equals("altin") && sayac % 6 == 0) j.konum.getWorld().dropItemNaturally(j.konum, new ItemStack(Material.GOLD_INGOT));
                        else if (j.tur.equals("elmas") && sayac % 25 == 0) j.konum.getWorld().dropItemNaturally(j.konum, new ItemStack(Material.DIAMOND));
                        else if (j.tur.equals("zumrut") && sayac % 45 == 0) j.konum.getWorld().dropItemNaturally(j.konum, new ItemStack(Material.EMERALD));
                    }
                }
            }
        }.runTaskTimer(this, 20L, 20L);
    }
    private void arenalariKaydet() {
        FileConfiguration cfg = getConfig();
        cfg.set("arenalar", null);
        for (Arena a : arenalar.values()) {
            String yol = "arenalar." + a.ad;
            if (a.beklemeLobisi != null) cfg.set(yol + ".lobi", a.beklemeLobisi);
            for (Takim t : a.takimlar.values()) {
                if (t.dogus != null) cfg.set(yol + ".takimlar." + t.ad.toLowerCase() + ".dogus", t.dogus);
                if (t.yatak != null) cfg.set(yol + ".takimlar." + t.ad.toLowerCase() + ".yatak", t.yatak);
            }
            for (int i = 0; i < a.jeneratorler.size(); i++) {
                Jenerator j = a.jeneratorler.get(i);
                cfg.set(yol + ".jeneratorler." + i + ".tur", j.tur);
                cfg.set(yol + ".jeneratorler." + i + ".konum", j.konum);
            }
        }
        saveConfig();
    }

    private void arenalariYukle() {
        FileConfiguration cfg = getConfig();
        ConfigurationSection sec = cfg.getConfigurationSection("arenalar");
        if (sec == null) return;
        for (String ad : sec.getKeys(false)) {
            Arena a = new Arena(ad);
            String yol = "arenalar." + ad;
            a.beklemeLobisi = cfg.getLocation(yol + ".lobi");
            for (Takim t : a.takimlar.values()) {
                t.dogus = cfg.getLocation(yol + ".takimlar." + t.ad.toLowerCase() + ".dogus");
                t.yatak = cfg.getLocation(yol + ".takimlar." + t.ad.toLowerCase() + ".yatak");
            }
            ConfigurationSection jenSec = cfg.getConfigurationSection(yol + ".jeneratorler");
            if (jenSec != null) {
                for (String k : jenSec.getKeys(false)) {
                    String tur = cfg.getString(yol + ".jeneratorler." + k + ".tur", "demir");
                    Location konum = cfg.getLocation(yol + ".jeneratorler." + k + ".konum");
                    if (konum != null) a.jeneratorler.add(new Jenerator(tur, konum));
                }
            }
            arenalar.put(ad.toLowerCase(), a);
        }
    }

    public static class Arena {
        String ad;
        Location beklemeLobisi;
        boolean basladi = false;
        List<UUID> oyuncular = new ArrayList<>();
        Map<String, Takim> takimlar = new LinkedHashMap<>();
        List<Jenerator> jeneratorler = new ArrayList<>();
        Set<Location> koyulanBloklar = new HashSet<>();

        public Arena(String ad) {
            this.ad = ad;
            takimlar.put("kirmizi", new Takim("Kirmizi", Color.RED, Material.RED_WOOL));
            takimlar.put("mavi", new Takim("Mavi", Color.BLUE, Material.BLUE_WOOL));
            takimlar.put("yesil", new Takim("Yesil", Color.GREEN, Material.LIME_WOOL));
            takimlar.put("sari", new Takim("Sari", Color.YELLOW, Material.YELLOW_WOOL));
            takimlar.put("turuncu", new Takim("Turuncu", Color.ORANGE, Material.ORANGE_WOOL));
            takimlar.put("mor", new Takim("Mor", Color.PURPLE, Material.PURPLE_WOOL));
            takimlar.put("pembe", new Takim("Pembe", Color.FUCHSIA, Material.PINK_WOOL));
            takimlar.put("turkuaz", new Takim("Turkuaz", Color.AQUA, Material.CYAN_WOOL));
            takimlar.put("beyaz", new Takim("Beyaz", Color.WHITE, Material.WHITE_WOOL));
            takimlar.put("siyah", new Takim("Siyah", Color.BLACK, Material.BLACK_WOOL));
            takimlar.put("gri", new Takim("Gri", Color.GRAY, Material.GRAY_WOOL));
            takimlar.put("kahverengi", new Takim("Kahverengi", Color.fromRGB(139, 69, 19), Material.BROWN_WOOL));
        }

        public void oyuncuKatil(Player p) {
            if (basladi || oyuncular.contains(p.getUniqueId())) return;
            oyuncular.add(p.getUniqueId());
            if (beklemeLobisi != null) p.teleport(beklemeLobisi);
            p.getInventory().clear();
            mesajGonder("§a" + p.getName() + " §7oyuna katildi! (" + oyuncular.size() + ")");
        }

        public void oyuncuAyril(Player p) {
            oyuncular.remove(p.getUniqueId());
            for (Takim t : takimlar.values()) t.oyuncular.remove(p.getUniqueId());
            p.getInventory().clear();
            p.setGameMode(GameMode.SURVIVAL);
        }

        public void oyunuBaslat() {
            if (basladi) return;
            basladi = true;
            List<Takim> aktifTakimlar = new ArrayList<>();
            for (Takim t : takimlar.values()) {
                if (t.dogus != null) {
                    t.yatakVar = true;
                    aktifTakimlar.add(t);
                }
            }
            if (aktifTakimlar.isEmpty()) return;
            int idx = 0;
            for (UUID u : oyuncular) {
                Player p = Bukkit.getPlayer(u);
                if (p == null) continue;
                Takim t = aktifTakimlar.get(idx % aktifTakimlar.size());
                t.oyuncular.add(u);
                p.teleport(t.dogus);
                t.zirhVer(p);
                idx++;
            }
            mesajGonder("§a§lOYUN BASLADI!");
        }

        public Takim getOyuncuTakimi(Player p) {
            for (Takim t : takimlar.values()) {
                if (t.oyuncular.contains(p.getUniqueId())) return t;
            }
            return null;
        }

        public void mesajGonder(String msg) {
            for (UUID u : oyuncular) {
                Player p = Bukkit.getPlayer(u);
                if (p != null) p.sendMessage(msg);
            }
        }

        public void kazananKontrol() {
            List<Takim> kalan = new ArrayList<>();
            for (Takim t : takimlar.values()) {
                if (!t.oyuncular.isEmpty()) kalan.add(t);
            }
            if (kalan.size() <= 1) {
                if (kalan.size() == 1) mesajGonder("§6§lKAZANAN TAKIM: " + kalan.get(0).ad.toUpperCase());
                haritayiSifirla();
            }
        }

        public void haritayiSifirla() {
            basladi = false;
            for (Location loc : koyulanBloklar) loc.getBlock().setType(Material.AIR);
            koyulanBloklar.clear();
            for (UUID u : new ArrayList<>(oyuncular)) {
                Player p = Bukkit.getPlayer(u);
                if (p != null) oyuncuAyril(p);
            }
            oyuncular.clear();
        }
    }

    public static class Takim {
        String ad;
        Color renk;
        Material yun;
        Location dogus;
        Location yatak;
        boolean yatakVar = true;
        List<UUID> oyuncular = new ArrayList<>();

        public Takim(String ad, Color renk, Material yun) {
            this.ad = ad;
            this.renk = renk;
            this.yun = yun;
        }

        public void zirhVer(Player p) {
            p.getInventory().clear();
            p.getInventory().setHelmet(renkliZirh(Material.LEATHER_HELMET));
            p.getInventory().setChestplate(renkliZirh(Material.LEATHER_CHESTPLATE));
            p.getInventory().setLeggings(renkliZirh(Material.LEATHER_LEGGINGS));
            p.getInventory().setBoots(renkliZirh(Material.LEATHER_BOOTS));
            p.getInventory().addItem(new ItemStack(Material.WOODEN_SWORD));
        }

        private ItemStack renkliZirh(Material mat) {
            ItemStack item = new ItemStack(mat);
            LeatherArmorMeta meta = (LeatherArmorMeta) item.getItemMeta();
            if (meta != null) {
                meta.setColor(renk);
                item.setItemMeta(meta);
            }
            return item;
        }
    }

    public static class Jenerator {
        String tur;
        Location konum;

        public Jenerator(String tur, Location konum) {
            this.tur = tur;
            this.konum = konum;
        }
    }
}
