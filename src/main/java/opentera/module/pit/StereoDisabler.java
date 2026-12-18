package opentera.module.pit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import opentera.config.ModuleConfig;
import opentera.event.SoundPlayEvent;
import opentera.module.Category;
import opentera.module.Module;
import opentera.pit.PitEnchantmentType;
import opentera.pit.PitMysticItem;
import opentera.util.ModuleUtils;

public class StereoDisabler implements Module {
    @Override
    public String getName() {
        return "StereoDisabler";
    }

    @Override
    public Category getCategory() {
        return Category.PIT;
    }

    @Override
    public String getDescription() {
        return "Silences the note sounds played by nearby Stereo pants";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleUtils.init(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        ModuleUtils.events().register(this, SoundPlayEvent.class, this::onSound);
    }

    public void onDisable() {
        ModuleUtils.events().unregister(this);
    }

    public void onSound(SoundPlayEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || !(event.getSound() instanceof PositionedSoundRecord)) return;
        PositionedSoundRecord sound = (PositionedSoundRecord) event.getSound();
        ResourceLocation id = sound.getSoundLocation();
        if (!id.getResourceDomain().equals("minecraft") || !id.getResourcePath().startsWith("note.")) return;
        for (EntityPlayer player : mc.theWorld.playerEntities) {
            if (player == mc.thePlayer || player.getDistanceSq(sound.getXPosF(), sound.getYPosF(), sound.getZPosF()) > 6) continue;
            PitEnchantmentType stereo = PitEnchantmentType.STEREO;
            PitMysticItem item = PitMysticItem.fromItemStack(player.getEquipmentInSlot(stereo.getItemType().getArmorSlot()));
            if (item != null && item.hasEnchantment(stereo)) {
                event.setCancelled(true);
                return;
            }
        }
    }
}
