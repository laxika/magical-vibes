package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.b.BarkformHarvester;
import com.github.laxika.magicalvibes.cards.k.KindlesparkDuo;
import com.github.laxika.magicalvibes.cards.l.LightningStrike;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArtistsTalent.class, Forest.class, BarkformHarvester.class, KindlesparkDuo.class,
        LightningStrike.class})
class ArtistsTalentTest extends BaseCardTest {

    @Test
    @DisplayName("Whenever you cast a noncreature spell, you may discard a card to draw a card")
    void rummagesOnNoncreatureSpellCast() {
        harness.addToBattlefield(player1, new ArtistsTalent());
        Card discarded = new Forest();
        Card drawn = new Forest();
        harness.setHand(player1, List.of(new LightningStrike(), discarded));
        harness.setLibrary(player1, List.of(drawn));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);
        resolveAllTriggers();

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(discarded);
        assertThat(gd.playerHands.get(player1.getId())).contains(drawn);
    }

    @Test
    @DisplayName("At level 2, noncreature spells cost {1} less")
    void reducesNoncreatureSpellCost() {
        Permanent talent = harness.addToBattlefieldAndReturn(player1, new ArtistsTalent());
        levelUp(talent, 0);

        harness.setHand(player1, List.of(new LightningStrike()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player2.getId());

        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getName().equals("Lightning Strike"));
    }

    @Test
    @DisplayName("At level 3, noncombat damage to an opponent is increased by 2")
    void increasesNoncombatDamageToOpponent() {
        Permanent talent = harness.addToBattlefieldAndReturn(player1, new ArtistsTalent());
        levelUp(talent, 0);
        levelUp(talent, 1);

        harness.setHand(player1, List.of(new LightningStrike(), new Forest()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(15);
    }

    @Test
    @DisplayName("At level 3, combat damage is not increased")
    void doesNotIncreaseCombatDamage() {
        Permanent talent = harness.addToBattlefieldAndReturn(player1, new ArtistsTalent());
        levelUp(talent, 0);
        levelUp(talent, 1);

        Permanent attacker = addCreatureReady(player1, new BarkformHarvester());
        declareAttackers(player1, List.of(gd.playerBattlefields.get(player1.getId()).indexOf(attacker)));
        resolveCombat();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("Level counters don't give the Class its higher-level abilities")
    void levelCountersDoNotGrantClassAbilities() {
        Permanent talent = harness.addToBattlefieldAndReturn(player1, new ArtistsTalent());
        talent.setCounterCount(CounterType.LEVEL, 2);
        harness.setHand(player1, List.of(new LightningStrike(), new Forest()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("Having no level counters doesn't take away gained Class levels")
    void removingLevelCountersDoesNotRemoveClassAbilities() {
        Permanent talent = harness.addToBattlefieldAndReturn(player1, new ArtistsTalent());
        levelUp(talent, 0);
        levelUp(talent, 1);
        talent.setCounterCount(CounterType.LEVEL, 0);
        harness.setHand(player1, List.of(new LightningStrike(), new Forest()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        harness.assertLife(player2, 15);
    }

    @Test
    @DisplayName("Casting a creature spell doesn't trigger the discard ability")
    void doesNotRummageOnCreatureSpellCast() {
        harness.addToBattlefield(player1, new ArtistsTalent());
        harness.setHand(player1, List.of(new BarkformHarvester(), new Forest()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("With no card to discard, no card is drawn")
    void acceptingRummageWithEmptyHandDoesNotDraw() {
        harness.addToBattlefield(player1, new ArtistsTalent());
        Card drawn = new Forest();
        harness.setHand(player1, List.of(new LightningStrike()));
        harness.setLibrary(player1, List.of(drawn));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        // With no card to discard there is no "if you do" choice to offer.
        assertThat(gd.interaction.activeInteraction()).isNull();
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).contains(drawn);
        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("At level 3, damage to the Class's controller isn't increased")
    void damageToControllerIsNotIncreased() {
        Permanent talent = harness.addToBattlefieldAndReturn(player1, new ArtistsTalent());
        levelUp(talent, 0);
        levelUp(talent, 1);
        harness.setHand(player1, List.of(new LightningStrike(), new Forest()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, player1.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        harness.assertLife(player1, 17);
    }

    @Test
    @DisplayName("At level 3, noncombat damage to an opponent's permanent is increased by 2")
    void damageToOpponentsPermanentIsIncreased() {
        Permanent talent = harness.addToBattlefieldAndReturn(player1, new ArtistsTalent());
        levelUp(talent, 0);
        levelUp(talent, 1);
        Permanent target = harness.addToBattlefieldAndReturn(player2, new BarkformHarvester());
        target.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        harness.setHand(player1, List.of(new LightningStrike(), new Forest()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, target.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        assertThat(target.getMarkedDamage()).isEqualTo(5);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(target);
    }

    @Test
    @DisplayName("At level 3, damage to a permanent you control isn't increased")
    void damageToOwnPermanentIsNotIncreased() {
        Permanent talent = harness.addToBattlefieldAndReturn(player1, new ArtistsTalent());
        levelUp(talent, 0);
        levelUp(talent, 1);
        Permanent target = harness.addToBattlefieldAndReturn(player1, new BarkformHarvester());
        target.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        harness.setHand(player1, List.of(new LightningStrike(), new Forest()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, target.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        assertThat(target.getMarkedDamage()).isEqualTo(3);
    }

    @Test
    @DisplayName("An opponent's noncreature spell neither triggers the discard ability nor deals extra damage")
    void opponentsSpellDoesNotRummageOrGainDamageBonus() {
        Permanent talent = harness.addToBattlefieldAndReturn(player1, new ArtistsTalent());
        levelUp(talent, 0);
        levelUp(talent, 1);
        harness.setHand(player2, List.of(new LightningStrike(), new Forest()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castInstant(player2, 0, player1.getId());

        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();
        harness.assertLife(player1, 17);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Declining to discard keeps the hand and draws nothing")
    void decliningRummageDoesNotDraw() {
        harness.addToBattlefield(player1, new ArtistsTalent());
        Card kept = new Forest();
        Card top = new Forest();
        harness.setHand(player1, List.of(new LightningStrike(), kept));
        harness.setLibrary(player1, List.of(top));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(kept);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(top);
    }

    @Test
    @DisplayName("At level 1, noncreature spells cost their full mana cost")
    void levelOneDoesNotReduceCosts() {
        harness.addToBattlefield(player1, new ArtistsTalent());
        harness.setHand(player1, List.of(new LightningStrike()));
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("At level 2, the reduction doesn't pay for colored mana")
    void reductionDoesNotCoverColoredMana() {
        Permanent talent = harness.addToBattlefieldAndReturn(player1, new ArtistsTalent());
        levelUp(talent, 0);
        harness.setHand(player1, List.of(new LightningStrike()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("At level 2, creature spells don't cost less, even artifact creatures")
    void doesNotReduceCreatureSpellCost() {
        Permanent talent = harness.addToBattlefieldAndReturn(player1, new ArtistsTalent());
        levelUp(talent, 0);
        harness.setHand(player1, List.of(new BarkformHarvester()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("At level 2, damage isn't increased yet")
    void levelTwoDoesNotIncreaseDamage() {
        Permanent talent = harness.addToBattlefieldAndReturn(player1, new ArtistsTalent());
        levelUp(talent, 0);
        Permanent duo = addCreatureReady(player1, new KindlesparkDuo());

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(duo), null,
                player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("At level 3, damage from a creature's activated ability is increased by 2")
    void increasesDamageFromActivatedAbility() {
        Permanent talent = harness.addToBattlefieldAndReturn(player1, new ArtistsTalent());
        levelUp(talent, 0);
        levelUp(talent, 1);
        Permanent duo = addCreatureReady(player1, new KindlesparkDuo());

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(duo), null,
                player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("Two level 3 Talents each add 2 to the same noncombat damage")
    void twoTalentsStack() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new ArtistsTalent());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new ArtistsTalent());
        levelUp(first, 0);
        levelUp(first, 1);
        levelUp(second, 0);
        levelUp(second, 1);
        Permanent duo = addCreatureReady(player1, new KindlesparkDuo());

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(duo), null,
                player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 15);
    }

    @Test
    @DisplayName("Level 2 can't be skipped or gained twice")
    void levelsMustBeGainedInOrder() {
        Permanent talent = harness.addToBattlefieldAndReturn(player1, new ArtistsTalent());

        assertThatThrownBy(() -> levelUp(talent, 1)).isInstanceOf(IllegalStateException.class);
        assertThat(talent.getClassLevel()).isEqualTo(1);
        levelUp(talent, 0);
        assertThatThrownBy(() -> levelUp(talent, 0)).isInstanceOf(IllegalStateException.class);
        assertThat(talent.getClassLevel()).isEqualTo(2);
    }

    @Test
    @DisplayName("A level can be gained only at sorcery speed")
    void levelUpRequiresSorceryTiming() {
        harness.addToBattlefield(player1, new ArtistsTalent());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.UPKEEP);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.RED, 3);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    private void levelUp(Permanent talent, int abilityIndex) {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        int talentIndex = gd.playerBattlefields.get(player1.getId()).indexOf(talent);
        harness.activateAbility(player1, talentIndex, abilityIndex, null, null);
        harness.passBothPriorities();
    }
}
