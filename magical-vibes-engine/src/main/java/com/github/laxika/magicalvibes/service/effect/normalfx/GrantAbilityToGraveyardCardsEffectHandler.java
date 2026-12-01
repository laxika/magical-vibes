package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantAbilityToGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantedCardAbilityEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService.LocatedCard;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Resolves {@link GrantAbilityToGraveyardCardsEffect} as a one-shot grant: each graveyard card its subject names as it
 * resolves (CR 611.2c) gains the ability until end of turn, as a floating effect on the card that also ends as the card
 * leaves the graveyard (CR 400.7). A flashback granted while graveyard cards have lost all abilities has the later
 * timestamp, so it survives that loss (CR 613.7). A card with no mana cost gains no embalm at its mana cost.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GrantAbilityToGraveyardCardsEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return GrantAbilityToGraveyardCardsEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var grant = (GrantAbilityToGraveyardCardsEffect) effect;
        GrantedCardAbilityEffect.Ability ability = grant.ability();
        boolean despiteLostAbilities = ability == GrantedCardAbilityEffect.Ability.FLASHBACK
                && gameQueryService.graveyardCardsHaveLostAllAbilities(gameData);
        List<LocatedCard> granted = new ArrayList<>();
        for (LocatedCard located : subjectResolutionService.locatedCards(gameData, entry, grant, grant.cards())) {
            if (located.zone() != Zone.GRAVEYARD) {
                continue;
            }
            String manaCost = gameData.baseManaCostOf(located.card());
            if (ability == GrantedCardAbilityEffect.Ability.EMBALM && grant.cost() == null
                    && (manaCost == null || manaCost.isBlank())) {
                continue;
            }
            gameData.addCardEffect(entry, new GrantedCardAbilityEffect(ability, grant.cost(),
                            grant.withoutPayingManaCost(), despiteLostAbilities),
                    located.card().getId(), Zone.GRAVEYARD, Duration.UNTIL_END_OF_TURN);
            granted.add(located);
        }

        if (grant.cards().declaresTarget() && granted.size() == 1) {
            gameLogService.append(gameData, GameLog.cardTextCard(entry.getCard(),
                    " grants " + grant.abilityName() + " to ", granted.getFirst().card(), " until end of turn."));
        } else {
            gameLogService.append(gameData, GameLog.builder().card(entry.getCard())
                    .text(" grants " + grant.abilityName() + " to " + granted.size()
                            + " card(s) in graveyard until end of turn.")
                    .build());
        }
        log.info("Game {} - {} grants {} to {} graveyard card(s)", gameData.id, entry.getCard().getName(),
                grant.abilityName(), granted.size());
    }
}
