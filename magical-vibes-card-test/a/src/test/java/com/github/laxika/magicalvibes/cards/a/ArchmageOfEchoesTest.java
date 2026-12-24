package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DarksteelRelic;
import com.github.laxika.magicalvibes.cards.f.FaerieNoble;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HighFaeNegotiator;
import com.github.laxika.magicalvibes.cards.h.HypnoticSprite;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.cards.w.WanderingMage;
import com.github.laxika.magicalvibes.cards.w.Willbender;
import com.github.laxika.magicalvibes.cards.w.WoodlandChangeling;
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

@CardUsed({ArchmageOfEchoes.class, FaerieNoble.class, WanderingMage.class, GrizzlyBears.class, HypnoticSprite.class,
        WoodlandChangeling.class, Willbender.class, DarksteelRelic.class, HighFaeNegotiator.class, Aethersnatch.class})
class ArchmageOfEchoesTest extends BaseCardTest {

    @Test
    @DisplayName("Copies a Faerie permanent spell as a token")
    void copiesFaeriePermanentSpellAsToken() {
        harness.addToBattlefield(player1, new ArchmageOfEchoes());
        harness.setHand(player1, List.of(new FaerieNoble()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.stack).anySatisfy(entry -> {
            assertThat(entry.getEntryType()).isEqualTo(StackEntryType.CREATURE_SPELL);
            assertThat(entry.isCopy()).isTrue();
        });

        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().isToken()
                        && permanent.getCard().getName().equals("Faerie Noble"));
    }

    @Test
    @DisplayName("Copies a Wizard permanent spell as a token")
    void copiesWizardPermanentSpellAsToken() {
        harness.addToBattlefield(player1, new ArchmageOfEchoes());
        harness.setHand(player1, List.of(new WanderingMage()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.stack).anySatisfy(entry -> assertThat(entry.isCopy()).isTrue());

        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().isToken()
                        && permanent.getCard().getName().equals("Wandering Mage"));
    }

    @Test
    @DisplayName("Does not copy a non-Faerie, non-Wizard permanent spell")
    void doesNotCopyOtherPermanentSpell() {
        harness.addToBattlefield(player1, new ArchmageOfEchoes());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getCard().isToken());
    }

    @Test
    @DisplayName("The copy resolves first and only the copy becomes a token")
    void originalAndCopyBothEnter() {
        harness.addToBattlefield(player1, new ArchmageOfEchoes());

        harness.castFromHand(player1, new HypnoticSprite(), "{U}{U}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Hypnotic Sprite")).singleElement()
                .satisfies(sprite -> assertThat(sprite.getCard().isToken()).isTrue());

        resolveAllTriggers();

        assertThat(findPermanents(player1, "Hypnotic Sprite")).hasSize(2)
                .filteredOn(sprite -> sprite.getCard().isToken()).hasSize(1);
    }

    @Test
    @DisplayName("Copies a changeling spell, which is both a Faerie and a Wizard, only once")
    void copiesChangelingSpellOnce() {
        harness.addToBattlefield(player1, new ArchmageOfEchoes());

        harness.castFromHand(player1, new WoodlandChangeling(), "{1}{G}");
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Woodland Changeling")).hasSize(2)
                .filteredOn(changeling -> changeling.getCard().isToken()).hasSize(1);
    }

    @Test
    @DisplayName("Does not trigger for a Faerie spell an opponent casts")
    void doesNotTriggerForOpponentsSpell() {
        harness.addToBattlefield(player1, new ArchmageOfEchoes());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castFromHand(player2, new HypnoticSprite(), "{U}{U}");

        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();
        assertThat(findPermanents(player1, "Hypnotic Sprite")).isEmpty();
        assertThat(findPermanents(player2, "Hypnotic Sprite")).hasSize(1);
    }

    @Test
    @DisplayName("Does not trigger for its own cast, as it isn't on the battlefield yet")
    void doesNotTriggerForItself() {
        harness.castFromHand(player1, new ArchmageOfEchoes(), "{4}{U}");

        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();
        assertThat(findPermanents(player1, "Archmage of Echoes")).hasSize(1);
    }

    @Test
    @DisplayName("Does not trigger when a Faerie card is cast as its instant Adventure")
    void doesNotTriggerForAdventureOfFaerieCard() {
        harness.addToBattlefield(player1, new ArchmageOfEchoes());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(new HypnoticSprite()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castFromHand(player2, bears, "{1}{G}");
        harness.passPriority(player2);
        harness.castAdventure(player1, 0, bears.getId());

        assertThat(gd.stack).hasSize(2);
    }

    @Test
    @DisplayName("Does not trigger for a Wizard card cast face down, which has no creature types")
    void doesNotTriggerForFaceDownWizard() {
        harness.addToBattlefield(player1, new ArchmageOfEchoes());
        harness.setHand(player1, List.of(new Willbender()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreatureWithMorph(player1, 0);

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("The copy of a bargained spell is also bargained")
    void copyOfBargainedSpellIsBargained() {
        harness.addToBattlefield(player1, new ArchmageOfEchoes());
        Permanent relic = harness.addToBattlefieldAndReturn(player1, new DarksteelRelic());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new HighFaeNegotiator()));
        harness.addMana(player1, ManaColor.BLACK, 5);

        harness.castKickedCreatureWithPermanent(player1, 0, relic.getId());
        resolveAllTriggers();

        assertThat(findPermanents(player1, "High Fae Negotiator")).hasSize(2);
        harness.assertLife(player1, 26);
        harness.assertLife(player2, 14);
    }

    @Test
    @DisplayName("Still copies the spell if it was countered before the ability resolves")
    void copiesSpellCounteredInResponse() {
        harness.addToBattlefield(player1, new ArchmageOfEchoes());
        HypnoticSprite original = new HypnoticSprite();
        harness.setHand(player2, List.of(new HypnoticSprite()));
        harness.addMana(player2, ManaColor.BLUE, 3);

        harness.castFromHand(player1, original, "{U}{U}");
        harness.passPriority(player1);
        harness.castAdventure(player2, 0, original.getId());
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Hypnotic Sprite");
        assertThat(findPermanents(player1, "Hypnotic Sprite")).singleElement()
                .satisfies(sprite -> assertThat(sprite.getCard().isToken()).isTrue());
    }

    @Test
    @DisplayName("Archmage's controller gets the copy even if an opponent gained control of the original spell")
    void abilityControllerControlsCopyOfStolenSpell() {
        harness.addToBattlefield(player1, new ArchmageOfEchoes());
        HypnoticSprite original = new HypnoticSprite();
        harness.setHand(player2, List.of(new Aethersnatch()));
        harness.addMana(player2, ManaColor.BLUE, 6);

        harness.castFromHand(player1, original, "{U}{U}");
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, original.getId());
        resolveAllTriggers();

        assertThat(findPermanents(player2, "Hypnotic Sprite")).singleElement()
                .satisfies(sprite -> assertThat(sprite.getCard().isToken()).isFalse());
        assertThat(findPermanents(player1, "Hypnotic Sprite")).singleElement()
                .satisfies(sprite -> assertThat(sprite.getCard().isToken()).isTrue());
    }

    @Test
    @CardUsed({ArchmageOfEchoes.class, Unsummon.class})
    @DisplayName("Ward counters an opponent's spell that targets it when they can't pay {2}")
    void wardCountersAnOpponentsSpell() {
        Permanent warded = harness.addToBattlefieldAndReturn(player1, new ArchmageOfEchoes());
        harness.setHand(player2, List.of(new Unsummon()));
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.castInstant(player2, 0, warded.getId());
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(warded);
        harness.assertInGraveyard(player2, "Unsummon");
    }
}
