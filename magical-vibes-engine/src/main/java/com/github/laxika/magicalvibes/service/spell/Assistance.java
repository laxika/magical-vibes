package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.ManaColor;

import java.util.List;

/**
 * What tapping the caster's permanents for convoke or improvise pays toward a spell's total cost (CR 601.2h).
 *
 * @param convokeContributions           the mana the tapped convoke or improvise sources pay, one color each
 * @param kickerManaFoldedIntoSpellCost  whether the kicker mana is paid with the spell's mana cost, so convoke can
 *                                       pay it too
 * @param buybackManaFoldedIntoSpellCost the buyback mana paid with the spell's mana cost, so convoke can pay it too,
 *                                       or empty
 */
record Assistance(List<ManaColor> convokeContributions, boolean kickerManaFoldedIntoSpellCost,
                  String buybackManaFoldedIntoSpellCost) {
}
