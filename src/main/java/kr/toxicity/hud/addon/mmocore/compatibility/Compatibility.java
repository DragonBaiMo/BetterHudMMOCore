package kr.toxicity.hud.addon.mmocore.compatibility;

import kr.toxicity.hud.addon.mmocore.model.SkillSlotEntry;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * 兼容层接口，用于从不同来源（MMOCore/MMOItems）获取技能槽位信息。
 */
public interface Compatibility {
    /**
     * 获取玩家当前绑定的技能槽位列表。
     * 以 slot 为主遍历，允许同一 skillId 绑定到多个槽位。
     *
     * @param player 玩家
     * @return 技能槽位条目列表，按 slot 升序排列
     */
    @NotNull List<SkillSlotEntry> getSkillEntries(@NotNull Player player);
}
