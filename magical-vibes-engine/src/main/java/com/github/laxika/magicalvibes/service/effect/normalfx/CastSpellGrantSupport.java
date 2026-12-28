package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Finds the spell that "that spell gains ..." and "if you cast a creature spell this way, it gains ..." mean. */
@Component
@RequiredArgsConstructor
class CastSpellGrantSupport {

    private final PredicateEvaluationService predicateEvaluationService;

    /**
     * The spell on the stack an effect of {@code entry} grants something to: the triggering spell, or with
     * {@code castThisWay} the one cast during this resolution, if the spell it was cast as matches.
     */
    Optional<StackEntry> spell(GameData gameData, StackEntry entry, CardPredicate castThisWay) {
        List<UUID> spellIds = castThisWay != null
                ? entry.getResolutionResults().outcome(StepKind.CAST).objectIds()
                : entry.getTriggeringCardId() == null ? List.of() : List.of(entry.getTriggeringCardId());
        return gameData.stack.stream()
                .filter(spell -> spell.getCard() != null && spellIds.contains(spell.getCard().getId()))
                .findFirst()
                .filter(spell -> castThisWay == null || predicateEvaluationService.matchesCardPredicate(
                        spell.getCard(), castThisWay, null, gameData, spell.getControllerId()));
    }
}
