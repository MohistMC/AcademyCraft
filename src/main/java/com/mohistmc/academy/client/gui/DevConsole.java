package com.mohistmc.academy.client.gui;

import com.mohistmc.academy.network.DevelopCommandPacket;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.develop.DevelopProgress;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 1.12.2 DeveloperUI Console component: character-by-character boot sequence,
 * command prompt (learn / reset), live development percentage and cursor blink.
 */
public class DevConsole {

    private static final int MAX_LINES = 10;
    private static final double CHAR_TIME = 0.01;
    private static final String HEAD = "OS >";

    private final Deque<String> outputs = new ArrayDeque<>();
    private final Deque<Task> taskQueue = new ArrayDeque<>();
    private final List<Command> commands = new ArrayList<>();
    private final Supplier<DevelopProgress> progressSupplier;
    private final Runnable onRebuild;
    private final int typeOrdinal;
    private final Optional<BlockPos> devPos;
    private Task currentTask;
    private String input = "";

    public DevConsole(boolean emergency, boolean hasDeveloper, String playerName,
                      int typeOrdinal, Optional<BlockPos> devPos,
                      Supplier<DevelopProgress> progressSupplier, Runnable onRebuild) {
        this.typeOrdinal = typeOrdinal;
        this.devPos = devPos;
        this.progressSupplier = progressSupplier;
        this.onRebuild = onRebuild;

        enqueue(slowPrint(localized("init", playerName)));
        pause(0.4);

        Random rng = new Random();
        List<String> seq = new ArrayList<>();
        for (int i = 1; i <= 6; i++) seq.add((i * 10 + rng.nextInt(6) - 3) + "%");
        seq.add((64 + rng.nextInt(4)) + "%");
        seq.add(localized("boot_failed"));
        animSequence(0.3, seq);

        String startup = emergency ? localized("override")
                : hasDeveloper ? localized("invalid_cat") + localized("learn_hint")
                : localized("invalid_cat");
        enqueue(slowPrint(startup));

        commands.add(new Command("learn", this::startLearn));
        commands.add(new Command("reset", this::startReset));
    }

    private static String localized(String key, Object... args) {
        return Component.translatable("gui.academy.skill_tree.console." + key, args)
                .getString().replace("\\n", "\n");
    }

    private static String fmt(int x) {
        return x < 10 ? "0" + x : Integer.toString(x);
    }

    /** Advances the task queue; call once per rendered frame with elapsed time in seconds. */
    public void tick(double now) {
        if (currentTask != null && currentTask.isFinished(now)) {
            currentTask.finish();
            currentTask = null;
        }
        if (currentTask != null) {
            currentTask.update(now);
        }
        if (currentTask == null) {
            currentTask = taskQueue.isEmpty() ? new InputTask(now) : taskQueue.remove();
            currentTask.begin(now);
        }
    }

    public void draw(GuiGraphics graphics, Font font, int x, int y, double now) {
        int lineY = y;
        for (String line : outputs) {
            String shown = line;
            if (line == outputs.getLast() && currentTask instanceof InputTask) {
                shown = line + input + (((int) (now * 1000) % 1000) < 500 ? "_" : "");
            }
            graphics.drawString(font, shown, x, lineY, 0xFFFFFFFF, false);
            lineY += 10;
        }
    }

    public boolean keyPressed(int keyCode) {
        if (keyCode == 259) { // GLFW BACKSPACE
            if (!input.isEmpty()) input = input.substring(0, input.length() - 1);
            return true;
        }
        if (keyCode == 257 || keyCode == 335) { // GLFW ENTER / KP_ENTER
            parseCommand(input);
            input = "";
            return true;
        }
        return false;
    }

    public boolean charTyped(char chr) {
        if (chr < 32) return false;
        if (input.length() < 40) input += chr;
        return true;
    }

    private void parseCommand(String cmd) {
        for (Command c : commands) {
            if (c.name().equals(cmd)) {
                c.callback().run();
                return;
            }
        }
        enqueue(print(localized("invalid_command")));
    }

    private void startLearn() {
        PacketDistributor.sendToServer(new DevelopCommandPacket("learn", typeOrdinal, devPos));
        enqueue(print(localized("dev_begin")));
        enqueue(print(localized("progress", "00")));
        enqueue(watchDevelopment(this::onLearnDone));
    }

    private void onLearnDone(boolean success) {
        enqueue(new Task() {
            @Override
            public void begin(double now) {
                output(success ? localized("dev_succ") : localized("dev_fail"));
            }
            @Override
            public boolean isFinished(double now) { return true; }
        });
        pause(0.5);
        enqueue(new Task() {
            @Override
            public void begin(double now) { onRebuild.run(); }
            @Override
            public boolean isFinished(double now) { return true; }
        });
    }

    private void startReset() {
        PacketDistributor.sendToServer(new DevelopCommandPacket("reset", typeOrdinal, devPos));
        enqueue(print(localized("reset_begin")));
        enqueue(print(localized("progress", "00")));
        enqueue(watchDevelopment(this::onResetDone));
    }

    private void onResetDone(boolean success) {
        enqueue(new Task() {
            @Override
            public void begin(double now) {
                output(success ? localized("reset_succ") : localized("reset_fail"));
            }
            @Override
            public boolean isFinished(double now) { return true; }
        });
        pause(0.5);
        enqueue(new Task() {
            @Override
            public void begin(double now) { onRebuild.run(); }
            @Override
            public boolean isFinished(double now) { return true; }
        });
    }

    private Task watchDevelopment(Consumer<Boolean> done) {
        return new Task() {
            @Override
            public void begin(double now) {}
            @Override
            public void update(double now) {
                DevelopProgress p = progressSupplier.get();
                if (p == null || p.state == DevelopProgress.DevState.IDLE) return;
                if (p.state == DevelopProgress.DevState.DEVELOPING) {
                    output("\b\b\b" + fmt((int) (p.getProgress() * 100)) + "%");
                }
            }
            @Override
            public boolean isFinished(double now) {
                DevelopProgress p = progressSupplier.get();
                return p == null || p.state == DevelopProgress.DevState.FAILED
                        || p.state == DevelopProgress.DevState.DONE
                        || p.state == DevelopProgress.DevState.IDLE;
            }
            @Override
            public void finish() {
                DevelopProgress p = progressSupplier.get();
                done.accept(p != null && p.state == DevelopProgress.DevState.DONE);
            }
        };
    }

    private void enqueue(Task task) {
        taskQueue.offer(task);
        if (currentTask instanceof InputTask) {
            outputln(input);
            currentTask = null;
        }
    }

    private void output(String content) {
        StringBuilder current = new StringBuilder(outputs.isEmpty() ? "" : outputs.removeLast());
        for (int i = 0; i < content.length(); i++) {
            char ch = content.charAt(i);
            if (ch == '\b') {
                if (current.length() > 0) current.setLength(current.length() - 1);
            } else if (ch == '\n') {
                outputs.addLast(current.toString());
                current.setLength(0);
            } else {
                current.append(ch);
            }
        }
        outputs.addLast(current.toString());
        while (outputs.size() > MAX_LINES) outputs.removeFirst();
    }

    private void outputln(String content) {
        output(content + "\n");
    }

    private void pause(double life) {
        enqueue(new TimedTask(life));
    }

    private void animSequence(double life, List<String> strs) {
        for (int i = 0; i < strs.size(); i++) {
            String s = strs.get(i);
            final int idx = i;
            enqueue(new TimedTask(life) {
                @Override
                public void begin(double now) {
                    super.begin(now);
                    output(s);
                }
                @Override
                public void finish() {
                    if (idx != strs.size() - 1) output("\b".repeat(s.length()));
                }
            });
        }
    }

    private Task print(String str) {
        return new Task() {
            @Override
            public void begin(double now) { output(str); }
            @Override
            public boolean isFinished(double now) { return true; }
        };
    }

    private Task slowPrint(String str) {
        return new Task() {
            int index = 0;
            double last = -1;
            @Override
            public void begin(double now) { last = now; }
            @Override
            public void update(double now) {
                int n = (int) ((now - last) / CHAR_TIME);
                if (n > 0) {
                    int end = Math.min(str.length(), index + n);
                    output(str.substring(index, end));
                    last += n * CHAR_TIME;
                    index = end;
                }
            }
            @Override
            public boolean isFinished(double now) { return index >= str.length(); }
        };
    }

    private record Command(String name, Runnable callback) {}

    private interface Task {
        default void begin(double now) {}
        default void update(double now) {}
        default void finish() {}
        boolean isFinished(double now);
    }

    private class TimedTask implements Task {
        private final double life;
        private double created;
        TimedTask(double life) { this.life = life; }
        @Override
        public void begin(double now) { created = now; }
        @Override
        public boolean isFinished(double now) { return now - created >= life; }
    }

    private class InputTask implements Task {
        InputTask(double now) { output(HEAD); }
        @Override
        public boolean isFinished(double now) { return false; }
    }

    /** Helper used by SkillTreeGui to read the local player's development state. */
    public static DevelopProgress currentProgress(Player player) {
        PlayerAbilityData data = player.getData(AcademyAttachments.PLAYER_ABILITY);
        return data.getDevelopProgress();
    }
}
