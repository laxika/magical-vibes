package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.cards.f.FlameJab;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.i.IntoThePit;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.l.LunarchVeteran;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.v.VoraciousTyphon;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.Duration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("scryfall")
@DisplayName("The Medium AI casts from the graveyard, exile and the top of a library")
class MediumAiZoneCastTest extends ZoneCastAiTestSupport {

    @Override
    protected AiDecisionEngine createAi() {
        return new MediumAiDecisionEngine(gd.id, player1, harness.getGameRegistry(), harness.getGameService(),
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

    @Test
    @DisplayName("Discards a spare land to cast a card with retrace")
    void retraces() {
        lands(1, Mountain::new);
        FlameJab flameJab = new FlameJab();
        harness.setGraveyard(player1, List.of(flameJab));
        Mountain spare = new Mountain();
        harness.setHand(player1, List.of(new Mountain(), spare));
        harness.addToBattlefield(player2, new LlanowarElves());

        act();
        turnTo(TurnStep.POSTCOMBAT_MAIN);
        act();

        assertThat(cardsOnStack()).containsExactly(flameJab.getId());
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(spare);
    }

    @Test
    @DisplayName("Exiles other graveyard cards to cast a card with escape")
    void escapes() {
        lands(7, Forest::new);
        VoraciousTyphon typhon = new VoraciousTyphon();
        harness.setGraveyard(player1, List.of(typhon, new Forest(), new Forest(), new Forest(), new Forest(),
                new Forest()));

        act();

        assertThat(cardsOnStack()).containsExactly(typhon.getId());
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Sacrifices a permanent to cast the top card of its library only when that card is worth more")
    void weighsThePermanentItSacrifices() {
        harness.addToBattlefield(player1, new IntoThePit());
        lands(5, Plains::new);
        lands(1, Forest::new);
        harness.setLibrary(player1, List.of(new LlanowarElves(), new Forest()));

        act();
        assertThat(gd.stack).isEmpty();

        turnTo(TurnStep.POSTCOMBAT_MAIN);
        SerraAngel angel = new SerraAngel();
        harness.setLibrary(player1, List.of(angel, new Forest()));
        act();
        assertThat(cardsOnStack()).containsExactly(angel.getId());
    }

    @Test
    @DisplayName("Casts the back face of a card with disturb")
    void disturbs() {
        lands(2, Plains::new);
        LunarchVeteran veteran = new LunarchVeteran();
        harness.setGraveyard(player1, List.of(veteran));

        act();

        assertThat(cardsOnStack()).containsExactly(veteran.getId());
    }

    @Test
    @DisplayName("Casts an instant in its last main phase when the permission ends this turn, out of its window")
    void castsAnInstantBeforeItsPermissionEnds() {
        lands(1, Mountain::new);
        Shock shock = new Shock();
        mayPlayFromExile(shock, Duration.PERMANENT);
        act();
        assertThat(gd.stack).isEmpty();

        turnTo(TurnStep.POSTCOMBAT_MAIN);
        gd.grantExilePlayPermission(shock.getId(), player1.getId(), Duration.UNTIL_END_OF_TURN);
        act();
        assertThat(cardsOnStack()).containsExactly(shock.getId());
    }
}
