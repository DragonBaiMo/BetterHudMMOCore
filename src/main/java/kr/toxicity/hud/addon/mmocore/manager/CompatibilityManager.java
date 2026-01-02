package kr.toxicity.hud.addon.mmocore.manager;

import kr.toxicity.hud.addon.mmocore.compatibility.Compatibility;
import kr.toxicity.hud.addon.mmocore.compatibility.MMOCoreCompatibility;
import kr.toxicity.hud.addon.mmocore.compatibility.MMOItemsCompatibility;
import kr.toxicity.hud.addon.mmocore.model.SkillSlotEntry;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * 兼容层管理器，统一管理 MMOCore 和 MMOItems 的技能获取。
 */
public class CompatibilityManager implements Manager {
    private MMOCoreCompatibility mmoCoreCompatibility;
    private MMOItemsCompatibility mmoItemsCompatibility;

    private final List<Compatibility> compatibilities = new ArrayList<>();

    @Override
    public void start() {
        var manager = Bukkit.getPluginManager();
        if (manager.isPluginEnabled("MMOCore")) {
            mmoCoreCompatibility = new MMOCoreCompatibility();
            compatibilities.add(mmoCoreCompatibility);
        }
        if (manager.isPluginEnabled("MMOItems")) {
            mmoItemsCompatibility = new MMOItemsCompatibility();
            compatibilities.add(mmoItemsCompatibility);
        }
    }

    /**
     * 获取玩家所有技能槽位条目（合并 MMOCore 和 MMOItems）。
     *
     * @param player 玩家
     * @return 技能槽位条目列表
     */
    public @NotNull List<SkillSlotEntry> getSkillEntries(@NotNull Player player) {
        var result = new ArrayList<SkillSlotEntry>();
        for (Compatibility compatibility : compatibilities) {
            result.addAll(compatibility.getSkillEntries(player));
        }
        return result;
    }

    /**
     * 检查玩家是否处于施法模式。
     *
     * @param player 玩家
     * @return 是否处于施法模式
     */
    public boolean isCasting(@NotNull Player player) {
        var api = mmoCoreCompatibility;
        return api != null && api.isCasting(player);
    }

    @Override
    public void reload() {

    }

    @Override
    public void end() {

    }
}
