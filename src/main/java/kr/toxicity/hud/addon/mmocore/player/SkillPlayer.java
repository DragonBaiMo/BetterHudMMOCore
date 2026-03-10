package kr.toxicity.hud.addon.mmocore.player;

import kr.toxicity.hud.addon.mmocore.BetterHudMMOCore;
import kr.toxicity.hud.addon.mmocore.model.SkillSlotEntry;
import kr.toxicity.hud.api.player.HudPlayer;
import kr.toxicity.hud.api.popup.PopupUpdater;
import kr.toxicity.hud.api.scheduler.HudTask;
import kr.toxicity.hud.api.update.UpdateEvent;
import kr.toxicity.hud.api.update.UpdateReason;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import static kr.toxicity.hud.addon.mmocore.util.PluginUtil.*;

/**
 * 玩家技能 HUD 管理器。
 * 支持同一技能绑定到多个槽位、数字跳号、防抖更新。
 */
@RequiredArgsConstructor
public final class SkillPlayer {
    /**
     * 当前显示的 popup updater 映射，key 为 slot 编号。
     */
    private final Map<Integer, PopupUpdater> slotUpdaters = new ConcurrentHashMap<>();

    /**
     * 当前显示的技能槽位条目列表。
     */
    private volatile List<SkillSlotEntry> currentEntries = Collections.emptyList();

    /**
     * 当前用于显示计算的主手槽位（施法模式下有效，否则为 -1）。
     */
    private volatile int currentHeldSlot = -1;

    /**
     * 最新待刷新的参数（用于防抖合并）。
     */
    private volatile List<SkillSlotEntry> latestEntries = Collections.emptyList();
    private volatile int latestHeldSlot = -1;

    /**
     * 防抖标记：是否有待处理的刷新任务。
     */
    private final AtomicBoolean pendingRefresh = new AtomicBoolean(false);

    private final HudTask task = asyncTaskTimer(1, 1, this::update);
    private final HudPlayer hudPlayer;

    /**
     * 定时更新任务。
     */
    public void update() {
        var player = (Player) hudPlayer.handle();
        var configManager = BetterHudMMOCore.getInstance().getConfigManager();

        // 检查是否处于施法模式
        var isCasting = BetterHudMMOCore.getInstance().getCompatibilityManager().isCasting(player);
        if (!isCasting && configManager.isDisableWhenNonCastingMode()) {
            if (!slotUpdaters.isEmpty()) clear();
            return;
        }

        // 获取所有技能槽位条目（不过滤，全部显示）
        var allEntries = BetterHudMMOCore.getInstance().getCompatibilityManager().getSkillEntries(player);

        // 施法模式下获取主手槽位用于数字跳号
        int heldSlot = isCasting ? player.getInventory().getHeldItemSlot() + 1 : -1;

        // 检查是否需要刷新（技能绑定变化 或 主手槽位变化）
        if (!entriesEquals(currentEntries, allEntries) || currentHeldSlot != heldSlot) {
            // 保存最新参数，供防抖后使用
            latestEntries = allEntries;
            latestHeldSlot = heldSlot;
            scheduleRefresh();
        } else {
            slotUpdaters.values().forEach(PopupUpdater::update);
        }
    }

    /**
     * 调度防抖刷新。
     * 使用最新的参数，合并短时间内的多次变更。
     */
    private void scheduleRefresh() {
        if (pendingRefresh.compareAndSet(false, true)) {
            // 延迟 2 ticks 执行刷新，合并短时间内的多次变更
            taskLater(2, () -> {
                pendingRefresh.set(false);
                // 使用最新的参数
                doRefresh(latestEntries, latestHeldSlot);
            });
        }
    }

    /**
     * 执行实际的刷新操作。
     *
     * @param newEntries 新的技能槽位条目列表
     * @param heldSlot   当前主手槽位（用于数字跳号），-1 表示不跳号
     */
    private void doRefresh(@NotNull List<SkillSlotEntry> newEntries, int heldSlot) {
        // 保存旧的 updaters，稍后移除
        var oldUpdaters = new ArrayList<>(slotUpdaters.values());
        slotUpdaters.clear();

        // 更新当前状态
        currentEntries = newEntries;
        currentHeldSlot = heldSlot;

        var configManager = BetterHudMMOCore.getInstance().getConfigManager();
        var applyIndex = configManager.isApplyIndex();

        // 先创建新的 popup
        int displayIndex = 0;
        for (SkillSlotEntry entry : newEntries) {
            // 计算显示数字：如果 slot >= 主手槽，数字+1（跳过主手槽位号）
            int displayNumber = calculateDisplayNumber(entry.slot(), heldSlot);

            // 使用显示数字作为 key，实现数字跳号
            var updateEvent = new SlotUpdateEvent(displayNumber);
            var updater = entry.popup().show(updateEvent, hudPlayer);

            if (updater != null) {
                if (applyIndex) {
                    int finalIndex = configManager.isReversed()
                            ? entry.popup().getLastIndex() - displayIndex
                            : displayIndex;
                    updater.setIndex(finalIndex);
                }
                slotUpdaters.put(entry.slot(), updater);
                displayIndex++;
            }
        }

        // 然后移除旧的 popup（减少闪烁）
        for (var updater : oldUpdaters) {
            updater.remove();
        }
    }

    /**
     * 计算显示数字（跳过主手槽位号）。
     *
     * @param slot     技能槽位号
     * @param heldSlot 主手槽位号，-1 表示不跳号
     * @return 显示数字
     */
    private static int calculateDisplayNumber(int slot, int heldSlot) {
        if (heldSlot <= 0) {
            // 不跳号，直接返回槽位号
            return slot;
        }
        if (slot < heldSlot) {
            // 槽位在主手之前，数字不变
            return slot;
        } else {
            // 槽位 >= 主手槽，数字+1（跳过主手槽位号）
            return slot + 1;
        }
    }

    /**
     * 清除所有显示的 popup。
     */
    public void clear() {
        currentEntries = Collections.emptyList();
        currentHeldSlot = -1;
        slotUpdaters.values().forEach(PopupUpdater::remove);
        slotUpdaters.clear();
        var iterator = hudPlayer.getPopupGroupIteratorMap().remove(getSkillGroupName());
        if (iterator != null) iterator.clear();
    }

    private static @NotNull String getSkillGroupName() {
        return BetterHudMMOCore.getInstance().getConfigManager().getSkillGroupName();
    }

    public void cancel() {
        task.cancel();
    }

    /**
     * 比较两个技能槽位条目列表是否相等。
     */
    private static boolean entriesEquals(@NotNull List<SkillSlotEntry> a, @NotNull List<SkillSlotEntry> b) {
        if (a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); i++) {
            var ea = a.get(i);
            var eb = b.get(i);
            if (ea.slot() != eb.slot() || !ea.skillId().equals(eb.skillId())) {
                return false;
            }
        }
        return true;
    }

    /**
     * 自定义 UpdateEvent，使用显示数字作为 key。
     * 这样 popup_key 占位符会返回跳号后的数字。
     */
    private record SlotUpdateEvent(int displayNumber) implements UpdateEvent {
        @Override
        public @NotNull UpdateReason getType() {
            return UpdateReason.EMPTY;
        }

        @Override
        public @NotNull Object getKey() {
            // 使用显示数字作为 key，实现数字跳号
            return displayNumber;
        }
    }
}
