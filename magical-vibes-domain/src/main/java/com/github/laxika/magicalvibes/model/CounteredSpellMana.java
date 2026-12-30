package com.github.laxika.magicalvibes.model;

import java.util.UUID;

/**
 * The mana of a spell as it last was on the stack, before a spell or ability countered it (CR 608.2h): "Counter target
 * spell. If the amount of mana spent to cast that spell was less than its mana value, ..."
 *
 * @param spellId   the targetable id of the countered spell
 * @param manaSpent how much mana was spent to cast it
 * @param manaValue its mana value, X as chosen and 0 for a face-down one
 */
public record CounteredSpellMana(UUID spellId, int manaSpent, int manaValue) {
}
