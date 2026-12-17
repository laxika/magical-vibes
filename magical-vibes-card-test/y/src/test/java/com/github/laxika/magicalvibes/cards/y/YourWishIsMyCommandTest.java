package com.github.laxika.magicalvibes.cards.y;

import com.github.laxika.magicalvibes.cards.b.BrazenBorrower;
import com.github.laxika.magicalvibes.cards.c.CruxOfFate;
import com.github.laxika.magicalvibes.cards.a.AngelicChorus;
import com.github.laxika.magicalvibes.cards.f.Fling;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.g.GorillaWarCry;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.j.Jadzi;
import com.github.laxika.magicalvibes.cards.m.MemorysJourney;
import com.github.laxika.magicalvibes.cards.m.MindSpring;
import com.github.laxika.magicalvibes.cards.m.MorbidPlunder;
import com.github.laxika.magicalvibes.cards.o.OjutaisCommand;
import com.github.laxika.magicalvibes.cards.o.Opt;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.SupplyDemand;
import com.github.laxika.magicalvibes.cards.w.WearTear;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import com.github.laxika.magicalvibes.cards.t.TeferiTimeRaveler;
import com.github.laxika.magicalvibes.model.CounterType;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({YourWishIsMyCommand.class, Opt.class, GrizzlyBears.class, Forest.class,
        CruxOfFate.class, MindSpring.class, Fling.class, Shock.class, OjutaisCommand.class})
class YourWishIsMyCommandTest extends BaseCardTest {

    @Test
    @DisplayName("Offers only the instant and sorcery cards of the sideboard")
    void offersOnlyInstantAndSorcerySideboardCards() {
        Card instant = new Opt();
        Card creature = new GrizzlyBears();
        Card land = new Forest();
        gd.playerSideboards.put(player1.getId(), new ArrayList<>(List.of(instant, creature, land)));

        castWish();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(gd.pendingMayAbilities).singleElement().satisfies(ability ->
                assertThat(ability.targetCardId()).isEqualTo(instant.getId()));
        assertThat(gd.playerSideboards.get(player1.getId())).containsExactly(instant, creature, land);
    }

    @Test
    @DisplayName("Casting an offered instant pays its mana cost")
    void acceptsAnInstantAndCastsItForItsNormalCost() {
        Card instant = new Opt();
        gd.playerSideboards.put(player1.getId(), new ArrayList<>(List.of(instant)));

        castWish();
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerSideboards.get(player1.getId())).isEmpty();
        assertThat(gd.mayPlayFromOutsideGame(instant.getId())).isFalse();
        assertThat(gd.stack.getLast().getCard()).isSameAs(instant);
        assertThat(gd.stack.getLast().getSourceZone()).isEqualTo(Zone.OUTSIDE_GAME);
    }

    @Test
    @DisplayName("A declined card stays in the sideboard")
    void decliningLeavesTheSideboardCardOutsideTheGame() {
        Card instant = new Opt();
        gd.playerSideboards.put(player1.getId(), new ArrayList<>(List.of(instant)));

        castWish();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerSideboards.get(player1.getId())).containsExactly(instant);
        assertThat(gd.mayPlayFromOutsideGame(instant.getId())).isFalse();
    }

    @Test
    @DisplayName("An instant whose mana cost can't be paid isn't cast")
    void cannotCastAnInstantWithoutPayingItsManaCost() {
        Card instant = new Opt();
        gd.playerSideboards.put(player1.getId(), new ArrayList<>(List.of(instant)));

        castWish();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerSideboards.get(player1.getId())).containsExactly(instant);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.mayPlayFromOutsideGame(instant.getId())).isFalse();
    }

    @Test
    @DisplayName("Declining one offered card still lets the next one be cast")
    void canDeclineTheFirstEligibleCardAndCastOnlyTheSecond() {
        Card first = new Opt();
        Card second = new Opt();
        gd.playerSideboards.put(player1.getId(), new ArrayList<>(List.of(first, second)));

        castWish();
        harness.handleMayAbilityChosen(player1, false);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerSideboards.get(player1.getId())).containsExactly(first);
        assertThat(gd.stack).singleElement().satisfies(entry ->
                assertThat(entry.getCard()).isSameAs(second));
        assertThat(gd.pendingMayAbilities).isEmpty();
    }

    @Test
    @DisplayName("An empty sideboard offers nothing to cast")
    void emptySideboardLeavesNoCastOffer() {
        gd.playerSideboards.put(player1.getId(), new ArrayList<>());

        castWish();

        assertThat(gd.pendingMayAbilities).isEmpty();
        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Your Wish Is My Command");
    }

    @Test
    @DisplayName("A modal spell may choose one more mode, still paying its mana cost")
    void choosingAnAdditionalModeStillPaysManaAndRemovesTheSideboardCard() {
        Card spell = new CruxOfFate();
        gd.playerSideboards.put(player1.getId(), new ArrayList<>(List.of(spell)));

        castWish();
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.handleMayAbilityChosen(player1, true);
        harness.handleListChoice(player1, "Destroy all Dragon creatures");
        harness.handleListChoice(player1, "Destroy all non-Dragon creatures");

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.playerSideboards.get(player1.getId())).isEmpty();
        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard().getId()).isEqualTo(spell.getId());
            assertThat(entry.getSourceZone()).isEqualTo(Zone.OUTSIDE_GAME);
        });
    }

    @Test
    @DisplayName("A modal spell whose mana cost can't be paid stays in the sideboard once its modes are chosen")
    void choosingOnlyTheNormalModeStillRequiresPayingMana() {
        Card spell = new CruxOfFate();
        gd.playerSideboards.put(player1.getId(), new ArrayList<>(List.of(spell)));

        castWish();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleListChoice(player1, "Destroy all Dragon creatures");
        harness.handleListChoice(player1, "Done");

        assertThat(gd.playerSideboards.get(player1.getId())).containsExactly(spell);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.mayPlayFromOutsideGame(spell.getId())).isFalse();
    }

    @Test
    @DisplayName("A spell choosing two modes is cast from outside the game for its mana cost")
    void choosingTwoNormalModesStillPaysManaAndUsesTheSideboardZone() {
        Card spell = new OjutaisCommand();
        gd.playerSideboards.put(player1.getId(), new ArrayList<>(List.of(spell)));
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setLife(player1, 20);

        castWish();
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.handleMayAbilityChosen(player1, true);
        harness.handleListChoice(player1, "You gain 4 life");
        harness.handleListChoice(player1, "Draw a card");

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.playerSideboards.get(player1.getId())).isEmpty();
        assertThat(gd.stack).singleElement().satisfies(entry ->
                assertThat(entry.getSourceZone()).isEqualTo(Zone.OUTSIDE_GAME));
        harness.passBothPriorities();
        harness.assertLife(player1, 24);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("A sideboard spell with {X} is cast for a chosen nonzero X")
    void canChooseAndPayANonzeroXForASideboardSpell() {
        Card spell = new MindSpring();
        gd.playerSideboards.put(player1.getId(), new ArrayList<>(List.of(spell)));
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));

        castWish();
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.XValueChoice.class);
        harness.handleXValueChosen(player1, 2);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.playerSideboards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("A sideboard spell's mandatory sacrifice cost is paid")
    void canPayAMandatoryCreatureSacrificeForASideboardSpell() {
        Card spell = new Fling();
        var creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        gd.playerSideboards.put(player1.getId(), new ArrayList<>(List.of(spell)));
        harness.setLife(player2, 20);

        castWish();
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player2.getId());

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, creature.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertThat(gd.playerSideboards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("A cast that fails leaves no permission to cast the card later")
    void unsuccessfulTargetedCastDoesNotGrantPermissionToCastLater() {
        Card spell = new Shock();
        gd.playerSideboards.put(player1.getId(), new ArrayList<>(List.of(spell)));

        castWish();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player2.getId());

        assertThat(gd.playerSideboards.get(player1.getId())).containsExactly(spell);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.mayPlayFromOutsideGame(spell.getId())).isFalse();
    }

    @Test
    @CardUsed({Jadzi.class})
    @DisplayName("A modal double-faced card whose back face is a sorcery is offered and cast as that face")
    void castsSideboardModalDoubleFacedCardAsItsSorceryBackFace() {
        Card jadzi = new Jadzi();
        gd.playerSideboards.put(player1.getId(), new ArrayList<>(List.of(jadzi)));

        castWish();
        assertThat(gd.pendingMayAbilities).singleElement().satisfies(ability ->
                assertThat(ability.targetCardId()).isEqualTo(jadzi.getId()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.playerSideboards.get(player1.getId())).isEmpty();
        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard().getName()).isEqualTo("Journey to the Oracle");
            assertThat(entry.getPhysicalCard()).isSameAs(jadzi);
            assertThat(entry.getSourceZone()).isEqualTo(Zone.OUTSIDE_GAME);
        });
    }

    @Test
    @CardUsed(MorbidPlunder.class)
    @DisplayName("A spell with graveyard targets has them chosen before its mana is paid")
    void sideboardSpellChoosesGraveyardTargetsBeforePaying() {
        Card plunder = new MorbidPlunder();
        Card graveyardBears = new GrizzlyBears();
        gd.playerSideboards.put(player1.getId(), new ArrayList<>(List.of(plunder)));
        harness.setGraveyard(player1, List.of(graveyardBears));

        castWish();
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.handleMayAbilityChosen(player1, true);

        // Its targets are chosen before its mana cost is paid (CR 601.2c, 601.2h).
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class).validCardIds())
                .containsExactly(graveyardBears.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(3);

        harness.handleMultipleCardsChosen(player1, List.of(graveyardBears.getId()));
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isZero();
        assertThat(gd.playerSideboards.get(player1.getId())).isEmpty();
        assertThat(gd.stack.getLast().getCard()).isSameAs(plunder);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).contains(graveyardBears);
    }

    @Test
    @CardUsed(MorbidPlunder.class)
    @DisplayName("A spell with graveyard targets that can't be paid once they are chosen stays outside the game")
    void sideboardSpellWithGraveyardTargetsThatCannotBePaidStaysOutside() {
        Card plunder = new MorbidPlunder();
        Card graveyardBears = new GrizzlyBears();
        gd.playerSideboards.put(player1.getId(), new ArrayList<>(List.of(plunder)));
        harness.setGraveyard(player1, List.of(graveyardBears));

        castWish();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMultipleCardsChosen(player1, List.of(graveyardBears.getId()));

        assertThat(gd.playerSideboards.get(player1.getId())).containsExactly(plunder);
        assertThat(gd.mayPlayFromOutsideGame(plunder.getId())).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(graveyardBears);
    }

    @Test
    @CardUsed(MemorysJourney.class)
    @DisplayName("A spell targeting a player and graveyard cards has them all chosen before its mana is paid")
    void sideboardSpellChoosesPlayerAndGraveyardTargetsBeforePaying() {
        Card journey = new MemorysJourney();
        Card graveyardBears = new GrizzlyBears();
        gd.playerSideboards.put(player1.getId(), new ArrayList<>(List.of(journey)));
        harness.setGraveyard(player1, List.of(graveyardBears));

        castWish();
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player1.getId());

        // Its targets are chosen before its mana cost is paid (CR 601.2c, 601.2h).
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class).validCardIds())
                .containsExactly(graveyardBears.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(2);

        harness.handleMultipleCardsChosen(player1, List.of(graveyardBears.getId()));
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isZero();
        assertThat(gd.stack.getLast().getCard()).isSameAs(journey);
    }

    @Test
    @DisplayName("An adventurer card is cast as its instant Adventure, the only part that is an instant or sorcery")
    @CardUsed(BrazenBorrower.class)
    void castsAnAdventurerCardAsItsInstantAdventure() {
        Card borrower = new BrazenBorrower();
        gd.playerSideboards.put(player1.getId(), new ArrayList<>(List.of(borrower)));
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        castWish();
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.handleMayAbilityChosen(player1, true);
        // Cast as an Adventure, only Petty Theft's characteristics are evaluated (CR 716.3a).
        harness.handlePermanentChosen(player1, bears.getId());

        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getPhysicalCard()).isSameAs(borrower);
            assertThat(entry.isCastWithAdventure()).isTrue();
            assertThat(entry.getSourceZone()).isEqualTo(Zone.OUTSIDE_GAME);
        });
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(borrower);
    }

    private void castWish() {
        harness.castFromHand(player1, new YourWishIsMyCommand(), "{1}{U}");
        harness.passBothPriorities();
    }
    @Test
    @CardUsed({WearTear.class, FountainOfYouth.class, AngelicChorus.class})
    @DisplayName("A split card is cast as one half it can pay for, paying only that half's cost")
    void castsSplitCardAsOneHalfForItsCost() {
        WearTear wearTear = new WearTear();
        gd.playerSideboards.put(player1.getId(), new ArrayList<>(List.of(wearTear)));
        harness.addToBattlefield(player2, new FountainOfYouth());
        harness.addToBattlefield(player2, new AngelicChorus());
        UUID fountainId = harness.getPermanentId(player2, "Fountain of Youth");

        castWish();
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.handleMayAbilityChosen(player1, true);

        // Tear's {W} can't be paid, and fuse applies only from a hand (CR 702.102a), so Wear is cast without a
        // question.
        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getId().equals(wearTear.getId()));
        harness.handlePermanentChosen(player1, fountainId);

        assertThat(gd.stack.getLast().getCard().getName()).isEqualTo("Wear");
        assertThat(gd.stack.getLast().getSourceZone()).isEqualTo(Zone.OUTSIDE_GAME);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.playerSideboards.get(player1.getId())).isEmpty();
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Fountain of Youth");
        harness.assertOnBattlefield(player2, "Angelic Chorus");
    }

    @Test
    @CardUsed({WearTear.class, FountainOfYouth.class})
    @DisplayName("Only a half whose cost can be paid is offered, and with none the card stays outside the game")
    void unpayableSplitHalvesAreNotOffered() {
        WearTear wearTear = new WearTear();
        gd.playerSideboards.put(player1.getId(), new ArrayList<>(List.of(wearTear)));
        harness.addToBattlefield(player2, new FountainOfYouth());

        castWish();
        harness.addMana(player1, ManaColor.RED, 1);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNull();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerSideboards.get(player1.getId())).containsExactly(wearTear);
        harness.assertOnBattlefield(player2, "Fountain of Youth");
    }
    @Test
    @CardUsed(SupplyDemand.class)
    @DisplayName("A paid split half with {X} announces X before it is cast, and pays that X")
    void paidSplitHalfAnnouncesX() {
        gd.playerSideboards.put(player1.getId(), new ArrayList<>(List.of(new SupplyDemand())));

        castWish();
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.handleMayAbilityChosen(player1, true);

        // Demand needs {U}, so only Supply can be paid for (CR 601.2h): it is cast without a question, its X
        // announced against what is left after its {G}{W}.
        PendingInteraction.XValueChoice x = gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class);
        assertThat(x.minValue()).isZero();
        assertThat(x.maxValue()).isEqualTo(2);
        harness.handleXValueChosen(player1, 2);

        assertThat(gd.stack.getLast().getCard().getName()).isEqualTo("Supply");
        assertThat(gd.stack.getLast().getXValue()).isEqualTo(2);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Saproling")).hasSize(2);
    }

    @Test
    @CardUsed({TeferiTimeRaveler.class})
    @DisplayName("An opponent's Teferi, Time Raveler stops the cast during resolution, and the card stays outside the game")
    void opponentsTeferiStopsTheCast() {
        harness.addToBattlefieldAndReturn(player2, new TeferiTimeRaveler()).setCounterCount(CounterType.LOYALTY, 4);
        Card instant = new Opt();
        gd.playerSideboards.put(player1.getId(), new ArrayList<>(List.of(instant)));

        castWish();
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack).noneMatch(entry -> entry.getCard() == instant);
        assertThat(gd.playerSideboards.get(player1.getId())).containsExactly(instant);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
    }

    @Test
    @CardUsed({GorillaWarCry.class})
    @DisplayName("A sideboard spell's own \"cast only during combat\" still applies during the resolution, so it stays outside the game")
    void sideboardSpellKeepsItsOwnTimingRestriction() {
        Card warCry = new GorillaWarCry();
        gd.playerSideboards.put(player1.getId(), new ArrayList<>(List.of(warCry)));

        castWish();
        harness.addMana(player1, ManaColor.RED, 2);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack).noneMatch(entry -> entry.getCard() == warCry);
        assertThat(gd.playerSideboards.get(player1.getId())).containsExactly(warCry);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(2);
    }
}
