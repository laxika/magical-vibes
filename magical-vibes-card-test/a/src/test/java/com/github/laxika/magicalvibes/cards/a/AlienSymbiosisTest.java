package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AlienSymbiosis.class, FountainOfYouth.class, GrizzlyBears.class, Mountain.class})
class AlienSymbiosisTest extends BaseCardTest {

    @Test
    @DisplayName("Enchanted creature gets +1/+1, has menace and is a Symbiote")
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
    @DisplayName("Can be cast from the graveyard by discarding a card")
    void canBeCastFromGraveyardByDiscardingACard() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(new AlienSymbiosis()));
        harness.setHand(player1, List.of(new Mountain()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        gs.playFlashbackSpell(gd, player1, CastRequest.forCard(0).targetId(bears.getId())
                .pay(CostPayment.handCard(CostKey.permission(0), 0))
                .build());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Mountain");
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.MENACE)).isTrue();
        assertThat(gqs.effectiveCreatureSubtypes(gd, bears)).contains(CardSubtype.SYMBIOTE);
    }

    @Test
    @DisplayName("Can't be cast from the graveyard with no card to discard")
    void cannotBeCastFromGraveyardWithoutDiscardingACard() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(new AlienSymbiosis()));
        harness.setHand(player1, List.of());
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> gs.playFlashbackSpell(gd, player1, CastRequest.forCard(0).targetId(bears.getId()).build()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Must discard exactly 1");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(2);
    }

    @Test
    @DisplayName("Can't target a noncreature permanent")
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
    @DisplayName("Enchanted creature keeps its other types and other creatures are unaffected")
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
    @DisplayName("Casting from the graveyard still requires the mana cost, and a refused cast discards nothing")
    void graveyardCastingStillRequiresTheManaCost() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(new AlienSymbiosis()));
        harness.setHand(player1, List.of(new Mountain()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> gs.playFlashbackSpell(gd, player1, CastRequest.forCard(0).targetId(bears.getId())
                .pay(CostPayment.handCard(CostKey.permission(0), 0)).build()))
                .isInstanceOf(IllegalStateException.class);

        harness.assertInGraveyard(player1, "Alien Symbiosis");
        harness.assertInHand(player1, "Mountain");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(1);
    }

    @Test
    @DisplayName("Casting from the graveyard can discard a nonland card and discards only the chosen card")
    void graveyardCastingCanDiscardANonlandCardAndKeepsUnselectedCards() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(new AlienSymbiosis()));
        harness.setHand(player1, List.of(new Mountain(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        gs.playFlashbackSpell(gd, player1, CastRequest.forCard(0).targetId(bears.getId())
                .pay(CostPayment.handCard(CostKey.permission(0), 1))
                .build());

        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertInHand(player1, "Mountain");
        harness.assertNotInHand(player1, "Grizzly Bears");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Alien Symbiosis");
    }

    @Test
    @DisplayName("Can't be cast from the graveyard outside a main phase")
    void graveyardPermissionDoesNotAllowCastingOutsideAMainPhase() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.UPKEEP);
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(new AlienSymbiosis()));
        harness.setHand(player1, List.of(new Mountain()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> gs.playFlashbackSpell(gd, player1, CastRequest.forCard(0).targetId(bears.getId())
                .pay(CostPayment.handCard(CostKey.permission(0), 0)).build()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Cannot cast sorcery-speed spell from a graveyard now");

        harness.assertInGraveyard(player1, "Alien Symbiosis");
        harness.assertInHand(player1, "Mountain");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(2);
    }

    @Test
    @DisplayName("Casting from hand doesn't discard a card")
    void castingFromHandDoesNotDiscard() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AlienSymbiosis(), new Mountain()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castEnchantment(player1, 0, bears.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Alien Symbiosis");
        harness.assertInHand(player1, "Mountain");
        harness.assertNotInGraveyard(player1, "Mountain");
    }

    @Test
    @DisplayName("The creature loses the bonus, menace and the Symbiote type when the Aura leaves the battlefield")
    void effectsEndWhenAuraLeavesTheBattlefield() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AlienSymbiosis()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castEnchantment(player1, 0, bears.getId());
        harness.passBothPriorities();
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(3);

        Permanent aura = findPermanent(player1, "Alien Symbiosis");
        harness.inMutationScope(() -> harness.departures().toGraveyard(gd, aura));

        harness.assertInGraveyard(player1, "Alien Symbiosis");
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.MENACE)).isFalse();
        assertThat(gqs.effectiveCreatureSubtypes(gd, bears))
                .contains(CardSubtype.BEAR)
                .doesNotContain(CardSubtype.SYMBIOTE);
    }

    @Test
    @DisplayName("A graveyard cast with an illegal target returns to the graveyard and can be cast again")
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
                .pay(CostPayment.handCard(CostKey.permission(0), 0))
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
                .pay(CostPayment.handCard(CostKey.permission(0), 0)).build());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Alien Symbiosis");
        harness.assertNotInGraveyard(player1, "Alien Symbiosis");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gqs.getEffectivePower(gd, second)).isEqualTo(3);
    }
}
