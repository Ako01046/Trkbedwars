package tr.bedwars;

import org.bukkit.*;
import org.bukkit.block.*;
import org.bukkit.block.data.type.Bed;
import org.bukkit.command.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.*;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.*;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.*;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scoreboard.*;
import java.io.*;
import java.util.*;

public class BedWarsTR extends JavaPlugin implements CommandExecutor, TabCompleter, Listener {

    private final Map<String, Arena> arenalar = new HashMap<>();
    private final Map<UUID, String> seciliEfekt = new HashMap<>();
    private FileConfiguration shopCfg, devCfg;
    private File shopFile, devFile;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        dosyalariYukle();
        PluginCommand bwCmd = getCommand("bw");
        bwCmd.setExecutor(this);
        bwCmd.setTabCompleter(this);
        getCommand("market").setExecutor(this);
        Bukkit.getPluginManager().registerEvents(this, this);
        arenalariYukle();
        jeneratorVeTabloDongusu();
    }

    @Override
    public void onDisable() {
        arenalariKaydet();
        for (Arena a : arenalar.values()) a.haritayiSifirla();
    }

    private void esyaEkle(String id, int slot, String malzeme, int miktar, String isim, String para, int fiyat) {
        String p = "urunler." + id;
        shopCfg.set(p + ".slot", slot);
        shopCfg.set(p + ".malzeme", malzeme);
        shopCfg.set(p + ".miktar", miktar);
        shopCfg.set(p + ".isim", isim);
        shopCfg.set(p + ".para", para);
        shopCfg.set(p + ".fiyat", fiyat);
    }

    private void dosyalariYukle() {
        shopFile = new File(getDataFolder(), "shop.yml");
        if (!shopFile.exists()) {
            shopCfg = new YamlConfiguration();
            esyaEkle("yun", 10, "TEAM_WOOL", 16, "§fTakim Yunu", "IRON_INGOT", 4);
            esyaEkle("kil", 11, "TERRACOTTA", 16, "§6Sert Kil", "IRON_INGOT", 12);
            esyaEkle("cam", 12, "GLASS", 4, "§bCam", "IRON_INGOT", 12);
            esyaEkle("endtasi", 13, "END_STONE", 12, "§eEnd Tasi", "IRON_INGOT", 24);
            esyaEkle("tahta", 14, "OAK_PLANKS", 16, "§6Mese Tahtasi", "GOLD_INGOT", 4);
            esyaEkle("obsidyen", 15, "OBSIDIAN", 4, "§5Obsidyen", "EMERALD", 4);
            esyaEkle("taskilic", 19, "STONE_SWORD", 1, "§7Tas Kilic", "IRON_INGOT", 10);
            esyaEkle("demirkilic", 20, "IRON_SWORD", 1, "§fDemir Kilic", "GOLD_INGOT", 7);
            esyaEkle("elmaskilic", 21, "DIAMOND_SWORD", 1, "§bElmas Kilic", "EMERALD", 4);
            esyaEkle("savurma", 22, "KNOCKBACK_STICK", 1, "§dSavurma Cubugu", "GOLD_INGOT", 5);
            esyaEkle("makas", 23, "SHEARS", 1, "§fMakas", "IRON_INGOT", 20);
            esyaEkle("kazma", 24, "IRON_PICKAXE", 1, "§fDemir Kazma", "GOLD_INGOT", 3);
            esyaEkle("balta", 25, "IRON_AXE", 1, "§fDemir Balta", "GOLD_INGOT", 3);
            esyaEkle("zincirzirh", 28, "CHAINMAIL_ARMOR", 1, "§7Zincir Zirh Seti", "IRON_INGOT", 40);
            esyaEkle("demirzirh", 29, "IRON_ARMOR", 1, "§fDemir Zirh Seti", "GOLD_INGOT", 12);
            esyaEkle("yay", 30, "BOW", 1, "§6Yay", "GOLD_INGOT", 12);
            esyaEkle("ok", 31, "ARROW", 8, "§fOk", "GOLD_INGOT", 2);
            esyaEkle("altinelma", 37, "GOLDEN_APPLE", 1, "§6Altin Elma", "GOLD_INGOT", 3);
            esyaEkle("atestopu", 38, "FIRE_CHARGE", 1, "§cAtes Topu", "IRON_INGOT", 40);
            esyaEkle("tnt", 39, "TNT", 1, "§4TNT", "GOLD_INGOT", 4);
            esyaEkle("enderincisi", 40, "ENDER_PEARL", 1, "§3Ender Incisi", "EMERALD", 4);
            esyaEkle("sukovasi", 41, "WATER_BUCKET", 1, "§9Su Kovasi", "GOLD_INGOT", 3);
            esyaEkle("kopruyumurtasi", 42, "EGG", 1, "§bKopru Yumurtasi", "EMERALD", 2);
            try { shopCfg.save(shopFile); } catch (IOException ignored) {}
        }
        shopCfg = YamlConfiguration.loadConfiguration(shopFile);

        devFile = new File(getDataFolder(), "gelistirici.yml");
        if (!devFile.exists()) {
            devCfg = new YamlConfiguration();
            devCfg.set("prefix", "§8[§cBedWarsTR§8] ");
            devCfg.set("scoreboard-baslik", "§e§lBEDWARS TR");
            devCfg.set("geri-sayim-saniye", 10);
            devCfg.set("bosluk-olme-yuksekligi", 40);
            devCfg.set("jenerator-hiz.demir", 2);
            devCfg.set("jenerator-hiz.altin", 6);
            devCfg.set("jenerator-hiz.elmas", 25);
            devCfg.set("jenerator-hiz.zumrut", 45);
            devCfg.set("yukseltme.keskinlik-elmas", 4);
            devCfg.set("yukseltme.koruma-elmas", 4);
            devCfg.set("yukseltme.acele-elmas", 3);
            devCfg.set("yukseltme.tuzak-elmas", 2);
            try { devCfg.save(devFile); } catch (IOException ignored) {}
        }
        devCfg = YamlConfiguration.loadConfiguration(devFile);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String... args) {
        List<String> argList = Arrays.asList(args);
        List<String> liste = new ArrayList<>();
        if (argList.size() == 1) {
            liste.addAll(List.of("katil", "ayril", "efekt"));
            if (sender.isOp()) {
                liste.addAll(List.of("olustur", "lobi", "izleyici", "takim", "jenerator", "marketkoy", "yukseltmekoy", "koylusil", "baslat", "yenile"));
            }
        } else if (argList.size() == 2) {
            String alt = argList.get(0).toLowerCase();
            if (alt.equals("katil") || (sender.isOp() && List.of("lobi", "izleyici", "takim", "jenerator").contains(alt))) {
                liste.addAll(arenalar.keySet());
            }
        } else if (argList.size() == 3 && sender.isOp()) {
            String alt = argList.get(0).toLowerCase();
            if (alt.equals("takim")) {
                liste.addAll(List.of("kirmizi", "mavi", "yesil", "sari", "beyaz", "gri", "pembe", "turkuaz", "turuncu", "mor", "siyah", "acikmavi"));
            } else if (alt.equals("jenerator")) {
                liste.addAll(List.of("demir", "altin", "elmas", "zumrut"));
            }
        } else if (argList.size() == 4 && sender.isOp() && argList.get(0).equalsIgnoreCase("takim")) {
            liste.addAll(List.of("dogus", "yatak"));
        }
        String son = argList.get(argList.size() - 1).toLowerCase();
        return liste.stream().filter(s -> s.toLowerCase().startsWith(son)).toList();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String... args) {
        if (!(sender instanceof Player p)) return true;
        List<String> argList = Arrays.asList(args);
        String prf = devCfg.getString("prefix", "§8[§cBedWarsTR§8] ");

        if (cmd.getName().equalsIgnoreCase("market")) {
            if (getOyuncuArenasi(p) != null) marketAc(p);
            return true;
        }
        if (argList.isEmpty()) {
            if (p.isOp()) p.sendMessage(prf + "§c/bw olustur, lobi, izleyici, takim, jenerator, marketkoy, yukseltmekoy, koylusil, katil, ayril, baslat, efekt, yenile");
            else p.sendMessage(prf + "§e/bw katil <arena>, ayril, efekt");
            return true;
        }

        String alt = argList.get(0).toLowerCase();
        if (alt.equals("efekt")) { efektMenusuAc(p); return true; }
        if (alt.equals("katil") && argList.size() >= 2) {
            Arena a = arenalar.get(argList.get(1).toLowerCase());
            if (a != null) a.oyuncuKatil(p);
            return true;
        }
        if (alt.equals("ayril")) {
            Arena a = getOyuncuArenasi(p);
            if (a != null) a.oyuncuAyril(p);
            return true;
        }

        if (!p.isOp()) {
            p.sendMessage(prf + "§cBu komutu sadece OP yetkililer kullanabilir!");
            return true;
        }

        if (alt.equals("olustur") && argList.size() >= 2) {
            arenalar.put(argList.get(1).toLowerCase(), new Arena(argList.get(1)));
            arenalariKaydet();
            p.sendMessage(prf + "§aArena olusturuldu: " + argList.get(1));
        } else if (alt.equals("lobi") && argList.size() >= 2) {
            Arena a = arenalar.get(argList.get(1).toLowerCase());
            if (a != null) { a.beklemeLobisi = p.getLocation(); arenalariKaydet(); p.sendMessage(prf + "§aLobi ayarlandi!"); }
        } else if (alt.equals("izleyici") && argList.size() >= 2) {
            Arena a = arenalar.get(argList.get(1).toLowerCase());
            if (a != null) { a.izleyiciNoktasi = p.getLocation(); arenalariKaydet(); p.sendMessage(prf + "§aIzleyici noktasi ayarlandi!"); }
        } else if (alt.equals("takim") && argList.size() >= 4) {
            Arena a = arenalar.get(argList.get(1).toLowerCase());
            if (a == null) return true;
            Takim t = a.takimlar.get(argList.get(2).toLowerCase());
            if (t == null) return true;
            if (argList.get(3).equalsIgnoreCase("dogus")) { t.dogus = p.getLocation(); p.sendMessage(prf + "§aDogus ayarlandi!"); }
            if (argList.get(3).equalsIgnoreCase("yatak")) { t.yatak = p.getLocation().getBlock().getLocation(); p.sendMessage(prf + "§aYatak ayarlandi!"); }
            arenalariKaydet();
        } else if (alt.equals("jenerator") && argList.size() >= 3) {
            Arena a = arenalar.get(argList.get(1).toLowerCase());
            if (a != null) { a.jeneratorler.add(new Jenerator(argList.get(2).toLowerCase(), p.getLocation())); arenalariKaydet(); p.sendMessage(prf + "§aJenerator eklendi!"); }
        } else if (alt.equals("marketkoy")) {
    private Material malzemeBul(String ad, Material yun) {
        if (ad.equalsIgnoreCase("TEAM_WOOL")) return yun;
        if (ad.equalsIgnoreCase("KNOCKBACK_STICK")) return Material.STICK;
        if (ad.equalsIgnoreCase("CHAINMAIL_ARMOR")) return Material.CHAINMAIL_BOOTS;
        if (ad.equalsIgnoreCase("IRON_ARMOR")) return Material.IRON_BOOTS;
        Material m = Material.matchMaterial(ad);
        return (m != null) ? m : Material.STONE;
    }

    private String paraAdi(String para) {
        return switch (para.toUpperCase()) {
            case "GOLD_INGOT" -> "Altin";
            case "EMERALD" -> "Zumrut";
            case "DIAMOND" -> "Elmas";
            default -> "Demir";
        };
    }

    private void marketAc(Player p) {
        Inventory inv = Bukkit.createInventory(null, 54, "§8BedWars Market");
        Arena a = getOyuncuArenasi(p);
        Takim t = (a != null) ? a.getOyuncuTakimi(p) : null;
        Material yun = (t != null) ? t.yun : Material.WHITE_WOOL;
        ConfigurationSection sec = shopCfg.getConfigurationSection("urunler");
        if (sec != null) {
            for (String key : sec.getKeys(false)) {
                int slot = sec.getInt(key + ".slot", 10);
                String malz = sec.getString(key + ".malzeme", "STONE");
                int miktar = sec.getInt(key + ".miktar", 1);
                String isim = sec.getString(key + ".isim", key);
                String para = sec.getString(key + ".para", "IRON_INGOT");
                int fiyat = sec.getInt(key + ".fiyat", 1);
                if (slot >= 0 && slot < 54) {
                    inv.setItem(slot, urun(malzemeBul(malz, yun), miktar, isim, "§7" + fiyat + " " + paraAdi(para)));
                }
            }
        }
        p.openInventory(inv);
    }

    private void yukseltmeAc(Player p) {
        Inventory inv = Bukkit.createInventory(null, 27, "§8Takim Yukseltmeleri");
        inv.setItem(10, urun(Material.IRON_SWORD, 1, "§cKeskinlik I", "§b" + devCfg.getInt("yukseltme.keskinlik-elmas", 4) + " Elmas"));
        inv.setItem(12, urun(Material.IRON_CHESTPLATE, 1, "§aZirh Korumasi", "§b" + devCfg.getInt("yukseltme.koruma-elmas", 4) + " Elmas"));
        inv.setItem(14, urun(Material.GOLDEN_PICKAXE, 1, "§eMadenci Acele I", "§b" + devCfg.getInt("yukseltme.acele-elmas", 3) + " Elmas"));
        inv.setItem(16, urun(Material.TRIPWIRE_HOOK, 1, "§dYatak Tuzagi (Korluk + Alarm)", "§b" + devCfg.getInt("yukseltme.tuzak-elmas", 2) + " Elmas"));
        p.openInventory(inv);
    }

    private void takimSeciciAc(Player p, Arena a) {
        Inventory inv = Bukkit.createInventory(null, 18, "§8Takim Sec");
        int slot = 0;
        for (Takim t : a.takimlar.values()) {
            if (t.dogus != null && slot < 18) {
                inv.setItem(slot++, urun(t.yun, 1, t.renk + t.isim, "§7Oyuncu: §f" + t.oyuncular.size()));
            }
        }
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
        Arena a = getOyuncuArenasi(p);
        String prf = devCfg.getString("prefix", "§8[§cBedWarsTR§8] ");

        if (b.equals("§8Final Kill Efektleri")) {
            e.setCancelled(true);
            if (e.getSlot() == 11) { seciliEfekt.put(p.getUniqueId(), "simsek"); p.sendMessage(prf + "§aSimsek secildi!"); p.closeInventory(); }
            if (e.getSlot() == 13) { seciliEfekt.put(p.getUniqueId(), "kan"); p.sendMessage(prf + "§aKan secildi!"); p.closeInventory(); }
            if (e.getSlot() == 15) { seciliEfekt.put(p.getUniqueId(), "totem"); p.sendMessage(prf + "§aTotem secildi!"); p.closeInventory(); }
        } else if (b.equals("§8Takim Sec") && a != null) {
            e.setCancelled(true);
            if (e.getCurrentItem() == null) return;
            for (Takim t : a.takimlar.values()) {
                if (e.getCurrentItem().getType() == t.yun) {
                    for (Takim eski : a.takimlar.values()) eski.oyuncular.remove(p.getUniqueId());
                    t.oyuncular.add(p.getUniqueId());
                    p.sendMessage(prf + "§aSecilen takim: " + t.renk + t.isim);
                    p.closeInventory();
                    break;
                }
            }
        } else if (b.equals("§8Takim Yukseltmeleri") && a != null) {
            e.setCancelled(true);
            Takim t = a.getOyuncuTakimi(p);
            if (t == null) return;
            if (e.getSlot() == 10 && t.keskinlik < 1 && elmasHarca(p, devCfg.getInt("yukseltme.keskinlik-elmas", 4))) {
                t.keskinlik = 1; a.takimMesaj(t, "§bKeskinlik I acildi!");
                for (UUID u : t.oyuncular) { Player tp = Bukkit.getPlayer(u); if (tp != null) a.buyuUygula(tp, t); }
            } else if (e.getSlot() == 12 && t.koruma < 4 && elmasHarca(p, devCfg.getInt("yukseltme.koruma-elmas", 4))) {
                t.koruma++; a.takimMesaj(t, "§bKoruma " + t.koruma + " acildi!");
                for (UUID u : t.oyuncular) { Player tp = Bukkit.getPlayer(u); if (tp != null) a.buyuUygula(tp, t); }
            } else if (e.getSlot() == 14 && t.acele < 2 && elmasHarca(p, devCfg.getInt("yukseltme.acele-elmas", 3))) {
                t.acele++; a.takimMesaj(t, "§bMadenci Acele " + t.acele + " acildi!");
                for (UUID u : t.oyuncular) { Player tp = Bukkit.getPlayer(u); if (tp != null) tp.addPotionEffect(new PotionEffect(PotionEffectType.HASTE, 999999, t.acele - 1)); }
            } else if (e.getSlot() == 16 && !t.tuzakVar && elmasHarca(p, devCfg.getInt("yukseltme.tuzak-elmas", 2))) {
                t.tuzakVar = true; a.takimMesaj(t, "§dYatak tuzagi kuruldu!");
            }
        } else if (b.equals("§8BedWars Market") && a != null) {
            e.setCancelled(true);
            Takim t = a.getOyuncuTakimi(p);
            Material yun = (t != null) ? t.yun : Material.WHITE_WOOL;
            ConfigurationSection sec = shopCfg.getConfigurationSection("urunler");
            if (sec == null) return;
            for (String key : sec.getKeys(false)) {
                if (sec.getInt(key + ".slot", -1) == e.getSlot()) {
                    String malz = sec.getString(key + ".malzeme", "STONE");
                    int miktar = sec.getInt(key + ".miktar", 1);
                    String paraStr = sec.getString(key + ".para", "IRON_INGOT");
                    int fiyat = sec.getInt(key + ".fiyat", 1);
                    Material paraMat = Material.matchMaterial(paraStr);
                    if (paraMat == null) paraMat = Material.IRON_INGOT;
                    if (malz.equalsIgnoreCase("CHAINMAIL_ARMOR")) {
                        if (paraHarca(p, paraMat, fiyat)) { p.getInventory().setLeggings(new ItemStack(Material.CHAINMAIL_LEGGINGS)); p.getInventory().setBoots(new ItemStack(Material.CHAINMAIL_BOOTS)); if (t != null) a.buyuUygula(p, t); }
                    } else if (malz.equalsIgnoreCase("IRON_ARMOR")) {
                        if (paraHarca(p, paraMat, fiyat)) { p.getInventory().setLeggings(new ItemStack(Material.IRON_LEGGINGS)); p.getInventory().setBoots(new ItemStack(Material.IRON_BOOTS)); if (t != null) a.buyuUygula(p, t); }
                    } else {
                        ItemStack is = new ItemStack(malzemeBul(malz, yun), miktar);
                        if (malz.equalsIgnoreCase("KNOCKBACK_STICK")) is.addUnsafeEnchantment(Enchantment.KNOCKBACK, 1);
                        if (paraHarca(p, paraMat, fiyat)) { p.getInventory().addItem(is); if (t != null) a.buyuUygula(p, t); }
                    }
                    break;
                }
            }
        }
    }

    private boolean elmasHarca(Player p, int fiyat) { return paraHarca(p, Material.DIAMOND, fiyat); }

    private boolean paraHarca(Player p, Material para, int fiyat) {
        if (p.getInventory().containsAtLeast(new ItemStack(para), fiyat)) {
            p.getInventory().removeItem(new ItemStack(para, fiyat));
            p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1.5f);
            return true;
        }
        p.sendMessage("§cYetersiz kaynak!");
        return false;
    }
    @EventHandler
    public void onVillager(PlayerInteractEntityEvent e) {
        if (e.getRightClicked() instanceof Villager v && v.getCustomName() != null) {
            if (v.getCustomName().contains("MARKETI")) { e.setCancelled(true); marketAc(e.getPlayer()); }
            else if (v.getCustomName().contains("YUKSELTMELERI")) { e.setCancelled(true); yukseltmeAc(e.getPlayer()); }
        }
    }

    @EventHandler
    public void onChestOpen(PlayerInteractEvent e) {
        Player p = e.getPlayer();
        Arena a = getOyuncuArenasi(p);
        if (a != null && a.oynaniyor && e.getAction() == Action.RIGHT_CLICK_BLOCK && e.getClickedBlock() != null && e.getClickedBlock().getType() == Material.CHEST) {
            Takim ot = a.getOyuncuTakimi(p);
            for (Takim t : a.takimlar.values()) {
                if (t.dogus != null && !t.oyuncular.isEmpty() && t != ot && t.dogus.distance(e.getClickedBlock().getLocation()) <= 15) {
                    e.setCancelled(true);
                    p.sendMessage("§cRakip takim hayattayken sandigini acamazsin!");
                    return;
                }
            }
        }
    }

    @EventHandler
    public void onPlace(BlockPlaceEvent e) {
        Arena a = getOyuncuArenasi(e.getPlayer());
        if (a != null && a.oynaniyor) {
            a.koyulanBloklar.add(e.getBlock().getLocation());
            if (e.getBlock().getType() == Material.TNT) {
                e.getBlock().setType(Material.AIR);
                e.getBlock().getWorld().spawn(e.getBlock().getLocation().add(0.5, 0, 0.5), TNTPrimed.class);
            }
        }
    }

    @EventHandler
    public void onBreak(BlockBreakEvent e) {
        Player p = e.getPlayer();
        Arena a = getOyuncuArenasi(p);
        if (a == null) return;
        if (!a.oynaniyor) { e.setCancelled(true); return; }
        Block b = e.getBlock();
        if (b.getBlockData() instanceof Bed) {
            e.setCancelled(true);
            Takim ot = a.getOyuncuTakimi(p);
            for (Takim t : a.takimlar.values()) {
                if (t.yatak != null && t.yatak.distance(b.getLocation()) <= 2.5) {
                    if (t == ot) { p.sendMessage("§cKendi yatagini kiramazsin!"); return; }
                    if (!t.yatakVar) return;
                    t.yatakVar = false;
                    b.setType(Material.AIR);
                    a.mesajGonder("§f§lYATAK KIRILDI! " + t.renk + t.isim + " §7yatagi kirildi!");
                    a.sesCal(Sound.ENTITY_ENDER_DRAGON_GROWL);
                    return;
                }
            }
        } else if (!a.koyulanBloklar.contains(b.getLocation())) e.setCancelled(true);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        Player olen = e.getEntity();
        Arena a = getOyuncuArenasi(olen);
        if (a == null || !a.oynaniyor) return;
        e.setDeathMessage(null);
        e.getDrops().clear();
        Player katil = olen.getKiller();
        Takim t = a.getOyuncuTakimi(olen);
        Bukkit.getScheduler().runTaskLater(this, () -> {
            olen.spigot().respawn();
            olen.setGameMode(GameMode.SPECTATOR);
            if (a.izleyiciNoktasi != null) olen.teleport(a.izleyiciNoktasi);
        }, 1L);

        if (t != null && t.yatakVar) {
            if (katil != null) a.kills.merge(katil.getUniqueId(), 1, Integer::sum);
            a.mesajGonder(t.renk + olen.getName() + " §7oldu!");
            new BukkitRunnable() {
                int s = 5;
                @Override
                public void run() {
                    if (!a.oynaniyor || !a.oyuncular.contains(olen.getUniqueId())) { cancel(); return; }
                    if (s <= 0) {
                        olen.setGameMode(GameMode.SURVIVAL);
                        olen.teleport(t.dogus);
                        a.esyaVer(olen, t);
                        cancel();
                        return;
                    }
                    olen.sendTitle("§cOLDUN!", "§e" + s + " saniye...", 0, 25, 0);
                    s--;
                }
            }.runTaskTimer(this, 2L, 20L);
        } else {
            if (katil != null) {
                a.finalKills.merge(katil.getUniqueId(), 1, Integer::sum);
                efektOynat(katil, olen.getLocation());
            }
            a.mesajGonder((t != null ? t.renk : "§7") + olen.getName() + " §b§lFINAL KILL!");
            if (t != null) t.oyuncular.remove(olen.getUniqueId());
            a.kazananKontrol();
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        Player p = e.getPlayer();
        Arena a = getOyuncuArenasi(p);
        if (a != null && !a.oynaniyor && e.getItem() != null && e.getAction().name().contains("RIGHT")) {
            if (e.getItem().getType() == Material.WHITE_WOOL) { e.setCancelled(true); takimSeciciAc(p, a); return; }
            if (e.getItem().getType() == Material.RED_BED) { e.setCancelled(true); a.oyuncuAyril(p); return; }
        }
        if (e.getItem() != null && e.getItem().getType() == Material.FIRE_CHARGE && e.getAction().name().contains("RIGHT")) {
            e.setCancelled(true);
            e.getItem().setAmount(e.getItem().getAmount() - 1);
            Fireball fb = p.launchProjectile(Fireball.class);
            fb.setVelocity(p.getLocation().getDirection().multiply(1.5));
        }
    }

    @EventHandler
    public void onEgg(PlayerEggThrowEvent e) {
        Arena a = getOyuncuArenasi(e.getPlayer());
        if (a == null || !a.oynaniyor) return;
        e.setHatching(false);
        Takim t = a.getOyuncuTakimi(e.getPlayer());
        Material yun = (t != null) ? t.yun : Material.WHITE_WOOL;
        Location loc = e.getEgg().getLocation();
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                Block b = loc.clone().add(x, -1, z).getBlock();
                if (b.getType() == Material.AIR) { b.setType(yun); a.koyulanBloklar.add(b.getLocation()); }
            }
        }
    }

    private void efektOynat(Player k, Location loc) {
        String ef = seciliEfekt.getOrDefault(k.getUniqueId(), "simsek");
        if (ef.equals("simsek")) loc.getWorld().strikeLightningEffect(loc);
        else if (ef.equals("kan")) loc.getWorld().spawnParticle(Particle.CRIMSON_SPORE, loc.add(0, 1, 0), 80, 0.5, 0.5, 0.5, 0.1);
        else if (ef.equals("totem")) loc.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, loc.add(0, 1, 0), 80, 0.5, 0.5, 0.5, 0.3);
    }

    private void jeneratorVeTabloDongusu() {
        new BukkitRunnable() {
            int t = 0;
            @Override
            public void run() {
                t++;
                int hDemir = devCfg.getInt("jenerator-hiz.demir", 2);
                int hAltin = devCfg.getInt("jenerator-hiz.altin", 6);
                int hElmas = devCfg.getInt("jenerator-hiz.elmas", 25);
                int hZumrut = devCfg.getInt("jenerator-hiz.zumrut", 45);
                double boslukY = devCfg.getDouble("bosluk-olme-yuksekligi", 40.0);

                for (Arena a : arenalar.values()) {
                    if (!a.oynaniyor) continue;
                    for (Jenerator j : a.jeneratorler) {
                        if (j.tip.equals("demir") && t % hDemir == 0) j.konum.getWorld().dropItem(j.konum, new ItemStack(Material.IRON_INGOT));
                        if (j.tip.equals("altin") && t % hAltin == 0) j.konum.getWorld().dropItem(j.konum, new ItemStack(Material.GOLD_INGOT));
                        if (j.tip.equals("elmas") && t % hElmas == 0) j.konum.getWorld().dropItem(j.konum, new ItemStack(Material.DIAMOND));
                        if (j.tip.equals("zumrut") && t % hZumrut == 0) j.konum.getWorld().dropItem(j.konum, new ItemStack(Material.EMERALD));
                    }
                    for (UUID u : new ArrayList<>(a.oyuncular)) {
                        Player p = Bukkit.getPlayer(u);
                        if (p == null || p.getGameMode() != GameMode.SURVIVAL) continue;
                        if (p.getLocation().getY() < boslukY) p.setHealth(0);
                        Takim ot = a.getOyuncuTakimi(p);
                        for (Takim tk : a.takimlar.values()) {
                            if (tk.tuzakVar && tk.yatakVar && tk != ot && tk.yatak != null && tk.yatak.distance(p.getLocation()) <= 8) {
                                tk.tuzakVar = false;
                                p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 100, 0));
                                p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 100, 0));
                                a.takimMesaj(tk, "§c§lALARM! Yatak tuzagi tetiklendi!");
                            }
                        }
                    }
                    a.tabloGuncelle();
                }
            }
        }.runTaskTimer(this, 20L, 20L);
    }
