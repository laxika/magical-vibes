package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CostId;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AlienSymbiosis.class, FountainOfYouth.class, GrizzlyBears.class, Mountain.class})
class AlienSymbiosisTest extends BaseCardTest {

    @Test
    void enchantsCreatureWithBoostMenaceAndSymbioteSubtype() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AlienSymbiosis()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castEnchantment(player1, 0, bears.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.MENACE)).isTrue();
        assertThat(gqs.effectiveCreatureSubtypes(gd, bears)).contains(CardSubtype.SYMBIOTE);
    }

    @Test
    void canBeCastFromGraveyardByDiscardingACard() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(new AlienSymbiosis()));
        harness.setHand(player1, List.of(new Mountain()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        gs.playFlashbackSpell(gd, player1, CastRequest.forCard(0).targetId(bears.getId())
                .pay(CostPayment.handCard(CostId.RETRACE_DISCARD, 0))
                .build());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Mountain");
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.MENACE)).isTrue();
        assertThat(gqs.effectiveCreatureSubtypes(gd, bears)).contains(CardSubtype.SYMBIOTE);
    }

    @Test
    void cannotBeCastFromGraveyardWithoutDiscardingACard() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(new AlienSymbiosis()));
        harness.setHand(player1, List.of());
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> gs.playFlashbackSpell(gd, player1, 0, null, bears.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Must discard exactly 1");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(2);
    }

    @Test
    void canTargetOnlyACreature() {
        Permanent fountain = harness.addToBattlefieldAndReturn(player2, new FountainOfYouth());
        harness.setHand(player1, List.of(new AlienSymbiosis()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, fountain.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature");
    }

    @Test
    void addsSymbioteWithoutReplacingExistingTypesOrAffectingOtherCreatures() {
        Permanent enchanted = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent other = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AlienSymbiosis()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castEnchantment(player1, 0, enchanted.getId());
        harness.passBothPriorities();

        assertThat(gqs.effectiveCreatureSubtypes(gd, enchanted))
                .contains(CardSubtype.BEAR, CardSubtype.SYMBIOTE);
        assertThat(gqs.effectiveCreatureSubtypes(gd, other)).doesNotContain(CardSubtype.SYMBIOTE);
        assertThat(gqs.getEffectivePower(gd, other)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, other)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, other, Keyword.MENACE)).isFalse();
    }

    @Test
    void graveyardCastingStillRequiresTheManaCost() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(new AlienSymbiosis()));
        harness.setHand(player1, List.of(new Mountain()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> gs.playFlashbackSpell(gd, player1, CastRequest.forCard(0).targetId(bears.getId())
                .pay(CostPayment.handCard(CostId.RETRACE_DISCARD, 0)).build()))
                .isInstanceOf(IllegalStateException.class);

        harness.assertInGraveyard(player1, "Alien Symbiosis");
        harness.assertInHand(player1, "Mountain");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(1);
    }

    @Test
    void graveyardCastingCanDiscardANonlandCardAndKeepsUnselectedCards() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(new AlienSymbiosis()));
        harness.setHand(player1, List.of(new Mountain(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        gs.playFlashbackSpell(gd, player1, CastRequest.forCard(0).targetId(bears.getId())
                .pay(CostPayment.handCard(CostId.RETRACE_DISCARD, 1))
                .build());

        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertInHand(player1, "Mountain");
        harness.assertNotInHand(player1, "Grizzly Bears");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Alien Symbiosis");
    }

    @Test
    void graveyardPermissionDoesNotAllowCastingOutsideAMainPhase() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.UPKEEP);
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(new AlienSymbiosis()));
        harness.setHand(player1, List.of(new Mountain()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> gs.playFlashbackSpell(gd, player1, CastRequest.forCard(0).targetId(bears.getId())
                .pay(CostPayment.handCard(CostId.RETRACE_DISCARD, 0)).build()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Cannot cast sorcery-speed spell from a graveyard now");

        harness.assertInGraveyard(player1, "Alien Symbiosis");
        harness.assertInHand(player1, "Mountain");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(2);
    }

    @Test
    void graveyardCastWithAnIllegalTargetReturnsToGraveyardAndCanBeCastAgain() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        Permanent first = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(new AlienSymbiosis()));
        harness.setHand(player1, List.of(new Mountain(), new Mountain()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        gs.playFlashbackSpell(gd, player1, CastRequest.forCard(0).targetId(first.getId())
                .pay(CostPayment.handCard(CostId.RETRACE_DISCARD, 0))
                .build());
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        gd.playerBattlefields.get(player2.getId()).remove(first);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Alien Symbiosis");
        harness.assertNotOnBattlefield(player1, "Alien Symbiosis");
        int auraIndex = java.util.stream.IntStream.range(0, gd.playerGraveyards.get(player1.getId()).size())
                .filter(i -> gd.playerGraveyards.get(player1.getId()).get(i) instanceof AlienSymbiosis)
                .findFirst().orElseThrow();
        gs.playFlashbackSpell(gd, player1, CastRequest.forCard(auraIndex).targetId(second.getId())
                .pay(CostPayment.handCard(CostId.RETRACE_DISCARD, 0)).build());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Alien Symbiosis");
        harness.assertNotInGraveyard(player1, "Alien Symbiosis");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gqs.getEffectivePower(gd, second)).isEqualTo(3);
    }
}
