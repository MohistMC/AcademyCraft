package com.mohistmc.academy.listener;

import com.mohistmc.academy.advancement.AcademyAchievements;
import com.mohistmc.academy.command.AimCommandHandler;
import com.mohistmc.academy.network.SyncChargingStatePacket;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.SkillChargingManager;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.logging.LogUtils;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;
import net.minecraft.server.level.ServerPlayer;

/**
 * 服务器事件监听器
 */
public class ServerListener {

    private static final Logger LOGGER = LogUtils.getLogger();

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        LOGGER.info("HELLO from server starting");
    }

    // ==================== 物品获得记录(教程条件) ====================

    @SubscribeEvent
    public void onItemPickup(ItemEntityPickupEvent.Post event) {
        ItemStack stack = event.getItemEntity().getItem();
        if (!stack.isEmpty()) {
            markObtained(event.getPlayer(), stack.getItem());
            if (event.getPlayer() instanceof ServerPlayer sp) {
                String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
                if (itemId.startsWith("academy:factor_")) {
                    AcademyAchievements.trigger(sp, "getting_factor");
                } else if (itemId.equals("academy:matter_unit_phase_liquid")) {
                    AcademyAchievements.trigger(sp, "getting_phase");
                }
            }
        }
    }

    @SubscribeEvent
    public void onItemCraft(PlayerEvent.ItemCraftedEvent event) {
        markObtained(event.getEntity(), event.getCrafting().getItem());
        if (event.getEntity() instanceof ServerPlayer sp) {
            String itemId = BuiltInRegistries.ITEM.getKey(event.getCrafting().getItem()).toString();
            switch (itemId) {
                case "academy:phase_gen" -> AcademyAchievements.trigger(sp, "phase_generator");
                case "academy:node_basic" -> AcademyAchievements.trigger(sp, "ac_node");
                case "academy:matrix" -> AcademyAchievements.trigger(sp, "ac_matrix");
                case "academy:developer_portable" -> AcademyAchievements.trigger(sp, "ac_developer");
                default -> {}
            }
        }
    }

    @SubscribeEvent
    public void onItemSmelt(PlayerEvent.ItemSmeltedEvent event) {
        markObtained(event.getEntity(), event.getSmelting().getItem());
    }

    private static void markObtained(Player player, Item item) {
        PlayerAbilityData data = player.getData(AcademyAttachments.PLAYER_ABILITY);
        String itemId = BuiltInRegistries.ITEM.getKey(item).toString();
        if (!data.hasObtained(itemId)) {
            data.markObtained(itemId);
            data.syncTo(player);
        }
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        registerCommands(event.getDispatcher());
    }

    /** 命令树注册与事件解耦，便于离线语法回归。 */
    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("aim")
                        .requires(source -> source.hasPermission(2))
                        .executes(ctx -> AimCommandHandler.executeAim(ctx.getSource(), new String[0]))
                        .then(Commands.literal("reset")
                                .executes(ctx -> resetAbility(ctx, false))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> resetAbility(ctx, true))))
                        .then(Commands.argument("args", StringArgumentType.greedyString())
                                .suggests(AimCommandHandler.suggestions(false))
                                .executes(ctx -> AimCommandHandler.executeAim(ctx.getSource(),
                                        AimCommandHandler.splitArgs(StringArgumentType.getString(ctx, "args")))))
        );

        dispatcher.register(
                Commands.literal("aimp")
                        .requires(source -> source.hasPermission(2))
                        .executes(ctx -> AimCommandHandler.executeAimp(ctx.getSource(), new String[0]))
                        .then(Commands.argument("args", StringArgumentType.greedyString())
                                .suggests(AimCommandHandler.suggestions(true))
                                .executes(ctx -> AimCommandHandler.executeAimp(ctx.getSource(),
                                        AimCommandHandler.splitArgs(StringArgumentType.getString(ctx, "args")))))
        );

        dispatcher.register(
                Commands.literal("acach")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("achievement", ResourceLocationArgument.id())
                                .suggests(AimCommandHandler.achievementSuggestions())
                                .executes(ctx -> grantAdvancement(ctx, false))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> grantAdvancement(ctx, true))))
        );
    }

    /** /aim reset [player]: initialize the player's ability data to a non-ability user (testing). */
    private static int resetAbility(CommandContext<CommandSourceStack> ctx, boolean explicitPlayer)
            throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer target = explicitPlayer ? EntityArgument.getPlayer(ctx, "player")
                : (source.getEntity() instanceof ServerPlayer sp ? sp : null);
        return resetAbility(source, target);
    }

    /** 供 /aim、/aimp 的 reset 子命令共用，保持服务端权威重置与客户端同步。 */
    public static int resetAbility(CommandSourceStack source, ServerPlayer target) {
        if (target == null) {
            source.sendFailure(Component.translatable("chat.academy.cmd.player_only"));
            return 0;
        }
        PlayerAbilityData data = target.getData(AcademyAttachments.PLAYER_ABILITY);
        data.reset();
        SkillChargingManager.stopCharging(target.getUUID());
        PacketDistributor.sendToPlayer(target, new SyncChargingStatePacket(-1, 0, ""));
        data.syncTo(target);
        source.sendSuccess(() -> Component.translatable("chat.academy.cmd.reset_ok",
                target.getName().getString()), false);
        return Command.SINGLE_SUCCESS;
    }

    private static int grantAdvancement(CommandContext<CommandSourceStack> ctx, boolean explicitPlayer)
            throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ResourceLocation id = ResourceLocationArgument.getId(ctx, "achievement");
        ServerPlayer target = explicitPlayer ? EntityArgument.getPlayer(ctx, "player")
                : (source.getEntity() instanceof ServerPlayer sp ? sp : null);
        if (target == null) {
            source.sendFailure(Component.translatable("chat.academy.cmd.player_only"));
            return 0;
        }
        var holder = target.server.getAdvancements().get(id);
        if (holder == null) {
            source.sendFailure(Component.translatable("chat.academy.cmd.ach_missing", id));
            return 0;
        }
        var progress = target.getAdvancements().getOrStartProgress(holder);
        for (String criterion : progress.getRemainingCriteria()) {
            target.getAdvancements().award(holder, criterion);
        }
        source.sendSuccess(() -> Component.translatable("chat.academy.cmd.ach_ok", id), false);
        return Command.SINGLE_SUCCESS;
    }
}
