package dev.farmhand;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;

import java.util.function.Supplier;

/** Two tabs: Bot (do a job) and Settings. */
public class MenuScreen extends Screen {
    private static int tab;
    private final BlockPos looked;
    private String hint = "";

    public MenuScreen(BlockPos looked) {
        super(Component.literal("FarmHand"));
        this.looked = looked;
    }

    @Override
    protected void init() {
        String[] tabs = {"Bot", "Settings"};
        for (int i = 0; i < 2; i++) {
            int t = i;
            button(width / 2 - 104 + i * 106, 6, 102, () -> (tab == t ? "§e§n" : "") + tabs[t], () -> {
                tab = t;
            });
        }
        if (tab == 0) botTab();
        else settingsTab();
    }

    private void botTab() {
        Config.Data d = Config.data;
        Config.Mode[] modes = Config.Mode.values();
        String[] names = {"Mine area", "Farm", "Get blocks"};
        for (int i = 0; i < 3; i++) {
            Config.Mode m = modes[i];
            String name = names[i];
            button(width / 2 - 156 + i * 105, 34, 102, () -> (d.mode == m ? "§a✔ " : "") + name, () -> {
                FarmHand.BOT.stop("Job changed");
                d.mode = m;
            });
        }
        int x = width / 2 - 110, y = 62;
        if (d.mode == Config.Mode.GATHER) {
            button(x, y, 220, () -> "1. Block: " + (d.gather == null ? "look at it, click here" : d.gather.replace("minecraft:", "")), () -> {
                if (looked != null) d.gather = BuiltInRegistries.BLOCK.getKey(minecraft.level.getBlockState(looked).getBlock()).toString();
            });
            button(x, y += 24, 220, () -> "2. Amount: " + d.amount, () -> d.amount = d.amount >= 2048 ? 16 : d.amount * 2);
            button(x, y += 24, 220, () -> "3. Chests: " + d.chests.size() + " (add/remove)", () -> Config.toggleChest(looked));
        } else {
            button(x, y, 220, () -> "1. First corner: " + text(d.a), () -> Config.setCorner(1, looked));
            button(x, y += 24, 220, () -> "2. Second corner: " + text(d.b), () -> Config.setCorner(2, looked));
            button(x, y += 24, 220, () -> "3. Chests: " + d.chests.size() + " (add/remove)", () -> Config.toggleChest(looked));
        }
        if (d.mode == Config.Mode.FARM) {
            button(x, y += 24, 82, () -> "Learn crop", () -> Config.learnCrop(looked));
            button(x + 85, y, 82, () -> "Learn seed", Config::learnSeed);
            button(x + 170, y, 50, () -> "Forget", d.crops::clear);
        }
        button(x, 162, 220, () -> FarmHand.BOT.running() ? "§c§lSTOP" : "§a§lSTART", () -> {
            FarmHand.BOT.toggle();
            onClose();
        });
        button(x, 186, 220, () -> "Reset corners and chests", () -> {
            FarmHand.BOT.stop("Cleared");
            d.a = d.b = null;
            d.chests.clear();
        });
        hint = "Look at a block, press K, then click a step";
    }

    private void settingsTab() {
        Config.Data d = Config.data;
        int l = width / 2 - 153, r = width / 2 + 3;
        toggle(l, 34, "Run from mobs", () -> d.flee, () -> d.flee = !d.flee);
        toggle(l, 56, "Auto eat", () -> d.eat, () -> d.eat = !d.eat);
        toggle(l, 78, "Use ladders", () -> d.ladders, () -> d.ladders = !d.ladders);
        toggle(l, 100, "Tunnel to targets", () -> d.digThrough, () -> d.digThrough = !d.digThrough);
        toggle(l, 122, "Pillar up", () -> d.pillar, () -> d.pillar = !d.pillar);
        toggle(l, 144, "Avoid liquids", () -> d.avoidLiquids, () -> d.avoidLiquids = !d.avoidLiquids);
        toggle(r, 34, "Replant crops", () -> d.replant, () -> d.replant = !d.replant);
        toggle(r, 56, "Pick up drops", () -> d.collect, () -> d.collect = !d.collect);
        toggle(r, 78, "Save worn tools", () -> d.protectTools, () -> d.protectTools = !d.protectTools);
        toggle(r, 100, "Area outline", () -> d.outline, () -> d.outline = !d.outline);
        toggle(r, 122, "Status box", () -> d.hud, () -> d.hud = !d.hud);
        button(r, 144, 150, () -> "Store at free slots: " + d.freeSlots, () -> d.freeSlots = (d.freeSlots + 1) % 8);
        toggle(l, 166, "Fight mobs", () -> d.fight, () -> d.fight = !d.fight);
        button(r, 166, 150, () -> "Stop bot at " + d.stopHealth / 2 + " hearts",
                () -> d.stopHealth = d.stopHealth >= 16 ? 4 : d.stopHealth + 2);
        button(l, 188, 306, () -> "Defend while standing idle: " + (d.guard ? "§aON" : "§cOFF"), () -> d.guard = !d.guard);
        hint = "";
        var box = new EditBox(font, r, 210, 150, 18, Component.literal("Minimum ripe crops"));
        box.setMaxLength(5);
        box.setValue(String.valueOf(d.minRipe));
        box.setResponder(text -> {
            if (text.matches("\\d{1,5}")) {
                d.minRipe = Integer.parseInt(text);
                Config.save();
            }
        });
        addRenderableWidget(box);
    }

    private static String text(int[] p) {
        return p == null ? "not set" : p[0] + " " + p[1] + " " + p[2];
    }

    private void toggle(int x, int y, String name, Supplier<Boolean> value, Runnable flip) {
        button(x, y, 150, () -> name + (value.get() ? ": §aON" : ": §cOFF"), flip);
    }

    private void button(int x, int y, int w, Supplier<String> label, Runnable action) {
        button(x, y, w, 20, label, action);
    }

    private void button(int x, int y, int w, int h, Supplier<String> label, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label.get()), b -> {
            int before = tab;
            Config.Mode mode = Config.data.mode;
            action.run();
            Config.save();
            if (tab != before || mode != Config.data.mode || (h == 20 && tab == 0)) rebuildWidgets();
            else b.setMessage(Component.literal(label.get()));
        }).bounds(x, y, w, h).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.centeredText(font, hint, width / 2, 216, 0xFFFFFFFF);
        if (tab == 1) g.text(font, "Harvest when ripe (min):", width / 2 - 153, 215, 0xFFFFFFFF, true);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
