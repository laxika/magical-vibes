package com.github.laxika.magicalvibes.model.effect;


/**
 * Has the ability's source become attacking what its controller chooses among the players, planeswalkers and battles the
 * triggering opponent is attacking (Tahngarth, First Mate). What a permanent put onto the battlefield attacking attacks
 * is part of its entry instead ({@code Permanent.enterAttacking} before it enters, CR 508.4).
 */
public record MakeChosenPermanentAttackingEffect() implements CardEffect {
}
