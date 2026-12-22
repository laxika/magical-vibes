package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.k.KembaKhaRegent;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AngelicFieldMarshal.class, GrizzlyBears.class, KembaKhaRegent.class})
class AngelicFieldMarshalTest extends BaseCardTest {

    @Test
    @DisplayName("Lieutenant grants +2/+2 and vigilance while you control your commander")
    void lieutenantBonusesApplyWhileControllingCommander() {
        Card commander = new KembaKhaRegent();
        gd.makeCommander(player1.getId(), commander);
        Permanent marshal = harness.addToBattlefieldAndReturn(player1, new AngelicFieldMarshal());
        Permanent ally = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefieldAndReturn(player1, commander);
        Permanent opponent = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        assertThat(gqs.getEffectivePower(gd, marshal)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, marshal)).isEqualTo(5);
        assertThat(gqs.hasKeyword(gd, marshal, Keyword.VIGILANCE)).isTrue();
        assertThat(gqs.hasKeyword(gd, ally, Keyword.VIGILANCE)).isTrue();
        assertThat(gqs.hasKeyword(gd, opponent, Keyword.VIGILANCE)).isFalse();
    }

    @Test
    @DisplayName("Lieutenant bonuses disappear when your commander leaves the battlefield")
    void lieutenantBonusesDisappearWhenCommanderLeaves() {
        Card commander = new KembaKhaRegent();
        gd.makeCommander(player1.getId(), commander);
        Permanent marshal = harness.addToBattlefieldAndReturn(player1, new AngelicFieldMarshal());
        Permanent commanderPermanent = harness.addToBattlefieldAndReturn(player1, commander);

        assertThat(gqs.getEffectivePower(gd, marshal)).isEqualTo(5);
        assertThat(gqs.hasKeyword(gd, marshal, Keyword.VIGILANCE)).isTrue();

        gd.playerBattlefields.get(player1.getId()).remove(commanderPermanent);

        assertThat(gqs.getEffectivePower(gd, marshal)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, marshal, Keyword.VIGILANCE)).isFalse();
    }

    @Test
    @DisplayName("A commander controlled by another player does not satisfy lieutenant")
    void opponentsCommanderDoesNotSatisfyLieutenant() {
        Card commander = new KembaKhaRegent();
        gd.makeCommander(player1.getId(), commander);
        Permanent marshal = harness.addToBattlefieldAndReturn(player1, new AngelicFieldMarshal());
        harness.addToBattlefieldAndReturn(player2, commander);

        assertThat(gqs.getEffectivePower(gd, marshal)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, marshal, Keyword.VIGILANCE)).isFalse();
    }

    @Test
    @DisplayName("A different copy of your commander does not enable lieutenant")
    void anotherCopyOfCommanderDoesNotEnableLieutenant() {
        gd.makeCommander(player1.getId(), new KembaKhaRegent());
        Permanent marshal = harness.addToBattlefieldAndReturn(player1, new AngelicFieldMarshal());
        Permanent copy = harness.addToBattlefieldAndReturn(player1, new KembaKhaRegent());

        assertThat(gqs.getEffectivePower(gd, marshal)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, marshal)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, marshal, Keyword.VIGILANCE)).isFalse();
        assertThat(gqs.hasKeyword(gd, copy, Keyword.VIGILANCE)).isFalse();
    }

    @Test
    @DisplayName("Controlling another player's commander does not enable lieutenant")
    void controllingOpponentsCommanderDoesNotEnableLieutenant() {
        Card commander = new KembaKhaRegent();
        gd.makeCommander(player2.getId(), commander);
        Permanent marshal = harness.addToBattlefieldAndReturn(player1, new AngelicFieldMarshal());
        Permanent stolenCommander = harness.addToBattlefieldAndReturn(player1, commander);

        assertThat(gqs.getEffectivePower(gd, marshal)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, marshal)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, marshal, Keyword.VIGILANCE)).isFalse();
        assertThat(gqs.hasKeyword(gd, stolenCommander, Keyword.VIGILANCE)).isFalse();
    }

    @Test
    @DisplayName("After a control change, lieutenant checks the new controller's commander")
    void controlChangeChecksNewControllersCommander() {
        Card ownersCommander = new KembaKhaRegent();
        gd.makeCommander(player1.getId(), ownersCommander);
        harness.addToBattlefieldAndReturn(player1, ownersCommander);
        Permanent ownersBears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent marshal = harness.addToBattlefieldAndReturn(player1, new AngelicFieldMarshal());
        Permanent newControllersBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        assertThat(gqs.getEffectivePower(gd, marshal)).isEqualTo(5);

        gd.playerBattlefields.get(player1.getId()).remove(marshal);
        gd.playerBattlefields.get(player2.getId()).add(marshal);

        assertThat(gqs.getEffectivePower(gd, marshal)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, ownersBears, Keyword.VIGILANCE)).isFalse();
        assertThat(gqs.hasKeyword(gd, newControllersBears, Keyword.VIGILANCE)).isFalse();

        Card newControllersCommander = new KembaKhaRegent();
        gd.makeCommander(player2.getId(), newControllersCommander);
        harness.addToBattlefieldAndReturn(player2, newControllersCommander);

        assertThat(gqs.getEffectivePower(gd, marshal)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, marshal)).isEqualTo(5);
        assertThat(gqs.hasKeyword(gd, newControllersBears, Keyword.VIGILANCE)).isTrue();
        assertThat(gqs.hasKeyword(gd, ownersBears, Keyword.VIGILANCE)).isFalse();
    }

    @Test
    @DisplayName("A damaged Marshal is destroyed when losing control of your commander makes the damage lethal")
    void losingCommanderMakesMarkedDamageLethal() {
        Card commander = new KembaKhaRegent();
        gd.makeCommander(player1.getId(), commander);
        Permanent commanderPermanent = harness.addToBattlefieldAndReturn(player1, commander);
        Permanent marshal = harness.addToBattlefieldAndReturn(player1, new AngelicFieldMarshal());
        marshal.setMarkedDamage(4);

        harness.runStateBasedActions();
        harness.assertOnBattlefield(player1, "Angelic Field Marshal");

        gd.playerBattlefields.get(player1.getId()).remove(commanderPermanent);
        gd.playerBattlefields.get(player2.getId()).add(commanderPermanent);
        harness.runStateBasedActions();

        harness.assertNotOnBattlefield(player1, "Angelic Field Marshal");
        harness.assertInGraveyard(player1, "Angelic Field Marshal");
    }

    @Test
    @DisplayName("Other creatures lose vigilance when Angelic Field Marshal leaves the battlefield")
    void vigilanceEndsWhenMarshalLeaves() {
        Card commander = new KembaKhaRegent();
        gd.makeCommander(player1.getId(), commander);
        harness.addToBattlefieldAndReturn(player1, commander);
        Permanent ally = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent marshal = harness.addToBattlefieldAndReturn(player1, new AngelicFieldMarshal());
        assertThat(gqs.hasKeyword(gd, ally, Keyword.VIGILANCE)).isTrue();

        gd.playerBattlefields.get(player1.getId()).remove(marshal);

        assertThat(gqs.hasKeyword(gd, ally, Keyword.VIGILANCE)).isFalse();
    }

    @Test
    @DisplayName("Lieutenant grants vigilance to your commander and creatures entering later")
    void lieutenantAppliesToCommanderAndLaterCreatures() {
        Card commander = new KembaKhaRegent();
        gd.makeCommander(player1.getId(), commander);
        Permanent marshal = harness.addToBattlefieldAndReturn(player1, new AngelicFieldMarshal());

        assertThat(gqs.getEffectivePower(gd, marshal)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, marshal, Keyword.VIGILANCE)).isFalse();

        Permanent commanderPermanent = harness.addToBattlefieldAndReturn(player1, commander);
        assertThat(gqs.getEffectivePower(gd, marshal)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, marshal)).isEqualTo(5);
        assertThat(gqs.hasKeyword(gd, commanderPermanent, Keyword.VIGILANCE)).isTrue();
        assertThat(gqs.getEffectivePower(gd, commanderPermanent)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, commanderPermanent)).isEqualTo(4);

        Permanent laterMarshal = harness.addToBattlefieldAndReturn(player1, new AngelicFieldMarshal());
        assertThat(gqs.hasKeyword(gd, laterMarshal, Keyword.VIGILANCE)).isTrue();
        assertThat(gqs.getEffectivePower(gd, marshal)).isEqualTo(5);

        gd.playerBattlefields.get(player1.getId()).remove(commanderPermanent);
        assertThat(gqs.getEffectivePower(gd, marshal)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, marshal)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, marshal, Keyword.VIGILANCE)).isFalse();
        assertThat(gqs.hasKeyword(gd, laterMarshal, Keyword.VIGILANCE)).isFalse();
    }
}
