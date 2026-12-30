package com.github.laxika.magicalvibes.layers;

import com.github.laxika.magicalvibes.cards.f.Frogify;
import com.github.laxika.magicalvibes.cards.a.AvatarOfMight;
import com.github.laxika.magicalvibes.cards.g.GiftOfTheDeity;
import com.github.laxika.magicalvibes.cards.g.GlitteringLion;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.n.NerdRage;
import com.github.laxika.magicalvibes.cards.t.TheCaldaia;
import com.github.laxika.magicalvibes.cards.w.WrennAndSix;
import com.github.laxika.magicalvibes.model.Emblem;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.BlitzGrantingEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CountAsCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.CreateEmblemEffect;
import com.github.laxika.magicalvibes.model.effect.GrantTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.MustBeBlockedByAllCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.NoMaximumHandSizeEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.SpellCastingAbilityGrantingEffect;
import com.github.laxika.magicalvibes.model.planar.PlanarObject;
import com.github.laxika.magicalvibes.model.planar.PlanechaseState;
import com.github.laxika.magicalvibes.service.battlefield.StaticAbilitiesInForce;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AvatarOfMight.class, Frogify.class, GiftOfTheDeity.class, GlitteringLion.class, GrizzlyBears.class, NerdRage.class,
        TheCaldaia.class, WrennAndSix.class})
class StaticAbilitiesInForceTest extends BaseCardTest {

    private StaticAbilitiesInForce inForce;

    @BeforeEach
    void reader() {
        inForce = GameTestEngineContext.get().getBean(StaticAbilitiesInForce.class);
    }

    private Permanent enchant(Permanent creature, Permanent aura) {
        aura.setAttachedTo(creature.getId());
        return aura;
    }

    @Test
    @DisplayName("An ability an Aura gives a creature is in force for the creature and its controller")
    void grantedAbility() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        enchant(bears, harness.addToBattlefieldAndReturn(player1, new NerdRage()));

        assertThat(inForce.all(gd, NoMaximumHandSizeEffect.class)).singleElement().satisfies(active -> {
            assertThat(active.permanent()).isSameAs(bears);
            assertThat(active.controllerId()).isEqualTo(player2.getId());
        });
        assertThat(inForce.controlledBy(gd, player1.getId(), NoMaximumHandSizeEffect.class)).isEmpty();
        assertThat(inForce.all(gd, CardEffect.class)).extracting(StaticAbilitiesInForce.InForce::effect)
                .filteredOn(GrantTriggeredAbilityEffect.class::isInstance)
                .as("the Aura's own grant, not the creature's triggered ability").hasSize(1);
    }

    @Test
    @DisplayName("An ability granted before the creature lost all abilities isn't in force")
    void grantedAbilityLostLater() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        enchant(bears, harness.addToBattlefieldAndReturn(player1, new NerdRage()));
        enchant(bears, harness.addToBattlefieldAndReturn(player1, new Frogify()));

        assertThat(inForce.all(gd, NoMaximumHandSizeEffect.class)).isEmpty();
    }

    @Test
    @DisplayName("An ability granted after the creature lost all abilities is in force")
    void abilityGrantedAfterTheLoss() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        enchant(bears, harness.addToBattlefieldAndReturn(player1, new Frogify()));
        enchant(bears, harness.addToBattlefieldAndReturn(player1, new NerdRage()));

        assertThat(inForce.all(gd, NoMaximumHandSizeEffect.class)).hasSize(1);
    }

    @Test
    @DisplayName("The one ability an effect made a creature lose isn't in force")
    void singleAbilityLost() {
        Permanent lion = harness.addToBattlefieldAndReturn(player1, new GlitteringLion());
        assertThat(inForce.all(gd, PreventDamageEffect.class)).hasSize(1);

        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(lion), null, null);
        harness.passBothPriorities();

        assertThat(inForce.all(gd, PreventDamageEffect.class)).isEmpty();
        assertThat(inForce.of(gd, lion, PreventDamageEffect.class)).isEmpty();
    }

    @Test
    @DisplayName("A face-up plane's ability is in force for the planar controller alone")
    void planeAbility() {
        gd.planechase = new PlanechaseState();
        gd.planechase.controllerId = player2.getId();
        PlanarObject plane = new PlanarObject(new TheCaldaia(), gd.nextTimestamp());
        gd.planechase.faceUp.add(plane);

        assertThat(inForce.controlledBy(gd, player1.getId(), BlitzGrantingEffect.class)).isEmpty();
        assertThat(inForce.controlledBy(gd, player2.getId(), BlitzGrantingEffect.class)).singleElement()
                .satisfies(active -> {
                    assertThat(active.permanent()).isNull();
                    assertThat(active.sourceId()).isEqualTo(plane.getId());
                    assertThat(active.sourceKey()).isEqualTo(plane.getId().toString());
                    assertThat(active.conditionContext().controllerId()).isEqualTo(player2.getId());
                });
    }

    @Test
    @DisplayName("An emblem's ability is in force for its controller")
    void emblemAbility() {
        WrennAndSix planeswalker = new WrennAndSix();
        CreateEmblemEffect create = planeswalker.getActivatedAbilities().stream()
                .flatMap(ability -> ability.getEffects().stream())
                .filter(CreateEmblemEffect.class::isInstance).map(CreateEmblemEffect.class::cast)
                .findFirst().orElseThrow();
        gd.emblems.add(new Emblem(player1.getId(), create.staticEffects(), planeswalker));

        assertThat(inForce.controlledBy(gd, player1.getId(), SpellCastingAbilityGrantingEffect.class)).singleElement()
                .satisfies(active -> {
                    assertThat(active.sourceId()).as("an emblem has no id").isNull();
                    assertThat(active.sourceKey()).isEqualTo("emblem-0");
                    assertThat(active.originalCardId()).isEqualTo(planeswalker.getId());
                });
        assertThat(inForce.controlledBy(gd, player2.getId(), SpellCastingAbilityGrantingEffect.class)).isEmpty();
    }

    @Test
    @DisplayName("One permanent's abilities are its own and the granted ones, not its Aura's")
    void onePermanent() {
        Permanent lion = harness.addToBattlefieldAndReturn(player1, new GlitteringLion());
        Permanent aura = enchant(lion, harness.addToBattlefieldAndReturn(player1, new NerdRage()));

        assertThat(inForce.of(gd, lion, PreventDamageEffect.class)).hasSize(1);
        assertThat(inForce.of(gd, lion, NoMaximumHandSizeEffect.class)).hasSize(1);
        assertThat(inForce.of(gd, aura, NoMaximumHandSizeEffect.class)).isEmpty();
        assertThat(inForce.grantedTo(gd, lion, PreventDamageEffect.class)).isEmpty();
        assertThat(inForce.grantedTo(gd, lion, NoMaximumHandSizeEffect.class)).hasSize(1);
    }

    @Test
    @DisplayName("A permanent has an ability it was granted until it loses all abilities")
    void hasGrantedAbility() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        assertThat(inForce.has(gd, bears, NoMaximumHandSizeEffect.class)).isFalse();

        enchant(bears, harness.addToBattlefieldAndReturn(player1, new NerdRage()));
        assertThat(inForce.has(gd, bears, NoMaximumHandSizeEffect.class)).isTrue();

        enchant(bears, harness.addToBattlefieldAndReturn(player1, new Frogify()));
        assertThat(inForce.has(gd, bears, NoMaximumHandSizeEffect.class)).isFalse();
    }

    @Test
    @DisplayName("Asking for a creature-count ability inside a card's own condition doesn't judge that condition again")
    void askedFromOwnCondition() {
        Permanent avatar = harness.addToBattlefieldAndReturn(player1, new AvatarOfMight());
        harness.addToBattlefield(player2, new GrizzlyBears());

        assertThat(inForce.of(gd, avatar, CardEffect.class)).isEmpty();
        assertThat(inForce.all(gd, CountAsCreaturesEffect.class)).isEmpty();
    }

    @Test
    @DisplayName("An Aura's ability about the creature it enchants is the Aura's")
    void attachmentsOwnAbility() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent gift = enchant(bears, harness.addToBattlefieldAndReturn(player1, new GiftOfTheDeity()));
        enchant(bears, harness.addToBattlefieldAndReturn(player2, new NerdRage()));

        assertThat(inForce.attachedTo(gd, bears, MustBeBlockedByAllCreaturesEffect.class)).singleElement()
                .satisfies(active -> {
                    assertThat(active.permanent()).isSameAs(gift);
                    assertThat(active.controllerId()).isEqualTo(player1.getId());
                });
        assertThat(inForce.of(gd, bears, MustBeBlockedByAllCreaturesEffect.class)).isEmpty();
    }

    @Test
    @DisplayName("An ability for an enchanted creature of one color isn't in force on a creature of another")
    void enchantedPermanentCondition() {
        Permanent lion = harness.addToBattlefieldAndReturn(player1, new GlitteringLion());
        enchant(lion, harness.addToBattlefieldAndReturn(player1, new GiftOfTheDeity()));

        assertThat(inForce.any(gd, MustBeBlockedByAllCreaturesEffect.class)).isFalse();
    }

    @Test
    @DisplayName("Two equal abilities have different keys, and each keeps its own while the other's source leaves")
    void keysTellEffectsApart() {
        harness.addToBattlefield(player1, new GlitteringLion());
        harness.addToBattlefield(player1, new GlitteringLion());
        var both = inForce.all(gd, PreventDamageEffect.class);
        assertThat(both).extracting(StaticAbilitiesInForce.InForce::key).hasSize(2).doesNotHaveDuplicates();

        gd.playerBattlefields.get(player1.getId()).remove(both.getFirst().permanent());

        assertThat(inForce.all(gd, PreventDamageEffect.class)).extracting(StaticAbilitiesInForce.InForce::key)
                .containsExactly(both.getLast().key());
    }
}
