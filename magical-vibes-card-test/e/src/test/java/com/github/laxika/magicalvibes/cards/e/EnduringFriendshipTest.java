package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.d.Disenchant;
import com.github.laxika.magicalvibes.cards.d.Divination;
import com.github.laxika.magicalvibes.cards.d.DoomBlade;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.ThayanEvokers;
import com.github.laxika.magicalvibes.cards.o.OneWithTheStars;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({EnduringFriendship.class, GrizzlyBears.class, Divination.class,
        Forest.class, DoomBlade.class, Disenchant.class, OneWithTheStars.class, ThayanEvokers.class})
class EnduringFriendshipTest extends BaseCardTest {

    @Test
    @DisplayName("Boosts Otter and enchantment creatures when you cast an instant or sorcery")
    void boostsOttersAndEnchantmentsOnInstantOrSorceryCast() {
        Permanent friendship = addCreatureReady(player1, new EnduringFriendship());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent opponentBears = addCreatureReady(player2, new GrizzlyBears());

        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.setHand(player1, List.of(new Divination()));
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.castSorcery(player1, 0);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, friendship)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, opponentBears)).isEqualTo(2);
    }

    @Test
    @DisplayName("Double team conjures exactly one copy without double team and removes it from the attacker")
    void doubleTeamConjuresCopyAndIsRemoved() {
        harness.setHand(player1, List.of());
        Permanent friendship = addCreatureReady(player1, new EnduringFriendship());
        assertThat(gqs.hasKeyword(gd, friendship, Keyword.DOUBLE_TEAM)).isTrue();

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).singleElement()
                .matches(card -> card.getName().equals("Enduring Friendship")
                        && !card.hasKeyword(Keyword.DOUBLE_TEAM));
        assertThat(gqs.hasKeyword(gd, friendship, Keyword.DOUBLE_TEAM)).isFalse();
    }

    @Test
    @DisplayName("Double team does not conjure for a token")
    void tokenDoesNotConjure() {
        EnduringFriendship card = new EnduringFriendship();
        card.setToken(true);
        addCreatureReady(player1, card);

        declareAttackers(List.of(0));
        resolveAllTriggers();

        harness.assertNotInHand(player1, "Enduring Friendship");
    }

    @Test
    @DisplayName("An instant boosts each qualifying creature only once")
    void instantBoostsEachQualifyingCreatureOnce() {
        Permanent friendship = addCreatureReady(player1, new EnduringFriendship());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new DoomBlade()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castAndResolveInstant(player1, 0, target.getId());
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, friendship)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, friendship)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("The returned enchantment retains its spell trigger")
    void returnedEnchantmentStillBoostsCreatures() {
        Permanent friendship = harness.addToBattlefieldAndReturn(player1, new EnduringFriendship());
        harness.setHand(player2, List.of(new DoomBlade()));
        harness.addMana(player2, ManaColor.BLACK, 2);
        harness.forceActivePlayer(player2);
        harness.castAndResolveInstant(player2, 0, friendship.getId());
        resolveAllTriggers();

        Permanent returned = findPermanent(player1, "Enduring Friendship");
        Permanent otherFriendship = addCreatureReady(player1, new EnduringFriendship());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new DoomBlade()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.forceActivePlayer(player1);
        harness.castAndResolveInstant(player1, 0, target.getId());
        resolveAllTriggers();

        assertThat(gqs.isCreature(gd, returned)).isFalse();
        assertThat(gqs.getEffectivePower(gd, otherFriendship)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, otherFriendship)).isEqualTo(4);
    }

    @Test
    @DisplayName("Returns from the graveyard as an enchantment")
    void returnsAsEnchantmentOnly() {
        Permanent friendship = harness.addToBattlefieldAndReturn(player1, new EnduringFriendship());

        harness.setHand(player2, List.of(new DoomBlade()));
        harness.addMana(player2, ManaColor.BLACK, 2);
        harness.forceActivePlayer(player2);
        harness.castAndResolveInstant(player2, 0, friendship.getId());
        resolveAllTriggers();

        Permanent returned = findPermanent(player1, "Enduring Friendship");
        assertThat(gqs.getEffectiveCardTypes(gd, returned)).containsExactly(CardType.ENCHANTMENT);
        assertThat(gqs.isCreature(gd, returned)).isFalse();
        assertThat(gqs.isEnchantment(gd, returned)).isTrue();
    }

    @Test
    @DisplayName("Does not return when it dies as a noncreature")
    void doesNotReturnWhenItWasNotACreature() {
        Permanent friendship = harness.addToBattlefieldAndReturn(player1, new EnduringFriendship());

        harness.setHand(player1, List.of(new OneWithTheStars()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castEnchantment(player1, 0, friendship.getId());
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, friendship)).isFalse();

        harness.setHand(player2, List.of(new Disenchant()));
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.forceActivePlayer(player2);
        harness.castAndResolveInstant(player2, 0, friendship.getId());
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Enduring Friendship");
        harness.assertNotOnBattlefield(player1, "Enduring Friendship");
    }

    @Test
    @DisplayName("Double team's conjured copy triggers conjure abilities")
    void doubleTeamConjureTriggersConjureAbilities() {
        addCreatureReady(player1, new EnduringFriendship());
        Permanent evokers = harness.addToBattlefieldAndReturn(player1, new ThayanEvokers());

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId()))
                .anyMatch(card -> card.getName().equals("Enduring Friendship"));
        assertThat(evokers.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }
}
