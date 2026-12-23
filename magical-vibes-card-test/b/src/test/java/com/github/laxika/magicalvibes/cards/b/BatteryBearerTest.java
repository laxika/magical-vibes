package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.cards.a.ArgothianSprite;
import com.github.laxika.magicalvibes.cards.c.ChaliceOfTheVoid;
import com.github.laxika.magicalvibes.cards.g.GnarlrootPallbearer;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GildedLotus;
import com.github.laxika.magicalvibes.cards.g.GoForTheThroat;
import com.github.laxika.magicalvibes.cards.w.WurmcoilEngine;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BatteryBearer.class, GrizzlyBears.class, GildedLotus.class, WurmcoilEngine.class,
        ArgothianSprite.class, BoulderbranchGolem.class, ChaliceOfTheVoid.class, GnarlrootPallbearer.class,
        GoForTheThroat.class})
class BatteryBearerTest extends BaseCardTest {

    @Test
    @DisplayName("Your creatures lose the mana ability when Battery Bearer leaves the battlefield")
    void creaturesLoseManaAbilityWhenBearerDies() {
        Permanent bearer = addCreatureReady(player1, new BatteryBearer());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new GoForTheThroat()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castAndResolveInstant(player1, 0, bearer.getId());

        harness.assertInGraveyard(player1, "Battery Bearer");
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(bears.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Noncreature permanents you control don't get the mana ability")
    void doesNotGrantManaAbilityToNoncreaturePermanents() {
        harness.addToBattlefield(player1, new BatteryBearer());
        Permanent lotus = harness.addToBattlefieldAndReturn(player1, new GildedLotus());

        assertThatThrownBy(() -> harness.activateAbility(player1, 1, 1, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid ability index");

        assertThat(lotus.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Each Battery Bearer you control draws a card for the same large artifact spell")
    void eachBearerTriggersSeparately() {
        harness.addToBattlefield(player1, new BatteryBearer());
        harness.addToBattlefield(player1, new BatteryBearer());
        harness.setHand(player1, List.of(new WurmcoilEngine()));
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new ArgothianSprite()));
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.castCreature(player1, 0);
        assertThat(gd.stack).hasSize(3);
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertInHand(player1, "Grizzly Bears");
        harness.assertInHand(player1, "Argothian Sprite");
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Battery Bearer gives your creatures a Powerstone mana ability")
    void grantsRestrictedManaAbilityToYourCreatures() {
        harness.addToBattlefield(player1, new BatteryBearer());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        harness.activateAbility(player1, 1, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.NonartifactSpellsProhibited.class::isInstance, ManaColor.COLORLESS)).isEqualTo(1);
        assertThat(bears.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Casting an artifact with mana value 6 or greater triggers a draw")
    void largeArtifactSpellTriggersDraw() {
        harness.addToBattlefield(player1, new BatteryBearer());
        harness.setHand(player1, List.of(new WurmcoilEngine()));
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Casting an artifact with mana value less than 6 does not trigger a draw")
    void smallArtifactSpellDoesNotTrigger() {
        harness.addToBattlefield(player1, new BatteryBearer());
        harness.setHand(player1, List.of(new GildedLotus()));
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.castArtifact(player1, 0);

        GameData gameData = harness.getGameData();
        assertThat(gameData.stack).hasSize(1);
        assertThat(gameData.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.ARTIFACT_SPELL);
    }

    @Test
    @DisplayName("Battery Bearer has the mana ability itself, and it doesn't use the stack")
    void bearerGrantsManaAbilityToItselfWithoutUsingTheStack() {
        Permanent bearer = addCreatureReady(player1, new BatteryBearer());

        harness.activateAbility(player1, 0, null, null);

        assertThat(bearer.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.NonartifactSpellsProhibited.class::isInstance, ManaColor.COLORLESS)).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A summoning-sick creature can't use the granted mana ability")
    void grantedTapAbilityCannotBeUsedWhileSummoningSick() {
        Permanent bearer = harness.addToBattlefieldAndReturn(player1, new BatteryBearer());
        bearer.setSummoningSick(true);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(bearer.isTapped()).isFalse();
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.NonartifactSpellsProhibited.class::isInstance, ManaColor.COLORLESS)).isZero();
    }

    @Test
    @DisplayName("Creatures an opponent controls don't get the mana ability")
    void doesNotGrantManaAbilityToOpponentsCreatures() {
        harness.addToBattlefield(player1, new BatteryBearer());
        Permanent sprite = addCreatureReady(player2, new ArgothianSprite());

        assertThatThrownBy(() -> harness.activateAbility(player2, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid ability index");

        assertThat(sprite.isTapped()).isFalse();
        assertThat(gd.playerManaPools.get(player2.getId()).getRestrictedMana(ManaRestriction.NonartifactSpellsProhibited.class::isInstance, ManaColor.COLORLESS)).isZero();
    }

    @Test
    @DisplayName("The granted mana can't be spent to cast a nonartifact spell")
    void restrictedManaCannotPayForANonartifactSpell() {
        addCreatureReady(player1, new BatteryBearer());
        harness.setHand(player1, List.of(new ArgothianSprite()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.activateAbility(player1, 0, null, null);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.NonartifactSpellsProhibited.class::isInstance, ManaColor.COLORLESS)).isEqualTo(1);
    }

    @Test
    @DisplayName("The granted mana can be spent to cast an artifact spell")
    void restrictedManaCanPayForAnArtifactSpell() {
        addCreatureReady(player1, new BatteryBearer());
        harness.setHand(player1, List.of(new BoulderbranchGolem()));
        harness.addMana(player1, ManaColor.COLORLESS, 6);
        harness.activateAbility(player1, 0, null, null);

        harness.castCreature(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.NonartifactSpellsProhibited.class::isInstance, ManaColor.COLORLESS)).isZero();
        assertThat(gd.stack).hasSize(2);
        assertThat(gd.stack.getLast().getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
    }

    @Test
    @DisplayName("The granted mana can be spent on a nonartifact creature's activated ability")
    void restrictedManaCanPayForANonartifactCreaturesActivatedAbility() {
        addCreatureReady(player1, new BatteryBearer());
        Permanent sprite = harness.addToBattlefieldAndReturn(player1, new ArgothianSprite());
        harness.addMana(player1, ManaColor.COLORLESS, 6);
        harness.activateAbility(player1, 0, null, null);

        harness.activateAbility(player1, 1, 0, null, null);
        harness.passBothPriorities();

        assertThat(sprite.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.NonartifactSpellsProhibited.class::isInstance, ManaColor.COLORLESS)).isZero();
    }

    @Test
    @DisplayName("An opponent casting a large artifact spell doesn't trigger the draw")
    void opponentCastingALargeArtifactDoesNotTriggerDraw() {
        harness.addToBattlefield(player1, new BatteryBearer());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new BoulderbranchGolem()));
        harness.addMana(player2, ManaColor.COLORLESS, 7);

        harness.castCreature(player2, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.ARTIFACT_SPELL);
    }

    @Test
    @DisplayName("Casting a nonartifact spell with mana value 6 doesn't trigger the draw")
    void largeNonartifactSpellDoesNotTriggerDraw() {
        harness.addToBattlefield(player1, new BatteryBearer());
        harness.setHand(player1, List.of(new GnarlrootPallbearer()));
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.CREATURE_SPELL);
    }

    @Test
    @DisplayName("A prototyped artifact spell is checked with its prototype mana value")
    void prototypeSpellUsesItsPrototypeManaValueForTheDrawCondition() {
        harness.addToBattlefield(player1, new BatteryBearer());
        harness.setHand(player1, List.of(new BoulderbranchGolem()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.GREEN, 1);

        casts.playCardWithAlternateCost(player1, 0, 0, null, null, List.of());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.ARTIFACT_SPELL);
    }

    @Test
    @DisplayName("The chosen X counts toward mana value 6, and the draw resolves before the spell")
    void xArtifactSpellWithManaValueSixTriggersDrawBeforeResolving() {
        harness.addToBattlefield(player1, new BatteryBearer());
        harness.setHand(player1, List.of(new ChaliceOfTheVoid()));
        harness.setLibrary(player1, List.of(new BatteryBearer()));
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.castArtifact(player1, 0, 3);

        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();

        harness.assertInHand(player1, "Battery Bearer");
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.ARTIFACT_SPELL);
        harness.assertNotOnBattlefield(player1, "Chalice of the Void");
    }

    @Test
    @DisplayName("An artifact spell whose chosen X leaves its mana value below 6 doesn't trigger the draw")
    void xArtifactSpellBelowManaValueSixDoesNotTriggerDraw() {
        harness.addToBattlefield(player1, new BatteryBearer());
        harness.setHand(player1, List.of(new ChaliceOfTheVoid()));
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castArtifact(player1, 0, 2);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.ARTIFACT_SPELL);
    }
}
