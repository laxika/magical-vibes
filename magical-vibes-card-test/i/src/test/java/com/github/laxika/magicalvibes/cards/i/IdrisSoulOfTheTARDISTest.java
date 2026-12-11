package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.c.ConjurersBauble;
import com.github.laxika.magicalvibes.cards.g.GrindingStation;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.MimicVat;
import com.github.laxika.magicalvibes.cards.m.MyrWelder;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.cards.r.RodOfRuin;
import com.github.laxika.magicalvibes.cards.r.RiverSong;
import com.github.laxika.magicalvibes.cards.s.SolRing;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({IdrisSoulOfTheTARDIS.class, ConjurersBauble.class, GrindingStation.class,
        RiverSong.class, SolRing.class, MyrWelder.class, RodOfRuin.class, MimicVat.class, GrizzlyBears.class,
        Shock.class})
class IdrisSoulOfTheTARDISTest extends BaseCardTest {

    @Test
    @DisplayName("Exiles artifact and gets its mana value and activated ability")
    void exilesArtifactAndGetsItsManaValueAndActivatedAbility() {
        Permanent bauble = harness.addToBattlefieldAndReturn(player1, new ConjurersBauble());
        castIdris(bauble.getId());

        Permanent idris = findPermanent(player1, "Idris, Soul of the TARDIS");
        assertThat(findPermanents(player1, "Conjurer's Bauble")).isEmpty();
        assertThat(gqs.getEffectivePower(gd, idris)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, idris)).isEqualTo(4);

        idris.setSummoningSick(false);
        var graveyardCard = new ConjurersBauble();
        harness.setGraveyard(player1, List.of(graveyardCard));
        harness.activateAbilityWithGraveyardTargets(player1, 0, 0, List.of(graveyardCard.getId()));
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Idris, Soul of the TARDIS")).isEmpty();
        assertThat(findPermanents(player1, "Conjurer's Bauble")).hasSize(1);
    }

    @Test
    @DisplayName("Gains triggered ability of exiled artifact")
    void gainsTriggeredAbilityOfExiledArtifact() {
        Permanent station = harness.addToBattlefieldAndReturn(player1, new GrindingStation());
        station.tap();
        castIdris(station.getId());
        Permanent idris = findPermanent(player1, "Idris, Soul of the TARDIS");
        idris.tap();

        harness.castFromHand(player1, new ConjurersBauble(), "{1}");
        resolveAllTriggers();

        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(idris.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Can decline the inherited untap trigger")
    void canDeclineTheInheritedUntapTrigger() {
        Permanent station = harness.addToBattlefieldAndReturn(player1, new GrindingStation());
        castIdris(station.getId());
        Permanent idris = findPermanent(player1, "Idris, Soul of the TARDIS");
        idris.tap();

        harness.castFromHand(player1, new ConjurersBauble(), "{1}");
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        assertThat(idris.isTapped()).isTrue();
    }

    @Test
    @DisplayName("The imprint trigger goes on the stack without a target")
    void imprintTriggerGoesOnTheStackWithoutATarget() {
        harness.addToBattlefield(player1, new SolRing());
        harness.castFromHand(player1, new IdrisSoulOfTheTARDIS(), "{1}{U}{R}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNull();
        assertThat(gd.stack).hasSize(1);
        StackEntry trigger = gd.stack.getFirst();
        assertThat(trigger.getCard().getName()).isEqualTo("Idris, Soul of the TARDIS");
        assertThat(trigger.getTargetId()).isNull();
        assertThat(trigger.getTargetIds()).isEmpty();
    }

    @Test
    @DisplayName("Chooses among the artifacts its controller controls as the trigger resolves")
    void choosesAmongControlledArtifactsOnResolution() {
        Permanent ring = harness.addToBattlefieldAndReturn(player1, new SolRing());
        Permanent bauble = harness.addToBattlefieldAndReturn(player1, new ConjurersBauble());
        Permanent river = harness.addToBattlefieldAndReturn(player1, new RiverSong());
        Permanent opponentRing = harness.addToBattlefieldAndReturn(player2, new SolRing());
        harness.castFromHand(player1, new IdrisSoulOfTheTARDIS(), "{1}{U}{R}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validPermanentIds())
                .containsExactlyInAnyOrder(ring.getId(), bauble.getId())
                .doesNotContain(river.getId(), opponentRing.getId(),
                        findPermanent(player1, "Idris, Soul of the TARDIS").getId());
    }

    @Test
    @DisplayName("An artifact that arrived after the trigger was put on the stack can be exiled")
    void artifactArrivingAfterTriggerCanBeExiled() {
        harness.addToBattlefield(player1, new ConjurersBauble());
        harness.castFromHand(player1, new IdrisSoulOfTheTARDIS(), "{1}{U}{R}");
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);

        Permanent ring = harness.addToBattlefieldAndReturn(player1, new SolRing());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, ring.getId());
        resolveAllTriggers();

        Permanent idris = findPermanent(player1, "Idris, Soul of the TARDIS");
        assertThat(findPermanents(player1, "Sol Ring")).isEmpty();
        assertThat(findPermanents(player1, "Conjurer's Bauble")).hasSize(1);
        assertThat(gqs.getEffectivePower(gd, idris)).isEqualTo(4);
    }

    @Test
    @DisplayName("Still exiles an artifact when the one it could have chosen earlier left before resolution")
    void stillExilesWhenEarlierArtifactLeftBeforeResolution() {
        Permanent bauble = harness.addToBattlefieldAndReturn(player1, new ConjurersBauble());
        Permanent ring = harness.addToBattlefieldAndReturn(player1, new SolRing());
        harness.castFromHand(player1, new IdrisSoulOfTheTARDIS(), "{1}{U}{R}");
        harness.passBothPriorities();

        gd.playerBattlefields.get(player1.getId()).remove(bauble);
        harness.passBothPriorities();
        resolveAllTriggers();

        Permanent idris = findPermanent(player1, "Idris, Soul of the TARDIS");
        assertThat(findPermanents(player1, "Sol Ring")).isEmpty();
        assertThat(gd.getCardsExiledByPermanent(idris.getId())).contains(ring.getCard());
        assertThat(gqs.getEffectivePower(gd, idris)).isEqualTo(4);
    }

    @Test
    @DisplayName("Rejects a nonartifact choice during resolution")
    void rejectsNonArtifactChoiceDuringResolution() {
        Permanent river = harness.addToBattlefieldAndReturn(player1, new RiverSong());
        Permanent ring = harness.addToBattlefieldAndReturn(player1, new SolRing());
        harness.addToBattlefield(player1, new ConjurersBauble());
        harness.castFromHand(player1, new IdrisSoulOfTheTARDIS(), "{1}{U}{R}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, river.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.handlePermanentChosen(player1, ring.getId());
        resolveAllTriggers();
        assertThat(findPermanents(player1, "Sol Ring")).isEmpty();
        assertThat(findPermanents(player1, "Conjurer's Bauble")).hasSize(1);
        assertThat(findPermanents(player1, "River Song")).hasSize(1);
    }

    @Test
    @DisplayName("Can enter without an artifact to exile")
    void canEnterWithoutAnArtifactToExile() {
        harness.addToBattlefield(player2, new SolRing());
        harness.castFromHand(player1, new IdrisSoulOfTheTARDIS(), "{1}{U}{R}");
        resolveAllTriggers();

        Permanent idris = findPermanent(player1, "Idris, Soul of the TARDIS");
        assertThat(gqs.getEffectivePower(gd, idris)).isEqualTo(3);
        assertThat(findPermanents(player2, "Sol Ring")).hasSize(1);
    }

    @Test
    @DisplayName("Enters with three time counters before imprint resolves")
    void entersWithThreeTimeCountersBeforeImprintResolves() {
        harness.addToBattlefield(player1, new SolRing());
        harness.castFromHand(player1, new IdrisSoulOfTheTARDIS(), "{1}{U}{R}");
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Idris, Soul of the TARDIS")
                .getCounterCount(CounterType.TIME)).isEqualTo(3);
    }

    @Test
    @DisplayName("Vanishes on third upkeep and returns the artifact")
    void vanishesOnThirdUpkeepAndReturnsTheArtifact() {
        Permanent ring = harness.addToBattlefieldAndReturn(player1, new SolRing());
        castIdris(ring.getId());
        Permanent idris = findPermanent(player1, "Idris, Soul of the TARDIS");

        advanceToUpkeep(player1);
        resolveAllTriggers();
        assertThat(idris.getCounterCount(CounterType.TIME)).isEqualTo(2);
        advanceToUpkeep(player2);
        resolveAllTriggers();
        assertThat(idris.getCounterCount(CounterType.TIME)).isEqualTo(2);
        advanceToUpkeep(player1);
        resolveAllTriggers();
        assertThat(idris.getCounterCount(CounterType.TIME)).isEqualTo(1);
        advanceToUpkeep(player1);
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Idris, Soul of the TARDIS")).isEmpty();
        harness.assertInGraveyard(player1, "Idris, Soul of the TARDIS");
        assertThat(findPermanents(player1, "Sol Ring")).hasSize(1);
    }

    @Test
    @DisplayName("Loses bonus when the imprinted card leaves exile")
    void losesBonusWhenTheImprintedCardLeavesExile() {
        SolRing card = new SolRing();
        Permanent ring = harness.addToBattlefieldAndReturn(player1, card);
        castIdris(ring.getId());
        Permanent idris = findPermanent(player1, "Idris, Soul of the TARDIS");
        assertThat(gqs.getEffectivePower(gd, idris)).isEqualTo(4);

        gd.removeFromExile(card.getId());
        harness.setGraveyard(player1, List.of(card));

        assertThat(gqs.getEffectivePower(gd, idris)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, idris)).isEqualTo(3);
    }

    @Test
    @DisplayName("Exiling an artifact token does not grant its mana value bonus")
    void exilingAnArtifactTokenDoesNotGrantItsManaValueBonus() {
        SolRing token = new SolRing();
        token.setToken(true);
        Permanent ring = harness.addToBattlefieldAndReturn(player1, token);
        castIdris(ring.getId());
        harness.runStateBasedActions();

        Permanent idris = findPermanent(player1, "Idris, Soul of the TARDIS");
        assertThat(findPermanents(player1, "Sol Ring")).isEmpty();
        assertThat(gqs.getEffectivePower(gd, idris)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, idris)).isEqualTo(3);
    }

    @Test
    @DisplayName("A card exiled by a borrowed imprint ability is not the exiled card: no abilities, no bonus")
    void cardExiledByBorrowedImprintIsNotTheExiledCard() {
        Permanent welder = harness.addToBattlefieldAndReturn(player1, new MyrWelder());
        castIdris(welder.getId());
        Permanent idris = findPermanent(player1, "Idris, Soul of the TARDIS");
        assertThat(gqs.getEffectivePower(gd, idris)).isEqualTo(6);
        idris.setSummoningSick(false);
        Card rod = new RodOfRuin();
        harness.setGraveyard(player1, new java.util.ArrayList<>(List.of(rod)));

        int idrisIndex = gd.playerBattlefields.get(player1.getId()).indexOf(idris);
        harness.activateAbility(player1, idrisIndex, 0, null, rod.getId(), Zone.GRAVEYARD);
        harness.passBothPriorities();

        assertThat(gd.getCardsExiledByPermanent(idris.getId())).contains(rod);
        assertThat(gqs.computeStaticBonus(gd, idris).grantedActivatedAbilities())
                .extracting(ActivatedAbility::getDescription)
                .containsExactly("{T}: Exile target artifact card from a graveyard.");
        assertThat(gqs.getEffectivePower(gd, idris)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, idris)).isEqualTo(6);
    }

    @Test
    @DisplayName("Mimic Vat's borrowed imprint returns only what it exiled, never Idris's exiled Vat")
    void borrowedMimicVatTriggerKeepsIdrisImprint() {
        Permanent vat = harness.addToBattlefieldAndReturn(player1, new MimicVat());
        castIdris(vat.getId());
        Permanent idris = findPermanent(player1, "Idris, Soul of the TARDIS");
        assertThat(gqs.getEffectivePower(gd, idris)).isEqualTo(6);
        Card firstBears = killOpposingBears();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.getCardsExiledByPermanent(idris.getId())).contains(vat.getCard(), firstBears);
        Card secondBears = killOpposingBears();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.getCardsExiledByPermanent(idris.getId())).contains(vat.getCard(), secondBears)
                .doesNotContain(firstBears);
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(firstBears);
        assertThat(gqs.getEffectivePower(gd, idris)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, idris)).isEqualTo(6);
    }

    @Test
    @DisplayName("Mimic Vat's borrowed abilities stay linked: the token copies the card the borrowed imprint exiled")
    void borrowedMimicVatAbilitiesStayLinked() {
        Permanent vat = harness.addToBattlefieldAndReturn(player1, new MimicVat());
        castIdris(vat.getId());
        Permanent idris = findPermanent(player1, "Idris, Soul of the TARDIS");
        killOpposingBears();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();
        idris.setSummoningSick(false);

        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(idris), null, null);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().isToken()
                        && permanent.getCard().getName().equals("Grizzly Bears"));
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getCard().getName().equals("Mimic Vat"));
    }

    private Card killOpposingBears() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, bears.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();
        return bears.getCard();
    }

    private void castIdris(java.util.UUID artifactId) {
        harness.castFromHand(player1, new IdrisSoulOfTheTARDIS(), "{1}{U}{R}");
        harness.passBothPriorities();
        harness.passBothPriorities();
        if (gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class) != null) {
            harness.handlePermanentChosen(player1, artifactId);
        }
        resolveAllTriggers();
    }
}
