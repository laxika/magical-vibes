package com.github.laxika.magicalvibes.model.effect;

/**
 * A static effect that multiplies damage because of who deals it or who is dealt it: one question to the board finds
 * all of them, each once, in the order the affected player is offered them (CR 616.1).
 */
public interface StaticDamageMultiplierEffect extends CardEffect {

    /** The factor the damage is multiplied by. */
    int damageMultiplier();
}
