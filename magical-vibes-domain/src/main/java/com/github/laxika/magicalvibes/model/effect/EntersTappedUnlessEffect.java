package com.github.laxika.magicalvibes.model.effect;

/**
 * "As this permanent enters, you may [do something]. If you don't, it enters tapped": a replacement effect
 * (CR 614.1c) whose question {@code BattlefieldPlacementService} asks once the permanent is placed. When nothing can be
 * done to keep it untapped the permanent enters tapped unasked; declining taps it, unless its controller applies an
 * effect that has it enter untapped after it (CR 616.1).
 */
public sealed interface EntersTappedUnlessEffect extends ReplacementEffect
        permits MayPayLifeOrEntersTappedEffect, RevealSubtypeOrEntersTappedEffect {
}
