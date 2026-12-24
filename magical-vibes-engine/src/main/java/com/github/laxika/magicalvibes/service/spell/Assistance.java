package com.github.laxika.magicalvibes.service.spell;

/**
 * What tapping the caster's permanents for convoke or improvise pays toward a spell's total cost (CR 601.2h), and that
 * cost read before those permanents were tapped.
 *
 * @param manaCharge what the spell's mana payment is charged for, with the mana the tapped convoke or improvise sources
 *                   pay and the reductions the chosen targets give, locked in before any of it is paid (CR 601.2f);
 *                   the reductions paid for with a sacrifice or counters and what delve pays are added as they are
 *                   checked
 */
record Assistance(SpellManaCharge manaCharge) {
}
