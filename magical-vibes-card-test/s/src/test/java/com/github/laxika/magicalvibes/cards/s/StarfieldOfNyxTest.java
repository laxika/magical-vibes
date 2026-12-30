package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.b.BoonSatyr;
import com.github.laxika.magicalvibes.cards.b.Browse;
import com.github.laxika.magicalvibes.cards.g.GossamerChains;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Insight;
import com.github.laxika.magicalvibes.cards.o.OblivionRing;
import com.github.laxika.magicalvibes.cards.t.TorporOrb;
import com.github.laxika.magicalvibes.cards.p.Pacifism;
import com.github.laxika.magicalvibes.cards.u.UrzasSaga;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({StarfieldOfNyx.class, SylvanEchoes.class, GossamerChains.class, Insight.class,
        Browse.class, GrizzlyBears.class, Pacifism.class, StillLife.class,
        OblivionRing.class, TorporOrb.class, BoonSatyr.class, UrzasSaga.class})
class StarfieldOfNyxTest extends BaseCardTest {

    /** Starfield plus four more enchantments — the "five or more enchantments" threshold. */
    private void addFiveEnchantments() {
        harness.addToBattlefield(player1, new StarfieldOfNyx());
        harness.addToBattlefield(player1, new SylvanEchoes());
        harness.addToBattlefield(player1, new GossamerChains());
        harness.addToBattlefield(player1, new Insight());
        harness.addToBattlefield(player1, new Browse());
    }

    @Test
    @DisplayName("Upkeep trigger offers an enchantment card in the graveyard as a target")
    void upkeepOffersGraveyardEnchantment() {
        harness.addToBattlefield(player1, new StarfieldOfNyx());
        harness.setGraveyard(player1, List.of(new Insight()));

        advanceToUpkeep(player1);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiGraveyardChoice.class);
    }

    @Test
    @DisplayName("Chosen enchantment card returns from the graveyard to the battlefield")
    void returnsChosenEnchantmentToBattlefield() {
        harness.addToBattlefield(player1, new StarfieldOfNyx());
        Card insight = new Insight();
        harness.setGraveyard(player1, List.of(insight));

        advanceToUpkeep(player1);
        harness.handleMultipleCardsChosen(player1, List.of(insight.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertOnBattlefield(player1, "Insight");
        harness.assertNotInGraveyard(player1, "Insight");
    }

    @Test
    @DisplayName("Nonenchantment cards in the graveyard are not legal targets")
    void nonEnchantmentIsNotATarget() {
        harness.addToBattlefield(player1, new StarfieldOfNyx());
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));

        advanceToUpkeep(player1);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)).isNull();
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("With five enchantments, other non-Aura enchantments are creatures with P/T equal to mana value")
    void animatesOtherEnchantmentsAtFive() {
        addFiveEnchantments();

        Permanent echoes = findPermanent(player1, "Sylvan Echoes");
        Permanent browse = findPermanent(player1, "Browse");

        assertThat(gqs.isCreature(gd, echoes)).isTrue();
        assertThat(gqs.getEffectivePower(gd, echoes)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, echoes)).isEqualTo(1);
        assertThat(gqs.isCreature(gd, browse)).isTrue();
        assertThat(gqs.getEffectivePower(gd, browse)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, browse)).isEqualTo(4);
    }

    @Test
    @DisplayName("A God entering after Starfield of Nyx without devotion isn't a creature (CR 613.7)")
    @CardUsed(com.github.laxika.magicalvibes.cards.h.HeliodGodOfTheSun.class)
    void laterGodTypeRemovalWinsOverTheAnimation() {
        addFiveEnchantments();
        Permanent heliod = harness.addToBattlefieldAndReturn(player1,
                new com.github.laxika.magicalvibes.cards.h.HeliodGodOfTheSun());

        assertThat(gqs.isCreature(gd, heliod)).isFalse();
        assertThat(gqs.isCreature(gd, findPermanent(player1, "Browse"))).isTrue();
    }

    @Test
    @DisplayName("An enchantment that enters as a creature under Starfield of Nyx doesn't trigger its enters ability under Torpor Orb")
    void enchantmentEnteringAsCreatureIsStoppedByTorporOrb() {
        harness.addToBattlefield(player1, new StarfieldOfNyx());
        harness.addToBattlefield(player1, new SylvanEchoes());
        harness.addToBattlefield(player1, new GossamerChains());
        harness.addToBattlefield(player1, new Insight());
        harness.addToBattlefield(player1, new TorporOrb());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of());

        harness.castFromHand(player1, new OblivionRing(), "{2}{W}");
        harness.passBothPriorities();

        Permanent ring = findPermanent(player1, "Oblivion Ring");
        assertThat(gqs.isCreature(gd, ring)).isTrue();
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(bears);
    }

    @Test
    @DisplayName("Starfield of Nyx does not animate itself")
    void doesNotAnimateItself() {
        addFiveEnchantments();

        assertThat(gqs.isCreature(gd, findPermanent(player1, "Starfield of Nyx"))).isFalse();
    }

    @Test
    @DisplayName("With only four enchantments nothing is animated")
    void doesNotAnimateBelowThreshold() {
        harness.addToBattlefield(player1, new StarfieldOfNyx());
        harness.addToBattlefield(player1, new SylvanEchoes());
        harness.addToBattlefield(player1, new GossamerChains());
        harness.addToBattlefield(player1, new Insight());

        assertThat(gqs.isCreature(gd, findPermanent(player1, "Sylvan Echoes"))).isFalse();
    }

    @Test
    @DisplayName("Auras are not animated")
    void doesNotAnimateAuras() {
        addFiveEnchantments();
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new Pacifism());
        Permanent pacifism = findPermanent(player1, "Pacifism");
        pacifism.setAttachedTo(bears.getId());

        assertThat(gqs.isCreature(gd, pacifism)).isFalse();
    }

    @Test
    @DisplayName("Enchantments an opponent controls are not animated")
    void doesNotAnimateOpponentEnchantments() {
        addFiveEnchantments();
        harness.addToBattlefield(player2, new SylvanEchoes());

        Permanent opponentEchoes = findPermanent(player2, "Sylvan Echoes");

        assertThat(gqs.isCreature(gd, opponentEchoes)).isFalse();
    }

    @Test
    @DisplayName("The upkeep trigger needs exactly one target even if the return will be declined")
    void targetIsRequiredEvenWhenReturnWillBeDeclined() {
        harness.addToBattlefield(player1, new StarfieldOfNyx());
        harness.setGraveyard(player1, List.of(new Insight()));

        advanceToUpkeep(player1);

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.minCount()).isEqualTo(1);
        assertThat(choice.maxCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("The return can be declined after the target was chosen")
    void canDeclineReturnAfterChoosingTarget() {
        harness.addToBattlefield(player1, new StarfieldOfNyx());
        Card insight = new Insight();
        harness.setGraveyard(player1, List.of(insight));

        advanceToUpkeep(player1);
        harness.handleMultipleCardsChosen(player1, List.of(insight.getId()));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);
        harness.assertInGraveyard(player1, "Insight");
        harness.assertNotOnBattlefield(player1, "Insight");
    }

    @Test
    @DisplayName("A returned Aura chooses what it enchants as it enters")
    void returnedAuraChoosesAttachment() {
        harness.addToBattlefield(player1, new StarfieldOfNyx());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Card pacifism = new Pacifism();
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(pacifism));

        advanceToUpkeep(player1);
        harness.handleMultipleCardsChosen(player1, List.of(pacifism.getId()));
        harness.passBothPriorities();
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice) {
            harness.handleMayAbilityChosen(player1, true);
        }
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, bears.getId());

        assertThat(findPermanent(player1, "Pacifism").getAttachedTo()).isEqualTo(bears.getId());
        harness.assertNotInGraveyard(player1, "Pacifism");
    }

    @Test
    @DisplayName("A returned Aura with nothing to enchant stays in the graveyard")
    void auraWithNoLegalHostStaysInGraveyard() {
        harness.addToBattlefield(player1, new StarfieldOfNyx());
        Card pacifism = new Pacifism();
        harness.setGraveyard(player1, List.of(pacifism));

        advanceToUpkeep(player1);
        harness.handleMultipleCardsChosen(player1, List.of(pacifism.getId()));
        harness.passBothPriorities();
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice) {
            harness.handleMayAbilityChosen(player1, true);
        }

        harness.assertInGraveyard(player1, "Pacifism");
        harness.assertNotOnBattlefield(player1, "Pacifism");
    }

    @Test
    @DisplayName("The animation ends as soon as the enchantment count falls below five")
    void stopsAnimatingWhenEnchantmentCountFallsBelowFive() {
        addFiveEnchantments();
        Permanent echoes = findPermanent(player1, "Sylvan Echoes");
        assertThat(gqs.isCreature(gd, echoes)).isTrue();

        gd.playerBattlefields.get(player1.getId()).remove(findPermanent(player1, "Browse"));

        assertThat(gqs.isCreature(gd, echoes)).isFalse();
    }

    @Test
    @DisplayName("Nothing returns during an opponent's upkeep")
    void doesNotReturnCardsDuringOpponentsUpkeep() {
        harness.addToBattlefield(player1, new StarfieldOfNyx());
        harness.setGraveyard(player1, List.of(new Insight()));

        advanceToUpkeep(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Insight");
    }

    @Test
    @DisplayName("Each Starfield of Nyx animates the others")
    void anotherStarfieldCanAnimateTheFirst() {
        for (int i = 0; i < 5; i++) {
            harness.addToBattlefield(player1, new StarfieldOfNyx());
        }

        for (Permanent starfield : findPermanents(player1, "Starfield of Nyx")) {
            assertThat(gqs.isCreature(gd, starfield)).isTrue();
            assertThat(gqs.getEffectivePower(gd, starfield)).isEqualTo(5);
            assertThat(gqs.getEffectiveToughness(gd, starfield)).isEqualTo(5);
        }
    }

    @Test
    @DisplayName("A later Starfield of Nyx sets the base P/T of an enchantment an earlier effect animated")
    void laterStarfieldSetsBasePowerOfAlreadyAnimatedEnchantment() {
        Permanent stillLife = harness.enterBattlefieldAndReturn(player1, new StillLife());
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        assertThat(gqs.getEffectivePower(gd, stillLife)).isEqualTo(4);

        for (int i = 0; i < 4; i++) {
            harness.enterBattlefieldAndReturn(player1, new StarfieldOfNyx());
        }

        assertThat(gqs.isCreature(gd, stillLife)).isTrue();
        assertThat(gqs.getEffectivePower(gd, stillLife)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, stillLife)).isEqualTo(3);
    }

    @Test
    @DisplayName("A manifested Starfield of Nyx has no abilities, so other enchantments stay noncreatures")
    @CardUsed(SoulSummons.class)
    void manifestedStarfieldAnimatesNoEnchantments() {
        List<Permanent> enchantments = new java.util.ArrayList<>();
        for (int i = 0; i < 5; i++) {
            enchantments.add(harness.addToBattlefieldAndReturn(player1, new Insight()));
        }
        harness.setLibrary(player1, List.of(new StarfieldOfNyx()));
        harness.castFromHand(player1, new SoulSummons(), "{1}{W}");
        harness.passBothPriorities();

        assertThat(enchantments).noneMatch(enchantment -> gqs.isCreature(gd, enchantment));
        assertThat(gd.playerBattlefields.get(player1.getId())).containsAll(enchantments);
    }

    @Test
    @DisplayName("A fifth enchantment entering turns the other non-Aura enchantments into creatures")
    void animatesOnceTheFifthEnchantmentEnters() {
        harness.addToBattlefield(player1, new StarfieldOfNyx());
        harness.addToBattlefield(player1, new SylvanEchoes());
        harness.addToBattlefield(player1, new GossamerChains());
        harness.addToBattlefield(player1, new Insight());
        Permanent echoes = findPermanent(player1, "Sylvan Echoes");
        assertThat(gqs.isCreature(gd, echoes)).isFalse();

        Permanent browse = harness.addToBattlefieldAndReturn(player1, new Browse());

        assertThat(gqs.isCreature(gd, echoes)).isTrue();
        assertThat(gqs.isCreature(gd, browse)).isTrue();
        assertThat(gqs.getEffectivePower(gd, browse)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, browse)).isEqualTo(4);
    }

    @Test
    @DisplayName("An Aura counts toward the five enchantments even though it isn't animated")
    void auraCountsTowardTheThreshold() {
        harness.addToBattlefield(player1, new StarfieldOfNyx());
        harness.addToBattlefield(player1, new SylvanEchoes());
        harness.addToBattlefield(player1, new GossamerChains());
        harness.addToBattlefield(player1, new Insight());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        Permanent pacifism = harness.addToBattlefieldAndReturn(player1, new Pacifism());
        pacifism.setAttachedTo(bears.getId());

        assertThat(gqs.isCreature(gd, findPermanent(player1, "Insight"))).isTrue();
        assertThat(gqs.isCreature(gd, pacifism)).isFalse();
    }

    @Test
    @DisplayName("An enchantment creature you control has base power and toughness equal to its mana value")
    void enchantmentCreatureGetsManaValueBasePowerToughness() {
        addFiveEnchantments();
        Permanent satyr = harness.addToBattlefieldAndReturn(player1, new BoonSatyr());

        assertThat(gqs.isCreature(gd, satyr)).isTrue();
        assertThat(gqs.getEffectivePower(gd, satyr)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, satyr)).isEqualTo(3);
    }

    @Test
    @DisplayName("A mana value 0 enchantment becomes a 0/0 creature and dies, which drops the count below five")
    void zeroManaValueEnchantmentDiesAndEndsTheAnimation() {
        harness.addToBattlefield(player1, new StarfieldOfNyx());
        harness.addToBattlefield(player1, new SylvanEchoes());
        harness.addToBattlefield(player1, new GossamerChains());
        Permanent insight = harness.addToBattlefieldAndReturn(player1, new Insight());
        Permanent saga = harness.addToBattlefieldAndReturn(player1, new UrzasSaga());
        assertThat(gqs.isCreature(gd, saga)).isTrue();
        assertThat(gqs.getEffectiveToughness(gd, saga)).isZero();

        harness.runStateBasedActions();

        harness.assertInGraveyard(player1, "Urza's Saga");
        assertThat(gqs.isCreature(gd, insight)).isFalse();
    }
}
