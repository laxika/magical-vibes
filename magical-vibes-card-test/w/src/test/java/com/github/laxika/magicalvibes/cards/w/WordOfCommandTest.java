package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.b.Blaze;
import com.github.laxika.magicalvibes.cards.m.MoxJet;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.cards.a.AngelicChorus;
import com.github.laxika.magicalvibes.cards.d.DarkRitual;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LeylineOfTheVoid;
import com.github.laxika.magicalvibes.cards.l.LichsDuelMastery;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.m.MutagenicGrowth;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.t.TeferiTimeRaveler;
import com.github.laxika.magicalvibes.model.CounterType;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({WordOfCommand.class, DarkRitual.class, Forest.class, LlanowarElves.class})
class WordOfCommandTest extends BaseCardTest {

    @Test
    @DisplayName("Its caster chooses a card from the opponent's hand, which that player casts under their control")
    void choosesAndCastsAHandCardUnderControl() {
        WordOfCommand wordOfCommand = new WordOfCommand();
        DarkRitual darkRitual = new DarkRitual();
        harness.setHand(player1, List.of(wordOfCommand));
        harness.setHand(player2, List.of(darkRitual));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player2, ManaColor.BLACK, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());

        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.HandCardPick.class);
        harness.handleCardChosen(player1, 0);
        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.MayAbilityChoice.class);

        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.BLACK)).isEqualTo(3);
        assertThat(gd.mindControllerPlayerId()).isNull();
        assertThat(gd.mindControlledPlayerId()).isNull();
        assertThat(gd.pendingEffectResolutionEntry).isNull();
    }

    @Test
    @DisplayName("While the card is played only mana abilities of lands its player controls may be activated")
    void onlyAllowsManaFromControlledLandsWhilePlayingTheCard() {
        harness.setHand(player1, List.of(new WordOfCommand()));
        harness.setHand(player2, List.of(new LlanowarElves()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addToBattlefield(player2, new Forest());
        harness.addToBattlefield(player2, new LlanowarElves());

        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.handleCardChosen(player1, 0);

        assertThatThrownBy(() -> gs.tapPermanent(gd, player1, 1, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Only mana abilities of lands you control");

        gs.tapPermanent(gd, player1, 0, null);
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("The chosen card can't be declined while its player's lands could pay for it")
    void cannotDeclineToPlayAnAffordableChosenCard() {
        harness.setHand(player1, List.of(new WordOfCommand()));
        harness.setHand(player2, List.of(new DarkRitual()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player2, ManaColor.BLACK, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.handleCardChosen(player1, 0);

        assertThatThrownBy(() -> harness.handleMayAbilityChosen(player1, false))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A creature card is cast during another player's turn, ignoring its timing")
    void castsCreatureDuringTheOtherPlayersTurn() {
        LlanowarElves elves = new LlanowarElves();
        harness.setHand(player1, List.of(new WordOfCommand()));
        harness.setHand(player2, List.of(elves));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player2, ManaColor.GREEN, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.handleCardChosen(player1, 0);
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player2.getId())).doesNotContain(elves);
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(elves.getId()));
    }

    @Test
    @DisplayName("A chosen land is played during its player's own turn though Word of Command is on the stack")
    void playsChosenLandDuringItsPlayersTurn() {
        Forest forest = new Forest();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new WordOfCommand()));
        harness.setHand(player2, List.of(forest));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.handleCardChosen(player1, 0);
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player2.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(forest.getId()));
    }

    @Test
    @DisplayName("A chosen land isn't played when it isn't its player's turn")
    void doesNotPlayChosenLandOnAnotherPlayersTurn() {
        Forest forest = new Forest();
        harness.setHand(player1, List.of(new WordOfCommand()));
        harness.setHand(player2, List.of(forest));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.handleCardChosen(player1, 0);
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice) {
            harness.handleMayAbilityChosen(player1, true);
        }
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player2.getId())).contains(forest);
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(permanent -> permanent.getCard().getId().equals(forest.getId()));
    }

    @Test
    @DisplayName("Control of the player ends once the chosen card is cast")
    void releasesControlWhileTheChosenSpellWaitsOnTheStack() {
        DarkRitual ritual = new DarkRitual();
        harness.setHand(player1, List.of(new WordOfCommand()));
        harness.setHand(player2, List.of(ritual));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player2, ManaColor.BLACK, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.handleCardChosen(player1, 0);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getId().equals(ritual.getId()));
        assertThat(gd.mindControllerPlayerId()).isNull();
        assertThat(gd.mindControlledPlayerId()).isNull();
        resolveAllTriggers();
    }

    @Test
    @DisplayName("A land's mana that can't be spent on the chosen card can't be made")
    void cannotActivateLandManaThatCannotBeSpentOnTheChosenCard() {
        harness.setHand(player1, List.of(new WordOfCommand()));
        harness.setHand(player2, List.of(new DarkRitual()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.addToBattlefield(player2, new Forest());

        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.handleCardChosen(player1, 0);

        assertThatThrownBy(() -> gs.tapPermanent(gd, player1, 0, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.GREEN)).isZero();
    }

    @Test
    @DisplayName("With an empty hand it finishes without a choice or player control")
    void emptyHandFinishesWithoutAChoiceOrPlayerControl() {
        harness.setHand(player1, List.of(new WordOfCommand()));
        harness.setHand(player2, List.of());
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castAndResolveInstant(player1, 0, player2.getId());

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.mindControllerPlayerId()).isNull();
        assertThat(gd.mindControlledPlayerId()).isNull();
        assertThat(gd.pendingEffectResolutionEntry).isNull();
    }

    @Test
    @DisplayName("Can target only an opponent")
    void canTargetOnlyAnOpponent() {
        harness.setHand(player1, List.of(new WordOfCommand()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, player1.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @CardUsed({Swamp.class})
    @DisplayName("Accepted with its mana untapped, the card's payment step can't leave it uncast while its lands could pay")
    void paymentStepMustPayWhileLandsCould() {
        DarkRitual ritual = new DarkRitual();
        harness.setHand(player1, List.of(new WordOfCommand()));
        harness.setHand(player2, List.of(ritual));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addToBattlefield(player2, new Swamp());

        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.handleCardChosen(player1, 0);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly(CastAnnouncer.PAY);
        gs.tapPermanent(gd, player1, 0, null);
        harness.handleListChoice(player1, CastAnnouncer.PAY);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getId().equals(ritual.getId()));
        assertThat(gd.mindControlledPlayerId()).isNull();
        resolveAllTriggers();
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.BLACK)).isEqualTo(3);
    }

    @Test
    @DisplayName("At the card's payment step only mana abilities of lands its player controls may be activated")
    void paymentStepTakesOnlyLandMana() {
        harness.setHand(player1, List.of(new WordOfCommand()));
        harness.setHand(player2, List.of(new LlanowarElves()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addToBattlefield(player2, new Forest());
        addCreatureReady(player2, new LlanowarElves());

        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.handleCardChosen(player1, 0);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNotNull();
        assertThatThrownBy(() -> gs.tapPermanent(gd, player1, 1, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Only mana abilities of lands you control");
        gs.tapPermanent(gd, player1, 0, null);
        harness.handleListChoice(player1, CastAnnouncer.PAY);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getName().equals("Llanowar Elves"));
    }

    @Test
    @CardUsed({MoxJet.class})
    @DisplayName("An artifact's mana doesn't make the card playable, so it may be declined")
    void artifactManaDoesNotForceThePlay() {
        DarkRitual ritual = new DarkRitual();
        harness.setHand(player1, List.of(new WordOfCommand()));
        harness.setHand(player2, List.of(ritual));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addToBattlefield(player2, new MoxJet());

        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.handleCardChosen(player1, 0);
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerHands.get(player2.getId())).contains(ritual);
        assertThat(gd.mindControlledPlayerId()).isNull();
        assertThat(gd.pendingEffectResolutionEntry).isNull();
    }

    @Test
    @CardUsed({Blaze.class, Mountain.class})
    @DisplayName("A chosen X spell's X is capped by what its player's lands could pay")
    void xIsCappedByLandMana() {
        harness.setHand(player1, List.of(new WordOfCommand()));
        harness.setHand(player2, List.of(new Blaze()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addToBattlefield(player2, new Mountain());
        harness.addToBattlefield(player2, new Mountain());
        addCreatureReady(player2, new LlanowarElves());

        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.handleCardChosen(player1, 0);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class).maxValue()).isEqualTo(1);
    }

    @Test
    @DisplayName("A chosen card its player can't pay for isn't cast, stays in hand, and Word of Command finishes")
    void unpayableCardStaysInHand() {
        DarkRitual ritual = new DarkRitual();
        harness.setHand(player1, List.of(new WordOfCommand()));
        harness.setHand(player2, List.of(ritual));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.handleCardChosen(player1, 0);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack).noneMatch(entry -> entry.getCard() == ritual);
        assertThat(gd.playerHands.get(player2.getId())).contains(ritual);
        assertThat(gd.mindControlledPlayerId()).isNull();
        assertThat(gd.pendingEffectResolutionEntry).isNull();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @CardUsed({WearTear.class, FountainOfYouth.class, AngelicChorus.class})
    @DisplayName("A chosen split card is cast as the half chosen with its target, fuse included since it is in hand")
    void castsChosenSplitCardAsTheChosenHalf() {
        WearTear wearTear = new WearTear();
        harness.setHand(player1, List.of(new WordOfCommand()));
        harness.setHand(player2, List.of(wearTear));
        harness.addToBattlefield(player1, new FountainOfYouth());
        harness.addToBattlefield(player1, new AngelicChorus());
        UUID fountainId = harness.getPermanentId(player1, "Fountain of Youth");
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.handleCardChosen(player1, 0);
        harness.handleMayAbilityChosen(player1, true);

        // The card is played from its owner's hand, so fuse is offered (CR 702.102a).
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly("Wear — Destroy target artifact", "Tear — Destroy target enchantment",
                        "Fuse — Wear and then Tear");
        harness.handleListChoice(player1, "Wear — Destroy target artifact");
        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getId().equals(wearTear.getId()));
        harness.handlePermanentChosen(player1, fountainId);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getName().equals("Wear"));
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.WHITE)).isEqualTo(1);
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Fountain of Youth");
        harness.assertOnBattlefield(player1, "Angelic Chorus");
        assertThat(gd.mindControlledPlayerId()).isNull();
    }

    @Test
    @CardUsed({TeferiTimeRaveler.class, Shock.class})
    @DisplayName("Under its caster's Teferi, Time Raveler the chosen spell can't be cast, and it stays in its owner's hand")
    void teferiStopsTheChosenCardBeingCast() {
        harness.addToBattlefieldAndReturn(player1, new TeferiTimeRaveler()).setCounterCount(CounterType.LOYALTY, 4);
        Shock shock = new Shock();
        harness.setHand(player1, List.of(new WordOfCommand()));
        harness.setHand(player2, List.of(shock));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.handleCardChosen(player1, 0);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNull();
        assertThat(gd.stack).noneMatch(entry -> entry.getCard() == shock);
        assertThat(gd.playerHands.get(player2.getId())).contains(shock);
    }

    @Test
    @CardUsed({MutagenicGrowth.class, GrizzlyBears.class, LichsDuelMastery.class, WheelOfSunAndMoon.class,
            LeylineOfTheVoid.class})
    @DisplayName("A chosen spell whose life payment sacrifices its owner's Mastery asks that sacrifice before paying, then is cast under control")
    void chosenSpellAsksTheMasterySacrificeBeforePayingLife() {
        MutagenicGrowth growth = new MutagenicGrowth();
        harness.setHand(player1, List.of(new WordOfCommand()));
        harness.setHand(player2, List.of(growth));
        harness.addMana(player1, ManaColor.BLACK, 2);
        Permanent mastery = harness.addToBattlefieldAndReturn(player2, new LichsDuelMastery());
        harness.addToBattlefieldAndReturn(player2, new WheelOfSunAndMoon()).setAttachedTo(player2.getId());
        harness.addToBattlefield(player1, new LeylineOfTheVoid());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());

        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.handleCardChosen(player1, 0);
        harness.handleMayAbilityChosen(player1, true);
        harness.handleXValueChosen(player1, 1);
        harness.handlePermanentChosen(player1, bears.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNotNull();
        harness.assertLife(player2, 20);
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(growth);
        harness.handleListChoice(player1, "Exile it");

        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(mastery.getCard());
        harness.assertLife(player2, 20);
        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getId().equals(growth.getId()));
        assertThat(gd.mindControlledPlayerId()).isNull();
        resolveAllTriggers();
        assertThat(gd.playerHands.get(player2.getId())).doesNotContain(growth);
    }
}
