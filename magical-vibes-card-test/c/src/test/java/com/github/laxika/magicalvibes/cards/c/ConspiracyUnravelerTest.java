package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.f.FurtiveCourier;
import com.github.laxika.magicalvibes.cards.d.Doppelgang;
import com.github.laxika.magicalvibes.cards.j.JungleDelver;
import com.github.laxika.magicalvibes.cards.k.KopalaWardenOfWaves;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.t.ThaliaGuardianOfThraben;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CostId;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ConspiracyUnraveler.class, GrizzlyBears.class, FurtiveCourier.class,
        CrimestopperSprite.class, Doppelgang.class, ThaliaGuardianOfThraben.class, LightningBolt.class,
        KopalaWardenOfWaves.class, JungleDelver.class})
class ConspiracyUnravelerTest extends BaseCardTest {

    @Test
    @DisplayName("A spell can be cast by collecting evidence 10 instead of paying its mana cost")
    void mayCollectEvidenceInsteadOfPayingManaForCreatureSpells() {
        Card firstEvidence = new GrizzlyBears();
        Card secondEvidence = new GrizzlyBears();
        Card thirdEvidence = new GrizzlyBears();
        Card fourthEvidence = new GrizzlyBears();
        Card fifthEvidence = new GrizzlyBears();
        List<Card> evidence = List.of(firstEvidence, secondEvidence, thirdEvidence,
                fourthEvidence, fifthEvidence);

        harness.addToBattlefield(player1, new ConspiracyUnraveler());
        harness.setGraveyard(player1, evidence);
        Card spell = new GrizzlyBears();
        harness.setHand(player1, List.of(spell));

        castCollectingEvidence(
                () -> harness.castCreatureWithMultipleGraveyardExile(player1, 0, List.of(0, 1, 2, 3, 4)));

        assertThat(gd.stack.getLast().getAlternativeCost()).isNotNull();
        assertThat(gd.stack.getLast().isGrantedAlternativeCost()).isTrue();
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactlyInAnyOrderElementsOf(evidence);
    }

    @Test
    @DisplayName("A spell can still be cast for its mana cost")
    void canPayManaWithoutCollectingEvidence() {
        harness.addToBattlefield(player1, new ConspiracyUnraveler());
        Card evidence = new ConspiracyUnraveler();
        harness.setGraveyard(player1, List.of(evidence));
        harness.setHand(player1, List.of(new FurtiveCourier()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Furtive Courier");
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(evidence);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Evidence with a total mana value below ten can't pay")
    void cannotCollectEvidenceBelowTen() {
        harness.addToBattlefield(player1, new ConspiracyUnraveler());
        Card evidence = new ConspiracyUnraveler();
        harness.setGraveyard(player1, List.of(evidence));
        harness.setHand(player1, List.of(new FurtiveCourier()));

        assertThatThrownBy(() -> castCollectingEvidence(
                () -> harness.castCreatureWithMultipleGraveyardExile(player1, 0, List.of(0))))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(evidence);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Its alternative cost is gone once it loses its abilities")
    void cannotUseAlternativeCostAfterSourceLosesAbilities() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new ConspiracyUnraveler());
        PermanentGrants.loseAllAbilitiesUntilEndOfTurn(gd, source);
        harness.setGraveyard(player1, List.of(new ConspiracyUnraveler(), new FurtiveCourier()));
        harness.setHand(player1, List.of(new FurtiveCourier()));

        assertThatThrownBy(() -> castCollectingEvidence(
                () -> harness.castCreatureWithMultipleGraveyardExile(player1, 0, List.of(0, 1))))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("The evidence it collects doesn't also pay a spell's own collect evidence additional cost")
    void alternativeEvidenceDoesNotPaySpritesOptionalAdditionalCost() {
        harness.addToBattlefield(player1, new ConspiracyUnraveler());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new FurtiveCourier());
        List<Card> evidence = List.of(new ConspiracyUnraveler(), new FurtiveCourier());
        harness.setGraveyard(player1, evidence);
        harness.setHand(player1, List.of(new CrimestopperSprite()));

        castCollectingEvidence(() -> gs.playCard(gd, player1, CastRequest.forCard(0)
                .pay(CostPayment.graveyardCards(CostId.GRAVEYARD_EXILE, List.of(0, 1))).build()));
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        assertThat(target.isTapped()).isTrue();
        assertThat(target.getCounterCount(CounterType.STUN)).isZero();
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactlyInAnyOrderElementsOf(evidence);
    }

    @Test
    @DisplayName("A spell cast by collecting evidence can't have X above zero")
    void cannotChooseNonzeroXWithEvidenceAlternativeCost() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new ConspiracyUnraveler());
        harness.setGraveyard(player1, List.of(new ConspiracyUnraveler(), new FurtiveCourier()));
        harness.setHand(player1, List.of(new Doppelgang()));

        assertThatThrownBy(() -> castCollectingEvidence(() -> gs.playCard(gd, player1, CastRequest.forCard(0).xValue(1)
                .targetId(source.getId())
                .pay(CostPayment.graveyardCards(CostId.GRAVEYARD_EXILE, List.of(0, 1))).build())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Collecting evidence instead of the mana cost still pays a spell's cost increase")
    void evidenceAlternativeCostStillPaysCostIncrease() {
        harness.addToBattlefield(player1, new ConspiracyUnraveler());
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        List<Card> evidence = List.of(new ConspiracyUnraveler(), new FurtiveCourier());
        harness.setGraveyard(player1, evidence);
        harness.setHand(player1, List.of(new LightningBolt()));

        assertThatThrownBy(() -> castCollectingEvidence(() -> harness.castInstantWithMultipleGraveyardExile(
                player1, 0, player2.getId(), List.of(0, 1))))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactlyElementsOf(evidence);

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        castCollectingEvidence(
                () -> harness.castInstantWithMultipleGraveyardExile(player1, 0, player2.getId(), List.of(0, 1)));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactlyInAnyOrderElementsOf(evidence);
    }

    @Test
    @DisplayName("Collecting evidence instead of the mana cost still pays a tax on the spell's target")
    void evidenceAlternativeCostStillPaysTargetingTax() {
        harness.addToBattlefield(player1, new ConspiracyUnraveler());
        harness.addToBattlefield(player2, new KopalaWardenOfWaves());
        Permanent merfolk = harness.addToBattlefieldAndReturn(player2, new JungleDelver());
        harness.setGraveyard(player1, List.of(new ConspiracyUnraveler(), new FurtiveCourier()));
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> castCollectingEvidence(() -> harness.castInstantWithMultipleGraveyardExile(
                player1, 0, merfolk.getId(), List.of(0, 1))))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        castCollectingEvidence(
                () -> harness.castInstantWithMultipleGraveyardExile(player1, 0, merfolk.getId(), List.of(0, 1)));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    private void castCollectingEvidence(Runnable cast) {
        harness.castNaming(HandAlternativeCost.Source.GRANTED_COLLECT_EVIDENCE.id(), cast);
    }
}
