package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.Duration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("scryfall")
@DisplayName("The Easy AI casts from the graveyard, exile and the top of a library")
class EasyAiZoneCastTest extends ZoneCastAiTestSupport {

    @Override
    protected AiDecisionEngine createAi() {
        return new EasyAiDecisionEngine(gd.id, player1, harness.getGameRegistry(), harness.getGameService(),
                harness.getGameQueryService(), harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(),
                harness.getCastingPermissionService(), harness.getTargetValidationService(),
                harness.getTargetLegalityService());
    }

    @Test
    @DisplayName("Uses a permission that ends this turn before an equal card in hand, and one that stays after it")
    void usesAPermissionThatEndsFirst() {
        HillGiant inHand = new HillGiant();
        HillGiant exiled = new HillGiant();
        harness.setHand(player1, List.of(inHand));
        lands(4, Mountain::new);
        mayPlayFromExile(exiled, Duration.PERMANENT);
        act();
        assertThat(cardsOnStack()).containsExactly(inHand.getId());

        gd.stack.clear();
        gd.playerBattlefields.get(player1.getId()).forEach(Permanent::untap);
        HillGiant thisTurn = new HillGiant();
        harness.setHand(player1, List.of(new HillGiant()));
        mayPlayFromExile(thisTurn, Duration.UNTIL_END_OF_TURN);
        turnTo(TurnStep.POSTCOMBAT_MAIN);
        act();
        assertThat(cardsOnStack()).containsExactly(thisTurn.getId());
    }
}
