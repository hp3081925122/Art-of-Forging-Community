package net.acetheeldritchking.art_of_forging;

import com.mojang.logging.LogUtils;
import net.acetheeldritchking.art_of_forging.client.AoFEffectClientStats;
import net.acetheeldritchking.art_of_forging.client.CurioAttributeClientStats;
import net.acetheeldritchking.art_of_forging.client.CurioPotionClientStats;
import net.acetheeldritchking.art_of_forging.client.particle.CloudSeverSlashParticle;
import net.acetheeldritchking.art_of_forging.client.particle.EarthquakeBlockParticle;
import net.acetheeldritchking.art_of_forging.client.particle.MountainCleaveSlashParticle;
import net.acetheeldritchking.art_of_forging.config.AoFConfig;
import net.acetheeldritchking.art_of_forging.effects.*;
import net.acetheeldritchking.art_of_forging.effects.curio.*;
import net.acetheeldritchking.art_of_forging.effects.potion.PotionEffects;
import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackDispatcher;
import net.acetheeldritchking.art_of_forging.item.AoFCreativeModeTab;
import net.acetheeldritchking.art_of_forging.item.ScrollHelper;
import net.acetheeldritchking.art_of_forging.item.modular.ModularGauntletItem;
import net.acetheeldritchking.art_of_forging.loot.ModLootModifiers;
import net.acetheeldritchking.art_of_forging.networking.AoFPackets;
import net.acetheeldritchking.art_of_forging.particle.AoFParticles;
import net.acetheeldritchking.art_of_forging.sound.AoFSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.InterModComms;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.event.lifecycle.InterModEnqueueEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;
import se.mickelus.tetra.TetraMod;
import se.mickelus.tetra.TetraRegistries;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotTypeMessage;
import top.theillusivec4.curios.api.SlotTypePreset;

import java.util.Arrays;
import java.util.Collections;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 锻造之艺模组主入口类，负责注册物品、创造模式物品栏、战利品修改器、药水效果、战斗与饰品事件以及模组联动。
 */
@Mod(ArtOfForging.MOD_ID)
public class ArtOfForging {
    /** 模组唯一标识，需与模组元数据配置中的标识保持一致 */
    public static final String MOD_ID = "art_of_forging";
    /** 模组日志记录器 */
    private static final Logger LOGGER = LogUtils.getLogger();

    /**
     * 模组构造方法，初始化事件总线监听、各项延迟注册表以及战斗与饰品效果处理器。
     */
    public ArtOfForging() {
        // 获取当前模组加载阶段的事件总线
        var bus = FMLJavaModLoadingContext.get().getModEventBus();

        // 注册通用配置文件（控制酿造反应核心黑名单与瞬发效果过滤开关）
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, AoFConfig.COMMON_SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, AoFConfig.SERVER_SPEC);

        // 注册通用初始化事件与跨模组通信事件监听
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::commonSetup);
        bus.addListener(this::enqueueIMC);

        // 注册模组物品
        AoFRegistry.ITEMS.register(bus);
        AoFRegistry.BLOCKS.register(bus);
        AoFRegistry.BLOCK_ENTITIES.register(bus);

        // 注册创造模式物品栏
        AoFCreativeModeTab.register(bus);

        // 注册全局战利品修改器序列化器
        ModLootModifiers.register(bus);

        // 注册自定义药水效果
        PotionEffects.register(bus);

        // 注册自定义粒子类型（含「截云」月牙像素刀光粒子）
        AoFParticles.register(bus);

        // 注册自定义音效事件（含骑枪突刺、架枪与命中音效）
        AoFSounds.register(bus);

        // ==================== 注册统一 Tetra 武器攻击事件分发器 ====================
        // 自动追踪主/副手、拳套连拳与冲拳、横扫、截云劈山、投掷武器、模块弓箭及 Tetra 技能的真实攻击武器并广播 TetraWeaponAttackEvent
        MinecraftForge.EVENT_BUS.register(new TetraWeaponAttackDispatcher());
        // 将 Tetra 原生暴击（criticalStrike）与延伸/长臂（reaching）接入统一武器攻击事件与基础增伤乘区
        MinecraftForge.EVENT_BUS.register(new TetraNativeDamageEffectsHandler());

        // ==================== 注册武器与工具物品效果监听 ====================
        // 衰败凋零效果
        MinecraftForge.EVENT_BUS.register(new WitheringEffect());
        // 唤雷打击效果
        MinecraftForge.EVENT_BUS.register(new StormCallerEffect());
        // 唤魔尖牙效果
        MinecraftForge.EVENT_BUS.register(new EvokingMawEffect());
        // 生命窃取效果
        MinecraftForge.EVENT_BUS.register(new LifeStealEffect());
        // 额外击退与牵引效果
        MinecraftForge.EVENT_BUS.register(new KnockbackEffect());
        // 生命纤维丧失击杀增益效果
        MinecraftForge.EVENT_BUS.register(new LifeFiberLossEffect());
        // 骑乘增伤效果
        MinecraftForge.EVENT_BUS.register(new CavalryEffect());
        // 落马打击效果
        MinecraftForge.EVENT_BUS.register(new DismountingEffect());
        // 龙息迷雾效果
        MinecraftForge.EVENT_BUS.register(new DragonMistEffect());
        // 致乱减益效果
        MinecraftForge.EVENT_BUS.register(new DisorientingEffect());
        // 低血量复仇增伤效果
        MinecraftForge.EVENT_BUS.register(new VengeanceEffect());
        // 低血量决意增益效果
        MinecraftForge.EVENT_BUS.register(new ResolveEffect());
        // 吞噬诅咒效果
        MinecraftForge.EVENT_BUS.register(new DevouringEffect());
        // 地狱斥责点燃击退效果
        MinecraftForge.EVENT_BUS.register(new InfernalRebukeEffect());
        // 傲慢诅咒伤害波动效果
        MinecraftForge.EVENT_BUS.register(new HubrisEffect());
        // 高血量目标屠戮增伤效果
        MinecraftForge.EVENT_BUS.register(new SlaughteringEffect());
        // 杀戮叠层增伤效果
        MinecraftForge.EVENT_BUS.register(new CarnageEffect());
        // 低血量裁决斩杀效果
        MinecraftForge.EVENT_BUS.register(new JudgementEffect());
        // 受击反伤惩戒效果
        MinecraftForge.EVENT_BUS.register(new RetributionEffect());
        // 秘术之刃魔法转化效果
        MinecraftForge.EVENT_BUS.register(new EsotericEdgeEffect());
        // 盛宴恢复饱食度效果
        MinecraftForge.EVENT_BUS.register(new FeastingEffect());
        // 纳米融合改动掉落效果
        MinecraftForge.EVENT_BUS.register(new NanoFusedEffect());
        // 斩首掉落头颅效果
        MinecraftForge.EVENT_BUS.register(new BeheadingEffect());
        // 灵魂充能释放冲击效果
        MinecraftForge.EVENT_BUS.register(new SoulChargedEffect());
        // 音波冲击攻击效果
        MinecraftForge.EVENT_BUS.register(new SonicShockEffect());
        // 征服击杀叠层效果
        MinecraftForge.EVENT_BUS.register(new ConqueringEffect());
        // 镇压连击爆发效果
        MinecraftForge.EVENT_BUS.register(new SubjugationEffect());
        // 巨兽克星首领增伤效果
        MinecraftForge.EVENT_BUS.register(new GoliathSlayerEffect());
        // 截云横扫月牙刀光效果
        MinecraftForge.EVENT_BUS.register(new CloudSeverEffect());
        // 劈山裂地纵斩效果
        MinecraftForge.EVENT_BUS.register(new MountainCleaveEffect());
        // 拳风连击蓄力出拳效果
        MinecraftForge.EVENT_BUS.register(new GauntletFlurryEffect());
        // 旋风巨斧长按右键旋风斩效果
        MinecraftForge.EVENT_BUS.register(new WhirlwindCleaveEffect());
        // 骑枪左键穿透突刺、右键相对速度动量冲锋与奔袭小词条效果
        MinecraftForge.EVENT_BUS.register(new LanceChargeEffect());
        // 重锤下落猛击、冲击波击退与风爆弹射效果
        MinecraftForge.EVENT_BUS.register(new HeavyMaceEffect());
        // 拳套元气弹：每次出拳射出一道元气弹
        MinecraftForge.EVENT_BUS.register(new KiBlastEffect());
        // 无畏弩身储矢：拉满后继续按住右键额外存箭，左键逐支射出
        MinecraftForge.EVENT_BUS.register(new BoltReserveEffect());
        MinecraftForge.EVENT_BUS.register(new PiercingDrawEffect());

        // ==================== 注册饰品槽位效果监听 ====================
        // 奥术魔法抗性饰品效果
        MinecraftForge.EVENT_BUS.register(new CurioMagicResistanceEffect());
        // 业力幸运与厄运饰品效果
        MinecraftForge.EVENT_BUS.register(new CurioKarmaEffect());
        // 猎手印记发光饰品效果
        MinecraftForge.EVENT_BUS.register(new CurioGlowingEffect());
        // 十字章项链状态效果免疫饰品处理器
        MinecraftForge.EVENT_BUS.register(new CurioEffectImmunityHandler());
        // 统一饰品药水灌注处理器（统一结算全部自动单效果/复合药水词条与原有防火/力量/再生/急迫饰品词条的叠加与加权时长）
        MinecraftForge.EVENT_BUS.register(new CurioPotionEffectHandler());

        // 注册创造模式物品栏内容构建监听，用于注入工艺图纸卷轴
        bus.addListener(this::buildCreativeTab);

        // 将模组主类注册到游戏运行期事件总线
        MinecraftForge.EVENT_BUS.register(this);
    }

    /**
     * 通用初始化阶段回调，负责排队注册网络通信数据包与全属性自动饰品词条。
     */
    private void commonSetup(final FMLCommonSetupEvent event) {
        // 在同步工作队列中注册模组网络通道、全属性饰品词条与全状态效果饰品词条注册中心
        event.enqueueWork(() -> {
            AoFPackets.register();
            ModularGauntletItem.initCommon();
            CurioAttributeEffectRegistry.init();
            CurioPotionEffectRegistry.init();
        });
    }

    /**
     * 跨模组通信入队回调，向饰品系统注册护符与项链类型的饰品槽位。
     */
    public void enqueueIMC(final InterModEnqueueEvent event) {
        InterModComms.sendTo(CuriosApi.MODID, SlotTypeMessage.REGISTER_TYPE,
                () -> SlotTypePreset.CHARM.getMessageBuilder().size(1).build());
        InterModComms.sendTo(CuriosApi.MODID, SlotTypeMessage.REGISTER_TYPE,
                () -> SlotTypePreset.NECKLACE.getMessageBuilder().size(1).build());
    }

    /**
     * 创造模式物品栏内容构建回调，向目标默认物品栏追加本模组的工艺图纸卷轴。
     */
    public void buildCreativeTab(final BuildCreativeModeTabContentsEvent event) {
        // 该事件会为每个创造模式物品栏触发，仅在匹配默认工作台模组物品栏时注入图纸卷轴
        if (event.getTabKey().location().equals(new ResourceLocation("tetra:default"))) {
            LOGGER.info("Registering AoF schematics with Tetra creative tab");
            event.accept(this.setupSchematic("tetra/flamberge_blade", "art_of_forging", new String[]{ "sword/flamberge_blade" }, false, 2, 16750098, 6, 15, 4, 7));
            event.accept(this.setupSchematic("single/head/halberd_head/halberd_head", "art_of_forging",new String[]{"single/head/halberd_head/halberd_head"}, false, 1, 4475647, 8, 1, 4, 5));
            event.accept(this.setupSchematic("sword/key_guard", "art_of_forging",new String[]{"sword/key_guard"}, false, 1, 16442377, 0, 1, 9, 4));
            event.accept(this.setupSchematic("single/head/mace_head/mace_head", "art_of_forging",new String[]{"single/head/mace_head/mace_head"}, false, 1, 5636192, 9, 3, 6, 2));
            event.accept(this.setupSchematic("tetra/crucible_blade", "art_of_forging",new String[]{"sword/crucible_blade"}, false, 2, 16719360, 8, 7, 9, 2));
            event.accept(this.setupSchematic("bow/stave/dreadnought_stave", "art_of_forging",new String[]{"bow/stave/dreadnought_stave", "bow/stave/dreadnought_cross_stave"}, false, 1, 15971103, 8, 1, 9, 5));
            event.accept(this.setupSchematic("sword/katana/katana_blade", "art_of_forging",new String[]{"sword/katana/katana_blade", "sword/tsuba_guard"}, false, 2, 14417680, 5, 10, 13, 2));
            event.accept(this.setupSchematic("bow/string/compound_string", "art_of_forging",new String[]{"bow/string/compound_string", "crossbow/string/compound_cross_string"}, false, 1, 1697160, 15, 13, 12, 14));
            event.accept(this.setupSchematic("utilize/hammer", "art_of_forging",new String[]{"utilize/hammer"}, false, 2, 16422889, 1, 15, 12, 8));
            event.accept(this.setupSchematic("sword/katana/murasama_blade", "otherworldly",new String[]{"sword/katana/murasama_blade"}, false, 2, 12919587, 6, 7, 13, 15));
            event.accept(this.setupSchematic("tetra/rending_scissor_complete", "otherworldly",new String[]{"sword/scissor_blade_left", "sword/scissor_blade_right", "sword/rending_scissor_complete"}, false, 2, 14885250, 1, 15, 2, 13));
            event.accept(this.setupSchematic("sword/crucible/architects_crucible_blade", "true_crucible",new String[]{"sword/crucible_blade", "sword/crucible/architects_crucible_blade"}, true, 2, 16711746, 8, 7, 9, 2));
            event.accept(this.setupSchematic("sword/tonal_blade", "art_of_forging",new String[]{"sword/tonal_blade"}, false, 1, 14350246, 3, 5, 6, 9));
            event.accept(this.setupSchematic("double/whirlwind_greataxe/whirlwind_greataxe", "whirlwind_greataxe", new String[]{"double/whirlwind_greataxe/whirlwind_greataxe"}, false, 1, 0xEBF4FF, 6, 12, 3, 10));
            event.accept(this.setupSchematic("single/head/lance_head/lance_head", "art_of_forging", new String[]{"single/head/lance_head/lance_head"}, false, 1, 0x708090, 7, 5, 2, 7));
            event.accept(this.setupSchematic("warforge/lance", "warforge_lance", new String[]{"warforge/lance"}, false, 2, 0xE09F3E, 7, 10, 5, 11));
            event.accept(this.setupSchematic("single/head/heavy_mace/heavy_mace", "heavy_mace", new String[]{"single/head/heavy_mace/heavy_mace"}, false, 2, 0x7A82C4, 6, 15, 4, 8));
            event.accept(this.setupSchematic("sword/thousand_cold_nights", "otherworldly",new String[]{"sword/katana/murasama_blade", "sword/thousand_cold_nights"}, true, 2, 6061184, 7, 8, 14, 13));
        }
    }

    /** 指向卷轴基础物品的注册对象引用 */
    private static final RegistryObject<Item> tetraScroll = RegistryObject.create(new ResourceLocation("tetra:scroll_rolled"), TetraRegistries.items.getRegistryName(), TetraMod.MOD_ID);

    /**
     * 构造带有指定图纸数据的卷轴物品堆，将卷轴键名、详情、工艺路径、材质与符文写入物品数据。
     */
    private ItemStack setupSchematic(String key, String details, String[] schematics, boolean isIntricate, int material, int tint, Integer... glyphs) {
        // 组装卷轴辅助数据结构并将工艺路径转换为对应命名空间下的资源路径
        ScrollHelper data = new ScrollHelper(key, Optional.ofNullable(details), isIntricate, material, tint, Arrays.asList(glyphs),
                Arrays.stream(schematics).map((s) -> new ResourceLocation(TetraMod.MOD_ID, s)).collect(Collectors.toList()), Collections.emptyList());
        ItemStack itemStack = new ItemStack(tetraScroll.get());
        data.write(itemStack);
        return itemStack;
    }

    /**
     * 客户端专属模组事件订阅类，用于接收仅在客户端触发的生命周期事件。
     */
    @Mod.EventBusSubscriber(modid = MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientModEvents {
        /**
         * 客户端初始化事件回调，排队向 Tetra 工作台与全息球注册内置词条及全属性自动饰品词条显示栏。
         */
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                AoFEffectClientStats.registerStatBars();
                CurioAttributeClientStats.registerStatBars();
                CurioPotionClientStats.registerStatBars();
            });
        }

        /**
         * 注册本模组自定义粒子渲染工厂。
         */
        @SubscribeEvent
        public static void onRegisterParticleProviders(RegisterParticleProvidersEvent event) {
            event.registerSpriteSet(AoFParticles.CLOUD_SEVER_SLASH.get(), CloudSeverSlashParticle.Provider::new);
            event.registerSpriteSet(AoFParticles.MOUNTAIN_CLEAVE_SLASH.get(), MountainCleaveSlashParticle.Provider::new);
            event.registerSpecial(AoFParticles.EARTHQUAKE_BLOCK.get(), new EarthquakeBlockParticle.Provider());
        }
    }
}
