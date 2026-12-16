package com.example.coconut;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class WorldExtras {
    private WorldExtras() {
    }

    private static void say(Minecraft c, String s) {
        if (c.player != null) c.player.displayClientMessage(Component.literal("[Coconut] " + s), false);
    }

    public static class BlockOverlay extends Feature {
        private final Setting fill = num("Fill", 0.15, 0.0, 0.6, 0.05);
        private final Setting outline = bool("Outline", true);
        private final Setting colour = mode("Colour", 0, "Cyan", "Pink", "Gold", "White");

        public BlockOverlay() {
            super("BlockOverlay", Category.RENDER, "Highlights the block you are looking at.");
        }

        @Override
        public void onTick(Minecraft c) {
        }

        @Override
        public void onRender(Minecraft c) {
            if (!(c.hitResult instanceof BlockHitResult bh) || bh.getType() != HitResult.Type.BLOCK) return;
            BlockPos pos = bh.getBlockPos();
            BlockState st = c.level.getBlockState(pos);
            if (st.isAir()) return;
            AABB bb = st.getShape(c.level, pos).isEmpty() ? new AABB(pos) : st.getShape(c.level, pos).bounds().move(pos);
            bb = bb.inflate(0.002);
            float[] col = switch (colour.asInt()) {
                case 1 -> new float[]{1f, 0.45f, 0.7f};
                case 2 -> new float[]{1f, 0.82f, 0.4f};
                case 3 -> new float[]{1f, 1f, 1f};
                default -> new float[]{0.36f, 0.88f, 0.9f};
            };
            if (fill.value > 0) Draw.box(bb, col, (float) fill.value);
            if (outline.on()) Draw.outline(bb, col, 0.95f);
        }
    }

    public static class Scaffold extends Feature {
        private final Setting expand = num("Expand", 0, 0, 3, 1);
        private final Setting switchBack = bool("Switch Back", true);
        private int prev = -1;

        public Scaffold() {
            super("Scaffold", Category.WORLD, "Places blocks under your feet as you walk.");
        }

        private static int findBlock(Inventory inv) {
            for (int i = 0; i < 9; i++) {
                ItemStack st = inv.getItem(i);
                if (st.getItem() instanceof BlockItem bi && !st.isEmpty()) {
                    Block b = bi.getBlock();
                    if (b == Blocks.TNT || b == Blocks.SAND || b == Blocks.GRAVEL || b == Blocks.CHEST
                            || b == Blocks.TRAPPED_CHEST || b == Blocks.ENDER_CHEST || b == Blocks.CRAFTING_TABLE
                            || b == Blocks.FURNACE) continue;
                    return i;
                }
            }
            return -1;
        }

        private boolean place(Minecraft c, BlockPos target) {
            if (!c.level.getBlockState(target).canBeReplaced()) return false;
            for (Direction d : Direction.values()) {
                BlockPos n = target.relative(d);
                if (c.level.getBlockState(n).isAir() || c.level.getBlockState(n).canBeReplaced()) continue;
                Direction face = d.getOpposite();
                Vec3 hitPos = Vec3.atCenterOf(n).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
                BlockHitResult hit = new BlockHitResult(hitPos, face, n, false);
                if (c.gameMode.useItemOn(c.player, InteractionHand.MAIN_HAND, hit).consumesAction()) {
                    c.player.swing(InteractionHand.MAIN_HAND);
                    return true;
                }
            }
            return false;
        }

        @Override
        public void onTick(Minecraft c) {
            LocalPlayer p = c.player;
            if (c.screen != null || c.gameMode == null) return;
            Inventory inv = p.getInventory();
            int slot = findBlock(inv);
            if (slot < 0) return;
            if (inv.getSelectedSlot() != slot) {
                if (prev < 0) prev = inv.getSelectedSlot();
                inv.setSelectedSlot(slot);
            }
            BlockPos below = BlockPos.containing(p.getX(), p.getY() - 1.0, p.getZ());
            if (place(c, below)) return;
            int e = expand.asInt();
            if (e > 0) {
                Vec3 look = p.getLookAngle();
                for (int i = 1; i <= e; i++) {
                    BlockPos ahead = below.offset((int) Math.round(look.x * i), 0, (int) Math.round(look.z * i));
                    if (place(c, ahead)) return;
                }
            }
        }

        @Override
        public void onDisable() {
            Minecraft c = Minecraft.getInstance();
            if (prev >= 0 && switchBack.on() && c.player != null) c.player.getInventory().setSelectedSlot(prev);
            prev = -1;
        }
    }

    public static class FastBreak extends Feature {
        private final Setting mult = num("Speed", 1.6, 1.0, 5.0, 0.1);

        public FastBreak() {
            super("FastBreak", Category.WORLD, "Mine blocks faster.");
        }

        @Override
        public void onTick(Minecraft c) {
            AttributeInstance a = c.player.getAttribute(Attributes.BLOCK_BREAK_SPEED);
            if (a != null && Math.abs(a.getBaseValue() - mult.value) > 0.0005) a.setBaseValue(mult.value);
        }

        @Override
        public void onDisable() {
            LocalPlayer p = Minecraft.getInstance().player;
            if (p == null) return;
            AttributeInstance a = p.getAttribute(Attributes.BLOCK_BREAK_SPEED);
            if (a != null) a.setBaseValue(1.0);
        }
    }

    public static class AutoMine extends Feature {
        private final Setting forward = bool("Walk Forward", false);

        public AutoMine() {
            super("AutoMine", Category.WORLD, "Holds the attack button down for you (and optionally walks forward).");
        }

        @Override
        public void onTick(Minecraft c) {
            if (c.screen != null) return;
            c.options.keyAttack.setDown(true);
            if (forward.on()) c.options.keyUp.setDown(true);
        }

        @Override
        public void onDisable() {
            Minecraft c = Minecraft.getInstance();
            c.options.keyAttack.setDown(false);
            c.options.keyUp.setDown(false);
        }
    }

    public static class AutoFarm extends Feature {
        private final Setting range = num("Range", 4, 1, 5, 1);
        private final Setting replant = bool("Replant", true);
        private final Setting delay = num("Delay (ticks)", 2, 1, 10, 1);

        public AutoFarm() {
            super("AutoFarm", Category.WORLD, "Harvests fully grown crops nearby and replants them.");
        }

        private static boolean isSeed(ItemStack st) {
            Item i = st.getItem();
            return i == Items.WHEAT_SEEDS || i == Items.CARROT || i == Items.POTATO || i == Items.BEETROOT_SEEDS;
        }

        @Override
        public void onTick(Minecraft c) {
            LocalPlayer p = c.player;
            if (c.screen != null || c.gameMode == null || p.tickCount % delay.asInt() != 0) return;
            int r = range.asInt();
            BlockPos base = p.blockPosition();
            for (BlockPos pos : BlockPos.betweenClosed(base.offset(-r, -1, -r), base.offset(r, 1, r))) {
                BlockState st = c.level.getBlockState(pos);
                if (st.getBlock() instanceof CropBlock crop && crop.isMaxAge(st)) {
                    c.gameMode.startDestroyBlock(pos.immutable(), Direction.UP);
                    p.swing(InteractionHand.MAIN_HAND);
                    return;
                }
            }
            if (!replant.on()) return;
            Inventory inv = p.getInventory();
            int seedSlot = -1;
            for (int i = 0; i < 9; i++) {
                if (isSeed(inv.getItem(i))) {
                    seedSlot = i;
                    break;
                }
            }
            if (seedSlot < 0) return;
            for (BlockPos pos : BlockPos.betweenClosed(base.offset(-r, -2, -r), base.offset(r, 0, r))) {
                if (c.level.getBlockState(pos).is(Blocks.FARMLAND) && c.level.getBlockState(pos.above()).isAir()) {
                    if (inv.getSelectedSlot() != seedSlot) {
                        inv.setSelectedSlot(seedSlot);
                        return;
                    }
                    BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos.immutable(), false);
                    c.gameMode.useItemOn(p, InteractionHand.MAIN_HAND, hit);
                    p.swing(InteractionHand.MAIN_HAND);
                    return;
                }
            }
        }
    }

    /** Looks for chunks holding lots of storage blocks - a good sign of a base or stash. */
    public static class StashFinder extends Feature {
        private final Setting chunks = num("Chunks", 8, 2, 16, 1);
        private final Setting threshold = num("Min Containers", 8, 2, 60, 1);
        private final Setting notify = bool("Chat Alert", true);
        private final Map<Long, Integer> found = new HashMap<>();
        private final Set<Long> alerted = new HashSet<>();

        public StashFinder() {
            super("StashFinder", Category.WORLD, "Highlights chunks with many chests/barrels/shulkers.");
        }

        @Override
        public void onDisable() {
            found.clear();
            alerted.clear();
        }

        @Override
        public void onTick(Minecraft c) {
            LocalPlayer p = c.player;
            if (p.tickCount % 40 != 0) return;
            int pcx = p.blockPosition().getX() >> 4;
            int pcz = p.blockPosition().getZ() >> 4;
            int r = chunks.asInt();
            found.clear();
            for (int cx = pcx - r; cx <= pcx + r; cx++) {
                for (int cz = pcz - r; cz <= pcz + r; cz++) {
                    LevelChunk chunk = c.level.getChunkSource().getChunkNow(cx, cz);
                    if (chunk == null) continue;
                    int n = 0;
                    for (BlockEntity be : chunk.getBlockEntities().values()) {
                        if (be instanceof ChestBlockEntity || be instanceof BarrelBlockEntity || be instanceof ShulkerBoxBlockEntity) n++;
                    }
                    if (n >= threshold.asInt()) {
                        long key = ((long) cx << 32) | (cz & 0xFFFFFFFFL);
                        found.put(key, n);
                        if (notify.on() && alerted.add(key)) {
                            say(c, "Stash: " + n + " containers in chunk around " + (cx * 16 + 8) + ", " + (cz * 16 + 8));
                        }
                    }
                }
            }
        }

        @Override
        public void onRender(Minecraft c) {
            float[] col = {1.0f, 0.5f, 0.15f};
            double y1 = c.player.getY() - 6;
            double y2 = c.player.getY() + 10;
            for (long key : found.keySet()) {
                int cx = (int) (key >> 32);
                int cz = (int) key;
                Draw.outline(cx * 16.0, y1, cz * 16.0, cx * 16.0 + 16, y2, cz * 16.0 + 16, col[0], col[1], col[2], 0.9f);
            }
        }
    }

    /** Scans loaded chunks for a chosen kind of block and alerts you (block notifications). */
    public static class ChunkScanner extends Feature {
        private final Setting target = mode("Target", 0, "Spawners", "Diamond Ore", "Ancient Debris", "Emerald Ore", "Beacons", "Obsidian", "Gold Ore");
        private final Setting chunks = num("Chunks", 4, 1, 10, 1);
        private final Setting notify = bool("Chat Alert", true);
        private final Setting maxHits = num("Max Boxes", 100, 10, 400, 10);
        private final List<BlockPos> hits = new ArrayList<>();
        private final Set<BlockPos> alerted = new HashSet<>();
        private int lastTarget = -1;

        public ChunkScanner() {
            super("ChunkScanner", Category.WORLD, "Finds a chosen block type in loaded chunks and tells you when new ones show up.");
        }

        private boolean match(BlockState st) {
            Block b = st.getBlock();
            return switch (target.asInt()) {
                case 0 -> b == Blocks.SPAWNER;
                case 1 -> b == Blocks.DIAMOND_ORE || b == Blocks.DEEPSLATE_DIAMOND_ORE;
                case 2 -> b == Blocks.ANCIENT_DEBRIS;
                case 3 -> b == Blocks.EMERALD_ORE || b == Blocks.DEEPSLATE_EMERALD_ORE;
                case 4 -> b == Blocks.BEACON;
                case 5 -> b == Blocks.OBSIDIAN;
                default -> b == Blocks.GOLD_ORE || b == Blocks.DEEPSLATE_GOLD_ORE || b == Blocks.NETHER_GOLD_ORE;
            };
        }

        @Override
        public void onDisable() {
            hits.clear();
            alerted.clear();
            lastTarget = -1;
        }

        @Override
        public void onTick(Minecraft c) {
            LocalPlayer p = c.player;
            if (p.tickCount % 30 != 0) return;
            if (lastTarget != target.asInt()) {
                lastTarget = target.asInt();
                hits.clear();
                alerted.clear();
            }
            List<BlockPos> found = new ArrayList<>();
            int cap = maxHits.asInt();
            Scan.blocks(c, chunks.asInt(), this::match, (pos, st) -> {
                if (found.size() < cap) found.add(pos);
            });
            for (BlockPos pos : found) {
                if (alerted.add(pos) && notify.on() && alerted.size() < 40) {
                    say(c, target.display() + " at " + pos.getX() + " " + pos.getY() + " " + pos.getZ());
                }
            }
            hits.clear();
            hits.addAll(found);
        }

        @Override
        public void onRender(Minecraft c) {
            float[] col = {0.3f, 1.0f, 0.8f};
            for (BlockPos pos : hits) {
                AABB bb = new AABB(pos).inflate(0.002);
                Draw.box(bb, col, 0.25f);
                Draw.outline(bb, col, 0.95f);
            }
        }
    }
}
