package com.github.laxika.magicalvibes.service.validate;

import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DealDividedDamageEffect;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.effect.TargetValidationContext;
import com.github.laxika.magicalvibes.service.effect.TargetValidationService;
import com.github.laxika.magicalvibes.service.effect.ValidatesTarget;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Escape-hatch target validators for damage effects — the ones whose legality depends on more than
 * target-type structure and so cannot be expressed by a declarative {@link
 * com.github.laxika.magicalvibes.model.effect.TargetSpec}. The purely structural damage validators
 * (any-target burn, target-creature burn/fight, damage redirection, creature-or-planeswalker /
 * player-or-planeswalker burn) were migrated to {@code targetSpec()} and their validators deleted.
 */
@Service
@RequiredArgsConstructor
public class DamageTargetValidators {

    private final TargetValidationService tvs;

    @ValidatesTarget(DealDamageEffect.class)
    public Optional<GameText> validateDealDamageToTargetPlayerOrPlaneswalker(TargetValidationContext ctx,
                                                                             DealDamageEffect effect) {
        if (effect.recipient().namesPlayers()) {
            // Only a declared player target chooses a player; every other player subject (you, each opponent, that
            // player, the permanent-controller readers) takes no player target and must not trip this
            // class-keyed validator, which runs unconditionally.
            if (effect.players().declaresTarget()) {
                return tvs.checkTargetPlayer(ctx);
            }
            return Optional.empty();
        }
        // Only the "target opponent" wording needs the escape hatch. The plain "target player"
        // wording is fully covered by the declarative spec, which runs before every validator.
        if (effect.playerRelation() != PlayerRelation.OPPONENT) {
            return Optional.empty();
        }
        Optional<GameText> refusal = tvs.checkTargetChosen(ctx);
        if (refusal.isPresent()) {
            return refusal;
        }
        if (ctx.gameData().playerIds.contains(ctx.targetId())) {
            // Player target — must be an opponent (not the controller)
            java.util.UUID controllerId = tvs.findSourcePermanentController(ctx);
            if (controllerId != null && controllerId.equals(ctx.targetId())) {
                return Optional.of(GameText.plain("Target must be an opponent"));
            }
            return Optional.empty();
        }
        refusal = tvs.checkBattlefieldTarget(ctx);
        if (refusal.isPresent()) {
            return refusal;
        }
        if (!tvs.findBattlefieldTarget(ctx).getCard().hasType(CardType.PLANESWALKER)) {
            return Optional.of(GameText.plain("Target must be an opponent or planeswalker"));
        }
        return Optional.empty();
    }

    @ValidatesTarget(DealDividedDamageEffect.class)
    public Optional<GameText> validateDealDividedDamage(TargetValidationContext ctx, DealDividedDamageEffect effect) {
        if (effect.etbAssignments()) {
            // A triggered ability announces its targets with its division as it is put on the stack, outside the
            // targeting pipeline.
            return Optional.empty();
        }
        if (ctx.targetId() == null) {
            // CHOSEN-mode casts/activations carry their targets in the damage-assignments map
            // (validated by SpellCastingService/the ability pipeline), not in targetId.
            return Optional.empty();
        }
        if (ctx.gameData().playerIds.contains(ctx.targetId())) {
            if (!effect.canTargetPlayers()) {
                return Optional.of(GameText.plain("This spell cannot target players"));
            }
            return Optional.empty();
        }
        // Which permanents are legal is the declared target's job, not this validator's:
        // TargetValidationService interprets DealDividedDamageEffect.targetSpec() — "any target"
        // (CR 115.4) or a creature, narrowed by targetRestriction — before every registered
        // validator runs, and it evaluates that layer-aware (CR 613.1d). Re-checking the type here
        // only re-stated CR 115.4 from the *printed* type line, which layer 4 can change. All that
        // is left for the escape hatch is the zone.
        return tvs.checkBattlefieldTarget(ctx);
    }
}
