package com.mohistmc.academy.command;

import com.mohistmc.academy.listener.ServerListener;
import com.mohistmc.academy.skill.AbilityCategory;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.Skill;
import com.mohistmc.academy.skill.SkillRegistry;
import com.mohistmc.academy.skill.develop.DevelopProgress;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerAdvancementManager;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;

/**
 * 1.12.2 CommandAIMBase / CommandAIM / CommandAIMP 1:1 移植。
 * 保留旧版自由参数解析（大小写不敏感、数字索引或名称解析技能、逐条 help 输出）与
 * aim_cheats 持久化开关；Brigadier 仅负责权限与实际玩家对象解析。
 */
public final class AimCommandHandler {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String CHEATS_KEY = "aim_cheats";
    private static final String LOC_INVALID = "ac.command.invalid";
    private static final String LOC_SUCCESSFUL = "ac.command.successful";
    private static final String LOC_NO_PLAYER = "ac.command.noplayer";

    /** 1.12.2 CommandAIMBase.commands，顺序与帮助文案逐项一致。 */
    private static final String[] COMMANDS = {
            "help", "cat", "catlist",
            "learn", "unlearn", "learn_all", "reset",
            "learned", "skills", "fullcp",
            "level", "exp", "cd_clear", "maxout"
    };

    private static final String[] EXTRA_COMMANDS = {"cheats_on", "cheats_off", "info", "devmode", "?"};

    private AimCommandHandler() {}

    /**
     * Brigadier tab 补全：按自由参数所在位置给出子命令、玩家名、职业 id、技能 id 与数值建议。
     * 与 matchCommands 的解析顺序保持一致。
     */
    public static SuggestionProvider<CommandSourceStack> suggestions(boolean aimp) {
        return (context, builder) -> {
            MinecraftServer server = context.getSource().getServer();
            if (server == null) return builder.buildFuture();
            String raw = context.getInput().substring(builder.getStart());
            List<ServerPlayer> players = server.getPlayerList().getPlayers();
            List<String> playerNames = players.stream().map(p -> p.getName().getString()).toList();
            List<String> skillIds = List.of();
            ServerPlayer skillTarget = null;
            if (aimp) {
                String first = tokenize(raw).get(0);
                for (ServerPlayer p : players) {
                    if (p.getName().getString().equalsIgnoreCase(first)) {
                        skillTarget = p;
                        break;
                    }
                }
            } else if (context.getSource().getEntity() instanceof ServerPlayer sp) {
                skillTarget = sp;
            }
            if (skillTarget != null) {
                PlayerAbilityData data = skillTarget.getData(AcademyAttachments.PLAYER_ABILITY);
                if (data.hasAbility()) {
                    skillIds = SkillRegistry.getSkillsByCategory(data.getCurrentAbility())
                            .stream().map(Skill::getId).toList();
                }
            }
            for (String candidate : collectSuggestions(raw, playerNames, skillIds, aimp)) {
                builder.suggest(candidate);
            }
            return builder.buildFuture();
        };
    }

    /** /acach 的成就 id 补全（仅 academy:* 命名空间）。 */
    public static SuggestionProvider<CommandSourceStack> achievementSuggestions() {
        return (context, builder) -> {
            MinecraftServer server = context.getSource().getServer();
            if (server == null) return builder.buildFuture();
            ServerAdvancementManager manager = server.getAdvancements();
            String prefix = builder.getRemaining().toLowerCase(Locale.ROOT);
            int count = 0;
            for (AdvancementHolder holder : manager.getAllAdvancements()) {
                String id = holder.id().toString();
                if (id.startsWith("academy:") && id.toLowerCase(Locale.ROOT).startsWith(prefix) && ++count <= 100) {
                    builder.suggest(id);
                }
            }
            return builder.buildFuture();
        };
    }

    /** 纯建议计算，供离线回归测试；raw 为参数起点到光标的内容。 */
    public static List<String> collectSuggestions(String raw, List<String> playerNames,
                                                  List<String> targetSkillIds, boolean aimp) {
        List<String> tokens = tokenize(raw);
        int index = tokens.size() - 1;
        String prefix = tokens.get(index).toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>();
        if (!aimp) {
            if (index == 0) {
                addMatching(out, prefix, COMMANDS);
                addMatching(out, prefix, EXTRA_COMMANDS);
            } else {
                addSubArgSuggestions(out, prefix, tokens, playerNames, targetSkillIds, 1);
            }
            return out;
        }
        String first = tokens.get(0);
        boolean playerExists = playerNames.stream().anyMatch(n -> n.equalsIgnoreCase(first));
        if (!playerExists) {
            if (index == 0) {
                addMatching(out, prefix, playerNames);
                addMatching(out, prefix, "catlist", "help", "?");
            }
            return out;
        }
        int subIndex = index - 1;
        if (subIndex == 0) {
            addMatching(out, prefix, COMMANDS);
            addMatching(out, prefix, "?");
        } else if (subIndex >= 1) {
            addSubArgSuggestions(out, prefix, tokens, playerNames, targetSkillIds, 2);
        }
        return out;
    }

    private static List<String> tokenize(String raw) {
        List<String> tokens = new ArrayList<>();
        for (String part : raw.trim().split("\\s+")) {
            if (!part.isEmpty()) tokens.add(part);
        }
        if (raw.isEmpty() || raw.endsWith(" ") || raw.endsWith("\t")) tokens.add("");
        return tokens;
    }

    private static void addSubArgSuggestions(List<String> out, String prefix, List<String> tokens,
                                             List<String> playerNames, List<String> skillIds, int argOffset) {
        String command = tokens.get(argOffset - 1).toLowerCase(Locale.ROOT);
        int arg = tokens.size() - 1 - argOffset;
        switch (command) {
            case "cat" -> {
                if (arg == 0) {
                    addMatching(out, prefix,
                            AbilityCategory.all().stream().map(AbilityCategory::id).toList());
                }
            }
            case "learn", "unlearn", "exp" -> {
                if (arg == 0) addMatching(out, prefix, skillIds);
                else if (command.equals("exp") && arg == 1) {
                    addMatching(out, prefix, "0", "0.25", "0.5", "0.75", "1.0");
                }
            }
            case "level" -> {
                if (arg == 0) addMatching(out, prefix, "1", "2", "3", "4", "5");
            }
            case "reset" -> {
                if (arg == 0) addMatching(out, prefix, playerNames);
            }
            default -> {}
        }
    }

    private static void addMatching(List<String> out, String prefix, String... candidates) {
        addMatching(out, prefix, List.of(candidates));
    }

    private static void addMatching(List<String> out, String prefix, Iterable<String> candidates) {
        String lower = prefix.toLowerCase(Locale.ROOT);
        int count = 0;
        for (String candidate : candidates) {
            if (count++ >= 100) break;
            if (candidate.toLowerCase(Locale.ROOT).startsWith(lower)) {
                out.add(candidate);
            }
        }
    }

    /** 按空白切分自由参数，保留旧版 String[] pars 的语义。 */
    public static String[] splitArgs(String input) {
        if (input == null || input.isBlank()) return new String[0];
        return input.trim().split("\\s+");
    }

    private static void sendChat(CommandSourceStack source, String key, Object... args) {
        source.sendSuccess(() -> Component.translatable(key, args), false);
    }

    private static String loc(String localName, String suffix) {
        return "ac.command." + localName + "." + suffix;
    }

    private static Component categoryName(AbilityCategory category) {
        return Component.translatable(category.getTranslationKey());
    }

    private static Component skillName(Skill skill) {
        return Component.translatable(skill.getTranslationKey());
    }

    private static void printCategories(CommandSourceStack source, String localName) {
        sendChat(source, loc(localName, "cats"));
        List<AbilityCategory> categories = new ArrayList<>(AbilityCategory.all());
        for (int i = 0; i < categories.size(); ++i) {
            AbilityCategory category = categories.get(i);
            sendChat(source, "#" + i + " " + category.id() + ": " + categoryName(category).getString());
        }
    }

    private static void printHelp(CommandSourceStack source, String localName) {
        for (String command : COMMANDS) {
            sendChat(source, loc(localName, command));
        }
        // 1.21.1 扩展命令，沿用现有 chat.academy.cmd.* 文案
        if (localName.equals("aim")) {
            sendChat(source, "chat.academy.cmd.info");
            sendChat(source, "chat.academy.cmd.devmode");
        }
    }

    private static boolean isCheatsActive(ServerPlayer player) {
        CompoundTag tag = player.getPersistentData();
        return tag.getBoolean(CHEATS_KEY);
    }

    private static void setCheatsActive(ServerPlayer player, boolean active) {
        player.getPersistentData().putBoolean(CHEATS_KEY, active);
    }

    /** /aim [args...] */
    public static int executeAim(CommandSourceStack source, String[] pars) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            LOGGER.warn("Attempt to use command \"aim\" in the console.");
            source.sendFailure(Component.translatable("chat.academy.cmd.player_only"));
            return 0;
        }

        if (!isCheatsActive(player) && source.getServer().getWorldData().isAllowCommands()) {
            setCheatsActive(player, true);
        }

        String[] args = lower(pars);
        if (args.length == 1) {
            switch (args[0]) {
                case "cheats_on" -> {
                    setCheatsActive(player, true);
                    sendChat(source, LOC_SUCCESSFUL);
                    sendChat(source, loc("aim", "warning"));
                    return 1;
                }
                case "cheats_off" -> {
                    setCheatsActive(player, false);
                    sendChat(source, LOC_SUCCESSFUL);
                    return 1;
                }
                case "?", "help" -> {
                    printHelp(source, "aim");
                    return 1;
                }
                default -> {}
            }
        }

        if (!isCheatsActive(player) && !player.getAbilities().instabuild) {
            sendChat(source, loc("aim", "notactive"));
            return 0;
        }

        if (args.length == 0) {
            sendChat(source, loc("aim", "help"));
            return 1;
        }

        if (args[0].equals("info")) {
            return showInfo(source, player);
        }
        if (args[0].equals("devmode")) {
            return toggleDevMode(source, player);
        }

        matchCommands(source, player, args, "aim");
        return 1;
    }

    /** /aimp [args...] */
    public static int executeAimp(CommandSourceStack source, String[] pars) {
        String[] args = lower(pars);
        if (args.length == 0) {
            sendChat(source, loc("aimp", "help"));
            return 1;
        }

        ServerPlayer target = source.getServer().getPlayerList().getPlayerByName(args[0]);
        if (target != null) {
            String[] rest = new String[args.length - 1];
            for (int i = 0; i < rest.length; ++i) {
                rest[i] = args[i + 1];
            }
            matchCommands(source, target, rest, "aimp");
            return 1;
        }

        if (args[0].equals("catlist")) {
            printCategories(source, "aimp");
            return 1;
        }
        if (args[0].equals("help") || args[0].equals("?")) {
            printHelp(source, "aimp");
            return 1;
        }

        sendChat(source, LOC_NO_PLAYER);
        return 0;
    }

    private static String[] lower(String[] args) {
        String[] result = new String[args.length];
        for (int i = 0; i < args.length; ++i) {
            result[i] = args[i].toLowerCase(Locale.ROOT);
        }
        return result;
    }

    private static int showInfo(CommandSourceStack source, ServerPlayer player) {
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
        source.sendSuccess(() -> Component.translatable("chat.academy.cmd.devmode_status",
                data.isDevMode() ? Component.translatable("chat.academy.cmd.on")
                        : Component.translatable("chat.academy.cmd.off")), false);
        source.sendSuccess(() -> Component.translatable("chat.academy.cmd.learned_count", data.getLearnedSkills().size()), false);
        return 1;
    }

    private static int toggleDevMode(CommandSourceStack source, ServerPlayer player) {
        PlayerAbilityData data = player.getData(AcademyAttachments.PLAYER_ABILITY);
        boolean next = !data.isDevMode();
        data.setDevMode(next);
        data.syncTo(player);
        source.sendSuccess(() -> Component.translatable(
                next ? "chat.academy.cmd.devmode_on" : "chat.academy.cmd.devmode_off"), false);
        return 1;
    }

    /** 1.12.2 CommandAIMBase.matchCommands 的逐项等价实现。 */
    private static void matchCommands(CommandSourceStack ics, ServerPlayer player, String[] pars, String localName) {
        PlayerAbilityData data = player.getData(AcademyAttachments.PLAYER_ABILITY);
        if (pars.length == 0) {
            sendChat(ics, loc(localName, "help"));
            return;
        }
        switch (pars[0]) {
            case "cat" -> {
                if (pars.length == 1) {
                    sendChat(ics, loc(localName, "curcat"), data.hasAbility()
                            ? categoryName(data.getCurrentAbility())
                            : Component.translatable(loc(localName, "nonecat")));
                } else if (pars.length == 2) {
                    AbilityCategory category = AbilityCategory.fromId(pars[1]);
                    if (category != null) {
                        data.setCurrentAbility(category);
                        data.syncTo(player);
                        sendChat(ics, LOC_SUCCESSFUL);
                    } else {
                        sendChat(ics, loc(localName, "nocat"));
                    }
                } else {
                    sendChat(ics, LOC_INVALID);
                }
            }
            case "catlist" -> printCategories(ics, localName);
            case "learn", "unlearn" -> {
                if (pars.length < 2) {
                    sendChat(ics, LOC_INVALID);
                    return;
                }
                if (!data.hasAbility()) {
                    sendChat(ics, loc(localName, "nonecathint"));
                    return;
                }
                Skill skill = tryParseSkill(data.getCurrentAbility(), pars[1]);
                if (skill == null) {
                    sendChat(ics, loc(localName, "noskill"));
                } else if (pars[0].equals("learn")) {
                    data.learnSkill(skill.getId());
                    data.syncTo(player);
                } else {
                    data.getLearnedSkills().remove(skill.getId());
                    data.syncTo(player);
                }
            }
            case "learn_all" -> {
                if (data.hasAbility()) {
                    for (Skill skill : SkillRegistry.getSkillsByCategory(data.getCurrentAbility())) {
                        data.learnSkill(skill.getId());
                    }
                    data.syncTo(player);
                    sendChat(ics, LOC_SUCCESSFUL);
                } else {
                    sendChat(ics, loc(localName, "nonecathint"));
                }
            }
            case "reset" -> ServerListener.resetAbility(ics, player);
            case "learned" -> {
                StringBuilder sb = new StringBuilder();
                boolean first = true;
                for (Skill skill : SkillRegistry.getAllSkills()) {
                    if (!data.getLearnedSkills().contains(skill.getId())) continue;
                    if (!first) sb.append(", ");
                    sb.append(skillName(skill).getString());
                    first = false;
                }
                sendChat(ics, loc(localName, "learned.format"), sb.toString());
            }
            case "skills" -> {
                if (data.hasAbility()) {
                    for (Skill skill : SkillRegistry.getSkillsByCategory(data.getCurrentAbility())) {
                        sendChat(ics, "#" + skill.getId() + " " + skill.getId()
                                + ": " + skillName(skill).getString());
                    }
                } else {
                    sendChat(ics, loc(localName, "nonecathint"));
                }
            }
            case "level" -> {
                if (pars.length == 1) {
                    sendChat(ics, "" + data.getPlayerLevel());
                } else {
                    try {
                        int lv = Integer.parseInt(pars[1]);
                        if (lv > 0 && lv <= 5) {
                            data.setPlayerLevel(lv);
                            data.syncTo(player);
                            sendChat(ics, LOC_SUCCESSFUL);
                        } else {
                            sendChat(ics, loc(localName, "outofrange"), 1, 5);
                        }
                    } catch (NumberFormatException e) {
                        sendChat(ics, loc(localName, "invalidnum"), pars[1]);
                    }
                }
            }
            case "fullcp" -> {
                if (data.hasAbility()) {
                    data.setCurrentCp(data.getMaxCp());
                    data.setCurrentOverload(0f);
                    data.syncTo(player);
                    sendChat(ics, LOC_SUCCESSFUL);
                } else {
                    sendChat(ics, loc(localName, "nonecathint"));
                }
            }
            case "exp" -> {
                if (!data.hasAbility()) {
                    sendChat(ics, loc(localName, "nonecathint"));
                    return;
                }
                if (pars.length == 1) {
                    sendChat(ics, LOC_INVALID);
                    return;
                }
                Skill skill = tryParseSkill(data.getCurrentAbility(), pars[1]);
                if (skill == null) {
                    sendChat(ics, loc(localName, "noskill"));
                    return;
                }
                if (pars.length == 2) {
                    sendChat(ics, loc(localName, "curexp"), skillName(skill),
                            String.format(Locale.ROOT, "%.0f", data.getProficiency(skill.getId()) * 100f));
                } else if (pars.length == 3) {
                    Float exp = tryParseFloat(pars[2]);
                    if (exp == null || exp < 0f || exp > 1f) {
                        sendChat(ics, loc(localName, "outofrange"), 0.0f, 1.0f);
                    } else {
                        data.setProficiency(skill.getId(), exp);
                        data.syncTo(player);
                        sendChat(ics, LOC_SUCCESSFUL);
                    }
                } else {
                    sendChat(ics, LOC_INVALID);
                }
            }
            case "cd_clear" -> {
                if (data.hasAbility()) {
                    data.clearCooldowns();
                    data.syncTo(player);
                    sendChat(ics, LOC_SUCCESSFUL);
                } else {
                    sendChat(ics, loc(localName, "nonecathint"));
                }
            }
            case "maxout" -> {
                if (data.hasAbility()) {
                    DevelopProgress progress = data.getDevelopProgress();
                    if (progress != null && progress.state == DevelopProgress.DevState.DEVELOPING) {
                        progress.stim = progress.maxStim;
                        data.syncTo(player);
                    }
                    sendChat(ics, LOC_SUCCESSFUL);
                } else {
                    sendChat(ics, loc(localName, "nonecathint"));
                }
            }
            default -> sendChat(ics, loc(localName, "nocomm"));
        }
    }

    private static Float tryParseFloat(String str) {
        try {
            return Float.parseFloat(str);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** 1.12.2 tryParseSkill：数字按职业技能表索引，否则按 id 或本地化名匹配。 */
    private static Skill tryParseSkill(AbilityCategory category, String str) {
        if (category == null) return null;
        List<Skill> skills = SkillRegistry.getSkillsByCategory(category);
        try {
            int index = Integer.parseInt(str);
            return index >= 0 && index < skills.size() ? skills.get(index) : null;
        } catch (NumberFormatException e) {
            for (Skill skill : skills) {
                if (skill.getId().equals(str) || skillName(skill).getString().equals(str)) {
                    return skill;
                }
            }
            return null;
        }
    }
}
