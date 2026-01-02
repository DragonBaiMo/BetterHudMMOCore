package kr.toxicity.hud.addon.mmocore.model;

import kr.toxicity.hud.api.popup.Popup;
import org.jetbrains.annotations.NotNull;

/**
 * 技能槽位条目，表示一个槽位绑定的技能及其对应的 popup。
 * 以 slot 为主键，允许同一 skillId 绑定到多个槽位。
 *
 * @param slot    槽位编号 (1-9)
 * @param skillId 技能 ID
 * @param popup   对应的 popup
 */
public record SkillSlotEntry(int slot, @NotNull String skillId, @NotNull Popup popup) {
}
