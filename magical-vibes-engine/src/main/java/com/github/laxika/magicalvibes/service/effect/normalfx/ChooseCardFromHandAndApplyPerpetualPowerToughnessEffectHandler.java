package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PerpetualCardChange;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardFromHandAndApplyPerpetualPowerToughnessEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class ChooseCardFromHandAndApplyPerpetualPowerToughnessEffectHandler
        implements NormalEffectHandlerBean {

    private final PredicateEvaluationService predicateEvaluationService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ChooseCardFromHandAndApplyPerpetualPowerToughnessEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (ChooseCardFromHandAndApplyPerpetualPowerToughnessEffect) effect;
        List<Card> hand = gameData.playerHands.getOrDefault(entry.getControllerId(), List.of());
        List<Integer> validIndices = new ArrayList<>();
        for (int i = 0; i < hand.size(); i++) {
            if (predicateEvaluationService.matchesCardPredicate(
                    hand.get(i), e.cardFilter(), null, gameData, entry.getControllerId())) {
                validIndices.add(i);
            }
        }
        if (validIndices.isEmpty()) {
            return;
        }

        List<String> texts = new ArrayList<>();
        List<PerpetualCardChange> changes = new ArrayList<>();
        if (e.manaCost() != null) {
            texts.add("incorporates " + e.manaCost());
            changes.add(new PerpetualCardChange.IncorporateManaCost(e.manaCost()));
        }
        if (e.power() != 0 || e.toughness() != 0) {
            texts.add("gets +" + e.power() + "/+" + e.toughness());
            changes.add(new PerpetualCardChange.Boost(e.power(), e.toughness()));
        }
        for (Keyword keyword : e.keywords()) {
            texts.add("gains " + keyword.name().toLowerCase().replace('_', ' '));
        }
        changes.add(new PerpetualCardChange.GainKeywords(e.keywords()));
        if (e.selfCastAbility() != null) {
            texts.add("gains an ability that triggers when you cast it");
            changes.add(new PerpetualCardChange.GainAbility(
                    new TriggeredAbility(Triggers.youCastThisSpell(), e.selfCastAbility())));
        }
        interactionHandlerRegistry.begin(gameData, PendingInteraction.HandCardPick.fromOwnHand(
                entry.getControllerId(), validIndices,
                "Choose a " + CardPredicateUtils.describeFilter(e.cardFilter()) + " in your hand. It perpetually "
                        + String.join(" and ", texts) + ".",
                new CardChoiceContext.ChangePerpetually(changes, null)));
    }
}
