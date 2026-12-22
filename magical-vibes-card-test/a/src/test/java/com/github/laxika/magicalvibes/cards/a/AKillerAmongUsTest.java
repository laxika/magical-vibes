package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CribSwap;
import com.github.laxika.magicalvibes.cards.s.StealEnchantment;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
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

@CardUsed({AKillerAmongUs.class, CribSwap.class, StealEnchantment.class})
class AKillerAmongUsTest extends BaseCardTest {

    @Test
    @DisplayName("Tokens exist before the secret choice is requested during the enter trigger")
    void createsTokensBeforeRequestingChoice() {
        harness.setHand(player1, List.of(new AKillerAmongUs()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.castEnchantment(player1, 0);
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        assertThat(findPermanents(player1, "Human")).hasSize(1);
        assertThat(findPermanents(player1, "Merfolk")).hasSize(1);
        assertThat(findPermanents(player1, "Goblin")).hasSize(1);
        harness.handleListChoice(player1, CardSubtype.GOBLIN.name());
        resolveAllTriggers();
    }

    @Test
    @DisplayName("The chosen type is revealed as an activation cost before anyone can respond")
    void revealsTypeBeforeResolution() {
        Permanent killer = castAndChoose(CardSubtype.GOBLIN);
        Permanent goblin = findPermanent(player1, "Goblin");
        goblin.setSummoningSick(false);
        goblin.setAttacking(true);

        harness.activateAbility(player1, battlefieldIndex(killer), 0, null, goblin.getId());

        assertThat(gameLogContains("reveals the chosen creature type: Goblin")).isTrue();
        assertThat(goblin.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(killer);
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("A nonattacking token is not a legal target and the enchantment is not sacrificed")
    void rejectsNonattackingToken() {
        Permanent killer = castAndChoose(CardSubtype.MERFOLK);
        Permanent merfolk = findPermanent(player1, "Merfolk");

        assertThatThrownBy(() -> harness.activateAbility(player1, battlefieldIndex(killer),
                0, null, merfolk.getId())).isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(killer);
        assertThat(merfolk.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Deathtouch expires at end of turn while the three counters remain")
    void deathtouchExpiresButCountersRemain() {
        Permanent killer = castAndChoose(CardSubtype.MERFOLK);
        Permanent merfolk = findPermanent(player1, "Merfolk");
        merfolk.setSummoningSick(false);
        merfolk.setAttacking(true);
        harness.activateAbility(player1, battlefieldIndex(killer), 0, null, merfolk.getId());
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, merfolk, Keyword.DEATHTOUCH)).isTrue();
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(TurnStep.UPKEEP);

        assertThat(gqs.hasKeyword(gd, merfolk, Keyword.DEATHTOUCH)).isFalse();
        assertThat(merfolk.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("Enters with Human, Merfolk, and Goblin tokens and keeps the creature type secret")
    void createsTokensAndHidesChoice() {
        castAndChoose(CardSubtype.HUMAN);

        assertThat(findPermanents(player1, "Human")).hasSize(1);
        assertThat(findPermanents(player1, "Merfolk")).hasSize(1);
        assertThat(findPermanents(player1, "Goblin")).hasSize(1);
        assertThat(gameLogContains("chooses Human for A Killer Among Us")).isFalse();
    }

    @Test
    @DisplayName("A matching attacking token gets three counters and deathtouch after the source is sacrificed")
    void matchingAttackingTokenGetsCountersAndDeathtouch() {
        Permanent killer = castAndChoose(CardSubtype.HUMAN);
        Permanent human = findPermanent(player1, "Human");
        human.setSummoningSick(false);
        human.setAttacking(true);

        harness.activateAbility(player1, battlefieldIndex(killer), 0, null, human.getId());
        harness.passBothPriorities();

        assertThat(human.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, human, Keyword.DEATHTOUCH)).isTrue();
        assertThat(gameLogContains("reveals the chosen creature type: Human")).isTrue();
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(killer);
    }

    @Test
    @DisplayName("A different attacking token can be targeted but gets no bonus")
    void differentAttackingTokenGetsNoBonus() {
        Permanent killer = castAndChoose(CardSubtype.HUMAN);
        Permanent merfolk = findPermanent(player1, "Merfolk");
        merfolk.setSummoningSick(false);
        merfolk.setAttacking(true);

        harness.activateAbility(player1, battlefieldIndex(killer), 0, null, merfolk.getId());
        harness.passBothPriorities();

        assertThat(merfolk.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gqs.hasKeyword(gd, merfolk, Keyword.DEATHTOUCH)).isFalse();
    }

    @Test
    @DisplayName("A player who gains control of the enchantment can't reveal the type its former controller chose")
    void newControllerCannotActivate() {
        Permanent killer = castAndChoose(CardSubtype.GOBLIN);
        Permanent goblin = findPermanent(player1, "Goblin");
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new StealEnchantment()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.castEnchantment(player2, 0, killer.getId());
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(killer);
        goblin.setAttacking(true);
        int killerIndex = gd.playerBattlefields.get(player2.getId()).indexOf(killer);

        assertThatThrownBy(() -> harness.activateAbility(player2, killerIndex, 0, null, goblin.getId()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(killer);
        assertThat(gameLogContains("reveals the chosen creature type")).isFalse();
    }

    @Test
    @DisplayName("The ability can't be activated when no creature type was chosen")
    void cannotActivateWithoutChosenType() {
        castAndChoose(CardSubtype.GOBLIN);
        Permanent goblin = findPermanent(player1, "Goblin");
        goblin.setAttacking(true);
        Permanent withoutChoice = harness.addToBattlefieldAndReturn(player1, new AKillerAmongUs());

        assertThatThrownBy(() -> harness.activateAbility(player1, battlefieldIndex(withoutChoice),
                0, null, goblin.getId())).isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(withoutChoice);
    }

    @Test
    @DisplayName("An attacking changeling token made by another card is the chosen type")
    void changelingTokenFromAnotherCardGetsBonus() {
        Permanent killer = castAndChoose(CardSubtype.MERFOLK);
        harness.setHand(player1, List.of(new CribSwap()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castAndResolveInstant(player1, 0, findPermanent(player1, "Human").getId());
        Permanent shapeshifter = findPermanent(player1, "Shapeshifter");
        shapeshifter.setAttacking(true);

        harness.activateAbility(player1, battlefieldIndex(killer), 0, null, shapeshifter.getId());
        harness.passBothPriorities();

        assertThat(shapeshifter.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, shapeshifter, Keyword.DEATHTOUCH)).isTrue();
    }

    @Test
    @DisplayName("Two copies keep their own chosen types")
    void copiesKeepSeparateChoices() {
        Permanent goblinKiller = castAndChoose(CardSubtype.GOBLIN);
        castAndChoose(CardSubtype.HUMAN);
        Permanent humanKiller = findPermanents(player1, "A Killer Among Us").stream()
                .filter(permanent -> permanent != goblinKiller)
                .findFirst().orElseThrow();
        Permanent goblin = findPermanents(player1, "Goblin").getFirst();
        goblin.setAttacking(true);

        harness.activateAbility(player1, battlefieldIndex(humanKiller), 0, null, goblin.getId());
        harness.passBothPriorities();
        assertThat(goblin.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();

        harness.activateAbility(player1, battlefieldIndex(goblinKiller), 0, null, goblin.getId());
        harness.passBothPriorities();
        assertThat(goblin.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, goblin, Keyword.DEATHTOUCH)).isTrue();
    }

    private Permanent castAndChoose(CardSubtype subtype) {
        harness.setHand(player1, List.of(new AKillerAmongUs()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.castEnchantment(player1, 0);
        resolveAllTriggers();
        harness.handleListChoice(player1, subtype.name());
        resolveAllTriggers();
        return findPermanent(player1, "A Killer Among Us");
    }

    private int battlefieldIndex(Permanent permanent) {
        return gd.playerBattlefields.get(player1.getId()).indexOf(permanent);
    }
}
