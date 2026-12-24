package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({UltraMagnusTactician.class, UltraMagnusArmoredCarrier.class, GrizzlyBears.class,
        HillGiant.class, Ornithopter.class, GiantGrowth.class, Shock.class})
class UltraMagnusTacticianTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking puts an artifact creature card onto the battlefield tapped and attacking and converts at end of combat")
    void attackPutsArtifactCreatureTappedAndAttackingAndConvertsAtEndOfCombat() {
        Permanent magnus = addCreatureReady(player1, new UltraMagnusTactician());
        Ornithopter offered = new Ornithopter();
        harness.setHand(player1, List.of(offered));

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiGraveyardChoice.class);
        harness.handleMultipleCardsChosen(player1, List.of(offered.getId()));

        Permanent ornithopter = findPermanent(player1, "Ornithopter");
        assertThat(ornithopter.isTapped()).isTrue();
        assertThat(ornithopter.isAttacking()).isTrue();
        assertThat(ornithopter.getAttackTarget()).isEqualTo(player2.getId());
        assertThat(magnus.isTransformed()).isFalse();

        harness.passUntil(TurnStep.POSTCOMBAT_MAIN);

        assertThat(magnus.isTransformed()).isTrue();
        assertThat(magnus.getCard()).isInstanceOf(UltraMagnusArmoredCarrier.class);
    }

    @Test
    @DisplayName("Choosing no card does not convert Ultra Magnus")
    void decliningAttackTriggerDoesNotConvert() {
        Permanent magnus = addCreatureReady(player1, new UltraMagnusTactician());
        harness.setHand(player1, List.of(new Ornithopter()));

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of());
        harness.passUntil(TurnStep.POSTCOMBAT_MAIN);

        assertThat(magnus.isTransformed()).isFalse();
        assertThat(magnus.getCard()).isInstanceOf(UltraMagnusTactician.class);
    }

    @Test
    @DisplayName("The Armored Carrier grants indestructible but does not convert below total power 8")
    void armoredCarrierGrantsIndestructibleButDoesNotConvertBelowFormidablePower() {
        Permanent magnus = castConvertedUltraMagnus();
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(0, 1));
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, magnus, Keyword.INDESTRUCTIBLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, bears, Keyword.INDESTRUCTIBLE)).isTrue();
        assertThat(magnus.getCard()).isInstanceOf(UltraMagnusArmoredCarrier.class);
    }

    @Test
    @DisplayName("The Armored Carrier converts when attacking creatures have total power 8 or greater")
    void armoredCarrierConvertsWhenAttackingCreaturesHaveTotalPowerAtLeastEight() {
        Permanent magnus = castConvertedUltraMagnus();
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent hillGiant = addCreatureReady(player1, new HillGiant());

        declareAttackers(List.of(0, 1, 2));
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, magnus, Keyword.INDESTRUCTIBLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, bears, Keyword.INDESTRUCTIBLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, hillGiant, Keyword.INDESTRUCTIBLE)).isTrue();
        assertThat(magnus.isTransformed()).isFalse();
        assertThat(magnus.getCard()).isInstanceOf(UltraMagnusTactician.class);
    }

    @Test
    @DisplayName("Formidable checks the total power as the ability resolves, after a pump in response")
    void formidableChecksPowerAfterAResponseIncreasesIt() {
        Permanent magnus = castConvertedUltraMagnus();
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0, 1));
            harness.castAndResolveInstant(player1, 0, bears.getId());
            resolveAllTriggers();
        });

        assertThat(magnus.getCard()).isInstanceOf(UltraMagnusTactician.class);
        assertThat(gqs.hasKeyword(gd, magnus, Keyword.INDESTRUCTIBLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, bears, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    @Test
    @DisplayName("Formidable does not convert after an attacker dies in response")
    void formidableDoesNotConvertAfterAnAttackerDiesInResponse() {
        Permanent magnus = castConvertedUltraMagnus();
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new HillGiant());
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0, 1, 2));
            harness.ensurePriority(player2);
            harness.castAndResolveInstant(player2, 0, bears.getId());
            resolveAllTriggers();
        });

        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertThat(magnus.getCard()).isInstanceOf(UltraMagnusArmoredCarrier.class);
        assertThat(gqs.hasKeyword(gd, magnus, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    @Test
    @DisplayName("With no artifact creature card in hand Ultra Magnus does not convert")
    void attackWithNoArtifactCreatureInHandDoesNotConvert() {
        Permanent magnus = addCreatureReady(player1, new UltraMagnusTactician());
        harness.setHand(player1, List.of(new GrizzlyBears()));

        declareAttackers(List.of(0));
        resolveAllTriggers();
        harness.passUntil(TurnStep.POSTCOMBAT_MAIN);

        harness.assertInHand(player1, "Grizzly Bears");
        assertThat(magnus.getCard()).isInstanceOf(UltraMagnusTactician.class);
    }

    @Test
    @DisplayName("The granted indestructible excludes nonattackers and ends at end of turn")
    void indestructibleExcludesNonattackersAndExpiresAtEndOfTurn() {
        Permanent magnus = castConvertedUltraMagnus();
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent nonattacker = addCreatureReady(player1, new HillGiant());
        Permanent opponent = addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(List.of(0, 1));
        resolveAllTriggers();

        assertThat(gqs.hasKeyword(gd, magnus, Keyword.INDESTRUCTIBLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, bears, Keyword.INDESTRUCTIBLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, nonattacker, Keyword.INDESTRUCTIBLE)).isFalse();
        assertThat(gqs.hasKeyword(gd, opponent, Keyword.INDESTRUCTIBLE)).isFalse();

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of());
        harness.passUntil(TurnStep.POSTCOMBAT_MAIN);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.INDESTRUCTIBLE)).isTrue();
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.INDESTRUCTIBLE)).isFalse();
        assertThat(gqs.isCreature(gd, magnus)).isFalse();
    }

    private Permanent castConvertedUltraMagnus() {
        harness.setHand(player1, List.of(new UltraMagnusTactician()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castWithAlternateCost(player1, 0, List.of());
        harness.passBothPriorities();
        harness.passBothPriorities();
        return findPermanent(player1, "Ultra Magnus, Armored Carrier");
    }

    @Test
    @CardUsed({UltraMagnusTactician.class, Unsummon.class})
    @DisplayName("Ward counters an opponent's spell that targets it when they can't pay {2}")
    void wardCountersAnOpponentsSpell() {
        Permanent warded = harness.addToBattlefieldAndReturn(player1, new UltraMagnusTactician());
        harness.setHand(player2, List.of(new Unsummon()));
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.castInstant(player2, 0, warded.getId());
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(warded);
        harness.assertInGraveyard(player2, "Unsummon");
    }
}
