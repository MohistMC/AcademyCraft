package com.mohistmc.academy.client;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.gui.DataTerminalGui;
import com.mohistmc.academy.client.gui.LocationTeleportGui;
import com.mohistmc.academy.client.gui.SkillSlotGui;
import com.mohistmc.academy.client.sound.ClientSoundUtils;
import com.mohistmc.academy.network.CoinQtePacket;
import com.mohistmc.academy.network.SkillKeyDownPacket;
import com.mohistmc.academy.network.SkillKeyUpPacket;
import com.mohistmc.academy.network.SwitchPresetPacket;
import com.mohistmc.academy.network.ToggleAbilityPacket;
import com.mohistmc.academy.network.UseSkillPacket;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.ChargingSkillEffect;
import com.mohistmc.academy.skill.CoinQteState;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.Skill;
import com.mohistmc.academy.world.AcademySounds;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = AcademyCraft.MODID, value = Dist.CLIENT)
public class KeyInputHandler {

    public static final KeyMapping OPEN_SKILL_SLOT = new KeyMapping(
            "key.academy.skill_slot",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_N,
            "key.categories.academy"
    );

    public static final KeyMapping TOGGLE_ABILITY = new KeyMapping(
            "key.academy.toggle_ability",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_M,
            "key.categories.academy"
    );

    /** 1.12.2 KEY_ACTIVATE_ABILITY default (V), kept as an alias for M. */
    public static final KeyMapping TOGGLE_ABILITY_V = new KeyMapping(
            "key.academy.toggle_ability_v",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_V,
            "key.categories.academy"
    );

    public static final KeyMapping SKILL_1 = new KeyMapping(
            "key.academy.skill_1",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            "key.categories.academy"
    );

    public static final KeyMapping SKILL_2 = new KeyMapping(
            "key.academy.skill_2",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_T,
            "key.categories.academy"
    );

    public static final KeyMapping SKILL_3 = new KeyMapping(
            "key.academy.skill_3",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_Y,
            "key.categories.academy"
    );

    public static final KeyMapping SKILL_4 = new KeyMapping(
            "key.academy.skill_4",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_U,
            "key.categories.academy"
    );

    public static final KeyMapping SWITCH_PRESET = new KeyMapping(
            "key.academy.switch_preset",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_B,
            "key.categories.academy"
    );

    /** 1.12.2 KEY_SWITCH_PRESET default (C), kept as an alias for B. */
    public static final KeyMapping SWITCH_PRESET_C = new KeyMapping(
            "key.academy.switch_preset_c",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_C,
            "key.categories.academy"
    );

    public static final KeyMapping OPEN_TERMINAL = new KeyMapping(
            "key.academy.open_terminal",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_LEFT_ALT,
            "key.categories.academy"
    );

    private static final KeyMapping[] SKILL_KEYS = { SKILL_1, SKILL_2, SKILL_3, SKILL_4 };

    // 记录哪些技能槽位正在蓄力
    private static final boolean[] CHARGING_SLOTS = new boolean[SKILL_KEYS.length];

    // 记录上一帧的 isDown() 状态，用于边缘检测（按下/抬起）
    private static final boolean[] WAS_DOWN = new boolean[SKILL_KEYS.length];

    public static KeyMapping[] getSkillKeys() {
        return SKILL_KEYS;
    }

    /**
     * 由 SyncChargingStatePacket 调用，用于同步服务端自动释放后的客户端状态
     */
    public static void resetChargingSlot(int slotIndex) {
        if (slotIndex >= 0 && slotIndex < CHARGING_SLOTS.length) {
            CHARGING_SLOTS[slotIndex] = false;
        }
    }

    public static void register(RegisterKeyMappingsEvent event) {
        event.register(OPEN_SKILL_SLOT);
        event.register(TOGGLE_ABILITY);
        event.register(TOGGLE_ABILITY_V);
        event.register(SKILL_1);
        event.register(SKILL_2);
        event.register(SKILL_3);
        event.register(SKILL_4);
        event.register(SWITCH_PRESET);
        event.register(SWITCH_PRESET_C);
        event.register(OPEN_TERMINAL);
    }


    /**
     * All key handling runs in ClientTickEvent.Post: NeoForge updates KeyMapping click
     * counters once per client tick, so consumeClick() is reliable here (unlike InputEvent.Key).
     */
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        PlayerAbilityData data = mc.player.getData(AcademyAttachments.PLAYER_ABILITY);
        CoinQteState.tick(mc.player);

        if (OPEN_TERMINAL.consumeClick()) {
            if (mc.screen == null) {
                if (data.isTerminalInstalled()) {
                    mc.setScreen(new DataTerminalGui());
                } else {
                    mc.player.displayClientMessage(Component.translatable("chat.academy.terminal.need_installer"), true);
                }
            }
            return;
        }
        if (OPEN_SKILL_SLOT.consumeClick()) {
            if (mc.screen == null) mc.setScreen(new SkillSlotGui());
            return;
        }
        if (mc.screen != null) return;

        boolean toggle = TOGGLE_ABILITY.consumeClick();
        boolean toggleV = TOGGLE_ABILITY_V.consumeClick();
        if (toggle || toggleV) {
            if (!data.hasAbility()) {
                mc.player.displayClientMessage(Component.translatable("gui.academy.tree.no_ability"), true);
            } else {
                PacketDistributor.sendToServer(ToggleAbilityPacket.INSTANCE);
                ClientSoundUtils.playClient(AcademySounds.ABILITY_PRESET_CONFIRM, SoundSource.MASTER, 0.4f, 1.0f);
            }
            return;
        }

        if (!data.isAbilityActive()) {
            for (KeyMapping key : SKILL_KEYS) {
                if (key.consumeClick()) {
                    mc.player.displayClientMessage(Component.translatable(
                            "chat.academy.skill.inactive_press", TOGGLE_ABILITY.getTranslatedKeyMessage().getString()), true);
                    return;
                }
            }
            if (consumeSwitchPreset()) {
                mc.player.displayClientMessage(Component.translatable("chat.academy.skill.inactive"), true);
                return;
            }
            for (int i = 0; i < SKILL_KEYS.length; i++) WAS_DOWN[i] = SKILL_KEYS[i].isDown();
            return;
        }

        // 边缘检测统一处理充能与非充能技能，避免 consumeClick 与 isDown 双套逻辑冲突
        for (int i = 0; i < SKILL_KEYS.length; i++) {
            boolean down = SKILL_KEYS[i].isDown();
            if (down && !WAS_DOWN[i]) {
                Skill skill = data.getSlotSkill(data.getCurrentPresetIndex(), i);
                String skillId = data.getCurrentPreset().getSlot(i);
                if ("railgun".equals(skillId) && data.isAbilityActive() && CoinQteState.hasCoin()) {
                    // 1.12.2 Railgun.Delegate.onKeyDown: QTE window progress > 0.7.
                    double coinProgress = CoinQteState.getProgress();
                    CoinQteState.clear(); // prevent a second QTE judgement
                    if (coinProgress > 0.7) {
                        PacketDistributor.sendToServer(CoinQtePacket.INSTANCE);
                    }
                } else if (skillId != null && skill != null && data.hasLearnedSkill(skill.getId())) {
                    if ("location_teleport".equals(skillId)) {
                        mc.setScreen(new LocationTeleportGui());
                    } else if (data.canUseSkill(skill)) {
                        if (skill.getEffect() instanceof ChargingSkillEffect) {
                            if (!CHARGING_SLOTS[i]) {
                                CHARGING_SLOTS[i] = true;
                                PacketDistributor.sendToServer(new SkillKeyDownPacket(i));
                            }
                        } else {
                            PacketDistributor.sendToServer(new UseSkillPacket(i));
                        }
                    } else {
                        mc.player.displayClientMessage(Component.translatable("gui.academy.skill.cannot_use"), true);
                        ClientSoundUtils.playClient(AcademySounds.ABILITY_DENY, SoundSource.MASTER, 0.4f, 1.0f);
                    }
                } else if (skillId == null) {
                    mc.player.displayClientMessage(Component.translatable("chat.academy.slot.not_equipped", i + 1), true);
                } else {
                    mc.player.displayClientMessage(Component.translatable("gui.academy.skill.cannot_use"), true);
                    ClientSoundUtils.playClient(AcademySounds.ABILITY_DENY, SoundSource.MASTER, 0.4f, 1.0f);
                }
            }
            if (!down && WAS_DOWN[i] && CHARGING_SLOTS[i]) {
                CHARGING_SLOTS[i] = false;
                Skill skill = data.getSlotSkill(data.getCurrentPresetIndex(), i);
                if (skill != null && skill.getEffect() instanceof ChargingSkillEffect) {
                    PacketDistributor.sendToServer(new SkillKeyUpPacket(i));
                }
            }
            WAS_DOWN[i] = down;
        }

        if (consumeSwitchPreset()) {
            int next = (data.getCurrentPresetIndex() + 1) % PlayerAbilityData.PRESET_COUNT;
            PacketDistributor.sendToServer(new SwitchPresetPacket(next));
            mc.player.displayClientMessage(Component.translatable("chat.academy.preset.switched", next + 1), true);
            ClientSoundUtils.playClient(AcademySounds.ABILITY_PRESET_SWITCH, SoundSource.MASTER, 0.5f, 1.0f);
        }
    }

    private static boolean consumeSwitchPreset() {
        boolean b = SWITCH_PRESET.consumeClick();
        boolean c = SWITCH_PRESET_C.consumeClick();
        return b || c;
    }
}
