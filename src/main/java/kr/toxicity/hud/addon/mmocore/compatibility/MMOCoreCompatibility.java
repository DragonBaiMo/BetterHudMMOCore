package kr.toxicity.hud.addon.mmocore.compatibility;

import kr.toxicity.hud.addon.mmocore.BetterHudMMOCore;
import kr.toxicity.hud.addon.mmocore.model.SkillSlotEntry;
import kr.toxicity.hud.api.popup.Popup;
import net.Indyuce.mmocore.MMOCore;
import net.Indyuce.mmocore.skill.binding.BoundSkillInfo;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * MMOCore 兼容层实现。
 * 以 slot 为主遍历，允许同一 skillId 绑定到多个槽位。
 */
public class MMOCoreCompatibility implements Compatibility {

    @Override
    public @NotNull List<SkillSlotEntry> getSkillEntries(@NotNull Player player) {
        var result = new ArrayList<SkillSlotEntry>();
        if (!BetterHudMMOCore.getInstance().getConfigManager().isEnableMMOCore()) return result;

        var data = MMOCore.plugin.playerDataManager.getOrNull(player.getUniqueId());
        if (data == null) return result;

        var configPopup = BetterHudMMOCore.getInstance()
                .getConfigManager()
                .getSkillPopupMap();

        // 获取所有绑定的技能，key 是 slot 编号
        Map<Integer, BoundSkillInfo> boundSkills = data.getBoundSkills();

        // 以 slot 为主遍历 (1-9)，允许同一 skillId 出现在多个槽位
        for (int slot = 1; slot <= 9; slot++) {
            BoundSkillInfo skillInfo = boundSkills.get(slot);
            if (skillInfo == null) continue;

            String skillId = skillInfo.getClassSkill().getSkill().getHandler().getId();
            Popup popup = configPopup.get(skillId);
            if (popup != null) {
                result.add(new SkillSlotEntry(slot, skillId, popup));
            }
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
        var data = MMOCore.plugin.playerDataManager.getOrNull(player.getUniqueId());
        return data != null && data.isCasting();
    }
}
