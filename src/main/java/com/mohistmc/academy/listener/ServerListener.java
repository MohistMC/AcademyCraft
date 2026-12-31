package com.mohistmc.academy.listener;

import com.mohistmc.academy.network.SyncChargingStatePacket;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.SkillChargingManager;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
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
        if (!stack.isEmpty()) markObtained(event.getPlayer(), stack.getItem());
    }

    @SubscribeEvent
    public void onItemCraft(PlayerEvent.ItemCraftedEvent event) {
        markObtained(event.getEntity(), event.getCrafting().getItem());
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
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(
                Commands.literal("aim")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("help")
                                .executes(context -> {
                                    context.getSource().sendSuccess(() -> Component.translatable("chat.academy.cmd.header"), false);
                                    context.getSource().sendSuccess(() -> Component.translatable("chat.academy.cmd.help"), false);
                                    context.getSource().sendSuccess(() -> Component.translatable("chat.academy.cmd.info"), false);
                                    context.getSource().sendSuccess(() -> Component.translatable("chat.academy.cmd.devmode"), false);
                                    context.getSource().sendSuccess(() -> Component.translatable("chat.academy.cmd.reset"), false);
                                    return Command.SINGLE_SUCCESS;
                                })
                        )
                        .then(Commands.literal("info")
                                .executes(context -> {
                                    CommandSourceStack source = context.getSource();
                                    if (source.getEntity() instanceof ServerPlayer player) {
                                        PlayerAbilityData data = player.getData(AcademyAttachments.PLAYER_ABILITY);
                                        source.sendSuccess(() -> Component.translatable("chat.academy.cmd.info_header"), false);
                                        if (data.hasAbility()) {
                                            source.sendSuccess(() -> Component.translatable("gui.academy.cmd.ability_prefix")
                                                    .append(Component.translatable(data.getCurrentAbility().getTranslationKey())), false);
                                        } else {
                                            source.sendSuccess(() -> Component.translatable("chat.academy.cmd.ability_none"), false);
                                        }
                                        source.sendSuccess(() -> Component.translatable("chat.academy.cmd.level", data.getPlayerLevel()), false);
                                        source.sendSuccess(() -> Component.translatable("chat.academy.cmd.cp", (int) data.getCurrentCp(), (int) data.getMaxCp()), false);
                                        source.sendSuccess(() -> Component.translatable("chat.academy.cmd.overload", (int) data.getCurrentOverload(), (int) data.getMaxOverload()), false);
                                        source.sendSuccess(() -> Component.translatable("chat.academy.cmd.devmode_status", data.isDevMode() ? Component.translatable("chat.academy.cmd.on") : Component.translatable("chat.academy.cmd.off")), false);
                                        source.sendSuccess(() -> Component.translatable("chat.academy.cmd.learned_count", data.getLearnedSkills().size()), false);
                                    }
                                    return Command.SINGLE_SUCCESS;
                                })
                        )
                        .then(Commands.literal("devmode")
                                .executes(context -> {
                                    CommandSourceStack source = context.getSource();
                                    if (source.getEntity() instanceof ServerPlayer player) {
                                        PlayerAbilityData data = player.getData(AcademyAttachments.PLAYER_ABILITY);
                                        boolean newMode = !data.isDevMode();
                                        data.setDevMode(newMode);
                                        data.syncTo(player);
                                        if (newMode) {
                                            source.sendSuccess(() -> Component.translatable("chat.academy.cmd.devmode_on"), false);
                                        } else {
                                            source.sendSuccess(() -> Component.translatable("chat.academy.cmd.devmode_off"), false);
                                        }
                    } else {
                        source.sendFailure(Component.translatable("chat.academy.cmd.player_only"));
                    }
                    return Command.SINGLE_SUCCESS;
                })
                        )
                        .then(Commands.literal("reset")
                                .executes(ctx -> resetAbility(ctx, false))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> resetAbility(ctx, true))))
        );

        dispatcher.register(
                Commands.literal("acach")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("achievement", ResourceLocationArgument.id())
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
