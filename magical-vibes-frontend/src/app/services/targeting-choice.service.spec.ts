import { signal, WritableSignal } from '@angular/core';
import { TargetingChoiceService } from './targeting-choice.service';
import { ActivatedAbilityView, Card, Game, MessageType, Permanent, StackEntry, ValidTargetsResponse, WebsocketService } from './websocket.service';

const ME = 'me';

/** Minimal untapped land Permanent with "{T}: Add {G}." — only the fields canTapPermanent reads. */
function land(id: string): Permanent {
  return {
    id,
    tapped: false,
    summoningSick: false,
    card: {
      id,
      name: id,
      type: 'LAND',
      activatedAbilities: [abilityView({
        description: '{T}: Add {G}.', requiresTap: true, manaCost: null, isManaAbility: true,
      })],
    } as unknown as Card,
  } as unknown as Permanent;
}

/** Minimal Game with `me` holding priority. */
function gameWithPriority(): Game {
  return { priorityPlayerId: ME, playerIds: [ME, 'opp'] } as unknown as Game;
}

function makeService(battlefield: Permanent[]): TargetingChoiceService {
  const ws = { currentUser: { userId: ME }, send: () => {} } as unknown as WebsocketService;
  const service = new TargetingChoiceService(ws);
  service.init(
    signal(gameWithPriority()),
    () => battlefield,
    () => [],
    () => 0,
  );
  return service;
}

describe('TargetingChoiceService land tappability during targeting', () => {
  it('marks untapped lands tappable when no target selection is in progress', () => {
    const service = makeService([land('plains')]);

    expect(service.selectingAbilityTarget).toBe(false);
    expect(service.canTapPermanent(0)).toBe(true);
  });

  it('suppresses land tapping while choosing a permanent/player target', () => {
    const service = makeService([land('plains')]);

    // Simulate a cast that requested valid targets and is now waiting on a pick.
    service.selectingTarget = true;

    expect(service.selectingAbilityTarget).toBe(true);
    expect(service.canTapPermanent(0)).toBe(false);
  });

  it('suppresses land tapping while choosing a spell target (counterspell)', () => {
    const service = makeService([land('plains')]);

    service.targetingSpell = true;

    expect(service.selectingAbilityTarget).toBe(true);
    expect(service.canTapPermanent(0)).toBe(false);
  });

  it('suppresses land tapping while choosing multiple targets', () => {
    const service = makeService([land('plains')]);

    service.multiTargeting = true;

    expect(service.selectingAbilityTarget).toBe(true);
    expect(service.canTapPermanent(0)).toBe(false);
  });

  it('suppresses land tapping while choosing a graveyard target', () => {
    const service = makeService([land('plains')]);

    service.targetingGraveyard = true;

    expect(service.selectingAbilityTarget).toBe(true);
    expect(service.canTapPermanent(0)).toBe(false);
  });

  it('re-enables land tapping once the target selection is cleared', () => {
    const service = makeService([land('plains')]);

    service.selectingTarget = true;
    expect(service.canTapPermanent(0)).toBe(false);

    // Cancelling targeting clears every targeting flag; lands become tappable again
    // so the player can now pay for the (still-held) cast by tapping mana.
    service.cancelTargeting();

    expect(service.selectingAbilityTarget).toBe(false);
    expect(service.canTapPermanent(0)).toBe(true);
  });
});

/** Activated-ability view with a mana cost — only the fields the payment flow reads. */
function abilityView(overrides: Partial<ActivatedAbilityView> = {}): ActivatedAbilityView {
  return {
    description: 'ability',
    requiresTap: false,
    needsTarget: false,
    needsSpellTarget: false,
    manaCost: '{2}',
    loyaltyCost: null,
    minTargets: 0,
    maxTargets: 0,
    isManaAbility: false,
    variableLoyaltyCost: false,
    variableCounterCostType: null,
    ...overrides,
  } as ActivatedAbilityView;
}

/** Minimal Permanent with the given activated abilities. */
function abilitySource(id: string, abilities: ActivatedAbilityView[]): Permanent {
  return {
    id,
    tapped: false,
    summoningSick: false,
    card: {
      id,
      name: id,
      type: 'CREATURE',
      activatedAbilities: abilities,
    } as unknown as Card,
  } as unknown as Permanent;
}

function gameWithPool(pool: Record<string, number>, priorityPlayerId = ME): Game {
  return { priorityPlayerId, playerIds: [ME, 'opp'], manaPool: pool } as unknown as Game;
}

function makePaymentService(
  battlefield: Permanent[],
  game: WritableSignal<Game | null>,
  sent: any[],
  potentialPayableAbilities: Record<string, number[]> = {},
): TargetingChoiceService {
  const ws = { currentUser: { userId: ME }, send: (m: any) => sent.push(m) } as unknown as WebsocketService;
  const service = new TargetingChoiceService(ws);
  service.init(game, () => battlefield, () => [], () => 0, () => 0,
    () => potentialPayableAbilities);
  return service;
}

describe('TargetingChoiceService MTGO-style ability activation payment', () => {
  it('holds back an unaffordable activation and enters payment mode', () => {
    const perm = abilitySource('pumper', [abilityView()]);
    const sent: any[] = [];
    const service = makePaymentService([perm], signal(gameWithPool({})), sent, { pumper: [0] });

    service.activateAbilityAtIndex(0, 0, perm);

    expect(sent.length).toBe(0);
    expect(service.payingForAbility).toBe(true);
    expect(service.pendingActivationPermanentId).toBe('pumper');
  });

  it('sends an affordable activation immediately', () => {
    const perm = abilitySource('pumper', [abilityView()]);
    const sent: any[] = [];
    const service = makePaymentService([perm], signal(gameWithPool({ G: 2 })), sent);

    service.activateAbilityAtIndex(0, 0, perm);

    expect(sent.length).toBe(1);
    expect(sent[0].type).toBe(MessageType.ACTIVATE_ABILITY);
    expect(service.payingForAbility).toBe(false);
  });

  it('fires the held activation once the pool covers the cost', () => {
    const perm = abilitySource('pumper', [abilityView()]);
    const game = signal<Game | null>(gameWithPool({}));
    const sent: any[] = [];
    const service = makePaymentService([perm], game, sent, { pumper: [0] });
    service.activateAbilityAtIndex(0, 0, perm);

    game.set(gameWithPool({ G: 2 }));
    service.onGameStateUpdate();

    expect(sent.length).toBe(1);
    expect(sent[0].type).toBe(MessageType.ACTIVATE_ABILITY);
    expect(sent[0].permanentIndex).toBe(0);
    expect(service.payingForAbility).toBe(false);
  });

  it('cancel reverts the taps and clears payment mode', () => {
    const perm = abilitySource('pumper', [abilityView()]);
    const sent: any[] = [];
    const service = makePaymentService([perm], signal(gameWithPool({})), sent, { pumper: [0] });
    service.activateAbilityAtIndex(0, 0, perm);

    service.cancelPendingAbility();

    expect(sent.length).toBe(1);
    expect(sent[0].type).toBe(MessageType.REVERT_MANA_ACTIVATIONS);
    expect(service.payingForAbility).toBe(false);
  });

  it('abandons the held activation when priority is lost', () => {
    const perm = abilitySource('pumper', [abilityView()]);
    const game = signal<Game | null>(gameWithPool({}));
    const sent: any[] = [];
    const service = makePaymentService([perm], game, sent, { pumper: [0] });
    service.activateAbilityAtIndex(0, 0, perm);

    game.set(gameWithPool({ G: 2 }, 'opp'));
    service.onGameStateUpdate();

    expect(sent.length).toBe(0);
    expect(service.payingForAbility).toBe(false);
  });

  it('only mana production stays clickable while paying', () => {
    const pumper = abilitySource('pumper', [abilityView()]);
    const otherPumper = abilitySource('other', [abilityView({ manaCost: null })]);
    const manaLand = land('forest');
    const sent: any[] = [];
    const service = makePaymentService(
      [pumper, otherPumper, manaLand], signal(gameWithPool({})), sent, { pumper: [0] });
    service.activateAbilityAtIndex(0, 0, pumper);

    expect(service.canTapPermanent(2)).toBe(true);
    expect(service.canTapPermanent(1)).toBe(false);
  });

  it('locks the held activation\'s own {T}-cost source against mana tapping', () => {
    // A source like Doubling Cube: "{3}, {T}: ..." that could also tap for mana.
    const cube = abilitySource('cube', [
      abilityView({ manaCost: '{3}', requiresTap: true }),
      abilityView({ manaCost: null, requiresTap: true, isManaAbility: true }),
    ]);
    const sent: any[] = [];
    const service = makePaymentService([cube, land('forest')], signal(gameWithPool({})), sent, { cube: [0] });
    service.activateAbilityAtIndex(0, 0, cube);

    expect(service.payingForAbility).toBe(true);
    expect(service.canTapPermanent(0)).toBe(false);
    expect(service.canTapPermanent(1)).toBe(true);
  });

  it('marks an ability usable only when the server listed it as potentially payable', () => {
    const perm = abilitySource('pumper', [abilityView()]);
    const sent: any[] = [];
    const listedService = makePaymentService([perm], signal(gameWithPool({})), sent, { pumper: [0] });
    const unlistedService = makePaymentService([perm], signal(gameWithPool({})), sent);

    expect(listedService.canTapPermanent(0)).toBe(true);
    expect(unlistedService.canTapPermanent(0)).toBe(false);
  });

  it('survives the prompt window of a mana source that asks for a colour', () => {
    // Tapping a Birds of Paradise opens a colour choice, and the server reports a null priority
    // holder for as long as any interaction is awaiting input. That is not the game moving on:
    // the held activation must still be there when the colour is picked and priority returns.
    const perm = abilitySource('pumper', [abilityView()]);
    const game = signal<Game | null>(gameWithPool({}));
    const sent: any[] = [];
    const service = makePaymentService([perm], game, sent, { pumper: [0] });
    service.activateAbilityAtIndex(0, 0, perm);

    game.set(gameWithPool({}, null as unknown as string));
    service.onGameStateUpdate();

    expect(service.payingForAbility).toBe(true);
    expect(sent.length).toBe(0);

    game.set(gameWithPool({ G: 2 }));
    service.onGameStateUpdate();

    expect(sent.length).toBe(1);
    expect(sent[0].type).toBe(MessageType.ACTIVATE_ABILITY);
    expect(service.payingForAbility).toBe(false);
  });

  it('tags a mana source tapped during an ability payment with what it is paying for', () => {
    const pumper = abilitySource('pumper', [abilityView()]);
    const sent: any[] = [];
    const service = makePaymentService(
      [pumper, land('forest')], signal(gameWithPool({})), sent, { pumper: [0] });
    service.activateAbilityAtIndex(0, 0, pumper);

    service.tapPermanent(1);

    expect(sent.length).toBe(1);
    expect(sent[0].type).toBe(MessageType.ACTIVATE_ABILITY);
    expect(sent[0].paymentIntent).toEqual({ abilityPermanentId: 'pumper', abilityIndex: 0 });
  });

  it('sends no payment intent when nothing is being paid for', () => {
    const sent: any[] = [];
    const service = makePaymentService([land('forest')], signal(gameWithPool({})), sent);

    service.tapPermanent(0);

    expect(sent.length).toBe(1);
    expect(sent[0].paymentIntent).toBeUndefined();
  });
});


describe('TargetingChoiceService planar die payment', () => {
  function planarGame(canPayRoll = false): Game {
    return { ...gameWithPool({}), turnNumber: 2, planechase: {
      faceUp: [], controllerId: ME, deckSize: 19, rollCost: 1,
      canRoll: true, canPayRoll, lastRoll: null, lastRollPlayerId: null, rollSequence: 1
    } };
  }

  it('sends an affordable roll once and waits for its result', () => {
    const game = signal<Game | null>(planarGame(true));
    const sent: any[] = [];
    const service = makePaymentService([], game, sent);
    service.rollPlanarDie();
    service.rollPlanarDie();
    expect(sent).toEqual([{ type: MessageType.ROLL_PLANAR_DIE }]);
    expect(service.planarRollPending).toBe(true);
    game.update(g => ({ ...g!, planechase: { ...g!.planechase!, rollSequence: 2 } }));
    service.onGameStateUpdate();
    expect(service.planarRollPending).toBe(false);
  });

  it('holds payment through a mana choice and rolls when mana is available', () => {
    const game = signal<Game | null>(planarGame());
    const sent: any[] = [];
    const service = makePaymentService([land('forest')], game, sent);
    service.rollPlanarDie();
    expect(service.payingForAbility).toBe(true);
    expect(service.canTapPermanent(0)).toBe(true);
    game.update(g => ({ ...g!, priorityPlayerId: null, planechase: { ...g!.planechase!, canRoll: false } }));
    service.onGameStateUpdate();
    expect(service.payingForAbility).toBe(true);
    expect(sent).toEqual([]);
    game.set(planarGame(true));
    service.onGameStateUpdate();
    expect(sent).toEqual([{ type: MessageType.ROLL_PLANAR_DIE }]);
    expect(service.payingForAbility).toBe(false);
  });

  it('abandons payment after another roll or a turn change', () => {
    for (const change of ['roll', 'turn']) {
      const game = signal<Game | null>(planarGame());
      const sent: any[] = [];
      const service = makePaymentService([], game, sent);
      service.rollPlanarDie();
      game.update(g => change === 'turn' ? { ...g!, turnNumber: 3 } :
        { ...g!, planechase: { ...g!.planechase!, rollSequence: 2, canPayRoll: true } });
      service.onGameStateUpdate();
      expect(service.payingForAbility).toBe(false);
      expect(sent).toEqual([]);
    }
  });

  it('cancels payment and requests mana reversion', () => {
    const sent: any[] = [];
    const service = makePaymentService([], signal(planarGame()), sent);
    service.rollPlanarDie();
    service.cancelPendingAbility();
    expect(service.payingForAbility).toBe(false);
    expect(sent).toEqual([{ type: MessageType.REVERT_MANA_ACTIVATIONS }]);
  });
});


describe('TargetingChoiceService source-less stack targets', () => {
  it('selects an ability only after the server has admitted its identity', () => {
    const sent: any[] = [];
    const stifler = abilitySource('stifler', [abilityView({ manaCost: null, needsSpellTarget: true })]);
    const service = makePaymentService([stifler], signal(gameWithPool({})), sent);
    const entry = { cardId: 'planeswalk', card: null, isSpell: false,
      entryType: 'TRIGGERED_ABILITY', description: 'Planeswalk', controllerId: 'opp' } as unknown as StackEntry;
    service.activateAbilityAtIndex(0, 0, stifler);
    sent.length = 0;
    service.selectSpellTarget(entry);
    expect(sent).toEqual([]);
    service.handleValidTargetsResponse({ type: MessageType.VALID_TARGETS_RESPONSE, validPermanentIds: ['planeswalk'], validPlayerIds: [],
      validGraveyardCardIds: [], validExiledCardIds: [], minTargets: 1, maxTargets: 1,
      prompt: 'Choose an ability' } as ValidTargetsResponse);
    expect(service.targetingSpell).toBe(true);
    service.selectSpellTarget(entry);
    expect(sent).toEqual([{ type: MessageType.ACTIVATE_ABILITY, permanentIndex: 0, abilityIndex: 0, targetId: 'planeswalk' }]);
  });
});


describe('TargetingChoiceService planar abilities', () => {
  it('routes a targeted planar ability through server target selection', () => {
    const g = gameWithPool({});
    g.planechase = { faceUp: [{ id: 'plane', card: { name: 'Test plane',
      activatedAbilities: [abilityView({ manaCost: null, needsSpellTarget: true })] } as Card,
      counters: {}, availableAbilityIndices: [0] }], controllerId: ME, deckSize: 19,
      rollCost: 0, canRoll: false, canPayRoll: false, lastRoll: null, lastRollPlayerId: null, rollSequence: 0 };
    const sent: any[] = [];
    const service = makePaymentService([], signal(g), sent);
    service.activatePlanarAbility('plane', 0);
    expect(sent[0]).toEqual({ type: MessageType.VALID_TARGETS_REQUEST, planarObjectId: 'plane', abilityIndex: 0 });
    service.handleValidTargetsResponse({ type: MessageType.VALID_TARGETS_RESPONSE,
      validPermanentIds: ['ability'], validPlayerIds: [], validGraveyardCardIds: [], validExiledCardIds: [],
      minTargets: 1, maxTargets: 1, prompt: 'Choose a target' } as ValidTargetsResponse);
    service.selectSpellTarget({ cardId: 'ability', isSpell: false } as StackEntry);
    expect(sent[1]).toEqual({ type: MessageType.ACTIVATE_PLANAR_ABILITY,
      sourceId: 'plane', abilityIndex: 0, targetId: 'ability' });
  });
});












describe('TargetingChoiceService delayed trigger payment', () => {
  const payment = { sourceCardId: 'fire', sourceCardName: 'Quenchable Fire', affectedId: ME,
    affectedName: 'me', manaCost: '{U}' };
  const payMessage = { type: MessageType.PAY_DELAYED_TRIGGER_COST, sourceCardId: 'fire', affectedId: ME };

  function owedGame(pool: Record<string, number>, payments = [payment]): Game {
    return { ...gameWithPool(pool), delayedTriggerPayments: payments };
  }

  it('sends the payment right away when floating mana covers it', () => {
    const sent: any[] = [];
    const service = makePaymentService([], signal(owedGame({ U: 1 })), sent);
    service.payDelayedTriggerCost(payment);
    expect(sent).toEqual([payMessage]);
    expect(service.payingForAbility).toBe(false);
  });

  it('holds the payment until the mana is floating', () => {
    const game = signal<Game | null>(owedGame({}));
    const sent: any[] = [];
    const service = makePaymentService([land('island')], game, sent);
    service.payDelayedTriggerCost(payment);
    expect(service.payingForAbility).toBe(true);
    expect(sent).toEqual([]);
    game.set(owedGame({ U: 1 }));
    service.onGameStateUpdate();
    expect(sent).toEqual([payMessage]);
    expect(service.payingForAbility).toBe(false);
  });

  it('abandons the payment once the obligation is no longer offered', () => {
    const game = signal<Game | null>(owedGame({}));
    const sent: any[] = [];
    const service = makePaymentService([], game, sent);
    service.payDelayedTriggerCost(payment);
    game.set(owedGame({ U: 1 }, []));
    service.onGameStateUpdate();
    expect(service.payingForAbility).toBe(false);
    expect(sent).toEqual([]);
  });
});

describe('TargetingChoiceService "any player may activate" abilities on another player\'s permanent', () => {
  const anyPlayer = (overrides: Partial<ActivatedAbilityView> = {}) =>
    abilityView({ activatableByAnyPlayer: true, ...overrides });

  function makeService(
    mine: Permanent[],
    theirs: Permanent[],
    game: WritableSignal<Game | null>,
    sent: any[],
    potentialPayableAbilities: Record<string, number[]> = {},
  ): TargetingChoiceService {
    const ws = { currentUser: { userId: ME }, send: (m: any) => sent.push(m) } as unknown as WebsocketService;
    const service = new TargetingChoiceService(ws);
    service.init(game, () => mine, () => theirs, () => 0, () => 0,
      () => potentialPayableAbilities);
    return service;
  }

  it('activates the ability naming the other player\'s permanent by ID', () => {
    const soldier = abilitySource('soldier', [anyPlayer({ manaCost: '{W}' })]);
    const sent: any[] = [];
    const service = makeService([abilitySource('mine', [abilityView({ manaCost: null })])],
      [land('their-forest'), soldier], signal(gameWithPool({ W: 1 })), sent);

    expect(service.canActivateOpponentPermanent(1)).toBe(true);
    service.activateOpponentPermanentAbility(1);

    expect(sent).toEqual([{ type: MessageType.ACTIVATE_ABILITY, permanentIndex: 1, abilityIndex: 0,
      sourcePermanentId: 'soldier' }]);
  });

  it('offers nothing on another player\'s permanent whose abilities only its controller may activate', () => {
    const sent: any[] = [];
    const service = makeService([], [abilitySource('theirs', [abilityView({ manaCost: null })])],
      signal(gameWithPool({})), sent);

    expect(service.canActivateOpponentPermanent(0)).toBe(false);
    service.activateOpponentPermanentAbility(0);

    expect(sent).toEqual([]);
  });

  it('lists only the abilities any player may activate in the picker, keeping their indices', () => {
    const soldier = abilitySource('soldier', [
      abilityView({ manaCost: null, description: 'controller only' }),
      anyPlayer({ manaCost: null, description: 'boost' }),
      anyPlayer({ manaCost: null, description: 'shrink' }),
    ]);
    const sent: any[] = [];
    const service = makeService([], [soldier], signal(gameWithPool({})), sent);

    service.activateOpponentPermanentAbility(0);

    expect(service.choosingAbility).toBe(true);
    expect(service.abilityChoiceSourceId).toBe('soldier');
    expect(service.abilityChoices.map(c => c.index)).toEqual([1, 2]);

    service.chooseAbility(service.abilityChoices[1]);

    expect(sent).toEqual([{ type: MessageType.ACTIVATE_ABILITY, permanentIndex: 0, abilityIndex: 2,
      sourcePermanentId: 'soldier' }]);
    expect(service.abilityChoiceSourceId).toBeNull();
  });

  it('names the source by ID when asking for targets and when activating with the chosen one', () => {
    const prowler = abilitySource('prowler', [anyPlayer({ manaCost: null, needsTarget: true })]);
    const sent: any[] = [];
    const service = makeService([abilitySource('mine', [])], [prowler], signal(gameWithPool({})), sent);

    service.activateOpponentPermanentAbility(0);

    expect(sent.length).toBe(1);
    expect(sent[0].type).toBe(MessageType.VALID_TARGETS_REQUEST);
    expect(sent[0].sourcePermanentId).toBe('prowler');

    service.handleValidTargetsResponse({ validPermanentIds: ['mine'], validPlayerIds: [], minTargets: 1,
      maxTargets: 1, prompt: 'Choose a target' } as unknown as ValidTargetsResponse);
    service.selectTarget('mine');

    expect(sent[1]).toEqual({ type: MessageType.ACTIVATE_ABILITY, permanentIndex: 0, abilityIndex: 0,
      targetId: 'mine', sourcePermanentId: 'prowler' });
  });

  it('keeps an X choice on the other player\'s permanent when a land is tapped for mana meanwhile', () => {
    const source = abilitySource('theirs', [anyPlayer({ manaCost: '{X}' })]);
    const sent: any[] = [];
    const service = makeService([land('forest')], [source], signal(gameWithPool({ G: 1 })), sent);

    service.activateOpponentPermanentAbility(0);
    expect(service.choosingXValue).toBe(true);

    service.tapPermanent(0);
    expect(sent[0].sourcePermanentId).toBeUndefined();

    service.xValueInput = 1;
    service.confirmXValue();

    expect(sent[1]).toEqual({ type: MessageType.ACTIVATE_ABILITY, permanentIndex: 0, abilityIndex: 0,
      xValue: 1, sourcePermanentId: 'theirs' });
  });

  it('offers no ability the server bars the player from on another player\'s permanent', () => {
    // An owner-only ability on a permanent its owner controls: any player could reach it, but only its owner may activate it.
    const relic = abilitySource('relic', [anyPlayer({ manaCost: null })]);
    const sent: any[] = [];
    const game = { ...gameWithPool({}), barredAbilityIndices: { relic: [0] } } as Game;
    const service = makeService([], [relic], signal(game), sent);

    expect(service.canActivateOpponentPermanent(0)).toBe(false);
    service.activateOpponentPermanentAbility(0);

    expect(sent).toEqual([]);
  });

  it('leaves a barred ability of the player\'s own permanent out of the picker', () => {
    // Soul Ransom: only its controller's opponents may activate its ability.
    const ransom = abilitySource('ransom', [
      abilityView({ manaCost: null, description: 'return' }),
      anyPlayer({ manaCost: null, description: 'opponents only' }),
      abilityView({ manaCost: null, description: 'other' }),
    ]);
    const sent: any[] = [];
    const game = { ...gameWithPool({}), barredAbilityIndices: { ransom: [1] } } as Game;
    const service = makeService([ransom], [], signal(game), sent);

    service.tapPermanent(0);

    expect(service.choosingAbility).toBe(true);
    expect(service.abilityChoices.map(c => c.index)).toEqual([0, 2]);
  });

  it('activates directly when the barred ability leaves one the player may activate', () => {
    const ransom = abilitySource('ransom', [
      abilityView({ manaCost: null }),
      anyPlayer({ manaCost: null }),
    ]);
    const sent: any[] = [];
    const game = { ...gameWithPool({}), barredAbilityIndices: { ransom: [1] } } as Game;
    const service = makeService([ransom], [], signal(game), sent);

    service.tapPermanent(0);

    expect(sent).toEqual([{ type: MessageType.ACTIVATE_ABILITY, permanentIndex: 0, abilityIndex: 0 }]);
  });

  it('holds an unaffordable activation and fires it with its source ID once paid', () => {
    const soldier = abilitySource('soldier', [anyPlayer({ manaCost: '{W}' })]);
    const game = signal<Game | null>(gameWithPool({}));
    const sent: any[] = [];
    const service = makeService([land('plains')], [soldier], game, sent, { soldier: [0] });

    service.activateOpponentPermanentAbility(0);

    expect(service.payingForAbility).toBe(true);
    expect(service.pendingActivationPermanentId).toBe('soldier');
    expect(sent).toEqual([]);

    game.set(gameWithPool({ W: 1 }));
    service.onGameStateUpdate();

    expect(sent).toEqual([{ type: MessageType.ACTIVATE_ABILITY, permanentIndex: 0, abilityIndex: 0,
      sourcePermanentId: 'soldier' }]);
    expect(service.payingForAbility).toBe(false);
  });
});

describe('TargetingChoiceService targets of an ability that divides an amount', () => {
  const targets = (overrides: Partial<ValidTargetsResponse>) => ({ type: MessageType.VALID_TARGETS_RESPONSE,
    validPermanentIds: [], validPlayerIds: [], validGraveyardCardIds: [], validExiledCardIds: [],
    minTargets: 1, maxTargets: 3, prompt: 'Select targets', ...overrides }) as unknown as ValidTargetsResponse;

  it('sends every chosen target and leaves the division to the server\'s question', () => {
    const sent: any[] = [];
    const service = makePaymentService([abilitySource('source', [abilityView({ manaCost: null, needsTarget: true })])],
      signal(gameWithPool({})), sent);

    service.tapPermanent(0);
    service.handleValidTargetsResponse(targets({ validPermanentIds: ['a', 'b'] }));
    service.addMultiTarget('a');
    service.handleValidTargetsResponse(targets({ validPermanentIds: ['b'] }));
    service.addMultiTarget('b');
    service.handleValidTargetsResponse(targets({}));
    expect(service.multiTargetSelectedIds()).toEqual(['a', 'b']);
    service.confirmMultiTargets();

    expect(sent[sent.length - 1]).toEqual({ type: MessageType.ACTIVATE_ABILITY, permanentIndex: 0, abilityIndex: 0,
      targetIds: ['a', 'b'] });
  });

  it('can be activated with no target when none is needed', () => {
    const sent: any[] = [];
    const service = makePaymentService([abilitySource('source', [abilityView({ manaCost: null, needsTarget: true })])],
      signal(gameWithPool({})), sent);

    service.tapPermanent(0);
    service.handleValidTargetsResponse(targets({ validPermanentIds: ['a'], minTargets: 0, maxTargets: 1 }));
    expect(service.multiTargeting).toBe(true);
    service.confirmMultiTargets();

    expect(sent[1]).toEqual({ type: MessageType.ACTIVATE_ABILITY, permanentIndex: 0, abilityIndex: 0 });
  });

  it('names the target of an activation that takes at most one as its single target', () => {
    const sent: any[] = [];
    const service = makePaymentService([abilitySource('source', [abilityView({ manaCost: null, needsTarget: true })])],
      signal(gameWithPool({})), sent);

    service.tapPermanent(0);
    service.handleValidTargetsResponse(targets({ validPermanentIds: ['a'], minTargets: 0, maxTargets: 1 }));
    service.addMultiTarget('a');
    service.confirmMultiTargets();

    expect(sent[1]).toEqual({ type: MessageType.ACTIVATE_ABILITY, permanentIndex: 0, abilityIndex: 0, targetId: 'a' });
  });
});

describe('TargetingChoiceService X of a cost that isn\'t mana', () => {
  const service = (ability: ActivatedAbilityView, game: Partial<Game>, sent: any[], potentialMana = 0) => {
    const ws = { currentUser: { userId: ME }, send: (m: any) => sent.push(m) } as unknown as WebsocketService;
    const targeting = new TargetingChoiceService(ws);
    targeting.init(signal({ ...gameWithPool({}), ...game } as Game), () => [abilitySource('source', [ability])], () => [],
      () => 0, () => potentialMana, () => ({ source: [0] }));
    return targeting;
  };

  it('asks for X, bounded by what the server says the cost allows, before the target', () => {
    const sent: any[] = [];
    const targeting = service(abilityView({ manaCost: '{B}', requiresXValue: true, xValueMin: 0, needsTarget: true }),
      { abilityXMaximums: { source: { 0: 3 } } }, sent, 1);

    targeting.tapPermanent(0);

    expect(targeting.choosingXValue).toBe(true);
    expect(targeting.xValueMaximum).toBe(3);
    targeting.xValueInput = 2;
    targeting.confirmXValue();
    expect(sent[0].xValue).toBe(2);
  });

  it('asks for no more than the mana of a cost with {X} allows', () => {
    const cost = { manaCost: '{X}', requiresXValue: true, xValueMin: 0 };
    const unbounded = service(abilityView(cost), {}, [], 4);
    unbounded.tapPermanent(0);
    expect(unbounded.xValueMaximum).toBe(4);

    const bounded = service(abilityView(cost), { abilityXMaximums: { source: { 0: 2 } } }, [], 4);
    bounded.tapPermanent(0);
    expect(bounded.xValueMaximum).toBe(2);
  });
});
