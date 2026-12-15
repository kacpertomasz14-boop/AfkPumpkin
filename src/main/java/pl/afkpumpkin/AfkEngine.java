
package pl.afkpumpkin;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class AfkEngine {

    public static final AfkEngine INSTANCE = new AfkEngine();

    private enum Kind { SHEAR, MINE, PLACE }
    private enum Tool { AXE, SHEARS, PUMPKIN }
    private enum Stat { MINED, CARVED, PLACED, COLLECTED }

    private record Target(Kind kind, BlockPos pos, double score) {}

    private int tickCounter;
    private int actionCooldown;
    private String currentKey = "";

    private BlockPos miningPos;
    private Block miningBlock;
    private int miningTicks;

    private BlockPos lastActPos;
    private int actRepeat;

    private final Map<Long, Integer> blacklist = new HashMap<>();
    private final Map<Integer, Integer> badItems = new HashMap<>();
    private final Set<String> announced = new HashSet<>();

    private boolean walking;
    private int walkTicks;
    private int walkItemId = -1;
    private int standTicks;

    private boolean invInit;
    private int lastPumpkins;
    private int lastCarved;

    private boolean pendingOpenGui;
    private boolean wasEnabled;

    // Kamera
    private boolean cameraOwned;
    private boolean cameraReturning;
    private float savedYaw;
    private float savedPitch;

    private AfkEngine() {}

    public void requestOpenGui() {
        pendingOpenGui = true;
    }

    // ------------------------------------------------------------
    // TICK
    // ------------------------------------------------------------

    public void tick(Minecraft mc) {

        LocalPlayer player = mc.player;
        ClientLevel level = mc.level;
        AfkConfig cfg = AfkConfig.get();

        if (pendingOpenGui && mc.screen == null && player != null) {
            pendingOpenGui = false;
            mc.setScreen(new AfkPumpkinScreen());
        }

        if (player == null || level == null || mc.gameMode == null) {
            resetState(mc);
            return;
        }

        tickCounter++;

        if (cfg.dirty && tickCounter % 600 == 0) {
            cfg.save();
        }

        if (!cfg.isEnabled(Feature.ENABLED)) {
            if (wasEnabled) {
                resetState(mc);
                wasEnabled = false;
            }
            return;
        }

        wasEnabled = true;

        if (mc.screen != null) {
            releaseKeys(mc);
            return;
        }

        if (player.isDeadOrDying()) {
            resetState(mc);
            return;
        }

        if (player.getHealth() < 6.0f) {
            cfg.set(Feature.ENABLED, false);
            resetState(mc);
            msg(player, "Wyłączono: niskie zdrowie!", false);
            return;
        }

        currentKey = worldKey(mc, level);
        cfg.activeTicks++;

        if (actionCooldown > 0) {
            actionCooldown--;
        }

        cleanupMaps();

        if (cfg.isEnabled(Feature.STATS)) {
            trackInventory(player, cfg);
        } else {
            invInit = false;
        }

        checkMiningDone(level, cfg);

        int scanInterval = Math.max(1, cfg.scanFrequency);

        if (cfg.isEnabled(Feature.AUTO_DETECT)
                && cfg.detectNewPumpkins
                && tickCounter % scanInterval == 0) {
            detect(player, level, cfg);
        }

        AreaData area = cfg.getArea(currentKey);
        Target target = findTarget(player, level, cfg, area);

        if (target != null) {
            stopWalking(mc);
            cameraReturning = false;
            execute(mc, player, level, cfg, target);
        } else {
            stopMining(mc);
            lastActPos = null;
            actRepeat = 0;

            if (cfg.isEnabled(Feature.AUTO_COLLECT)) {
                walkToItems(mc, player, level, area, cfg);
            } else {
                stopWalking(mc);
                returnCamera(player, cfg);
            }
        }
    }

    // ------------------------------------------------------------
    // WYKRYWANIE FARMY
    // ------------------------------------------------------------

    private void detect(
            LocalPlayer player,
            ClientLevel level,
            AfkConfig cfg) {

        AreaData found = FarmDetector.scan(
                level,
                player.blockPosition(),
                cfg.detectionRadius
        );

        if (found == null) return;

        AreaData current = cfg.getArea(currentKey);

        if (current == null) {
            cfg.setArea(currentKey, found);

            if (announced.add(currentKey)) {
                msg(player,
                        "Wykryto farmę dyń: "
                                + found.sizeX() + "x"
                                + found.sizeY() + "x"
                                + found.sizeZ(),
                        true);
            }

        } else if (current.isNear(found, 8)
                || current.contains(player.blockPosition())) {

            if (current.include(found)) {
                cfg.dirty = true;
            }

        } else {
            cfg.setArea(currentKey, found);
            msg(player, "Wykryto nową farmę dyń.", true);
        }
    }

    public void setAreaAroundPlayer(Minecraft mc, int radius) {

        LocalPlayer p = mc.player;
        ClientLevel level = mc.level;

        if (p == null || level == null) return;

        AfkConfig cfg = AfkConfig.get();

        String key = worldKey(mc, level);
        BlockPos b = p.blockPosition();

        AreaData area = new AreaData(
                b.getX() - radius,
                b.getY() - 3,
                b.getZ() - radius,
                b.getX() + radius,
                b.getY() + 3,
                b.getZ() + radius
        );

        FarmDetector.collectSlots(level, area);
        cfg.setArea(key, area);
        cfg.save();

        msg(p, "Zapamiętano obszar farmy.", true);
    }

    public void clearArea(Minecraft mc) {

        if (mc.level == null) return;

        AfkConfig cfg = AfkConfig.get();
        cfg.clearArea(worldKey(mc, mc.level));
        cfg.save();

        if (mc.player != null) {
            msg(mc.player, "Obszar farmy wyczyszczony.", true);
        }
    }

    public AreaData currentArea(Minecraft mc) {

        if (mc.level == null) return null;

        return AfkConfig.get().getArea(
                worldKey(mc, mc.level)
        );
    }

    // ------------------------------------------------------------
    // SZUKANIE CELÓW
    // ------------------------------------------------------------

    private Target findTarget(
            LocalPlayer p,
            ClientLevel level,
            AfkConfig cfg,
            AreaData area) {

        boolean mineOn = cfg.isEnabled(Feature.AUTO_MINE);

        boolean shearOn = cfg.isEnabled(Feature.AUTO_SHEAR)
                && toolAvailable(p, cfg, Tool.SHEARS);

        boolean placeOn = cfg.isEnabled(Feature.AUTO_PLACE)
                && area != null
                && toolAvailable(p, cfg, Tool.PUMPKIN);

        if (!mineOn && !shearOn && !placeOn) return null;

        double reach = Math.min(4.5, p.blockInteractionRange()) - 0.4;
        double reachSq = reach * reach;

        Vec3 eye = p.getEyePosition();
        BlockPos base = BlockPos.containing(eye);
        int r = (int) Math.ceil(reach);

        List<Target> list = new ArrayList<>();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();

        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {

                    m.set(
                            base.getX() + dx,
                            base.getY() + dy,
                            base.getZ() + dz
                    );

                    double d = eye.distanceToSqr(Vec3.atCenterOf(m));

                    if (d > reachSq) continue;
                    if (blacklist.containsKey(m.asLong())) continue;
                    if (area != null && !area.contains(m)) continue;

                    BlockState st = level.getBlockState(m);

                    if (st.is(Blocks.PUMPKIN)) {

                        if (shearOn) {
                            list.add(new Target(
                                    Kind.SHEAR, m.immutable(), d));
                        } else if (mineOn) {
                            list.add(new Target(
                                    Kind.MINE, m.immutable(), d));
                        }

                    } else if (st.is(Blocks.CARVED_PUMPKIN)) {

                        if (mineOn) {
                            list.add(new Target(
                                    Kind.MINE, m.immutable(), d));
                        }

                    } else if (placeOn && st.isAir() && area.hasSlot(m)) {

                        BlockPos below = m.below();
                        BlockState bs = level.getBlockState(below);

                        if (bs.isFaceSturdy(level, below, Direction.UP)
                                && !p.getBoundingBox().intersects(
                                        m.getX(), m.getY(), m.getZ(),
                                        m.getX() + 1,
                                        m.getY() + 1,
                                        m.getZ() + 1)) {

                            list.add(new Target(
                                    Kind.PLACE,
                                    m.immutable(),
                                    1000.0 + d
                            ));
                        }
                    }
                }
            }
        }

        list.sort(Comparator.comparingDouble(Target::score));

        int checked = 0;

        for (Target t : list) {
            if (checked++ >= 10) break;

            if (canSee(p, level, t)) return t;
        }

        return null;
    }

    private boolean canSee(
            LocalPlayer p,
            ClientLevel level,
            Target t) {

        Vec3 eye = p.getEyePosition();

        BlockPos check = t.kind() == Kind.PLACE
                ? t.pos().below()
                : t.pos();

        Vec3 end = Vec3.atCenterOf(check);

        if (t.kind() == Kind.PLACE) {
            end = end.add(0.0, 0.45, 0.0);
        }

        BlockHitResult hit = level.clip(
                new ClipContext(
                        eye,
                        end,
                        ClipContext.Block.OUTLINE,
                        ClipContext.Fluid.NONE,
                        p
                )
        );

        return hit.getType() == HitResult.Type.BLOCK
                && hit.getBlockPos().equals(check);
    }

    // ------------------------------------------------------------
    // WYKONYWANIE AKCJI
    // ------------------------------------------------------------

    private void execute(
            Minecraft mc,
            LocalPlayer p,
            ClientLevel level,
            AfkConfig cfg,
            Target t) {

        if (t.kind() != Kind.MINE) {
            stopMining(mc);
        }

        switch (t.kind()) {
            case MINE -> mine(mc, p, level, cfg, t.pos());
            case SHEAR -> shear(mc, p, cfg, t.pos());
            case PLACE -> place(mc, p, cfg, t.pos());
        }
    }

    private void mine(
            Minecraft mc,
            LocalPlayer p,
            ClientLevel level,
            AfkConfig cfg,
            BlockPos pos) {

        if (cfg.isEnabled(Feature.AUTO_TOOL) && miningPos == null) {
            int slot = findHotbar(p, Tool.AXE);

            if (slot >= 0) {
                p.getInventory().setSelectedSlot(slot);
            }
        }

        Vec3 c = Vec3.atCenterOf(pos);
        aim(p, c, cfg);

        Vec3 eye = p.getEyePosition();

        Direction face = Direction.getApproximateNearest(
                eye.x - c.x,
                eye.y - c.y,
                eye.z - c.z
        );

        if (!pos.equals(miningPos)) {

            if (miningPos != null) {
                mc.gameMode.stopDestroyBlock();
            }

            mc.gameMode.startDestroyBlock(pos, face);

            miningPos = pos;
            miningBlock = level.getBlockState(pos).getBlock();
            miningTicks = 0;

        } else {
            mc.gameMode.continueDestroyBlock(pos, face);
        }

        p.swing(InteractionHand.MAIN_HAND);
        miningTicks++;

        if (miningTicks > 140) {
            blacklist.put(pos.asLong(), tickCounter + 1200);
            stopMining(mc);
        }
    }

    private void shear(
            Minecraft mc,
            LocalPlayer p,
            AfkConfig cfg,
            BlockPos pos) {

        if (actionCooldown > 0) return;
        if (!equip(p, cfg, Tool.SHEARS)) return;
        if (tooManyRepeats(pos)) return;

        BlockHitResult hit = faceHit(p, pos);

        aim(p, hit.getLocation(), cfg);

        InteractionResult r = mc.gameMode.useItemOn(
                p,
                InteractionHand.MAIN_HAND,
                hit
        );

        if (r.consumesAction()) {
            p.swing(InteractionHand.MAIN_HAND);
            bump(cfg, Stat.CARVED);
        }

        actionCooldown = 3;
    }

    private void place(
            Minecraft mc,
            LocalPlayer p,
            AfkConfig cfg,
            BlockPos pos) {

        if (actionCooldown > 0) return;
        if (!equip(p, cfg, Tool.PUMPKIN)) return;
        if (tooManyRepeats(pos)) return;

        BlockPos support = pos.below();

        Vec3 loc = Vec3.atCenterOf(support)
                .add(0.0, 0.5, 0.0);

        BlockHitResult hit = new BlockHitResult(
                loc,
                Direction.UP,
                support,
                false
        );

        aim(p, loc, cfg);

        InteractionResult r = mc.gameMode.useItemOn(
                p,
                InteractionHand.MAIN_HAND,
                hit
        );

        if (r.consumesAction()) {
            p.swing(InteractionHand.MAIN_HAND);
            bump(cfg, Stat.PLACED);
        }

        actionCooldown = 4;
    }

    private boolean tooManyRepeats(BlockPos pos) {

        if (pos.equals(lastActPos)) {
            actRepeat++;
        } else {
            lastActPos = pos;
            actRepeat = 1;
        }

        if (actRepeat > 8) {
            blacklist.put(pos.asLong(), tickCounter + 1200);
            lastActPos = null;
            actRepeat = 0;
            return true;
        }

        return false;
    }

    private BlockHitResult faceHit(LocalPlayer p, BlockPos pos) {

        Vec3 c = Vec3.atCenterOf(pos);
        Vec3 eye = p.getEyePosition();

        Direction face = Direction.getApproximateNearest(
                eye.x - c.x,
                eye.y - c.y,
                eye.z - c.z
        );

        Vec3 loc = c.add(
                face.getStepX() * 0.5,
                face.getStepY() * 0.5,
                face.getStepZ() * 0.5
        );

        return new BlockHitResult(loc, face, pos, false);
    }

    private void checkMiningDone(
            ClientLevel level,
            AfkConfig cfg) {

        if (miningPos == null) return;

        Block now = level.getBlockState(miningPos).getBlock();

        if (now != miningBlock) {

            if (miningBlock == Blocks.PUMPKIN
                    || miningBlock == Blocks.CARVED_PUMPKIN) {

                bump(cfg, Stat.MINED);

                AreaData area = cfg.getArea(currentKey);

                if (area != null && area.addSlot(miningPos)) {
                    cfg.dirty = true;
                }
            }

            miningPos = null;
            miningBlock = null;
            miningTicks = 0;
        }
    }

    private void stopMining(Minecraft mc) {

        if (miningPos != null) {

            if (mc.gameMode != null) {
                mc.gameMode.stopDestroyBlock();
            }

            miningPos = null;
            miningBlock = null;
            miningTicks = 0;
        }
    }

    // ------------------------------------------------------------
    // ZBIERANIE PRZEDMIOTÓW
    // ------------------------------------------------------------

    private void walkToItems(
            Minecraft mc,
            LocalPlayer p,
            ClientLevel level,
            AreaData area,
            AfkConfig cfg) {

        double radius = Math.max(1, cfg.collectionRadius);

        net.minecraft.world.phys.AABB box = area != null
                ? area.toAabb()
                : p.getBoundingBox().inflate(radius);

        List<ItemEntity> items = level.getEntitiesOfClass(
                ItemEntity.class,
                box,
                e -> !e.isRemoved()
                        && isPumpkinItem(e.getItem())
                        && !badItems.containsKey(e.getId())
        );

        ItemEntity best = null;
        double bestDist = Double.MAX_VALUE;

        int checkedItems = 0;
        int maxItems = Math.max(1, cfg.collectionLimit);

        for (ItemEntity e : items) {

            if (checkedItems++ >= maxItems) break;

            double dy = e.getY() - p.getY();

            if (dy > 1.6 || dy < -3.0) continue;

            double d = e.distanceToSqr(p);

            if (d < bestDist) {
                bestDist = d;
                best = e;
            }
        }

        if (best == null) {
            stopWalking(mc);
            returnCamera(p, cfg);
            return;
        }

        cameraReturning = false;

        if (best.getId() != walkItemId) {
            walkItemId = best.getId();
            walkTicks = 0;
            standTicks = 0;
        }

        walkTicks++;

        double dx = best.getX() - p.getX();
        double dz = best.getZ() - p.getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);

        if (dist < 0.5) {

            releaseKeys(mc);
            walking = false;

            if (++standTicks > 30) {
                badItems.put(best.getId(), tickCounter + 600);
            }

            return;
        }

        standTicks = 0;

        float yaw = (float) (
                Mth.atan2(dz, dx) * 57.29577951308232
        ) - 90.0f;

        if (cfg.trackPumpkins) {
            rotateCamera(p, yaw, 10.0f, cfg);
        }

        mc.options.keyUp.setDown(true);

        mc.options.keyJump.setDown(
                p.horizontalCollision && p.onGround()
        );

        walking = true;

        if (walkTicks > 160) {
            badItems.put(best.getId(), tickCounter + 400);
            stopWalking(mc);
        }
    }

    private static boolean isPumpkinItem(ItemStack s) {
        return s.is(Items.PUMPKIN)
                || s.is(Items.CARVED_PUMPKIN);
    }

    private void stopWalking(Minecraft mc) {

        if (walking) {
            releaseKeys(mc);
            walking = false;
        }

        walkItemId = -1;
        walkTicks = 0;
        standTicks = 0;
    }

    private void releaseKeys(Minecraft mc) {

        mc.options.keyUp.setDown(false);
        mc.options.keyJump.setDown(false);
    }

    // ------------------------------------------------------------
    // KAMERA
    // ------------------------------------------------------------

    private void aim(
            LocalPlayer p,
            Vec3 target,
            AfkConfig cfg) {

        if (!cfg.trackPumpkins) {
            return;
        }

        Vec3 eye = p.getEyePosition();

        double dx = target.x - eye.x;
        double dy = target.y - eye.y;
        double dz = target.z - eye.z;

        double horizontal = Math.sqrt(dx * dx + dz * dz);

        float yaw = (float) (
                Mth.atan2(dz, dx) * 57.29577951308232
        ) - 90.0f;

        float pitch = (float) (
                -(Mth.atan2(dy, horizontal) * 57.29577951308232)
        );

        rotateCamera(p, yaw, pitch, cfg);
    }

    private void rotateCamera(
            LocalPlayer p,
            float targetYaw,
            float targetPitch,
            AfkConfig cfg) {

        if (!cameraOwned) {
            savedYaw = p.getYRot();
            savedPitch = p.getXRot();
            cameraOwned = true;
        }

        if (!cfg.smoothCamera) {
            p.setYRot(targetYaw);
            p.setXRot(Mth.clamp(targetPitch, -90.0f, 90.0f));
            return;
        }

        float yawDifference = Mth.wrapDegrees(
                targetYaw - p.getYRot()
        );

        float pitchDifference = targetPitch - p.getXRot();

        float smoothness = (float) Mth.clamp(
                cfg.cameraSmoothness, 0.01, 1.0
        );

        float maxStep = (float) Mth.clamp(
                cfg.cameraRotationSpeed * 6.0,
                0.5,
                120.0
        );

        float yawStep = Mth.clamp(
                yawDifference * smoothness,
                -maxStep,
                maxStep
        );

        float pitchStep = Mth.clamp(
                pitchDifference * smoothness,
                -maxStep,
                maxStep
        );

        p.setYRot(p.getYRot() + yawStep);

        p.setXRot(Mth.clamp(
                p.getXRot() + pitchStep,
                -90.0f,
                90.0f
        ));
    }

    private void returnCamera(
            LocalPlayer p,
            AfkConfig cfg) {

        if (!cameraOwned) return;

        if (!cfg.cameraReturn) {
            cameraOwned = false;
            return;
        }

        rotateCamera(p, savedYaw, savedPitch, cfg);

        float yawDifference = Math.abs(
                Mth.wrapDegrees(savedYaw - p.getYRot())
        );

        float pitchDifference = Math.abs(
                savedPitch - p.getXRot()
        );

        if (yawDifference < 0.5f && pitchDifference < 0.5f) {

            p.setYRot(savedYaw);
            p.setXRot(savedPitch);

            cameraOwned = false;
        }
    }

    // ------------------------------------------------------------
    // NARZĘDZIA
    // ------------------------------------------------------------

    private static boolean durable(ItemStack s) {
        return !s.isDamageableItem()
                || s.getMaxDamage() - s.getDamageValue() > 2;
    }

    private static boolean matches(ItemStack s, Tool t) {

        if (s.isEmpty()) return false;

        return switch (t) {
            case AXE -> s.is(ItemTags.AXES) && durable(s);
            case SHEARS -> s.is(Items.SHEARS) && durable(s);
            case PUMPKIN -> s.is(Items.PUMPKIN);
        };
    }

    private static int findHotbar(LocalPlayer p, Tool t) {

        Inventory inv = p.getInventory();

        for (int i = 0; i < 9; i++) {
            if (matches(inv.getItem(i), t)) return i;
        }

        return -1;
    }

    private static boolean toolAvailable(
            LocalPlayer p,
            AfkConfig cfg,
            Tool t) {

        if (matches(p.getMainHandItem(), t)) return true;

        return cfg.isEnabled(Feature.AUTO_TOOL)
                && findHotbar(p, t) >= 0;
    }

    private static boolean equip(
            LocalPlayer p,
            AfkConfig cfg,
            Tool t) {

        Inventory inv = p.getInventory();

        if (matches(inv.getItem(inv.getSelectedSlot()), t)) {
            return true;
        }

        if (!cfg.isEnabled(Feature.AUTO_TOOL)) return false;

        int slot = findHotbar(p, t);

        if (slot < 0) return false;

        inv.setSelectedSlot(slot);
        return true;
    }

    // ------------------------------------------------------------
    // STATYSTYKI
    // ------------------------------------------------------------

    private void trackInventory(
            LocalPlayer p,
            AfkConfig cfg) {

        Inventory inv = p.getInventory();

        int pumpkins = 0;
        int carved = 0;

        for (int i = 0; i < inv.getContainerSize(); i++) {

            ItemStack s = inv.getItem(i);

            if (s.is(Items.PUMPKIN)) {
                pumpkins += s.getCount();
            } else if (s.is(Items.CARVED_PUMPKIN)) {
                carved += s.getCount();
            }
        }

        if (invInit) {

            int gained = Math.max(0, pumpkins - lastPumpkins)
                    + Math.max(0, carved - lastCarved);

            for (int i = 0; i < gained; i++) {
                bump(cfg, Stat.COLLECTED);
            }
        }

        lastPumpkins = pumpkins;
        lastCarved = carved;
        invInit = true;
    }

    private void bump(AfkConfig cfg, Stat stat) {

        if (!cfg.isEnabled(Feature.STATS)) return;

        switch (stat) {
            case MINED -> {
                cfg.session.mined++;
                cfg.total.mined++;
            }
            case CARVED -> {
                cfg.session.carved++;
                cfg.total.carved++;
            }
            case PLACED -> {
                cfg.session.placed++;
                cfg.total.placed++;
            }
            case COLLECTED -> {
                cfg.session.collected++;
                cfg.total.collected++;
            }
        }

        cfg.dirty = true;
    }

    // ------------------------------------------------------------
    // NAPRAWA I POZOSTAŁE
    // ------------------------------------------------------------

    private void cleanupMaps() {

        if (tickCounter % 200 != 0) return;

        blacklist.values().removeIf(exp -> exp < tickCounter);
        badItems.values().removeIf(exp -> exp < tickCounter);
    }

    private void resetState(Minecraft mc) {

        stopMining(mc);
        stopWalking(mc);

        if (mc.player != null) {
            AfkConfig cfg = AfkConfig.get();
            returnCamera(mc.player, cfg);
        }

        invInit = false;
        lastActPos = null;
        actRepeat = 0;
    }

    public void repair(Minecraft mc) {

        LocalPlayer p = mc.player;

        if (p == null) return;

        if (mc.gameMode != null) {
            mc.gameMode.stopDestroyBlock();
        }

        resetState(mc);

        blacklist.clear();
        badItems.clear();
        actionCooldown = 0;

        msg(p, "Naprawiono stan modułu.", false);

        Inventory inv = p.getInventory();

        for (int i = 0; i < 9; i++) {

            ItemStack s = inv.getItem(i);

            if (!s.isEmpty()
                    && (s.is(ItemTags.AXES) || s.is(Items.SHEARS))) {

                int left = s.getMaxDamage() - s.getDamageValue();

                String line = "Slot " + (i + 1)
                        + ": " + s.getHoverName().getString()
                        + " – wytrzymałość " + left
                        + "/" + s.getMaxDamage();

                if (left <= 20) {
                    line += " (niska!)";
                }

                msg(p, line, false);
            }
        }
    }

    public static String worldKey(
            Minecraft mc,
            ClientLevel level) {

        String world;

        if (mc.getSingleplayerServer() != null) {

            world = "sp:"
                    + mc.getSingleplayerServer()
                    .getWorldData()
                    .getLevelName();

        } else if (mc.getCurrentServer() != null) {

            world = "srv:" + mc.getCurrentServer().ip;

        } else {
            world = "unknown";
        }

        return world + "|" + level.dimension();
    }

    public static void msg(
            LocalPlayer p,
            String text,
            boolean overlay) {

        Component c = Component.literal("[AFK Pumpkin] ")
                .withStyle(ChatFormatting.DARK_PURPLE)
                .append(
                        Component.literal(text)
                                .withStyle(ChatFormatting.WHITE)
                );

        p.displayClientMessage(c, overlay);
    }
}
