package com.github.laxika.magicalvibes.service.effect.staticfx;

import com.github.laxika.magicalvibes.model.LinkedScope;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.EffectRegistration;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfImprintedCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetCreatureCardFromGraveyardPutCounterOnSourceEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentUntilSourceLeavesEffect;
import com.github.laxika.magicalvibes.model.effect.GrantTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTriggeringCreatureAndTrackWithSourceEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.condition.AnyOf;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.GainActivatedAbilitiesOfExiledCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ImprintedCardXCostEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.StaticBonusAccumulator;
import com.github.laxika.magicalvibes.service.effect.StaticEffectContext;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService.LocatedCard;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Gives the source the activated abilities of the cards a {@link GainActivatedAbilitiesOfExiledCardsEffect} names,
 * through the resolver's static card form ({@link SubjectResolutionService#namedCards}).
 */
@Component
@RequiredArgsConstructor
public class GainActivatedAbilitiesOfExiledCardsSelfEffectHandler implements StaticEffectHandlerBean {

    private final PredicateEvaluationService predicateEvaluationService;
    private final GameQueryService gameQueryService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return GainActivatedAbilitiesOfExiledCardsEffect.class;
    }

    @Override
    public boolean selfOnly() {
        return true;
    }

    @Override
    public void apply(StaticEffectContext context, CardEffect effect, StaticBonusAccumulator accumulator) {
        GainActivatedAbilitiesOfExiledCardsEffect gainEffect = (GainActivatedAbilitiesOfExiledCardsEffect) effect;
        GameData gameData = context.gameData();
        for (LocatedCard located : lendingCards(gameData, gameQueryService, predicateEvaluationService,
                context.source(), context.sourceControllerId(), gainEffect.cards())) {
            Card card = located.card();
            if (gainEffect.filter() != null && !predicateEvaluationService.matchesCardPredicate(card,
                    gainEffect.filter(), context.source().getCard().getId(), gameData, located.ownerId())) {
                continue;
            }
            String link = LinkedScope.gainLink(card.getId());
            // Gained together, a triggered imprint exile and an activated ability reading "the exiled card" stay a
            // linked pair (CR 607.5): the activated ability reads what the gained exile exiled.
            boolean linkedExileGained = gainEffect.triggered() && card.getTriggeredAbilities().stream()
                    .anyMatch(GainActivatedAbilitiesOfExiledCardsSelfEffectHandler::hasImprintExile);
            for (ActivatedAbility ability : ManaAbilities.withIntrinsic(card)) {
                ActivatedAbility gainedAbility = borrowedAbility(ability, link, linkedExileGained).withGainLink(link);
                accumulator.addActivatedAbility(gainEffect.oncePerTurn()
                        ? gainedAbility.withMaxActivationsPerTurn(1)
                        : gainedAbility);
            }
            if (gainEffect.triggered()) {
                for (TriggeredAbility ability : card.getTriggeredAbilities()) {
                    accumulator.addGrantedEffect(new GrantTriggeredAbilityEffect(
                            linkGainedTrigger(ability, link).withGainLink(link),
                            Subjects.source()));
                }
            }
        }
    }

    /**
     * {@code ability} of a card the borrower doesn't have the other abilities of, as the borrower has it. A pair of
     * linked abilities gained together stays linked on the borrower, to each other only (CR 607.5): their exile tracks
     * under {@code link}. An imprint exile in it is not the borrower's imprint, so the borrower's own "cards exiled
     * with it" don't count what it exiles (CR 607.2a). "The exiled card" of the lender's imprint, without an exile
     * cost in the same ability to link it to, refers to no card on the borrower (CR 607.1): with "X is the mana value
     * of that card" X is undefined, so the ability can't be activated (Prototype Portal's ruling); otherwise that part
     * does nothing (Mimic Vat, Isochron Scepter), unless {@code linkedExileGained}: the lender's imprint exile was gained
     * with it, so "the exiled card" is the card that gained exile exiled (CR 607.5; Mimic Vat's token copy).
     */
    static ActivatedAbility borrowedAbility(ActivatedAbility ability, String link) {
        return borrowedAbility(ability, link, false);
    }

    static ActivatedAbility borrowedAbility(ActivatedAbility ability, String link, boolean linkedExileGained) {
        boolean linkedToOwnExileCost = ability.getEffects().stream().anyMatch(effect ->
                effect instanceof ExileCardsFromGraveyardCost cost && cost.imprintOnSource());
        boolean undefinedX = false;
        List<CardEffect> gainedEffects = new ArrayList<>();
        for (CardEffect effect : ability.getEffects()) {
            if (!linkedToOwnExileCost && effect instanceof ImprintedCardXCostEffect imprinted
                    && !(linkedExileGained && !imprinted.requiresImprintedXCost())) {
                undefinedX |= imprinted.requiresImprintedXCost();
                continue;
            }
            gainedEffects.add(linkGainedEffect(effect, link));
        }
        ActivatedAbility gained = ability.withEffects(gainedEffects);
        // A condition of no alternatives is never met.
        return undefinedX
                ? gained.withActivationCondition(new AnyOf(List.of()), "No card was exiled with its linked ability")
                : gained;
    }

    /**
     * The cards {@code cards} names for a static ability of {@code source} that lend it their abilities: a card exiled
     * face down has none (CR 406.3a), nor has a graveyard card while graveyard cards have lost all abilities.
     */
    static List<LocatedCard> lendingCards(GameData gameData, GameQueryService gameQueryService,
                                          PredicateEvaluationService predicateEvaluationService, Permanent source,
                                          UUID controllerId, CardSubject cards) {
        List<LocatedCard> named = SubjectResolutionService.namedCards(gameData, source, controllerId, cards,
                (card, ownerId, filter) -> predicateEvaluationService.matchesCardPredicate(
                        card, filter, source.getCard().getId(), gameData, ownerId));
        boolean graveyardsLostAbilities = named.stream().anyMatch(located -> located.zone() == Zone.GRAVEYARD)
                && gameQueryService.graveyardCardsHaveLostAllAbilities(gameData);
        return named.stream()
                .filter(located -> !(located.zone() == Zone.GRAVEYARD && graveyardsLostAbilities))
                .filter(located -> {
                    if (located.zone() != Zone.EXILE) {
                        return true;
                    }
                    ExiledCardEntry exiled = gameData.findExiledCard(located.card().getId());
                    return exiled == null || !exiled.faceDown();
                })
                .toList();
    }

    /** {@code ability} gained with the others of its card: its effects linked as {@link #linkGainedEffect} links them. */
    static TriggeredAbility linkGainedTrigger(TriggeredAbility ability, String link) {
        return ability.withEffects(ability.effects().stream()
                .map(registration -> new EffectRegistration(linkGainedEffect(registration.effect(), link),
                        registration.simultaneousWithPrevious()))
                .toList());
    }

    /**
     * Whether {@code ability} has an imprint exile, which a borrower's copy records under the gained link: the abilities
     * gained with it that read "the exiled card" then read that link's card (CR 607.5).
     */
    static boolean hasImprintExile(TriggeredAbility ability) {
        return ability.effects().stream().anyMatch(registration -> hasImprintExile(registration.effect()));
    }

    private static boolean hasImprintExile(CardEffect effect) {
        return switch (effect) {
            case ExileCardsEffect exile -> exile.imprint();
            case ExileTargetPermanentEffect exile -> exile.sourceLink() != null && exile.sourceLink().imprint();
            case MayEffect may -> hasImprintExile(may.wrapped());
            case SequenceEffect sequence -> sequence.steps().stream()
                    .anyMatch(GainActivatedAbilitiesOfExiledCardsSelfEffectHandler::hasImprintExile);
            case ConditionalEffect conditional -> hasImprintExile(conditional.wrapped());
            default -> false;
        };
    }

    /**
     * "Cards exiled with [the source]" of a gained ability, as the gained link's cards only: {@code cards} with each
     * unlinked {@link CardSubject.ExiledWithSource} given {@code link} (CR 607.5).
     */
    private static CardSubject relinkExiledWithSource(CardSubject cards, String link) {
        return switch (cards) {
            case CardSubject.ExiledWithSource exiled when exiled.abilityLink() == null ->
                    new CardSubject.ExiledWithSource(exiled.owners(), exiled.filter(), link);
            case CardSubject.TargetExiledCard target when target.abilityLink() == null -> target.exiledBy(link);
            case CardSubject.Except except -> new CardSubject.Except(relinkExiledWithSource(except.cards(), link),
                    relinkExiledWithSource(except.excluded(), link));
            case CardSubject.AllOf allOf -> new CardSubject.AllOf(allOf.subjects().stream()
                    .map(part -> relinkExiledWithSource(part, link)).toList());
            default -> cards;
        };
    }

    /**
     * An exile ability gained from the chosen card tracks its cards under a link of its own, and the gained
     * ability that returns them looks only at that link, so neither touches cards exiled by the
     * gaining permanent's own abilities; an exile that records a constant link of its printed ability (Patchwork
     * Crawler's) records the gained link instead. A gained imprint exile doesn't imprint: the gaining permanent's own
     * imprint readers ("all abilities of the exiled card") read only what its own imprint exiled (CR 607.2a); it
     * records the gained link, and the gained abilities reading "cards exiled with it" (Mimic Vat's "each other card")
     * or "the exiled card" (its token copy) read that link, so a pair gained together stays linked (CR 607.5). The
     * effects a "may", a sequence or an "if" wraps are linked too.
     */
    static CardEffect linkGainedEffect(CardEffect effect, String link) {
        if (effect instanceof MayEffect may) {
            return new MayEffect(linkGainedEffect(may.wrapped(), link), may.prompt(),
                    may.elseEffect() == null ? null : linkGainedEffect(may.elseEffect(), link), may.choicePlayer(),
                    may.choicePlayerId(), may.targetOfTheirChoice());
        }
        if (effect instanceof SequenceEffect sequence) {
            return sequence.withSteps(sequence.steps().stream().map(step -> linkGainedEffect(step, link)).toList());
        }
        if (effect instanceof ConditionalEffect conditional) {
            return new ConditionalEffect(conditional.condition(), linkGainedEffect(conditional.wrapped(), link));
        }
        if (effect instanceof PutCardsIntoGraveyardEffect put) {
            return new PutCardsIntoGraveyardEffect(relinkExiledWithSource(put.cards(), link));
        }
        if (effect instanceof CreateTokenCopyOfImprintedCardEffect copy && !copy.requiresImprintedXCost()) {
            return copy.ofCardExiledBy(link);
        }
        if (effect instanceof ExileTargetPermanentEffect exile && exile.sourceLink() != null) {
            return exile.withSource(link);
        }
        if (effect instanceof ChooseCardEffect choose) {
            return choose.choosingAmong(relinkExiledWithSource(choose.cards(), link));
        }
        if (effect instanceof PutCardsOntoBattlefieldEffect put) {
            return new PutCardsOntoBattlefieldEffect(relinkExiledWithSource(put.cards(), link), put.tapped(),
                    put.controller(), put.entering(), put.youPutThem());
        }
        if (effect instanceof ExileTriggeringCreatureAndTrackWithSourceEffect) {
            return new ExileTriggeringCreatureAndTrackWithSourceEffect(link);
        }
        if (effect instanceof ExileTargetCreatureCardFromGraveyardPutCounterOnSourceEffect exile) {
            return exile.withAbilityLink(link);
        }
        if (effect instanceof ExileCardsEffect exile && exile.imprint()) {
            return exile.notImprinting().withAbilityLink(link);
        }
        if (effect instanceof ExileTargetPermanentUntilSourceLeavesEffect exile && exile.imprint()) {
            return new ExileTargetPermanentUntilSourceLeavesEffect(false, exile.targetPredicate(),
                    exile.exileIfSourceAlreadyLeft(), exile.returnsOnSourceLeavesTrigger(),
                    exile.controllerMayCastWithAnyMana(), exile.permanents());
        }
        return effect;
    }
}
