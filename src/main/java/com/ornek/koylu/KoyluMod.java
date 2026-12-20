package com.ornek.koylu;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class KoyluMod implements ModInitializer {

    private static final String TAG = "konusan_koylu";
    private static final double YAKIN_MESAFE = 5.0;
    private static final int KONUSMA_ARALIGI = 200;  // 10 saniye (tick)
    private static final int YENIDEN_DOGMA = 100;    // 5 saniye (tick)

    // Köylünün yeniden doğacağı sabit nokta
    private static final double SPAWN_X = 1132.5;
    private static final double SPAWN_Y = 63.0;
    private static final double SPAWN_Z = 518.5;

    private static final String[] YAKLASINCA = {
        "Kiramı ödeyin falan filan, yoksa evi boşaltırım!",
        "Zümrüt bulamadım ama bir dolu patates yedim, bu da sayılır sanırım.",
        "Bu sabah tavuğumla kavga ettim. Yumurtalarıma kimse dokunmasın.",
        "Şu kılıcınla biraz dikkatli ol, hem kendine hem bana zarar verirsin.",
        "Dün bir dağa çıktım, geri döndüğümde tahtam hâlâ oradaydı. Bu bir mucize.",
        "Ekmek pişirmeye çalıştım ama fırın yine beni yaktı.",
        "Bu dünyada en çok korktuğum şey Creeper'lar değil, vergi memuru.",
        "Sen de benim gibi bir sabah kahvesi içmeye ihtiyaç duyuyor musun?",
        "Gece olunca kapımı kilitliyorum, bu köyde herkes bir şeyler saklıyor.",
        "Haydi, bir tur atalım mı? Ama önce biraz odun kesmem lazım."
    };

    private static final String[] OLUNCA = {
        "Ölmek de fena değilmiş, en azından kiram ödenmiş oldu.",
        "Ben gidiyorum ama tahtam hâlâ orada, lütfen dokunmayın.",
        "Ölümden sonra bile fırın beni yakamadı, bu bir ilerleme sayılır.",
        "Tekrar doğacağım, o zamana kadar yumurtalarıma bakın."
    };

    private static final String[] DOGUNCA = {
        "Merhaba, yine buradayım. Kira hâlâ ödenmedi, unutmayın.",
        "Dönmüşüm, hayat devam ediyor. Kimse bana kalkan getirmedi mi?",
        "Şaşırdın mı? Ben köyün en dayanıklı köylüsüyüm."
    };

    private final Random random = new Random();
    private final List<Integer> dogusSayaclari = new ArrayList<>();
    private int sayac = 0;

    @Override
    public void onInitialize() {

        // Köylü ölünce konuş ve yeniden doğma sayacını başlat
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof VillagerEntity v && v.getCommandTags().contains(TAG)) {
                MinecraftServer server = v.getServer();
                if (server == null) return;
                mesajGonder(server, v.getCustomName(), rastgele(OLUNCA));
                dogusSayaclari.add(YENIDEN_DOGMA);
            }
        });

        // Her tick: konuşma ve yeniden doğma kontrolü
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            sayac++;

            // Yakındaki oyuncu varsa rastgele konuş
            if (sayac % KONUSMA_ARALIGI == 0) {
                for (ServerWorld dunya : server.getWorlds()) {
                    for (VillagerEntity v : dunya.getEntitiesByType(
                            EntityType.VILLAGER, e -> e.getCommandTags().contains(TAG))) {
                        Box kutu = v.getBoundingBox().expand(YAKIN_MESAFE);
                        boolean yakinda = !dunya.getPlayers(p -> kutu.contains(p.getPos())).isEmpty();
                        if (yakinda) {
                            mesajGonder(server, v.getCustomName(), rastgele(YAKLASINCA));
                        }
                    }
                }
            }

            // Yeniden doğma sayacı
            if (!dogusSayaclari.isEmpty()) {
                List<Integer> yeni = new ArrayList<>();
                boolean dogsun = false;
                for (int kalan : dogusSayaclari) {
                    kalan--;
                    if (kalan <= 0) dogsun = true;
                    else yeni.add(kalan);
                }
                dogusSayaclari.clear();
                dogusSayaclari.addAll(yeni);
                if (dogsun) koyluDogur(server);
            }
        });
    }

    private void koyluDogur(MinecraftServer server) {
        ServerWorld dunya = server.getOverworld();
        VillagerEntity yeni = EntityType.VILLAGER.create(dunya, SpawnReason.COMMAND);
        if (yeni == null) return;
        yeni.refreshPositionAndAngles(SPAWN_X, SPAWN_Y, SPAWN_Z, 0.0f, 0.0f);
        yeni.setCustomName(Text.literal("Taklacı Süleyman"));
        yeni.setCustomNameVisible(true);
        yeni.addCommandTag(TAG);
        dunya.spawnEntity(yeni);
        mesajGonder(server, yeni.getCustomName(), rastgele(DOGUNCA));
    }

    private void mesajGonder(MinecraftServer server, Text isim, String mesaj) {
        if (server == null || isim == null) return;
        Text tam = Text.literal("<").append(isim).append(Text.literal("> " + mesaj));
        for (ServerPlayerEntity oyuncu : server.getPlayerManager().getPlayerList()) {
            oyuncu.sendMessage(tam, false);
        }
    }

    private String rastgele(String[] liste) {
        return liste[random.nextInt(liste.length)];
    }
}
