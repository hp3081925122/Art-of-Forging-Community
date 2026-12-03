package net.acetheeldritchking.art_of_forging.effects;

import net.acetheeldritchking.art_of_forging.capabilities.carnage.PlayerCarnageProvider;
import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 屠戮效果处理器，玩家使用带有屠戮效果的模块化武器连续攻击时叠层并提升百分比额外伤害。
 */
public class CarnageEffect {

    /**
     * 监听 Tetra 武器伤害事件，累加玩家屠戮层数并将对应百分比增伤计入基础增伤乘区。
     */
    @SubscribeEvent
    public void onTetraWeaponDamage(TetraWeaponAttackEvent.Damage event) {
        LivingEntity attacker = event.getAttacker();
        int level = event.getEffectLevel(carnageEffect);
        float eff = event.getEffectEfficiency(carnageEffect);

        // 效果生效且攻击者为玩家时读取并更新屠戮能力
        if (level > 0 && attacker instanceof Player player) {
            player.getCapability(PlayerCarnageProvider.PLAYER_CARNAGE).ifPresent(carnage -> {
                carnage.addCarnage(1);

                // 按当前屠戮层数（1 至 5 层）向基础增伤乘区追加百分比增量，满层时播放咆哮音效
                switch (carnage.getCarnage()) {
                    case 2 -> event.addDamagePercent(eff);
                    case 3 -> event.addDamagePercent(eff + 10.0F);
                    case 4 -> event.addDamagePercent(eff + 20.0F);
                    case 5 -> {
                        event.addDamagePercent(eff + 30.0F);
                        // 满层时在玩家位置播放劫掠兽咆哮音效
                        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 1.0F, 0.5F);
                    }
                    default -> {
                    }
                }
            });
        }
    }
}
