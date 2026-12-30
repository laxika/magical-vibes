package com.github.laxika.magicalvibes.cards.r;

import java.util.List;
import com.github.laxika.magicalvibes.cards.e.EkunduGriffin;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;


import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({RinoaAngelWing.class, GrizzlyBears.class, EkunduGriffin.class})
class RinoaAngelWingTest extends BaseCardTest {

    @Test
    @DisplayName("At the beginning of combat, Rinoa boosts flying creatures and grants vigilance")
    void boostsFlyingCreaturesAndGrantsVigilance() {
        addCreatureReady(player1, new RinoaAngelWing());
        Permanent flyer = addCreatureReady(player1, new EkunduGriffin());
        Permanent groundCreature = addCreatureReady(player1, new GrizzlyBears());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, flyer)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, flyer, Keyword.VIGILANCE)).isTrue();
        assertThat(gqs.getEffectivePower(gd, groundCreature)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, groundCreature, Keyword.VIGILANCE)).isFalse();
    }

    @Test
    @DisplayName("Returns one of the attacking allies that died together, and only once each turn")
    void returnsOneAttackingAllyAndIsOncePerTurn() {
        Permanent rinoa = addCreatureReady(player1, new RinoaAngelWing());
        Permanent firstAttacker = addAttacker();
        Permanent secondAttacker = addAttacker();
        Permanent nonAttacker = addCreatureReady(player1, new GrizzlyBears());
        dieTogether(firstAttacker, secondAttacker, nonAttacker);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.LibraryRevealChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.LibraryRevealChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.allCards()).extracting(Card::getId)
                .containsExactlyInAnyOrder(firstAttacker.getCard().getId(), secondAttacker.getCard().getId());

        harness.handleMultipleCardsChosen(player1, List.of(secondAttacker.getCard().getId()));

        Permanent returned = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().getId().equals(secondAttacker.getCard().getId()))
                .findFirst().orElseThrow();
        assertThat(returned.isTapped()).isTrue();
        assertThat(returned.getCounterCount(CounterType.FLYING)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, returned, Keyword.FLYING)).isTrue();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .extracting(Card::getId)
                .contains(firstAttacker.getCard().getId(), nonAttacker.getCard().getId());

        Permanent laterAttacker = addAttacker();
        dieTogether(laterAttacker);
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .extracting(Card::getId)
                .contains(laterAttacker.getCard().getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(rinoa);
    }

    @Test
    @DisplayName("Declining to return a creature leaves the once-each-turn return for a later death that turn")
    void decliningKeepsTheReturnForALaterDeath() {
        addCreatureReady(player1, new RinoaAngelWing());
        Permanent firstAttacker = addAttacker();
        dieTogether(firstAttacker);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");

        Permanent laterAttacker = addAttacker();
        dieTogether(laterAttacker);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerBattlefields.get(player1.getId())).extracting(permanent -> permanent.getCard().getId())
                .contains(laterAttacker.getCard().getId())
                .doesNotContain(firstAttacker.getCard().getId());
    }

    @Test
    @DisplayName("An attacking creature you control but don't own returns under its owner's control")
    void returnsUnderItsOwnersControl() {
        addCreatureReady(player1, new RinoaAngelWing());
        GrizzlyBears card = new GrizzlyBears();
        card.setOwnerId(player2.getId());
        Permanent stolen = addCreatureReady(player1, card);
        gd.stolenCreatures.put(stolen.getId(), player2.getId());
        stolen.setAttacking(true);
        dieTogether(stolen);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        Permanent returned = findPermanent(player2, "Grizzly Bears");
        assertThat(returned.isTapped()).isTrue();
        assertThat(returned.getCounterCount(CounterType.FLYING)).isEqualTo(1);
    }

    private Permanent addAttacker() {
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        attacker.setAttacking(true);
        return attacker;
    }

    private void dieTogether(Permanent... creatures) {
        for (Permanent creature : creatures) {
            creature.setMarkedDamage(2);
        }
        harness.runStateBasedActions();
    }
}
