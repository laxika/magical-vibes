package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LinkedChoice;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.cards.b.BalothGorger;
import com.github.laxika.magicalvibes.cards.c.Clone;
import com.github.laxika.magicalvibes.cards.c.Cytoshape;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.ShinryuTranscendentRival;
import com.github.laxika.magicalvibes.cards.z.ZenosYaeGalvus;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.SylvanAwakening;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.cards.g.GlimpseTheUnthinkablePlaytest;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({DauntlessBodyguard.class, BalothGorger.class, Plains.class, SylvanAwakening.class, GlimpseTheUnthinkablePlaytest.class,
        Clone.class, Cytoshape.class, GrizzlyBears.class, ZenosYaeGalvus.class, ShinryuTranscendentRival.class})
class DauntlessBodyguardTest extends BaseCardTest {

    @Test
    @DisplayName("Casting with another creature prompts for creature choice")
    void castingWithOtherCreaturePromptsChoice() {
        addCreatureReady(player1, new BalothGorger());
        harness.setHand(player1, List.of(new DauntlessBodyguard()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class) != null).isTrue();
    }

    @Test
    @DisplayName("Choosing a creature keeps it as the bodyguard's chosen creature")
    void choosingCreatureStoresId() {
        Permanent bears = addCreatureReady(player1, new BalothGorger());
        harness.setHand(player1, List.of(new DauntlessBodyguard()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.handlePermanentChosen(player1, bears.getId());

        Permanent bodyguard = findPermanent(player1, "Dauntless Bodyguard");
        assertThat(bodyguard.getLinkedChoice(LinkedChoice.CHOSEN_PERMANENT)).isEqualTo(bears.getId());
    }

    @Test
    @DisplayName("A chosen creature that left the battlefield before the answer is refused and the choice stays")
    void goneCreatureIsRefusedAndChoiceStays() {
        Permanent baloth = addCreatureReady(player1, new BalothGorger());
        harness.setHand(player1, List.of(new DauntlessBodyguard()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        gd.playerBattlefields.get(player1.getId()).remove(baloth);

        org.assertj.core.api.Assertions.assertThatThrownBy(
                        () -> harness.handlePermanentChosen(player1, baloth.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Chosen permanent no longer exists");
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNotNull();
    }

    @Test
    @DisplayName("Choosing the creature as Dauntless Bodyguard enters puts no ability on the stack")
    void creatureChoiceIsNotATriggeredAbility() {
        Permanent baloth = addCreatureReady(player1, new BalothGorger());
        harness.setHand(player1, List.of(new DauntlessBodyguard()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, baloth.getId());

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Casting with no other creatures enters without choice prompt")
    void castingWithNoOtherCreaturesEntersNormally() {
        harness.setHand(player1, List.of(new DauntlessBodyguard()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class) != null).isFalse();
        Permanent bodyguard = findPermanent(player1, "Dauntless Bodyguard");
        assertThat(bodyguard).isNotNull();
        assertThat(bodyguard.getLinkedChoice(LinkedChoice.CHOSEN_PERMANENT)).isNull();
    }

    @Test
    @DisplayName("Sacrificing bodyguard grants indestructible to chosen creature")
    void sacrificeGrantsIndestructibleToChosenCreature() {
        Permanent bears = addCreatureReady(player1, new BalothGorger());
        Permanent bodyguard = addCreatureReady(player1, new DauntlessBodyguard());
        bodyguard.setLinkedChoice(LinkedChoice.CHOSEN_PERMANENT, bears.getId());

        harness.activateAbility(player1, 1, null, null);
        harness.passBothPriorities();

        assertThat(PermanentGrants.keywordsOf(gd, bears)).contains(Keyword.INDESTRUCTIBLE);
        harness.assertNotOnBattlefield(player1, "Dauntless Bodyguard");
        harness.assertInGraveyard(player1, "Dauntless Bodyguard");
    }

    @Test
    @DisplayName("Sacrifice does nothing if no creature was chosen")
    void sacrificeDoesNothingWhenNoCreatureChosen() {
        Permanent bears = addCreatureReady(player1, new BalothGorger());
        addCreatureReady(player1, new DauntlessBodyguard());

        harness.activateAbility(player1, 1, null, null);
        harness.passBothPriorities();

        assertThat(PermanentGrants.keywordsOf(gd, bears)).doesNotContain(Keyword.INDESTRUCTIBLE);
        harness.assertNotOnBattlefield(player1, "Dauntless Bodyguard");
    }

    @Test
    @DisplayName("Sacrifice does nothing if chosen creature left the battlefield")
    void sacrificeDoesNothingWhenChosenCreatureGone() {
        Permanent bears = addCreatureReady(player1, new BalothGorger());
        Permanent bodyguard = addCreatureReady(player1, new DauntlessBodyguard());
        bodyguard.setLinkedChoice(LinkedChoice.CHOSEN_PERMANENT, bears.getId());

        // Remove the chosen creature before activating
        gd.playerBattlefields.get(player1.getId()).remove(bears);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        // Bodyguard was sacrificed but chosen creature is gone — nothing to grant indestructible to
        harness.assertNotOnBattlefield(player1, "Dauntless Bodyguard");
    }

    @Test
    @DisplayName("Full flow: cast bodyguard, choose creature, sacrifice for indestructible")
    void fullFlowCastChooseSacrifice() {
        Permanent bears = addCreatureReady(player1, new BalothGorger());
        harness.setHand(player1, List.of(new DauntlessBodyguard()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        // Cast bodyguard
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        // Choose bears as the protected creature
        harness.handlePermanentChosen(player1, bears.getId());

        Permanent bodyguard = findPermanent(player1, "Dauntless Bodyguard");
        assertThat(bodyguard.getLinkedChoice(LinkedChoice.CHOSEN_PERMANENT)).isEqualTo(bears.getId());

        // Sacrifice bodyguard
        bodyguard.setSummoningSick(false);
        int bodyguardIdx = gd.playerBattlefields.get(player1.getId()).indexOf(bodyguard);
        harness.activateAbility(player1, bodyguardIdx, null, null);
        harness.passBothPriorities();

        assertThat(PermanentGrants.keywordsOf(gd, bears)).contains(Keyword.INDESTRUCTIBLE);
        harness.assertNotOnBattlefield(player1, "Dauntless Bodyguard");
    }

    @Test
    @DisplayName("The chosen permanent can be protected after it stops being a creature")
    void protectsChosenLandAfterAnimationExpires() {
        Permanent plains = harness.addToBattlefieldAndReturn(player1, new Plains());
        harness.setHand(player1, List.of(new SylvanAwakening(), new DauntlessBodyguard()));
        // Player2's default hand would exceed the maximum hand size at their turn-2 cleanup.
        harness.setHand(player2, List.of());
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castAndResolveSorcery(player1, 0, 0);
        assertThat(gqs.isCreature(gd, plains)).isTrue();

        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, plains.getId());

        harness.passUntilWithNoAttackers(player2, TurnStep.PRECOMBAT_MAIN);
        harness.passUntilWithNoAttackers(player1, TurnStep.PRECOMBAT_MAIN);
        assertThat(gqs.isCreature(gd, plains)).isFalse();
        assertThat(gqs.hasKeyword(gd, plains, Keyword.INDESTRUCTIBLE)).isFalse();

        harness.activateAbility(player1, 1, null, null);
        harness.assertInGraveyard(player1, "Dauntless Bodyguard");
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, plains, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    @Test
    @DisplayName("The entry choice excludes itself and opposing creatures")
    void entryChoiceIncludesOnlyOtherOwnCreatures() {
        Permanent ownCreature = addCreatureReady(player1, new BalothGorger());
        addCreatureReady(player2, new BalothGorger());
        harness.setHand(player1, List.of(new DauntlessBodyguard()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)
                .validPermanentIds()).containsExactly(ownCreature.getId());
        harness.handlePermanentChosen(player1, ownCreature.getId());
    }

    @Test
    @DisplayName("Indestructible expires at the end of the turn")
    void protectionExpiresAtEndOfTurn() {
        Permanent creature = addCreatureReady(player1, new BalothGorger());
        harness.setHand(player1, List.of(new DauntlessBodyguard()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, creature.getId());

        harness.activateAbility(player1, 1, null, null);
        harness.assertInGraveyard(player1, "Dauntless Bodyguard");
        harness.passBothPriorities();
        assertThat(gqs.hasKeyword(gd, creature, Keyword.INDESTRUCTIBLE)).isTrue();

        harness.passUntilWithNoAttackers(player2, TurnStep.PRECOMBAT_MAIN);
        assertThat(gqs.hasKeyword(gd, creature, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    @DisplayName("The choice as it enters names no face-down creature's card (CR 708.2)")
    void logNamesNoFaceDownCreature() {
        Permanent hidden = addCreatureReady(player1, new BalothGorger());
        hidden.setFaceDown(2, 2, Set.of(CardType.CREATURE));
        harness.setHand(player1, List.of(new DauntlessBodyguard()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, hidden.getId());

        assertThat(gd.gameLog).noneMatch(line -> line.plainText().contains("Baloth Gorger"));
    }

    @Test
    @DisplayName("A creature that can't be chosen is not offered as Dauntless Bodyguard enters")
    void doesNotOfferCreatureThatCantBeChosen() {
        harness.addToBattlefield(player1, new GlimpseTheUnthinkablePlaytest());
        harness.setHand(player1, List.of(new DauntlessBodyguard()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNull();
        assertThat(findPermanent(player1, "Dauntless Bodyguard").getLinkedChoice(LinkedChoice.CHOSEN_PERMANENT)).isNull();
    }

    @Test
    @DisplayName("A Dauntless Bodyguard that becomes a copy of another protects neither one's chosen creature (CR 707.7)")
    void copyOfAnotherBodyguardProtectsNoCreature() {
        Permanent firstChosen = addCreatureReady(player1, new BalothGorger());
        Permanent secondChosen = addCreatureReady(player1, new BalothGorger());
        Permanent copier = castBodyguardChoosing(firstChosen);
        Permanent copied = castBodyguardChoosing(secondChosen);

        castCytoshape(copier, copied);
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(copier), null, null);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, firstChosen, Keyword.INDESTRUCTIBLE)).isFalse();
        assertThat(gqs.hasKeyword(gd, secondChosen, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    @DisplayName("Zenos yae Galvus that becomes a copy of Dauntless Bodyguard doesn't protect the creature Zenos chose (CR 707.7)")
    void zenosCopyingBodyguardDoesNotProtectZenosChoice() {
        Permanent zenosChoice = addCreatureReady(player2, new GrizzlyBears());
        harness.castFromHand(player1, new ZenosYaeGalvus(), "{3}{B}{B}");
        resolveAllTriggers();
        Permanent zenos = findPermanent(player1, "Zenos yae Galvus");
        Permanent bodyguard = addCreatureReady(player1, new DauntlessBodyguard());

        castCytoshape(zenos, bodyguard);
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(zenos), null, null);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, zenosChoice, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    @DisplayName("A Clone entering as a copy of Dauntless Bodyguard protects the creature the Clone chose")
    void cloneCopyProtectsItsOwnChoice() {
        Permanent originalChoice = addCreatureReady(player1, new BalothGorger());
        Permanent cloneChoice = addCreatureReady(player1, new BalothGorger());
        Permanent bodyguard = castBodyguardChoosing(originalChoice);

        harness.castFromHand(player1, new Clone(), "{3}{U}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, bodyguard.getId());
        harness.handlePermanentChosen(player1, cloneChoice.getId());
        Permanent clone = gd.playerBattlefields.get(player1.getId()).getLast();
        assertThat(clone.getOriginalCard().getName()).isEqualTo("Clone");

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(clone), null, null);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, cloneChoice, Keyword.INDESTRUCTIBLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, originalChoice, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    private Permanent castBodyguardChoosing(Permanent chosen) {
        harness.castFromHand(player1, new DauntlessBodyguard(), "{W}");
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, chosen.getId());
        List<Permanent> battlefield = gd.playerBattlefields.get(player1.getId());
        return battlefield.getLast();
    }

    private void castCytoshape(Permanent target, Permanent copySource) {
        harness.setHand(player1, List.of(new Cytoshape()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0, target.getId());
        harness.handlePermanentChosen(player1, copySource.getId());
        assertThat(target.getCard().getName()).isEqualTo("Dauntless Bodyguard");
    }
}
