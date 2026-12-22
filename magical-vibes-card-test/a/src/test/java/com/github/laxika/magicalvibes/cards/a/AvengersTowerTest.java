package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.cards.c.CaptainAmericasShield;
import com.github.laxika.magicalvibes.cards.h.HawkeyeYoungAvenger;
import com.github.laxika.magicalvibes.cards.h.HumanTorchJohnnyStorm;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AvengersTower.class, CaptainAmericasShield.class, HawkeyeYoungAvenger.class,
        HumanTorchJohnnyStorm.class})
class AvengersTowerTest extends BaseCardTest {

    @Test
    @DisplayName("Hero-restricted mana can pay for an ability of a Hero")
    void heroRestrictedManaCanActivateHeroAbility() {
        addReadyTower();
        Permanent torch = addCreatureReady(player1, new HumanTorchJohnnyStorm());
        harness.activateAbility(player1, 0, 1, null, null);
        harness.handleListChoice(player1, "RED");
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.activateAbility(player1, 1, null, null);
        harness.passBothPriorities();

        assertThat(torch.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @ParameterizedTest
    @EnumSource(value = ManaColor.class, names = {"WHITE", "BLUE", "BLACK", "RED", "GREEN"})
    @DisplayName("Mana of any chosen color can pay the generic cost of a Hero spell")
    void anyColorCanPayHeroSpellGenericCost(ManaColor color) {
        addReadyTower();
        harness.activateAbility(player1, 0, 1, null, null);
        harness.handleListChoice(player1, color.name());
        harness.setHand(player1, List.of(new HumanTorchJohnnyStorm()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Human Torch, Johnny Storm");
    }

    @Test
    @DisplayName("The first ability adds one colorless mana")
    void tapsForColorlessMana() {
        addReadyTower();

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
    }

    @Test
    @DisplayName("The second ability adds one mana of the chosen color restricted to Heroes")
    void tapsForManaRestrictedToHeroSpellsAndAbilities() {
        addReadyTower();

        harness.activateAbility(player1, 0, 1, null, null);
        harness.handleListChoice(player1, "RED");

        ManaPool pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.get(ManaColor.RED)).isZero();
        assertThat(pool.getRestrictedMana(r -> r instanceof ManaRestriction.SubtypeSpellsOrAbilities m && m.subtypes().contains(CardSubtype.HERO), ManaColor.RED))
                .isEqualTo(1);
    }

    @Test
    @DisplayName("Hero-restricted mana can cast a Hero spell")
    void HeroRestrictedManaCanCastHeroSpell() {
        addReadyTower();
        harness.activateAbility(player1, 0, 1, null, null);
        harness.handleListChoice(player1, "RED");

        Card hero = createCreature("Test Hero", "{R}", CardSubtype.HERO);
        harness.setHand(player1, List.of(hero));

        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Hero-restricted mana cannot cast a non-Hero spell")
    void HeroRestrictedManaCannotCastNonHeroSpell() {
        addReadyTower();
        harness.activateAbility(player1, 0, 1, null, null);
        harness.handleListChoice(player1, "RED");

        Card creature = createCreature("Test Creature", "{R}");
        harness.setHand(player1, List.of(creature));

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Puts a chosen Hero from the top three cards into hand and the rest on the bottom")
    void looksAtTopThreeAndPutsChosenHeroIntoHand() {
        addReadyTower();
        Card hero = createCreature("Test Hero", "{G}", CardSubtype.HERO);
        Card instant = createNonCreature("Test Instant");
        Card artifact = createNonCreature("Test Artifact");
        Card belowTopThree = createNonCreature("Below Top Three");
        setLibrary(hero, instant, artifact, belowTopThree);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();

        PendingInteraction.LibrarySearch search =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        assertThat(search.params().cards()).containsExactly(hero);

        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));

        assertThat(gd.playerHands.get(player1.getId())).contains(hero);
        PendingInteraction.LibraryReorder reorder =
                gd.interaction.activeInteraction(PendingInteraction.LibraryReorder.class);
        assertThat(reorder).isNotNull();
        assertThat(reorder.cards()).containsExactly(instant, artifact);

        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(1, 0)));

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrder(instant, artifact, belowTopThree);
    }

    @Test
    @DisplayName("May decline to take a Hero and put all three cards on the bottom")
    void mayDeclineHeroAndPutsAllThreeCardsOnBottom() {
        addReadyTower();
        Card hero = createCreature("Test Hero", "{G}", CardSubtype.HERO);
        Card instant = createNonCreature("Test Instant");
        Card artifact = createNonCreature("Test Artifact");
        setLibrary(hero, instant, artifact);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(-1));

        PendingInteraction.LibraryReorder reorder =
                gd.interaction.activeInteraction(PendingInteraction.LibraryReorder.class);
        assertThat(reorder).isNotNull();
        assertThat(reorder.cards()).containsExactly(hero, instant, artifact);

        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(2, 1, 0)));

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(hero);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrder(hero, instant, artifact);
    }

    private Permanent addReadyTower() {
        Permanent tower = harness.addToBattlefieldAndReturn(player1, new AvengersTower());
        tower.setSummoningSick(false);
        return tower;
    }

    private Card createCreature(String name, String manaCost, CardSubtype... subtypes) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        card.setManaCost(manaCost);
        card.setColor(CardColor.RED);
        card.setSubtypes(List.of(subtypes));
        card.setPower(2);
        card.setToughness(2);
        return card;
    }

    private Card createNonCreature(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.INSTANT);
        card.setManaCost("{R}");
        card.setColor(CardColor.RED);
        return card;
    }

    private void setLibrary(Card... cards) {
        harness.setLibrary(player1, List.of(cards));
    }

    @Test
    @DisplayName("With no Hero among the top three, all three are ordered on the bottom")
    void noHeroAmongTopThreeAllowsOrderingAllThreeOnBottom() {
        addReadyTower();
        Card first = new CaptainAmericasShield();
        Card second = new AvengersTower();
        Card third = new CaptainAmericasShield();
        Card fourth = new AvengersTower();
        harness.setLibrary(player1, List.of(first, second, third, fourth));
        harness.setHand(player1, List.of());
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();

        PendingInteraction.LibraryReorder reorder =
                gd.interaction.activeInteraction(PendingInteraction.LibraryReorder.class);
        assertThat(reorder).isNotNull();
        assertThat(reorder.cards()).containsExactly(first, second, third);
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(2, 0, 1)));

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(fourth, third, first, second);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Takes only one of several Heroes and puts the rest on the bottom in the chosen order")
    void choosesOnlyOneOfMultipleHeroesAndPreservesBottomOrder() {
        addReadyTower();
        Card firstHero = new HawkeyeYoungAvenger();
        Card shield = new CaptainAmericasShield();
        Card secondHero = new HawkeyeYoungAvenger();
        Card fourth = new AvengersTower();
        harness.setLibrary(player1, List.of(firstHero, shield, secondHero, fourth));
        harness.setHand(player1, List.of());
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();

        PendingInteraction.LibrarySearch search =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        assertThat(search.params().cards()).containsExactly(firstHero, secondHero);
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(1));
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(1, 0)));

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(secondHero);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(fourth, shield, firstHero);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Hero-restricted mana cannot pay for the ability of a non-Hero source")
    void heroRestrictedManaCannotPayForTowersNonHeroAbility() {
        addReadyTower();
        harness.addToBattlefield(player1, new AvengersTower());
        harness.activateAbility(player1, 0, 1, null, null);
        harness.handleListChoice(player1, "RED");
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.activateAbility(player1, 1, 2, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A single non-Hero card in the library stays there")
    void singleNonHeroCardStaysInLibrary() {
        addReadyTower();
        Card shield = new CaptainAmericasShield();
        harness.setLibrary(player1, List.of(shield));
        harness.setHand(player1, List.of());
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(shield);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("The look ability does nothing with an empty library")
    void emptyLibraryResolvesWithoutDrawingOrMakingAChoice() {
        addReadyTower();
        harness.setLibrary(player1, List.of());
        harness.setHand(player1, List.of());
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
    }
}
