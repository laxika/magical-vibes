package com.github.laxika.magicalvibes.ai.interaction;

import com.github.laxika.magicalvibes.ai.ExactXTargets;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.model.PendingActivation;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import lombok.extern.slf4j.Slf4j;

import java.util.OptionalInt;
import java.util.Set;

/**
 * Answers X value choices: the AI always chooses the maximum available X. For mana
 * payments the max is potential-based (the prompt allows tapping sources while it is
 * open), so the answer is capped at what is actually floating. When the prompt carries
 * a full mana cost, that cost determines the maximum legal X so fixed colored components
 * are reserved, or how often it is paid when it has no {X}, and an X only one color of mana may pay counts no other
 * mana. The decision engine floats spare mana before dispatching here
 * ({@code AiDecisionEngine.handleXValueChoice}). A life payment ("pay any amount of life") is
 * capped at half the AI's life, rounded down, so it never pays the life it needs to stay alive. A share of a division
 * made as an effect resolves gives an opponent's permanent the damage it needs to be destroyed, so the rest can reach
 * the next one, and the AI's own permanent as little as it may. How many Phyrexian mana symbols of a cast are paid
 * with life is the least it may be: the decision engine answers that step itself when it can judge its mana
 * ({@code AiDecisionEngine.handleXValueChoice}). The X of an activation with exactly X targets is the number of targets
 * it already names ({@link ExactXTargets}).
 */
@Slf4j
class XValueChoiceAiStrategy implements AiInteractionStrategy<PendingInteraction.XValueChoice> {

    @Override
    public Class<PendingInteraction.XValueChoice> handledType() {
        return PendingInteraction.XValueChoice.class;
    }

    @Override
    public void answer(PendingInteraction.XValueChoice interaction, AiInteractionContext ctx) throws Exception {
        if (!ctx.aiPlayerId().equals(interaction.playerId())) {
            return;
        }

        if (interaction.divisionRecipientId() != null) {
            int share = divisionShare(interaction, ctx);
            log.info("AI: Dividing {} to {} in game {}", share, interaction.divisionRecipientId(), ctx.gameId());
            ctx.gameActions().answerInteraction(new InteractionAnswer.NumberChosen(share));
            return;
        }
        PendingActivation activation = ctx.gameData().pendingActivation;
        if (interaction.castStep() != null
                && interaction.castStep().step() == CastStep.PHYREXIAN
                || activation != null && activation.asksPhyrexianLife()) {
            // Phyrexian mana is paid with mana unless the decision engine chose life (AiDecisionEngine).
            log.info("AI: Paying no Phyrexian mana of {} with life in game {}", interaction.cardName(), ctx.gameId());
            ctx.gameActions().answerInteraction(new InteractionAnswer.NumberChosen(interaction.minValue()));
            return;
        }
        OptionalInt requiredX = ExactXTargets.requiredX(ctx.gameData(), interaction.playerId(),
                permanent -> ctx.gameActions().getEffectiveActivatedAbilities(ctx.gameData(), permanent));
        if (requiredX.isPresent()) {
            log.info("AI: Choosing X={} for the targets of {} in game {}", requiredX.getAsInt(),
                    interaction.cardName(), ctx.gameId());
            ctx.gameActions().answerInteraction(new InteractionAnswer.NumberChosen(requiredX.getAsInt()));
            return;
        }
        int chosenValue = interaction.maxValue() == Integer.MAX_VALUE
                ? interaction.minValue() : interaction.maxValue();
        if (interaction.lifePayment()) {
            int life = ctx.gameData().getLife(interaction.playerId());
            chosenValue = Math.max(interaction.minValue(), Math.min(chosenValue, Math.max(0, life / 2)));
        }
        boolean announcesRepeats = interaction.castStep() != null
                && interaction.castStep().step() == CastStep.REPEATS;
        if (interaction.manaPayment() && !announcesRepeats) {
            ManaPool pool = ctx.gameData().playerManaPools.get(interaction.playerId());
            if (pool == null) {
                chosenValue = 0;
            } else if (interaction.manaCost() != null) {
                ManaCost cost = new ManaCost(interaction.manaCost());
                ManaSpendContext spend = ctx.gameActions().manaSpendContext(ctx.gameData(), pool,
                        new ManaPaidFor.ResolutionCost());
                chosenValue = Math.min(chosenValue, !cost.hasX()
                        ? ChosenPermanentsAiChoice.timesPoolPays(pool, interaction.manaCost(), chosenValue)
                        : interaction.xColor() == null
                        ? cost.calculateMaxX(pool, spend, 0)
                        : cost.calculateMaxX(pool, spend, Set.of(interaction.xColor()), 0));
            } else {
                int payable = pool.getTotal() + pool.getRestrictedMana(restriction ->
                        restriction instanceof ManaRestriction.ArtifactSpells
                                || restriction instanceof ManaRestriction.XCosts
                                || restriction.equals(new ManaRestriction.SubtypeSpellsOrAbilities(CardSubtype.MYR)),
                        ManaColor.COLORLESS);
                chosenValue = Math.min(chosenValue, payable);
            }
        }
        log.info("AI: Choosing X={} for {} in game {}", chosenValue, interaction.cardName(), ctx.gameId());
        ctx.gameActions().answerInteraction(new InteractionAnswer.NumberChosen(chosenValue));
    }

    /**
     * The recipient's share of a division: the least for a permanent the AI controls or one that is gone; for another
     * player's creature the damage left before it is destroyed (its toughness less its marked damage, at least 1).
     */
    private static int divisionShare(PendingInteraction.XValueChoice interaction, AiInteractionContext ctx) {
        Permanent recipient = ctx.gameQueryService().findPermanentById(ctx.gameData(), interaction.divisionRecipientId());
        if (recipient == null || !ctx.gameQueryService().isCreature(ctx.gameData(), recipient)
                || ctx.aiPlayerId().equals(ctx.gameQueryService().findPermanentController(ctx.gameData(),
                recipient.getId()))) {
            return interaction.minValue();
        }
        int lethal = Math.max(1, ctx.gameQueryService().getEffectiveToughness(ctx.gameData(), recipient)
                - recipient.getMarkedDamage());
        return Math.max(interaction.minValue(), Math.min(interaction.maxValue(), lethal));
    }
}
