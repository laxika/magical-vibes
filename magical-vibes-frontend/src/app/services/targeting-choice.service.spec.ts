import { signal, WritableSignal } from '@angular/core';
import { TargetingChoiceService } from './targeting-choice.service';
import { ActivatedAbilityView, AdditionalCostAlternativeView, AlternativeCostView, Card, CostPartView, Game, MessageType, Permanent, StackEntry, ValidTargetsResponse, WebsocketService } from './websocket.service';
import { CostAction, CostKey, paymentOf } from './cost-payments';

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

    expect(service.selectingCastTarget).toBe(false);
    expect(service.canTapPermanent(0)).toBe(true);
  });

  it('suppresses land tapping while choosing a permanent/player target', () => {
    const service = makeService([land('plains')]);

    // Simulate a cast that requested valid targets and is now waiting on a pick.
    service.selectingTarget = true;

    expect(service.selectingCastTarget).toBe(true);
    expect(service.canTapPermanent(0)).toBe(false);
  });

  it('suppresses land tapping while choosing a spell target (counterspell)', () => {
    const service = makeService([land('plains')]);

    service.targetingSpell = true;

    expect(service.selectingCastTarget).toBe(true);
    expect(service.canTapPermanent(0)).toBe(false);
  });

  it('suppresses land tapping while choosing multiple targets', () => {
    const service = makeService([land('plains')]);

    service.multiTargeting = true;

    expect(service.selectingCastTarget).toBe(true);
    expect(service.canTapPermanent(0)).toBe(false);
  });

  it('suppresses land tapping while choosing a graveyard target', () => {
    const service = makeService([land('plains')]);

    service.targetingGraveyard = true;

    expect(service.selectingCastTarget).toBe(true);
    expect(service.canTapPermanent(0)).toBe(false);
  });

  it('re-enables land tapping once the target selection is cleared', () => {
    const service = makeService([land('plains')]);

    service.selectingTarget = true;
    expect(service.canTapPermanent(0)).toBe(false);

    // Cancelling targeting clears every targeting flag; lands become tappable again
    // so the player can now pay for the (still-held) cast by tapping mana.
    service.cancelTargeting();

    expect(service.selectingCastTarget).toBe(false);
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
  service.init(game, () => battlefield, () => [], () => 0, () => false, () => 0,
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
    const service = makePaymentService([], signal(gameWithPool({})), sent);
    const entry = { cardId: 'planeswalk', card: null, isSpell: false,
      entryType: 'TRIGGERED_ABILITY', description: 'Planeswalk', controllerId: 'opp' } as unknown as StackEntry;
    service.targetingSpell = true;
    service.targetingSpellCardIndex = 0;
    service.selectSpellTarget(entry);
    expect(sent).toEqual([]);
    service.handleValidTargetsResponse({ type: MessageType.VALID_TARGETS_RESPONSE, validPermanentIds: ['planeswalk'], validPlayerIds: [],
      validGraveyardCardIds: [], validExiledCardIds: [], minTargets: 1, maxTargets: 1,
      prompt: 'Choose an ability' } as ValidTargetsResponse);
    expect(service.targetingSpell).toBe(true);
    service.selectSpellTarget(entry);
    expect(sent).toEqual([{ type: MessageType.PLAY_CARD, cardIndex: 0, targetId: 'planeswalk' }]);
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


describe('Commander casting choices', () => {
  function commanderService(overrides: Partial<Card> = {}) {
    const card = { id: 'commander', name: 'Commander', type: 'CREATURE', manaCost: '{1}',
      keywords: [], activatedAbilities: [], ...overrides } as unknown as Card;
    const handCard = { id: 'hand', name: 'Hand spell', type: 'CREATURE', manaCost: '{1}', keywords: [], activatedAbilities: [] } as unknown as Card;
    const game = { ...gameWithPriority(), hand: [handCard], commander: { format: 'COMMANDER',
      commandZones: { [ME]: [card] }, commanders: { [ME]: [card.id!] }, tax: { [card.id!]: 2 },
      damageReceived: {}, playableCardIds: [card.id!], revealableMissionIds: [] } } as Game;
    const sent: any[] = [];
    const ws = { currentUser: { userId: ME }, send: (message: any) => sent.push(message) } as unknown as WebsocketService;
    const service = new TargetingChoiceService(ws);
    service.init(signal(game), () => [], () => [], () => 5, () => true);
    return { card, service, sent };
  }
  it('casts by commander identity without using the first hand card', () => {
    const { card, service, sent } = commanderService();
    service.startCommanderPlay(card);
    expect(sent[0]).toMatchObject({ type: MessageType.PLAY_CARD, commandCardId: 'commander' });
  });
  it('validates commander targets and clears the source on cancellation', () => {
    const { card, service, sent } = commanderService({ needsTarget: true });
    service.startCommanderPlay(card);
    expect(sent[0]).toMatchObject({ type: MessageType.VALID_TARGETS_REQUEST, commandCardId: 'commander' });
    service.cancelTargeting();
    service.playCard(0, () => true);
    expect(sent[sent.length - 1].type).toBe(MessageType.PLAY_CARD);
    expect(sent[sent.length - 1].commandCardId).toBeUndefined();
  });
  it('offers kicker for the commander before sending the cast', () => {
    const { card, service, sent } = commanderService({ kickerCost: '{2}' });
    service.startCommanderPlay(card);
    expect(service.choosingKicker).toBe(true);
    expect(sent.length).toBe(0);
    service.cancelKicker();
    service.playCard(0, () => true);
    expect(sent[0].commandCardId).toBeUndefined();
  });
});

describe('TargetingChoiceService split card fuse mode', () => {
  function fuseCard(): Card {
    const option = (label: string, handOnly: boolean) =>
      ({ label, needsTarget: false, needsSpellTarget: false, targetCount: 0, manaCost: null, handOnly });
    return {
      id: 'profit-loss', name: 'Profit // Loss', modalChoicesRequired: 1, modalChoicesMax: 1,
      modalOptions: [option('Profit', false), option('Loss', false), option('Fuse', true)],
    } as unknown as Card;
  }

  function offeredLabels(service: TargetingChoiceService): string[] {
    return service.modeOptions.filter(option => service.isModeOffered(option)).map(option => option.label);
  }

  it('offers the fuse mode when the card is cast from hand', () => {
    const ws = { currentUser: { userId: ME }, send: () => {} } as unknown as WebsocketService;
    const service = new TargetingChoiceService(ws);
    service.init(signal({ ...gameWithPriority(), hand: [fuseCard()] } as unknown as Game), () => [], () => [], () => 0);
    service.playCard(0, () => true);
    expect(offeredLabels(service)).toEqual(['Profit', 'Loss', 'Fuse']);
  });

  it('hides the fuse mode when the card is cast from the top of the library', () => {
    const service = makeService([]);
    service.startLibraryTopPlay(fuseCard());
    expect(offeredLabels(service)).toEqual(['Profit', 'Loss']);
  });
});

describe('TargetingChoiceService library-top casting', () => {
  function libraryTopService() {
    const sent: any[] = [];
    const ws = { currentUser: { userId: ME }, send: (message: any) => sent.push(message) } as unknown as WebsocketService;
    const service = new TargetingChoiceService(ws);
    service.init(signal(gameWithPriority()), () => [], () => [], () => 0);
    return { service, sent };
  }

  function topCard(libraryOwnerId?: string): Card {
    return { id: 'bears', name: 'Grizzly Bears', type: 'CREATURE', manaCost: '{1}{G}', keywords: [],
      activatedAbilities: [], libraryOwnerId } as unknown as Card;
  }

  it("sends the library's owner with a cast from another player's library top", () => {
    const { service, sent } = libraryTopService();
    service.startLibraryTopPlay(topCard('opp'));
    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.PLAY_CARD, fromLibraryTop: true,
      libraryOwnerId: 'opp' });
  });

  it('sends no library owner when the entry names none, and forgets it after the cast', () => {
    const { service, sent } = libraryTopService();
    service.startLibraryTopPlay(topCard('opp'));
    service.startLibraryTopPlay(topCard());
    expect(sent[sent.length - 1].fromLibraryTop).toBe(true);
    expect(sent[sent.length - 1].libraryOwnerId).toBeUndefined();
  });
});

describe('TargetingChoiceService exile casting', () => {
  function exileService() {
    const sent: any[] = [];
    const ws = { currentUser: { userId: ME }, send: (message: any) => sent.push(message) } as unknown as WebsocketService;
    const service = new TargetingChoiceService(ws);
    service.init(signal(gameWithPriority()), () => [], () => [], () => 0);
    return { service, sent };
  }

  function exiledEntry(castAsAdventure?: boolean): Card {
    return { id: 'town', name: castAsAdventure ? 'Mage Siege' : 'Grizzly Bears', type: 'INSTANT', manaCost: '{2}{R}',
      keywords: [], activatedAbilities: [], castAsAdventure } as unknown as Card;
  }

  it('sends an exile Adventure entry as an Adventure cast of that exiled card', () => {
    const { service, sent } = exileService();
    service.startExilePlay(exiledEntry(true));
    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.PLAY_CARD, fromExileCardId: 'town',
      adventure: true });
  });

  it('sends a plain exile entry without the Adventure flag, and forgets the flag after an Adventure cast', () => {
    const { service, sent } = exileService();
    service.startExilePlay(exiledEntry(true));
    service.startExilePlay(exiledEntry());
    expect(sent[sent.length - 1].fromExileCardId).toBe('town');
    expect(sent[sent.length - 1].adventure).toBeUndefined();
  });
});

describe('TargetingChoiceService graveyard targets of a zone cast', () => {
  const graveyardCreature = { id: 'dead-bears', name: 'Grizzly Bears', type: 'CREATURE' } as unknown as Card;

  function zoneService() {
    const sent: any[] = [];
    const ws = { currentUser: { userId: ME }, send: (message: any) => sent.push(message) } as unknown as WebsocketService;
    const service = new TargetingChoiceService(ws);
    const raiseDead = { id: 'raise-dead', name: 'Raise Dead', type: 'SORCERY', manaCost: '{B}', keywords: [],
      activatedAbilities: [], needsTarget: true } as unknown as Card;
    service.init(signal({ ...gameWithPriority(), graveyards: [[raiseDead, graveyardCreature], []] } as unknown as Game),
      () => [], () => [], () => 1);
    return { service, sent, raiseDead };
  }

  function graveyardTargets(): ValidTargetsResponse {
    return { type: MessageType.VALID_TARGETS_RESPONSE, validPermanentIds: [], validPlayerIds: [],
      validGraveyardCardIds: ['dead-bears'], minTargets: 1, maxTargets: 1, prompt: 'Choose a creature card.' } as
      unknown as ValidTargetsResponse;
  }

  it('asks the server for the targets of a card cast from exile by its id and casts at the chosen graveyard card', () => {
    const { service, sent, raiseDead } = zoneService();
    service.startExilePlay(raiseDead);
    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.VALID_TARGETS_REQUEST, zoneCardId: 'raise-dead' });

    service.handleValidTargetsResponse(graveyardTargets());
    expect(service.targetingGraveyard).toBe(true);
    expect(service.selectingTarget).toBe(false);
    service.selectGraveyardTarget('dead-bears');

    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.PLAY_CARD, fromExileCardId: 'raise-dead',
      targetId: 'dead-bears' });
  });

  it('asks the server for the targets of the top card of a library by its id', () => {
    const { service, sent, raiseDead } = zoneService();
    service.startLibraryTopPlay(raiseDead);
    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.VALID_TARGETS_REQUEST, zoneCardId: 'raise-dead' });

    service.handleValidTargetsResponse(graveyardTargets());
    service.selectGraveyardTarget('dead-bears');

    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.PLAY_CARD, fromLibraryTop: true,
      targetId: 'dead-bears' });
  });

  it('asks the server for the targets of a card cast from a graveyard by its id', () => {
    const { service, sent, raiseDead } = zoneService();
    service.startFlashbackTargeting(0, raiseDead);
    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.VALID_TARGETS_REQUEST, zoneCardId: 'raise-dead' });

    service.handleValidTargetsResponse(graveyardTargets());
    service.selectGraveyardTarget('dead-bears');

    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.PLAY_CARD, flashback: true, cardIndex: 0,
      targetId: 'dead-bears' });
  });

  it('names no zone card in a later request for a card in hand', () => {
    const { service, sent, raiseDead } = zoneService();
    service.startExilePlay(raiseDead);
    service.cancelGraveyardTargeting();
    service.init(signal({ ...gameWithPriority(), hand: [raiseDead], graveyards: [[graveyardCreature], []] } as unknown as Game),
      () => [], () => [], () => 1);
    service.playCard(0, () => true);

    const request = sent.filter(message => message.type === MessageType.VALID_TARGETS_REQUEST).pop();
    expect(request.cardIndex).toBe(0);
    expect(request.zoneCardId).toBeUndefined();
  });
});

describe('TargetingChoiceService hand Adventure cast', () => {
  function adventurer(adventure: Partial<Card>): Card {
    return { id: 'giant', name: 'Bonecrusher Giant', type: 'CREATURE', manaCost: '{2}{R}', keywords: [],
      activatedAbilities: [], hasAlternateCastingCost: true, alternateCostManaCost: '{1}{R}',
      alternateCostSacrificeCount: 0, alternateCostLifePayment: 0, alternateCostTapCount: 0,
      alternateCostReturnCount: 0, alternateCostExileHandCount: 0,
      adventure: { id: 'giant', name: 'Stomp', type: 'INSTANT', manaCost: '{1}{R}', keywords: [],
        activatedAbilities: [], ...adventure } } as unknown as Card;
  }

  function handService(card: Card) {
    const sent: any[] = [];
    const ws = { currentUser: { userId: ME }, send: (message: any) => sent.push(message) } as unknown as WebsocketService;
    const service = new TargetingChoiceService(ws);
    service.init(signal({ ...gameWithPriority(), manaPool: {}, hand: [card] } as unknown as Game), () => [],
      () => [], () => 5, () => true);
    return { service, sent };
  }

  it('offers the Adventure in a hand adventurer card\'s cast prompt', () => {
    const { service, sent } = handService(adventurer({}));
    service.playCard(0, () => true);
    expect(service.choosingAlternateCost).toBe(true);
    expect(service.alternateCostAdventure?.name).toBe('Stomp');
    expect(sent).toEqual([]);
  });

  it('sends a cast of the Adventure as an Adventure cast of that hand card', () => {
    const { service, sent } = handService(adventurer({}));
    service.playCard(0, () => true);
    service.choosePayAdventure();
    expect(service.choosingAlternateCost).toBe(false);
    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.PLAY_CARD, cardIndex: 0, adventure: true });
    expect(sent[sent.length - 1].alternateCost).toBeUndefined();
  });

  it('asks for the Adventure\'s targets when the Adventure has one', () => {
    const { service, sent } = handService(adventurer({ needsTarget: true }));
    service.playCard(0, () => true);
    service.choosePayAdventure();
    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.VALID_TARGETS_REQUEST, cardIndex: 0,
      adventure: true });
  });

  it('casts the card itself for its mana cost when Pay Mana is chosen after an Adventure cast', () => {
    const { service, sent } = handService(adventurer({}));
    service.playCard(0, () => true);
    service.choosePayAdventure();
    service.playCard(0, () => true);
    service.choosePayMana();
    const cast = sent.filter(message => message.type === MessageType.PLAY_CARD).pop();
    expect(cast.cardIndex).toBe(0);
    expect(cast.adventure).toBeUndefined();
  });

  it('asks which of an Adventure\'s "[A] or [B]" additional costs to pay when it is cast', () => {
    const alternative = (kind: string, label: string, side: number) => ({ kind, label, payable: true,
      permanentIds: ['artifact'], handCardIndices: [1], graveyardCardIndices: [], count: 1, manaCost: null,
      key: { group: 'ADDITIONAL', part: 0, alternative: side } });
    const { service, sent } = handService(adventurer({ additionalCostAlternatives: [
      alternative('DISCARD', 'Discard a card', 0), alternative('SACRIFICE', 'Sacrifice an artifact', 1)]
    } as Partial<Card>));
    service.playCard(0, () => true);
    service.choosePayAdventure();
    expect(service.choosingCostAlternative).toBe(true);
    expect(service.costAlternativeOptions.map(option => option.label))
      .toEqual(['Discard a card', 'Sacrifice an artifact']);
    expect(sent.filter(message => message.type === MessageType.PLAY_CARD)).toEqual([]);
  });

  const discardOption = (id: string) => ({ id, label: 'Discard', manaCost: null, lifePayment: 0, sacrificeCount: 0,
    tapCount: 0, returnCount: 0, exileHandCount: 1, exileHandLabel: 'a card that shares a color',
    discardsHandCard: true, revealsHandCard: false,
    parts: [{ key: { group: 'ALTERNATIVE', part: 0, alternative: -1 }, label: 'Discard', action: 'DISCARD', count: 1,
      permanents: 'NONE', handCards: 'ONE', graveyardCards: 'NONE' }] as CostPartView[] });

  function adventurerWithDiscard(): Card {
    return adventurer({ hasAlternateCastingCost: true, alternateCostSacrificeCount: 0, alternateCostLifePayment: 0,
      alternateCostTapCount: 0, alternateCostReturnCount: 0, alternateCostExileHandCount: 1,
      alternateCostExileHandLabel: 'a card that shares a color', alternateCostDiscardsHandCard: true,
      alternativeCosts: [discardOption('granted-discard')] } as Partial<Card>);
  }

  function handServiceOf(cards: Card[]) {
    const sent: any[] = [];
    const ws = { currentUser: { userId: ME }, send: (message: any) => sent.push(message) } as unknown as WebsocketService;
    const service = new TargetingChoiceService(ws);
    service.init(signal({ ...gameWithPriority(), manaPool: {}, hand: cards } as unknown as Game), () => [],
      () => [], () => 5, () => true);
    return { service, sent };
  }

  it('asks for the Adventure\'s own alternative cost once the Adventure is chosen', () => {
    const { service, sent } = handServiceOf([adventurerWithDiscard(), { id: 'shock', name: 'Shock' } as Card]);
    service.playCard(0, () => true);
    service.choosePayAdventure();
    expect(service.choosingAlternateCost).toBe(true);
    expect(service.alternateCostAdventure).toBeNull();
    expect(service.alternateCostDiscardsHandCard).toBe(true);
    expect(sent.filter(message => message.type === MessageType.PLAY_CARD)).toEqual([]);
  });

  it('casts the Adventure for its alternative cost, sending the discarded hand card', () => {
    const { service, sent } = handServiceOf([adventurerWithDiscard(), { id: 'shock', name: 'Shock' } as Card]);
    service.playCard(0, () => true);
    service.choosePayAdventure();
    service.choosePayAlternateCost();
    expect(service.selectingAlternateCostHandCard).toBe(true);
    service.selectAlternateCostHandCard(1);
    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.PLAY_CARD, cardIndex: 0, adventure: true,
      costPayments: [{ costId: { group: 'ALTERNATIVE', part: 0, alternative: -1 }, handCardIndices: [1] }] });
  });

  it('names the Adventure\'s alternative cost chosen among several with the Adventure cast', () => {
    const giant = adventurer({ hasAlternateCastingCost: true, alternativeCosts: [discardOption('granted-discard'),
      { ...discardOption('perpetual-0'), label: 'Alternative cost', manaCost: '{R}', exileHandCount: 0,
        discardsHandCard: false }] } as Partial<Card>);
    const { service, sent } = handServiceOf([giant]);
    service.playCard(0, () => true);
    service.choosePayAdventure();
    expect(service.alternativeCostOptions.map(option => option.id)).toEqual(['granted-discard', 'perpetual-0']);
    service.choosePayAlternativeCostOption(service.alternativeCostOptions[1]);
    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.PLAY_CARD, cardIndex: 0, adventure: true,
      alternateCost: true, alternativeCostId: 'perpetual-0' });
  });

  it('casts the Adventure for its mana cost when Pay Mana is chosen at its alternative-cost prompt', () => {
    const { service, sent } = handServiceOf([adventurerWithDiscard(), { id: 'shock', name: 'Shock' } as Card]);
    service.playCard(0, () => true);
    service.choosePayAdventure();
    service.choosePayMana();
    const cast = sent.filter(message => message.type === MessageType.PLAY_CARD).pop();
    expect(cast).toMatchObject({ cardIndex: 0, adventure: true });
    expect(cast.alternateCost).toBeUndefined();
    expect(cast.alternativeCostId).toBeUndefined();
  });

  it('asks whether the Adventure is cast free when its view offers the free cast', () => {
    const { service, sent } = handService(adventurer({ freeCastOffered: true } as Partial<Card>));
    service.playCard(0, () => true);
    service.choosePayAdventure();
    expect(service.choosingFreeCast).toBe(true);
    expect(service.freeCastCardName).toBe('Stomp');
    service.chooseFreeCast();
    const cast = sent.filter(message => message.type === MessageType.PLAY_CARD).pop();
    expect(cast).toMatchObject({ cardIndex: 0, adventure: true });
    expect(cast.alternativeCostId).toBeUndefined();
  });

  function withGrantedAdventure(card: Card): Card {
    return { ...card, grantedAdventure: { id: 'giant', name: 'Fetch Herbs', type: 'SORCERY', manaCost: '{1}{G}',
      keywords: [], activatedAbilities: [] } } as unknown as Card;
  }

  it('offers a granted second Adventure beside the card\'s own one', () => {
    const { service } = handService(withGrantedAdventure(adventurer({})));
    service.playCard(0, () => true);
    expect(service.alternateCostAdventure?.name).toBe('Stomp');
    expect(service.alternateCostGrantedAdventure?.name).toBe('Fetch Herbs');
  });

  it('sends a cast of the granted Adventure as an Adventure cast naming the granted one', () => {
    const { service, sent } = handService(withGrantedAdventure(adventurer({ needsTarget: true })));
    service.playCard(0, () => true);
    service.choosePayGrantedAdventure();
    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.PLAY_CARD, cardIndex: 0, adventure: true,
      grantedAdventure: true });
  });

  it('sends a cast of the card\'s own Adventure without naming the granted one', () => {
    const { service, sent } = handService(withGrantedAdventure(adventurer({})));
    service.playCard(0, () => true);
    service.choosePayAdventure();
    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.PLAY_CARD, cardIndex: 0, adventure: true });
    expect(sent[sent.length - 1].grantedAdventure).toBeUndefined();
  });

  it('offers and sends the Adventure of a commander in the command zone', () => {
    const giant = adventurer({});
    const sent: any[] = [];
    const ws = { currentUser: { userId: ME }, send: (message: any) => sent.push(message) } as unknown as WebsocketService;
    const service = new TargetingChoiceService(ws);
    service.init(signal({ ...gameWithPriority(), manaPool: {}, hand: [], commander: { format: 'COMMANDER',
      commandZones: { [ME]: [giant] }, commanders: { [ME]: [giant.id!] }, tax: {}, damageReceived: {},
      playableCardIds: [giant.id!], revealableMissionIds: [] } } as unknown as Game), () => [], () => [], () => 5,
      () => true);
    service.startCommanderPlay(giant);
    expect(service.alternateCostAdventure?.name).toBe('Stomp');
    service.choosePayAdventure();
    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.PLAY_CARD, commandCardId: 'giant',
      adventure: true });
  });

  it('offers and sends the Adventure of a card in an opponent\'s revealed hand (Sen Triplets)', () => {
    const sent: any[] = [];
    const ws = { currentUser: { userId: ME }, send: (message: any) => sent.push(message) } as unknown as WebsocketService;
    const service = new TargetingChoiceService(ws);
    service.init(signal({ ...gameWithPriority(), manaPool: {}, hand: [], opponentHand: [adventurer({})] } as unknown as Game),
      () => [], () => [], () => 5, () => true);
    service.startOpponentHandPlay(0, 'opponent');
    expect(service.alternateCostAdventure?.name).toBe('Stomp');
    service.choosePayAdventure();
    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.PLAY_CARD, cardIndex: 0, handOwnerId: 'opponent',
      adventure: true });
  });
});

describe('TargetingChoiceService alternative cost choice', () => {
  const option = (id: string, label: string, manaCost: string) => ({ id, label, manaCost, lifePayment: 0,
    sacrificeCount: 0, tapCount: 0, returnCount: 0, exileHandCount: 0, exileHandLabel: null,
    discardsHandCard: false, revealsHandCard: false });
  const handPart = (group: 'KICKER' | 'BUYBACK' | 'REPEATED', part: number, action: CostAction,
                    slots: Partial<CostPartView> = {}): CostPartView =>
    ({ key: { group, part, alternative: -1 }, label: action, action, count: 1, permanents: 'NONE', handCards: 'NONE',
      graveyardCards: 'NONE', ...slots });

  const alternativePart = (part: number, action: CostAction, slots: Partial<CostPartView> = {}): CostPartView =>
    ({ key: { group: 'ALTERNATIVE', part, alternative: -1 }, label: action, action, count: 1, permanents: 'NONE',
      handCards: 'NONE', graveyardCards: 'NONE', ...slots });
  const ownPart = (part: number, action: CostAction, slots: Partial<CostPartView> = {}): CostPartView =>
    ({ key: { group: 'ADDITIONAL', part, alternative: -1 }, label: action, action, count: 1, permanents: 'NONE',
      handCards: 'NONE', graveyardCards: 'NONE', ...slots });

  function handService(alternativeCosts: AlternativeCostView[], overrides: Partial<Card> = {},
                       game: Partial<Game> = {}, strictlyPlayable = false) {
    const card = { id: 'bears', name: 'Grizzly Bears', type: 'CREATURE', manaCost: '{1}{G}', keywords: [],
      activatedAbilities: [], hasAlternateCastingCost: true, alternateCostManaCost: '{W/B}',
      alternateCostSacrificeCount: 0, alternateCostLifePayment: 0, alternateCostTapCount: 0,
      alternateCostReturnCount: 0, alternateCostExileHandCount: 0, alternativeCosts, ...overrides } as unknown as Card;
    const sent: any[] = [];
    const ws = { currentUser: { userId: ME }, send: (message: any) => sent.push(message) } as unknown as WebsocketService;
    const service = new TargetingChoiceService(ws);
    service.init(signal({ ...gameWithPriority(), ...game, hand: [card, ...(game.hand ?? [])] } as unknown as Game),
      () => [], () => [], () => 5, () => strictlyPlayable);
    return { service, sent };
  }

  const plainCard = (id: string) => ({ id, name: id, type: 'SORCERY', manaCost: '{0}', keywords: [],
    activatedAbilities: [] }) as unknown as Card;

  function chooseOnlyTarget(service: TargetingChoiceService, targetId: string): void {
    service.handleValidTargetsResponse({ validPermanentIds: [targetId], validPlayerIds: [], minTargets: 1,
      maxTargets: 1, prompt: 'Choose a target' } as unknown as ValidTargetsResponse);
    service.selectTarget(targetId);
  }

  it('sends the permanent and hand card beheld on a hand cast under the one ADDITIONAL part of the behold', () => {
    const { service, sent } = handService([], { hasAlternateCastingCost: false, additionalBeholdSubtype: 'ELF',
      additionalBeholdCount: 2, costParts: [ownPart(0, 'BEHOLD', { count: 2, permanents: 'ANY', handCards: 'ANY' })] } as
      Partial<Card>, { hand: [plainCard('elf-card')] }, true);
    service.playCard(0, () => true);
    service.selectBeholdPermanent('elf');
    service.selectBeholdHandCard(1);

    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.PLAY_CARD, cardIndex: 0,
      costPayments: [{ costId: { group: 'ADDITIONAL', part: 0, alternative: -1 }, permanentIds: ['elf'],
        handCardIndices: [1] }] });
  });

  it('offers every alternative cost of a card that has more than one', () => {
    const { service } = handService([option('perpetual-0', 'Alternative cost', '{W/B}'),
      option('perpetual-1', 'Blitz', '{1}{G}')]);
    service.playCard(0, () => true);
    expect(service.choosingAlternateCost).toBe(true);
    expect(service.alternativeCostOptions.map(cost => cost.label)).toEqual(['Alternative cost', 'Blitz']);
  });

  it('names the chosen alternative cost with the cast, and only with that cast', () => {
    const { service, sent } = handService([option('perpetual-0', 'Alternative cost', '{W/B}'),
      option('perpetual-1', 'Blitz', '{1}{G}')]);
    service.playCard(0, () => true);
    service.choosePayAlternativeCostOption(service.alternativeCostOptions[1]);
    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.PLAY_CARD, cardIndex: 0, alternateCost: true,
      alternativeCostId: 'perpetual-1' });

    service.playCard(0, () => true);
    service.choosePayAlternativeCostOption(service.alternativeCostOptions[0]);
    expect(sent[sent.length - 1].alternativeCostId).toBe('perpetual-0');

    service.startLibraryTopPlay({ id: 'top', name: 'Grizzly Bears', type: 'CREATURE', manaCost: '{1}{G}',
      keywords: [], activatedAbilities: [] } as unknown as Card);
    expect(sent[sent.length - 1].fromLibraryTop).toBe(true);
    expect(sent[sent.length - 1].alternativeCostId).toBeUndefined();
  });

  it('offers a card\'s only alternative cost by name, and names it with the cast', () => {
    const printed = option('printed', 'Alternative cost', '{W/B}');
    const { service, sent } = handService([printed]);
    service.playCard(0, () => true);
    expect(service.choosingAlternateCost).toBe(true);
    expect(service.alternativeCostOptions).toEqual([printed]);
    service.choosePayAlternativeCostOption(printed);
    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.PLAY_CARD, alternativeCostId: 'printed' });
  });

  it('plots a card with a request flagged to plot, naming no alternative cost or payment', () => {
    const plot = option('printed', 'Plot', '{1}{R}');
    const { service, sent } = handService([plot], { keywords: ['PLOT'] });
    service.playCard(0, () => true);
    service.choosePayAlternativeCostOption(plot);
    expect(sent[sent.length - 1]).toEqual({ type: MessageType.PLAY_CARD, cardIndex: 0, plot: true });
  });

  it('casts a plot card for another alternative cost it is offered rather than plotting it', () => {
    const granted = option('perpetual-0', 'Alternative cost', '{W/B}');
    const { service, sent } = handService([option('printed', 'Plot', '{1}{R}'), granted], { keywords: ['PLOT'] });
    service.playCard(0, () => true);
    service.choosePayAlternativeCostOption(granted);
    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.PLAY_CARD, cardIndex: 0,
      alternativeCostId: 'perpetual-0', alternateCost: true });
    expect(sent[sent.length - 1].plot).toBeUndefined();
  });

  it('describes what each alternative cost takes on its button', () => {
    const { service } = handService([]);
    expect(service.alternativeCostOptionText({ ...option('permanent-x', 'Pay energy', ''), manaCost: null,
      energyPayment: 8 })).toBe('Pay energy, pay 8 energy');
    expect(service.alternativeCostOptionText({ ...option('bestow', 'Bestow', '{3}{G}'), requiresTarget: true }))
      .toBe('Bestow, {3}{G}, enchanting a creature');
    expect(service.alternativeCostOptionText({ ...option('granted-collect-evidence', 'Collect evidence', ''),
      manaCost: null, collectEvidenceAmount: 10 })).toBe('Collect evidence, collect evidence 10');
  });

  it('targets a creature for a bestow cost and names it with the cast', () => {
    const bestow = { ...option('bestow', 'Bestow', '{3}{G}'), requiresTarget: true };
    const { service } = handService([bestow]);
    service.playCard(0, () => true);
    service.choosePayAlternativeCostOption(bestow);
    expect(service.selectingTarget).toBe(true);
  });

  it('asks for the kicker after "Pay Mana" on a card that also has an alternative cost', () => {
    const { service, sent } = handService([option('granted-discard', 'Discard', null as unknown as string)],
      { kickerCost: '{1}{R}' } as Partial<Card>);
    service.playCard(0, () => true);
    service.choosePayMana();
    expect(service.choosingKicker).toBe(true);
    expect(service.kickerCost).toBe('{1}{R}');
    expect(sent.filter(message => message.type === MessageType.PLAY_CARD)).toEqual([]);
  });

  it('asks how Phyrexian mana is paid after "Pay Mana" on a card that also has an alternative cost', () => {
    const { service } = handService([option('printed', 'Alternative cost', '{W/B}')],
      { hasPhyrexianMana: true, phyrexianManaCount: 1 } as Partial<Card>);
    service.playCard(0, () => true);
    service.choosePayMana();
    expect(service.choosingPhyrexianPayment).toBe(true);
  });

  it('asks for the buyback after "Pay Mana" on a card that also has an alternative cost', () => {
    const { service } = handService([option('printed', 'Alternative cost', '{W/B}')],
      { buybackCost: '{3}' } as Partial<Card>);
    service.playCard(0, () => true);
    service.choosePayMana();
    expect(service.choosingBuyback).toBe(true);
  });

  it('asks for the kicker of a card cast for a named alternative cost, and sends both', () => {
    const { service, sent } = handService([option('perpetual-0', 'Alternative cost', '{W/B}'),
      option('perpetual-1', 'Blitz', '{1}{G}')], { kickerCost: '{1}{R}' } as Partial<Card>);
    service.playCard(0, () => true);
    service.choosePayAlternativeCostOption(service.alternativeCostOptions[1]);
    expect(service.choosingKicker).toBe(true);
    expect(sent.filter(message => message.type === MessageType.PLAY_CARD)).toEqual([]);
    service.confirmKicker();
    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.PLAY_CARD, cardIndex: 0, alternateCost: true,
      alternativeCostId: 'perpetual-1', kicked: true });
  });

  it('asks for the kicker of a card cast for an alternative cost discarding a hand card, and sends both', () => {
    const discard = { ...option('granted-discard', 'Discard', null as unknown as string), exileHandCount: 1,
      discardsHandCard: true, parts: [alternativePart(0, 'DISCARD', { handCards: 'ONE' })] };
    const { service, sent } = handService([discard], { kickerCost: '{4}', alternateCostManaCost: null,
      alternateCostExileHandCount: 1, alternateCostDiscardsHandCard: true } as Partial<Card>);
    service.playCard(0, () => true);
    service.choosePayAlternateCost();
    service.selectAlternateCostHandCard(1);
    expect(service.choosingKicker).toBe(true);
    expect(sent.filter(message => message.type === MessageType.PLAY_CARD)).toEqual([]);
    service.confirmKicker();
    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.PLAY_CARD, cardIndex: 0,
      costPayments: [{ costId: { group: 'ALTERNATIVE', part: 0, alternative: -1 }, handCardIndices: [1] }], kicked: true });
  });

  it('asks for the buyback of a card cast for an alternative cost', () => {
    const { service, sent } = handService([option('printed', 'Alternative cost', '{W/B}')],
      { buybackCost: '{3}' } as Partial<Card>);
    service.playCard(0, () => true);
    service.choosePayAlternateCost();
    expect(service.choosingBuyback).toBe(true);
    service.confirmBuyback();
    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.PLAY_CARD, cardIndex: 0, alternateCost: true,
      buyback: true });
  });

  it('doesn\'t ask how Phyrexian mana is paid when the alternative cost replaces the mana cost', () => {
    const { service, sent } = handService([option('printed', 'Alternative cost', '{W/B}')],
      { hasPhyrexianMana: true, phyrexianManaCount: 1 } as Partial<Card>);
    service.playCard(0, () => true);
    service.choosePayAlternateCost();
    expect(service.choosingPhyrexianPayment).toBe(false);
    const cast = sent[sent.length - 1];
    expect(cast).toMatchObject({ type: MessageType.PLAY_CARD, cardIndex: 0, alternateCost: true });
    expect(cast.phyrexianLifeCount).toBeUndefined();
  });

  it('asks for the targets of a card cast for an alternative cost before sending it', () => {
    const { service, sent } = handService([option('printed', 'Alternative cost', '{W/B}')],
      { needsTarget: true } as Partial<Card>);
    service.playCard(0, () => true);
    service.choosePayAlternateCost();
    expect(sent.filter(message => message.type === MessageType.PLAY_CARD)).toEqual([]);
    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.VALID_TARGETS_REQUEST, cardIndex: 0 });
  });

  it('forgets the alternative cost of a cast abandoned at its kicker', () => {
    const { service, sent } = handService([option('printed', 'Alternative cost', '{W/B}')],
      { kickerCost: '{1}{R}' } as Partial<Card>);
    service.playCard(0, () => true);
    service.choosePayAlternateCost();
    service.cancelKicker();
    service.playCard(0, () => true);
    service.choosePayMana();
    service.skipKicker();
    expect(sent.filter(message => message.type === MessageType.PLAY_CARD)).toEqual([]);
    expect(service.payingForCast).toBe(true);
  });

  it('asks for the target of a card cast for an alternative cost returning a permanent, and sends both', () => {
    const { service, sent } = handService([], { alternateCostManaCost: null, alternateCostReturnCount: 1,
      needsTarget: true, costParts: [alternativePart(0, 'RETURN_TO_HAND', { permanents: 'ANY' })] } as Partial<Card>);
    service.playCard(0, () => true);
    service.choosePayAlternateCost();
    expect(service.selectingAlternateCostCreatures).toBe(true);
    service.toggleAlternateCostCreature('island');
    service.confirmAlternateCost();
    expect(sent.filter(message => message.type === MessageType.PLAY_CARD)).toEqual([]);
    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.VALID_TARGETS_REQUEST, cardIndex: 0 });

    chooseOnlyTarget(service, 'ogre');

    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.PLAY_CARD, cardIndex: 0, targetId: 'ogre',
      alternateCost: true, costPayments: [{ costId: { group: 'ALTERNATIVE', part: 0, alternative: -1 }, permanentIds: ['island'] }] });
  });

  it('asks for the kicker of a card cast for an alternative cost sacrificing a permanent, and sends both', () => {
    const { service, sent } = handService([], { alternateCostManaCost: null, alternateCostSacrificeCount: 1,
      kickerCost: '{1}{R}', costParts: [alternativePart(0, 'SACRIFICE', { permanents: 'ANY' })] } as Partial<Card>);
    service.playCard(0, () => true);
    service.choosePayAlternateCost();
    service.toggleAlternateCostCreature('goblin');
    service.confirmAlternateCost();
    expect(service.choosingKicker).toBe(true);
    expect(sent.filter(message => message.type === MessageType.PLAY_CARD)).toEqual([]);

    service.confirmKicker();

    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.PLAY_CARD, cardIndex: 0,
      costPayments: [{ costId: { group: 'ALTERNATIVE', part: 0, alternative: -1 }, permanentIds: ['goblin'] }], kicked: true });
  });

  it('asks for the kicker and the target of a card cast for an alternative cost with a sacrifice, and sends all', () => {
    const { service, sent } = handService([option('printed', 'Alternative cost', '{W/B}')],
      { additionalSacrificeCreature: true, kickerCost: '{1}', needsTarget: true,
        costParts: [ownPart(0, 'SACRIFICE', { permanents: 'ONE' })] } as Partial<Card>);
    service.playCard(0, () => true);
    service.choosePayAlternateCost();
    expect(service.choosingAdditionalSacrifice).toBe(true);
    service.toggleAdditionalSacrifice('goblin');
    service.confirmAdditionalSacrifice();
    expect(service.choosingKicker).toBe(true);
    service.confirmKicker();
    expect(sent.filter(message => message.type === MessageType.PLAY_CARD)).toEqual([]);

    chooseOnlyTarget(service, 'ogre');

    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.PLAY_CARD, cardIndex: 0, targetId: 'ogre',
      alternateCost: true, costPayments: [{ costId: { group: 'ADDITIONAL', part: 0, alternative: -1 },
        permanentIds: ['goblin'] }], kicked: true });
  });

  it('asks for the kicker and the target of a card cast by collecting evidence, without asking for X', () => {
    const { service, sent } = handService([{ ...option('granted-collect-evidence', 'Collect evidence', ''),
      manaCost: null, collectEvidenceAmount: 2,
      parts: [alternativePart(0, 'EXILE_FROM_GRAVEYARD', { graveyardCards: 'ANY', count: 0 })] }],
      { manaCost: '{X}{R}', alternateCostManaCost: null, kickerCost: '{1}',
      needsTarget: true } as Partial<Card>,
      { graveyards: [[{ id: 'ogre-card', name: 'Gray Ogre', manaCost: '{2}{R}' }], []] } as unknown as Partial<Game>);
    service.playCard(0, () => true);
    service.choosePayAlternateCost();
    expect(service.selectingAlternateCostGraveyardCards).toBe(true);
    service.toggleAlternateCostGraveyardCard(0);
    service.confirmAlternateCostGraveyardCards();
    expect(service.choosingKicker).toBe(true);
    service.confirmKicker();
    expect(service.choosingXValue).toBe(false);
    expect(sent.filter(message => message.type === MessageType.PLAY_CARD)).toEqual([]);

    chooseOnlyTarget(service, 'ogre');

    const cast = sent[sent.length - 1];
    expect(cast).toMatchObject({ type: MessageType.PLAY_CARD, cardIndex: 0, targetId: 'ogre',
      costPayments: [{ costId: { group: 'ALTERNATIVE', part: 0, alternative: -1 }, graveyardCardIndices: [0] }],
      kicked: true, alternativeCostId: 'granted-collect-evidence' });
    expect(cast.xValue).toBeUndefined();
  });

  it('sends an {X} spell cast for an alternative cost without X with no X, without asking for it', () => {
    const { service, sent } = handService([option('printed', 'Alternative cost', '{2}{U}')],
      { manaCost: '{X}{2}{U}', alternateCostManaCost: '{2}{U}' } as Partial<Card>);
    service.playCard(0, () => true);
    service.choosePayAlternateCost();
    expect(service.choosingXValue).toBe(false);
    const cast = sent[sent.length - 1];
    expect(cast).toMatchObject({ type: MessageType.PLAY_CARD, cardIndex: 0, alternateCost: true });
    expect(cast.xValue).toBeUndefined();
  });

  it('still asks for X when the alternative cost includes X', () => {
    const { service, sent } = handService([option('printed', 'Overload', '{X}{X}{R}{R}')],
      { manaCost: '{X}{R}', alternateCostManaCost: '{X}{X}{R}{R}' } as Partial<Card>);
    service.playCard(0, () => true);
    service.choosePayAlternateCost();
    expect(service.choosingXValue).toBe(true);
    expect(sent.filter(message => message.type === MessageType.PLAY_CARD)).toEqual([]);
  });

  it('doesn\'t ask for the X of an {X} spell cast for an alternative cost sacrificing a permanent', () => {
    const { service, sent } = handService([], { manaCost: '{X}{R}', alternateCostManaCost: null,
      alternateCostSacrificeCount: 1 } as Partial<Card>);
    service.playCard(0, () => true);
    service.choosePayAlternateCost();
    service.toggleAlternateCostCreature('goblin');
    service.confirmAlternateCost();
    expect(service.choosingXValue).toBe(false);
    expect(sent[sent.length - 1].xValue).toBeUndefined();
  });

  it('doesn\'t ask for the X of an {X} spell cast for an alternative cost discarding a hand card', () => {
    const { service, sent } = handService([], { manaCost: '{X}{R}', alternateCostManaCost: null,
      alternateCostExileHandCount: 1, alternateCostDiscardsHandCard: true,
      costParts: [alternativePart(0, 'DISCARD', { handCards: 'ONE' })] } as Partial<Card>,
      { hand: [plainCard('discarded')] });
    service.playCard(0, () => true);
    service.choosePayAlternateCost();
    service.selectAlternateCostHandCard(1);
    expect(service.choosingXValue).toBe(false);
    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.PLAY_CARD,
      costPayments: [{ costId: { group: 'ALTERNATIVE', part: 0, alternative: -1 }, handCardIndices: [1] }] });
    expect(sent[sent.length - 1].xValue).toBeUndefined();
  });

  it('still asks for X when the alternative cost exiles a hand card, whose mana value may be X', () => {
    const { service } = handService([], { manaCost: '{X}{R}{R}', alternateCostManaCost: null,
      alternateCostExileHandCount: 1 } as Partial<Card>, { hand: [plainCard('exiled')] });
    service.playCard(0, () => true);
    service.choosePayAlternateCost();
    service.selectAlternateCostHandCard(1);
    expect(service.choosingXValue).toBe(true);
  });

  it('forgets the kicker and the discarded card of a cast abandoned at its target', () => {
    const { service, sent } = handService([], { alternateCostManaCost: null, alternateCostExileHandCount: 1,
      alternateCostDiscardsHandCard: true, kickerCost: '{1}', needsTarget: true } as Partial<Card>,
      { hand: [plainCard('discarded'), plainCard('next')] }, true);
    service.playCard(0, () => true);
    service.choosePayAlternateCost();
    service.selectAlternateCostHandCard(1);
    service.confirmKicker();
    service.cancelTargeting();

    service.playCard(2, () => true);

    const cast = sent[sent.length - 1];
    expect(cast).toMatchObject({ type: MessageType.PLAY_CARD, cardIndex: 2 });
    expect(cast.kicked).toBeUndefined();
    expect(cast.costPayments).toBeUndefined();
    expect(paymentOf(cast, { group: 'ADDITIONAL', part: 0 })).toBeUndefined();
  });

  it('names the permanents an alternative cost takes under the part of each, in the order of its parts', () => {
    const { service, sent } = handService([], { alternateCostManaCost: null, alternateCostSacrificeCount: 1,
      alternateCostTapCount: 2, costParts: [alternativePart(0, 'SACRIFICE', { permanents: 'ANY' }),
        alternativePart(1, 'TAP', { permanents: 'ANY', count: 2 })] } as Partial<Card>);
    service.playCard(0, () => true);
    service.choosePayAlternateCost();
    service.toggleAlternateCostCreature('goblin');
    service.toggleAlternateCostCreature('elf');
    service.toggleAlternateCostCreature('ogre');
    service.confirmAlternateCost();

    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.PLAY_CARD, cardIndex: 0, alternateCost: true,
      costPayments: [{ costId: { group: 'ALTERNATIVE', part: 0, alternative: -1 }, permanentIds: ['goblin'] },
        { costId: { group: 'ALTERNATIVE', part: 1, alternative: -1 }, permanentIds: ['elf', 'ogre'] }] });
  });

  it('names every hand card a pitch cost exiles under its part', () => {
    const pitch = { ...option('printed', 'Alternative cost', null as unknown as string), exileHandCount: 2,
      exileHandLabel: 'white', parts: [alternativePart(0, 'EXILE_FROM_HAND', { handCards: 'ANY', count: 2 })] };
    const { service, sent } = handService([pitch], { alternateCostManaCost: null, alternateCostExileHandCount: 2 } as Partial<Card>,
      { hand: [plainCard('first'), plainCard('second')] });
    service.playCard(0, () => true);
    service.choosePayAlternateCost();
    service.selectAlternateCostHandCard(1);
    service.selectAlternateCostHandCard(2);
    service.confirmAlternateCostHandCards();

    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.PLAY_CARD, cardIndex: 0,
      alternativeCostId: 'printed',
      costPayments: [{ costId: { group: 'ALTERNATIVE', part: 0, alternative: -1 }, handCardIndices: [1, 2] }] });
  });

  it('forgets the sacrificed permanent of a cast abandoned at its target', () => {
    const { service, sent } = handService([], { alternateCostManaCost: null, alternateCostSacrificeCount: 1,
      needsTarget: true } as Partial<Card>, { hand: [plainCard('next')] }, true);
    service.playCard(0, () => true);
    service.choosePayAlternateCost();
    service.toggleAlternateCostCreature('goblin');
    service.confirmAlternateCost();
    service.cancelTargeting();

    service.playCard(1, () => true);

    const cast = sent[sent.length - 1];
    expect(cast).toMatchObject({ type: MessageType.PLAY_CARD, cardIndex: 1 });
    expect(cast.costPayments).toBeUndefined();
  });

  it('asks for the buyback of a kicked card after the kicker answer, and sends both', () => {
    const { service, sent } = handService([option('printed', 'Alternative cost', '{W/B}')],
      { kickerCost: '{1}', buybackCost: '{3}' } as Partial<Card>);
    service.playCard(0, () => true);
    service.choosePayAlternateCost();
    service.confirmKicker();
    expect(service.choosingBuyback).toBe(true);
    expect(sent.filter(message => message.type === MessageType.PLAY_CARD)).toEqual([]);

    service.confirmBuyback();

    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.PLAY_CARD, cardIndex: 0, alternateCost: true,
      kicked: true, buyback: true });
  });

  it('asks for the buyback of a card whose kicker was declined', () => {
    const { service, sent } = handService([option('printed', 'Alternative cost', '{W/B}')],
      { kickerCost: '{1}', buybackCost: '{3}' } as Partial<Card>);
    service.playCard(0, () => true);
    service.choosePayMana();
    service.skipKicker();
    expect(service.choosingBuyback).toBe(true);
    expect(sent.filter(message => message.type === MessageType.PLAY_CARD)).toEqual([]);
  });

  it('asks for the buyback of a card whose kicker taps a permanent after that permanent is chosen', () => {
    const { service, sent } = handService([option('printed', 'Alternative cost', '{W/B}')],
      { kickerCost: 'Tap an untapped creature you control', kickerRequiresTap: true,
        buybackCost: '{3}', costParts: [handPart('KICKER', 0, 'TAP', { permanents: 'ONE' })] } as Partial<Card>);
    service.playCard(0, () => true);
    service.choosePayAlternateCost();
    service.confirmKicker();
    expect(service.choosingKickerPermanent).toBe(true);
    service.toggleKickerPermanent('elf');
    service.confirmKickerPermanent();
    expect(service.choosingBuyback).toBe(true);

    service.skipBuyback();

    const cast = sent[sent.length - 1];
    expect(cast).toMatchObject({ type: MessageType.PLAY_CARD, alternateCost: true, kicked: true,
      costPayments: [{ costId: { group: 'KICKER', part: 0, alternative: -1 }, permanentIds: ['elf'] }] });
    expect(cast.buyback).toBeUndefined();
  });

  it('names the permanent a hand cast\'s kicker sacrifices under its KICKER part', () => {
    const { service, sent } = handService([option('printed', 'Alternative cost', '{W/B}')],
      { kickerCost: 'Sacrifice a land', costParts: [handPart('KICKER', 0, 'SACRIFICE', { permanents: 'ONE' })] } as
        Partial<Card>);
    service.playCard(0, () => true);
    service.choosePayAlternateCost();
    service.confirmKicker();
    expect(service.pickingOptionalCostObjects?.permanents).toBe(1);
    service.toggleOptionalCostPermanent({ id: 'forest', tapped: false } as Permanent);
    service.confirmOptionalCostObjects();

    const cast = sent[sent.length - 1];
    expect(cast).toMatchObject({ type: MessageType.PLAY_CARD, kicked: true,
      costPayments: [{ costId: { group: 'KICKER', part: 0, alternative: -1 }, permanentIds: ['forest'] }] });
    expect(paymentOf(cast, { group: 'ADDITIONAL', part: 0 })).toBeUndefined();
  });

  it('names the permanents a buyback sacrifices under its BUYBACK part', () => {
    const { service, sent } = handService([option('printed', 'Alternative cost', '{W/B}')],
      { buybackCost: 'Sacrifice two lands', buybackRequiresSacrifice: true, buybackSacrificeCount: 2,
        costParts: [handPart('BUYBACK', 0, 'SACRIFICE', { count: 2, permanents: 'ANY' })] } as Partial<Card>);
    service.playCard(0, () => true);
    service.choosePayAlternateCost();
    service.confirmBuyback();
    service.toggleBuybackSacrifice('forest');
    service.toggleBuybackSacrifice('island');
    service.confirmBuybackSacrifice();

    const cast = sent[sent.length - 1];
    expect(cast).toMatchObject({ type: MessageType.PLAY_CARD, buyback: true,
      costPayments: [{ costId: { group: 'BUYBACK', part: 0, alternative: -1 }, permanentIds: ['forest', 'island'] }] });
    expect(paymentOf(cast, { group: 'ADDITIONAL', part: 0 })).toBeUndefined();
  });

  it('names the hand cards a buyback discards under its BUYBACK part', () => {
    const { service, sent } = handService([option('printed', 'Alternative cost', '{W/B}')],
      { buybackCost: 'Discard two cards', buybackDiscardCount: 2,
        costParts: [handPart('BUYBACK', 0, 'DISCARD', { count: 2, handCards: 'ANY' })] } as Partial<Card>);
    service.playCard(0, () => true);
    service.choosePayAlternateCost();
    service.confirmBuyback();
    service.toggleBuybackDiscard(1);
    service.toggleBuybackDiscard(2);
    service.confirmBuybackDiscard();

    const cast = sent[sent.length - 1];
    expect(cast).toMatchObject({ type: MessageType.PLAY_CARD, buyback: true,
      costPayments: [{ costId: { group: 'BUYBACK', part: 0, alternative: -1 }, handCardIndices: [1, 2] }] });
    expect(paymentOf(cast, { group: 'ADDITIONAL', part: 0 })).toBeUndefined();
  });

  it('names the hand cards squad discards on a hand cast under its REPEATED part', () => {
    const { service, sent } = handService([option('printed', 'Alternative cost', '{W/B}')],
      { repeatableCostOptions: [{ manaCost: '{1}', maxPayments: 2147483647, multikicker: false,
        graveyardCardsPerPayment: 0, handCardsPerPayment: 1 }],
        costParts: [handPart('REPEATED', 0, 'DISCARD', { count: 0, handCards: 'ANY' })] } as Partial<Card>);
    service.playCard(0, () => true);
    service.choosePayAlternateCost();
    service.changeRepeatedCostCount(0, 1);
    service.confirmRepeatedCosts();
    expect(service.isOptionalCostHandCardSelectable(0)).toBe(false);
    service.toggleOptionalCostHandCard(2);
    service.confirmOptionalCostObjects();

    const cast = sent[sent.length - 1];
    expect(cast).toMatchObject({ type: MessageType.PLAY_CARD, repeatedAdditionalCosts: ['{1}'],
      costPayments: [{ costId: { group: 'REPEATED', part: 0, alternative: -1 }, handCardIndices: [2] }] });
    expect(paymentOf(cast, { group: 'ADDITIONAL', part: 0 })).toBeUndefined();
  });

  it('asks for the kicker of a card after how its Phyrexian mana is paid', () => {
    const { service, sent } = handService([option('printed', 'Alternative cost', '{W/B}')],
      { hasPhyrexianMana: true, phyrexianManaCount: 1, kickerCost: '{1}' } as Partial<Card>);
    service.playCard(0, () => true);
    service.choosePayMana();
    service.confirmPhyrexianPayment();
    expect(service.choosingKicker).toBe(true);
    expect(sent.filter(message => message.type === MessageType.PLAY_CARD)).toEqual([]);
  });

  it('sends the alternative cost of a convoke card cast for it after the convoke answer', () => {
    const { service, sent } = handService([option('printed', 'Alternative cost', '{W/B}')],
      { keywords: ['CONVOKE'], hasConvoke: true } as Partial<Card>);
    service.playCard(0, () => true);
    service.choosePayAlternateCost();
    expect(service.convoking).toBe(true);
    service.toggleConvokeCreature('elf');

    service.confirmConvoke();

    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.PLAY_CARD, cardIndex: 0, alternateCost: true,
      convokeCreatureIds: ['elf'] });
  });

  it('sends the sacrificed permanent and the target of a convoke card cast for an alternative cost', () => {
    const { service, sent } = handService([], { alternateCostManaCost: null, alternateCostSacrificeCount: 1,
      keywords: ['CONVOKE'], hasConvoke: true, needsTarget: true, kickerCost: '{1}',
      costParts: [alternativePart(0, 'SACRIFICE', { permanents: 'ANY' })] } as Partial<Card>);
    service.playCard(0, () => true);
    service.choosePayAlternateCost();
    service.toggleAlternateCostCreature('goblin');
    service.confirmAlternateCost();
    service.confirmKicker();
    chooseOnlyTarget(service, 'ogre');
    expect(service.convoking).toBe(true);

    service.skipConvoke();

    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.PLAY_CARD, cardIndex: 0, targetId: 'ogre',
      costPayments: [{ costId: { group: 'ALTERNATIVE', part: 0, alternative: -1 }, permanentIds: ['goblin'] }], kicked: true });
    expect(service.convoking).toBe(false);
  });
  const lifeKey: CostKey = { group: 'ADDITIONAL', part: 0, alternative: 0 };
  const lifeOrMana = { additionalCostLifePayment: 2, additionalCostManaCost: '{2}',
    additionalCostLifeKey: lifeKey } as Partial<Card>;

  it('asks for the kicker and then the buyback of a card after its life-or-mana answer, and sends all three', () => {
    const { service, sent } = handService([option('printed', 'Alternative cost', '{W/B}')],
      { ...lifeOrMana, kickerCost: '{1}', buybackCost: '{3}' } as Partial<Card>);
    service.playCard(0, () => true);
    service.choosePayAlternateCost();
    expect(service.choosingAdditionalCost).toBe(true);

    service.choosePayLifeForAdditionalCost();
    expect(service.choosingKicker).toBe(true);
    service.confirmKicker();
    expect(service.choosingBuyback).toBe(true);
    expect(sent.filter(message => message.type === MessageType.PLAY_CARD)).toEqual([]);
    service.confirmBuyback();

    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.PLAY_CARD, cardIndex: 0, alternateCost: true,
      costPayments: [{ costId: lifeKey }], kicked: true, buyback: true });
    expect(paymentOf(sent[sent.length - 1], lifeKey)).toEqual({ costId: lifeKey });
    expect(service.choosingAdditionalCost).toBe(false);
  });

  it('asks for the buyback of a card without kicker after its life-or-mana answer', () => {
    const { service, sent } = handService([option('printed', 'Alternative cost', '{W/B}')],
      { ...lifeOrMana, buybackCost: '{3}' } as Partial<Card>);
    service.playCard(0, () => true);
    service.choosePayAlternateCost();
    service.choosePayManaForAdditionalCost();
    expect(service.choosingBuyback).toBe(true);
    expect(service.choosingAdditionalCost).toBe(false);
    expect(sent.filter(message => message.type === MessageType.PLAY_CARD)).toEqual([]);
  });

  it('asks how the Phyrexian mana of a card paying its mana cost is paid after its life-or-mana answer', () => {
    const { service, sent } = handService([option('printed', 'Alternative cost', '{W/B}')],
      { ...lifeOrMana, hasPhyrexianMana: true, phyrexianManaCount: 1, kickerCost: '{1}' } as Partial<Card>);
    service.playCard(0, () => true);
    service.choosePayMana();
    service.choosePayManaForAdditionalCost();
    expect(service.choosingPhyrexianPayment).toBe(true);
    expect(sent.filter(message => message.type === MessageType.PLAY_CARD)).toEqual([]);

    service.confirmPhyrexianPayment();
    expect(service.choosingKicker).toBe(true);
    expect(service.choosingAdditionalCost).toBe(false);
  });

  it('skips the Phyrexian mana of a card cast for an alternative cost after its life-or-mana answer', () => {
    const { service } = handService([option('printed', 'Alternative cost', '{W/B}')],
      { ...lifeOrMana, hasPhyrexianMana: true, phyrexianManaCount: 1, kickerCost: '{1}' } as Partial<Card>);
    service.playCard(0, () => true);
    service.choosePayAlternateCost();
    service.choosePayLifeForAdditionalCost();
    expect(service.choosingPhyrexianPayment).toBe(false);
    expect(service.choosingKicker).toBe(true);
  });
});

describe('TargetingChoiceService "[A] or [B]" additional cost choice', () => {
  const alternative = (overrides: Partial<AdditionalCostAlternativeView>): AdditionalCostAlternativeView => ({
    kind: 'PAY_MANA', label: '', payable: true, permanentIds: [], handCardIndices: [], graveyardCardIndices: [],
    count: 0, manaCost: null, key: side(1), ...overrides });
  const side = (alternative: number): CostKey => ({ group: 'ADDITIONAL', part: 0, alternative });
  const discard = (payable = true) => alternative({ kind: 'DISCARD', label: 'Discard a card', payable,
    handCardIndices: payable ? [1] : [], count: 1, key: side(0) });
  const sacrifice = (payable = true) => alternative({ kind: 'SACRIFICE', label: 'Sacrifice an artifact', payable,
    permanentIds: payable ? ['cryptex'] : [], count: 1, key: side(1) });

  function spell(alternatives: AdditionalCostAlternativeView[], overrides: Partial<Card> = {}): Card {
    return { id: 'spell', name: 'Demand Answers', type: 'INSTANT', manaCost: '{1}{R}', keywords: [],
      activatedAbilities: [], additionalCostAlternatives: alternatives, ...overrides } as unknown as Card;
  }

  function castService(alternatives: AdditionalCostAlternativeView[], manaPool: Record<string, number> = {},
                       overrides: Partial<Card> = {}) {
    const other = { id: 'other', name: 'Forest', type: 'LAND', keywords: [], activatedAbilities: [] } as unknown as Card;
    const game: WritableSignal<Game> = signal({ ...gameWithPriority(), manaPool,
      hand: [spell(alternatives, overrides), other] } as unknown as Game);
    const sent: any[] = [];
    const ws = { currentUser: { userId: ME }, send: (message: any) => sent.push(message) } as unknown as WebsocketService;
    const service = new TargetingChoiceService(ws);
    service.init(game, () => [], () => [], () => 0, () => true);
    const casts = () => sent.filter(message => message.type === MessageType.PLAY_CARD);
    return { service, game, casts };
  }

  it('asks which alternative to pay when more than one can be paid', () => {
    const { service, casts } = castService([discard(), sacrifice()]);
    service.playCard(0, () => true);
    expect(service.choosingCostAlternative).toBe(true);
    expect(service.costAlternativeOptions.map(option => option.label))
      .toEqual(['Discard a card', 'Sacrifice an artifact']);
    expect(casts()).toEqual([]);
  });

  it('then asks for a listed permanent and casts sacrificing it', () => {
    const { service, casts } = castService([discard(), sacrifice()]);
    service.playCard(0, () => true);
    service.chooseCostAlternative(service.costAlternativeOptions[1]);
    expect(service.pickingCostAlternativePermanents).toBe(true);

    service.toggleCostAlternativePermanent('bears');
    expect(service.costAlternativeSelectedPermanentIds()).toEqual([]);
    service.toggleCostAlternativePermanent('cryptex');
    service.confirmCostAlternativePermanents();

    expect(casts()).toHaveLength(1);
    expect(casts()[0]).toMatchObject({ cardIndex: 0,
      costPayments: [{ costId: side(1), permanentIds: ['cryptex'] }] });
    expect(paymentOf(casts()[0], side(0))).toBeUndefined();
    expect(service.pickingCostAlternative).toBeNull();
  });

  it('sends the chosen alternative of a convoke card after the convoke answer', () => {
    const { service, casts } = castService([discard(), sacrifice()], {},
      { keywords: ['CONVOKE'], hasConvoke: true } as Partial<Card>);
    service.playCard(0, () => true);
    service.chooseCostAlternative(service.costAlternativeOptions[1]);
    service.toggleCostAlternativePermanent('cryptex');
    service.confirmCostAlternativePermanents();
    expect(service.convoking).toBe(true);
    expect(casts()).toEqual([]);

    service.confirmConvoke();

    expect(casts()).toHaveLength(1);
    expect(casts()[0]).toMatchObject({ cardIndex: 0,
      costPayments: [{ costId: side(1), permanentIds: ['cryptex'] }], convokeCreatureIds: [] });
  });

  it('then asks for a listed hand card and casts discarding it', () => {
    const { service, casts } = castService([discard(), sacrifice()]);
    service.playCard(0, () => true);
    service.chooseCostAlternative(service.costAlternativeOptions[0]);
    expect(service.pickingCostAlternativeHandCard).toBe(true);

    service.selectCostAlternativeHandCard(0);
    expect(casts()).toEqual([]);
    service.selectCostAlternativeHandCard(1);

    expect(casts()).toHaveLength(1);
    expect(casts()[0]).toMatchObject({ cardIndex: 0, costPayments: [{ costId: side(0), handCardIndices: [1] }] });
    expect(paymentOf(casts()[0], side(1))).toBeUndefined();
  });

  it("goes straight to the only payable alternative's picker", () => {
    const { service } = castService([discard(), sacrifice(false)]);
    service.playCard(0, () => true);
    expect(service.choosingCostAlternative).toBe(false);
    expect(service.pickingCostAlternativeHandCard).toBe(true);
  });

  it('offers an unpayable alternative greyed out, and choosing it does nothing', () => {
    const { service, casts } = castService([discard(), sacrifice(false),
      alternative({ kind: 'PAY_LIFE', label: 'Pay 4 life' })]);
    service.playCard(0, () => true);
    expect(service.costAlternativeOptions.map(option => option.payable)).toEqual([true, false, true]);

    service.chooseCostAlternative(service.costAlternativeOptions[1]);
    expect(service.choosingCostAlternative).toBe(true);
    expect(service.pickingCostAlternative).toBeNull();
    expect(casts()).toEqual([]);
  });

  it('casts announcing the life alternative with a payment keyed to its side naming nothing', () => {
    const { service, casts } = castService([discard(), alternative({ kind: 'PAY_LIFE', label: 'Pay 3 life' })]);
    service.playCard(0, () => true);
    service.chooseCostAlternative(service.costAlternativeOptions[1]);
    expect(casts()[0]).toMatchObject({ cardIndex: 0, costPayments: [{ costId: side(1) }] });
    expect(paymentOf(casts()[0], side(1))).toEqual({ costId: side(1) });
  });

  it('casts tapping the picked permanents', () => {
    const { service, casts } = castService([alternative({ kind: 'TAP', label: 'Tap an untapped permanent',
      permanentIds: ['claws'], count: 1, key: side(0) }), alternative({ label: 'Pay {1}', manaCost: '{1}' })]);
    service.playCard(0, () => true);
    service.chooseCostAlternative(service.costAlternativeOptions[0]);
    service.toggleCostAlternativePermanent('claws');
    service.confirmCostAlternativePermanents();
    expect(casts()[0]).toMatchObject({
      costPayments: [{ costId: side(0), permanentIds: ['claws'] }] });
  });

  it('casts exiling exactly the required number of listed graveyard cards', () => {
    const { service, casts } = castService([alternative({ kind: 'EXILE_FROM_GRAVEYARD',
      label: 'Exile 2 cards from your graveyard', graveyardCardIndices: [0, 2], count: 2, key: side(0) }),
      alternative({ label: 'Pay {1}{W}', manaCost: '{1}{W}' })]);
    service.playCard(0, () => true);
    service.chooseCostAlternative(service.costAlternativeOptions[0]);
    expect(service.pickingCostAlternativeGraveyardCards).toBe(true);

    service.toggleCostAlternativeGraveyardCard(1);
    service.toggleCostAlternativeGraveyardCard(0);
    service.confirmCostAlternativeGraveyardCards();
    expect(casts()).toEqual([]);
    service.toggleCostAlternativeGraveyardCard(2);
    service.confirmCostAlternativeGraveyardCards();

    expect(casts()[0]).toMatchObject({ costPayments: [{ costId: side(0), graveyardCardIndices: [0, 2] }] });
  });

  it('holds the cast back until the pool also covers the chosen mana alternative', () => {
    const { service, game, casts } = castService([discard(), alternative({ label: 'Pay {5}', manaCost: '{5}' })],
      { R: 2 });
    service.playCard(0, () => true);
    service.chooseCostAlternative(service.costAlternativeOptions[1]);
    expect(service.payingForCast).toBe(true);
    expect(casts()).toEqual([]);

    game.set({ ...game(), manaPool: { R: 7 } } as Game);
    service.onGameStateUpdate();

    expect(casts()).toHaveLength(1);
    expect(paymentOf(casts()[0], side(0))).toBeUndefined();
    expect(paymentOf(casts()[0], side(1))).toEqual({ costId: side(1) });
  });

  it('asks again on the next cast after the choice is cancelled', () => {
    const { service } = castService([discard(), sacrifice()]);
    service.playCard(0, () => true);
    service.chooseCostAlternative(service.costAlternativeOptions[1]);
    service.cancelCostAlternative();
    expect(service.pickingCostAlternative).toBeNull();

    service.playCard(0, () => true);
    expect(service.choosingCostAlternative).toBe(true);
  });
});

describe('TargetingChoiceService "[A] or [B]" additional cost choice outside a plain hand cast', () => {
  const alternative = (overrides: Partial<AdditionalCostAlternativeView>): AdditionalCostAlternativeView => ({
    kind: 'PAY_MANA', label: '', payable: true, permanentIds: [], handCardIndices: [], graveyardCardIndices: [],
    count: 0, manaCost: null, key: side(1), ...overrides });
  const side = (alternative: number): CostKey => ({ group: 'ADDITIONAL', part: 0, alternative });
  const discard = (handCardIndices: number[]) => alternative({ kind: 'DISCARD', label: 'Discard a card',
    handCardIndices, count: 1, key: side(0) });
  const sacrifice = () => alternative({ kind: 'SACRIFICE', label: 'Sacrifice a creature',
    permanentIds: ['bears'], count: 1, key: side(1) });
  const payTwo = () => alternative({ label: 'Pay {2}', manaCost: '{2}' });

  function card(id: string, alternatives: AdditionalCostAlternativeView[], overrides: Partial<Card> = {}): Card {
    return { id, name: id, type: 'SORCERY', manaCost: '{B}', keywords: [], activatedAbilities: [],
      additionalCostAlternatives: alternatives, ...overrides } as unknown as Card;
  }

  function castService(game: Partial<Game>) {
    const sent: any[] = [];
    const ws = { currentUser: { userId: ME }, send: (message: any) => sent.push(message) } as unknown as WebsocketService;
    const service = new TargetingChoiceService(ws);
    service.init(signal({ ...gameWithPriority(), manaPool: {}, ...game } as unknown as Game), () => [], () => [],
      () => 5, () => true);
    const casts = () => sent.filter(message => message.type === MessageType.PLAY_CARD);
    return { service, casts };
  }

  function commanderGame(commander: Card, hand: Card[]): Partial<Game> {
    return { hand, commander: { format: 'COMMANDER', commandZones: { [ME]: [commander] },
      commanders: { [ME]: [commander.id!] }, tax: { [commander.id!]: 0 }, damageReceived: {},
      playableCardIds: [commander.id!], revealableMissionIds: [] } } as unknown as Partial<Game>;
  }

  it('asks a commander cast from the command zone which alternative to pay, and sends the discarded hand card', () => {
    const titania = card('titania', [discard([0]), payTwo()], { type: 'CREATURE' });
    const { service, casts } = castService(commanderGame(titania, [card('forest', [])]));

    service.startCommanderPlay(titania);
    expect(service.choosingCostAlternative).toBe(true);
    expect(casts()).toEqual([]);

    service.chooseCostAlternative(service.costAlternativeOptions[0]);
    service.selectCostAlternativeHandCard(0);

    expect(casts()).toHaveLength(1);
    expect(casts()[0]).toMatchObject({ commandCardId: 'titania',
      costPayments: [{ costId: side(0), handCardIndices: [0] }] });
  });

  it('sends a commander cast paying the mana alternative without naming a discard', () => {
    const titania = card('titania', [discard([0]), payTwo()], { type: 'CREATURE' });
    const { service, casts } = castService(commanderGame(titania, [card('forest', [])]));

    service.startCommanderPlay(titania);
    service.chooseCostAlternative(service.costAlternativeOptions[1]);

    expect(casts()).toHaveLength(1);
    expect(casts()[0].commandCardId).toBe('titania');
    expect(paymentOf(casts()[0], side(0))).toBeUndefined();
    expect(paymentOf(casts()[0], side(1))).toEqual({ costId: side(1) });
  });

  it('asks a cast from exile which alternative to pay, and sends the sacrificed creature', () => {
    const { service, casts } = castService({ hand: [] });

    service.startExilePlay(card('shards', [discard([]), sacrifice()].map((option, i) =>
      i === 0 ? { ...option, payable: false } : option)));
    expect(service.pickingCostAlternativePermanents).toBe(true);
    service.toggleCostAlternativePermanent('bears');
    service.confirmCostAlternativePermanents();

    expect(casts()).toHaveLength(1);
    expect(casts()[0]).toMatchObject({ fromExileCardId: 'shards',
      costPayments: [{ costId: side(1), permanentIds: ['bears'] }] });
  });

  it('asks a cast from the top of the library which alternative to pay, after its kicker', () => {
    const { service, casts } = castService({ hand: [] });

    service.startLibraryTopPlay(card('top', [alternative({ kind: 'PAY_LIFE', label: 'Pay 3 life', key: side(0) }),
      payTwo()],
      { kickerCost: '{1}' }));
    expect(service.choosingKicker).toBe(true);
    service.confirmKicker();
    expect(service.choosingCostAlternative).toBe(true);
    service.chooseCostAlternative(service.costAlternativeOptions[0]);

    expect(casts()).toHaveLength(1);
    expect(casts()[0]).toMatchObject({ fromLibraryTop: true, kicked: true, costPayments: [{ costId: side(0) }] });
  });

  it('forgets a cast from exile when its choice is cancelled', () => {
    const { service, casts } = castService({ hand: [card('hand-spell', [])] });

    service.startExilePlay(card('shards', [discard([0]), sacrifice()]));
    service.cancelCostAlternative();
    service.playCard(0, () => true);

    expect(casts()).toHaveLength(1);
    expect(casts()[0].fromExileCardId).toBeUndefined();
    expect(casts()[0].cardIndex).toBe(0);
  });

  function alternativeCostCard(): Card {
    return card('shards', [discard([1]), sacrifice()], { hasAlternateCastingCost: true,
      alternateCostManaCost: '{W}{U}{B}{R}{G}', alternateCostSacrificeCount: 0, alternateCostLifePayment: 0,
      alternateCostTapCount: 0, alternateCostReturnCount: 0, alternateCostExileHandCount: 0 });
  }

  it('asks a cast for an alternative cost which alternative to pay, and sends the sacrificed creature', () => {
    const { service, casts } = castService({ hand: [alternativeCostCard(), card('forest', [])] });

    service.playCard(0, () => true);
    expect(service.choosingAlternateCost).toBe(true);
    service.choosePayAlternateCost();
    expect(service.choosingCostAlternative).toBe(true);
    expect(casts()).toEqual([]);

    service.chooseCostAlternative(service.costAlternativeOptions[1]);
    service.toggleCostAlternativePermanent('bears');
    service.confirmCostAlternativePermanents();

    expect(casts()).toHaveLength(1);
    expect(casts()[0]).toMatchObject({ cardIndex: 0, alternateCost: true,
      costPayments: [{ costId: side(1), permanentIds: ['bears'] }] });
  });

  it('sends the discarded hand card with a cast for an alternative cost', () => {
    const { service, casts } = castService({ hand: [alternativeCostCard(), card('forest', [])] });

    service.playCard(0, () => true);
    service.choosePayAlternateCost();
    service.chooseCostAlternative(service.costAlternativeOptions[0]);
    service.selectCostAlternativeHandCard(1);

    expect(casts()).toHaveLength(1);
    expect(casts()[0]).toMatchObject({ cardIndex: 0, alternateCost: true,
      costPayments: [{ costId: side(0), handCardIndices: [1] }] });
  });

  it('asks again on the next alternative-cost cast after the choice is cancelled', () => {
    const { service, casts } = castService({ hand: [alternativeCostCard(), card('forest', [])] });

    service.playCard(0, () => true);
    service.choosePayAlternateCost();
    service.cancelCostAlternative();
    expect(service.choosingAlternateCost).toBe(false);
    expect(service.alternateCostCardIndex).toBe(-1);

    service.playCard(0, () => true);
    service.choosePayAlternateCost();
    expect(service.choosingCostAlternative).toBe(true);
    expect(casts()).toEqual([]);
  });
});

describe('TargetingChoiceService free cast choice', () => {
  function card(overrides: Partial<Card> = {}): Card {
    return { id: 'divination', name: 'Divination', type: 'SORCERY', manaCost: '{2}{U}', keywords: [],
      activatedAbilities: [], freeCastOffered: true, ...overrides } as unknown as Card;
  }

  function castService(game: Partial<Game>) {
    const state: WritableSignal<Game> = signal({ ...gameWithPriority(), manaPool: {}, ...game } as unknown as Game);
    const sent: any[] = [];
    const ws = { currentUser: { userId: ME }, send: (message: any) => sent.push(message) } as unknown as WebsocketService;
    const service = new TargetingChoiceService(ws);
    service.init(state, () => [], () => [], () => 5, () => true);
    const casts = () => sent.filter(message => message.type === MessageType.PLAY_CARD);
    return { service, state, sent, casts };
  }

  it('asks whether a hand card is cast free, and sends a free cast naming no cost', () => {
    const { service, casts } = castService({ hand: [card()] });

    service.playCard(0, () => true);
    expect(service.choosingFreeCast).toBe(true);
    expect(service.freeCastCardName).toBe('Divination');
    expect(casts()).toEqual([]);

    service.chooseFreeCast();

    expect(service.choosingFreeCast).toBe(false);
    expect(casts()).toHaveLength(1);
    expect(casts()[0].alternativeCostId).toBeUndefined();
  });

  it('names the mana cost when the free cast is declined', () => {
    const { service, casts } = castService({ hand: [card()], manaPool: { U: 3 } });

    service.playCard(0, () => true);
    service.declineFreeCast();

    expect(casts()).toHaveLength(1);
    expect(casts()[0]).toMatchObject({ cardIndex: 0, alternativeCostId: 'mana-cost' });
  });

  it('holds a declined cast back until the pool pays the mana cost, and a cancelled one names nothing next time', () => {
    const { service, state, sent, casts } = castService({ hand: [card()] });

    service.playCard(0, () => true);
    service.declineFreeCast();
    expect(service.payingForCast).toBe(true);
    expect(casts()).toEqual([]);

    service.cancelPendingCast();
    expect(sent[sent.length - 1].type).toBe(MessageType.REVERT_MANA_ACTIVATIONS);
    service.playCard(0, () => true);
    service.chooseFreeCast();
    expect(casts()).toHaveLength(1);
    expect(casts()[0].alternativeCostId).toBeUndefined();

    service.playCard(0, () => true);
    service.declineFreeCast();
    state.set({ ...state(), manaPool: { U: 3 } } as Game);
    service.onGameStateUpdate();
    expect(casts()).toHaveLength(2);
    expect(casts()[1].alternativeCostId).toBe('mana-cost');
  });

  it('announces no X for a free cast of an {X} spell', () => {
    const { service, casts } = castService({ hand: [card({ manaCost: '{X}{R}' })] });

    service.playCard(0, () => true);
    service.chooseFreeCast();

    expect(service.choosingXValue).toBe(false);
    expect(casts()).toHaveLength(1);
    expect(casts()[0].xValue).toBeUndefined();
  });

  it('doesn\'t ask how Phyrexian mana is paid for a free cast', () => {
    const { service, casts } = castService({ hand: [card({ hasPhyrexianMana: true, phyrexianManaCount: 1 })] });

    service.playCard(0, () => true);
    service.chooseFreeCast();

    expect(service.choosingPhyrexianPayment).toBe(false);
    expect(casts()).toHaveLength(1);
    expect(casts()[0].phyrexianLifeCount).toBeUndefined();
  });

  it('still asks how Phyrexian mana is paid when the free cast is declined', () => {
    const { service } = castService({ hand: [card({ hasPhyrexianMana: true, phyrexianManaCount: 1 })] });

    service.playCard(0, () => true);
    service.declineFreeCast();

    expect(service.choosingPhyrexianPayment).toBe(true);
  });

  it('sends a kicked free cast once the pool pays only the kicker', () => {
    const { service, casts } = castService({ hand: [card({ kickerCost: '{4}' })], manaPool: { C: 4 } });

    service.playCard(0, () => true);
    service.chooseFreeCast();
    expect(service.choosingKicker).toBe(true);
    service.confirmKicker();

    expect(service.payingForCast).toBe(false);
    expect(casts()).toHaveLength(1);
    expect(casts()[0]).toMatchObject({ cardIndex: 0, kicked: true });
    expect(casts()[0].alternativeCostId).toBeUndefined();
  });

  it('still asks for X when an {X} spell pays its mana cost', () => {
    const { service } = castService({ hand: [card({ manaCost: '{X}{R}' })] });

    service.playCard(0, () => true);
    service.declineFreeCast();

    expect(service.choosingXValue).toBe(true);
  });

  it('asks about the free cast after "Pay Mana" on a card that also has an alternative cost of its own', () => {
    const { service, casts } = castService({ manaPool: { U: 3 }, hand: [card({ hasAlternateCastingCost: true,
      alternateCostManaCost: '{U}', alternateCostSacrificeCount: 0, alternateCostLifePayment: 0,
      alternateCostTapCount: 0, alternateCostReturnCount: 0, alternateCostExileHandCount: 0 })] });

    service.playCard(0, () => true);
    expect(service.choosingAlternateCost).toBe(true);
    expect(service.choosingFreeCast).toBe(false);
    service.choosePayMana();
    expect(service.choosingFreeCast).toBe(true);
    service.declineFreeCast();

    expect(casts()[0].alternativeCostId).toBe('mana-cost');
  });

  it('asks about the free cast of a card cast from exile, and sends the mana cost it names', () => {
    const { service, casts } = castService({ hand: [] });

    service.startExilePlay(card({ id: 'exiled' }));
    expect(service.choosingFreeCast).toBe(true);
    service.declineFreeCast();

    expect(casts()).toHaveLength(1);
    expect(casts()[0]).toMatchObject({ fromExileCardId: 'exiled', alternativeCostId: 'mana-cost' });
  });

  it('asks about the free cast of a commander cast from the command zone', () => {
    const commander = card({ id: 'commander', type: 'CREATURE' });
    const { service, casts } = castService({ hand: [], commander: { format: 'COMMANDER',
      commandZones: { [ME]: [commander] }, commanders: { [ME]: ['commander'] }, tax: { commander: 0 },
      damageReceived: {}, playableCardIds: ['commander'], revealableMissionIds: [] } } as unknown as Partial<Game>);

    service.startCommanderPlay(commander);
    expect(service.choosingFreeCast).toBe(true);
    service.chooseFreeCast();

    expect(casts()).toHaveLength(1);
    expect(casts()[0].commandCardId).toBe('commander');
    expect(casts()[0].alternativeCostId).toBeUndefined();
  });

  it('forgets the cast when the free-cast choice is cancelled, and asks again next time', () => {
    const { service, casts } = castService({ hand: [card()] });

    service.startExilePlay(card({ id: 'exiled' }));
    service.cancelFreeCast();
    expect(service.choosingFreeCast).toBe(false);

    service.playCard(0, () => true);
    expect(service.choosingFreeCast).toBe(true);
    service.chooseFreeCast();
    expect(casts()).toHaveLength(1);
    expect(casts()[0].fromExileCardId).toBeUndefined();
  });

  it("doesn't ask about a card offered no free cast", () => {
    const { service, casts } = castService({ hand: [card({ freeCastOffered: false })], manaPool: { U: 3 } });

    service.playCard(0, () => true);

    expect(service.choosingFreeCast).toBe(false);
    expect(casts()).toHaveLength(1);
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
    service.init(game, () => mine, () => theirs, () => 0, () => false, () => 0,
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

describe('TargetingChoiceService graveyard cast permission choice', () => {
  const thinkTwice = {
    id: 'think-twice', name: 'Think Twice', type: 'INSTANT', manaCost: '{1}{U}', keywords: [], activatedAbilities: [],
    castPermissions: [
      { id: 'flashback', label: 'Flashback', manaCost: '{2}{U}' },
      { id: 'emblem', label: 'Emblem', manaCost: '{1}{U}' },
    ],
  } as unknown as Card;

  function graveyardService() {
    const sent: any[] = [];
    const ws = { currentUser: { userId: ME }, send: (message: any) => sent.push(message) } as unknown as WebsocketService;
    const service = new TargetingChoiceService(ws);
    service.init(signal(gameWithPriority()), () => [], () => [], () => 5);
    return { service, sent };
  }

  it('offers every way the graveyard card can be cast', () => {
    const { service } = graveyardService();
    service.startCastPermissionChoice(thinkTwice, () => service.playFromGraveyard(0));
    expect(service.castPermissionOptions.map(option => option.id)).toEqual(['flashback', 'emblem']);
    expect(service.castPermissionCardName).toBe('Think Twice');
  });

  it('names the chosen permission with the graveyard cast, and only with that cast', () => {
    const { service, sent } = graveyardService();
    service.startCastPermissionChoice(thinkTwice, () => service.playFromGraveyard(0));
    service.chooseCastPermission(service.castPermissionOptions[1]);
    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.PLAY_CARD, cardIndex: 0, flashback: true,
      castPermissionId: 'emblem' });
    expect(service.castPermissionOptions).toEqual([]);

    service.playFromGraveyard(0);
    expect(sent[sent.length - 1].castPermissionId).toBeUndefined();
  });

  it('sends nothing when the choice is cancelled', () => {
    const { service, sent } = graveyardService();
    service.startCastPermissionChoice(thinkTwice, () => service.playFromGraveyard(0));
    service.cancelCastPermissionChoice();
    expect(sent).toEqual([]);
    expect(service.castPermissionOptions).toEqual([]);
  });
});

describe('TargetingChoiceService "choose X" modal spell', () => {
  const option = (label: string) =>
    ({ label, needsTarget: false, needsSpellTarget: false, targetCount: 0, manaCost: null, handOnly: false });

  function doomsdayConfluence(): Card {
    return { id: 'doomsday', name: 'Doomsday Confluence', type: 'SORCERY', manaCost: '{X}{X}{B}', keywords: [],
      activatedAbilities: [], modalChoicesRequired: 0, modalChoicesMax: 2147483647, modalOptional: false,
      modalModesMayRepeat: true, modalChoicesEqualX: true,
      modalOptions: [option('Sacrifice'), option('Dalek'), option('Discard')] } as unknown as Card;
  }

  function castService(card: Card, manaPool: Record<string, number>) {
    const game: WritableSignal<Game> = signal({ ...gameWithPriority(), manaPool, hand: [card] } as unknown as Game);
    const sent: any[] = [];
    const ws = { currentUser: { userId: ME }, send: (message: any) => sent.push(message) } as unknown as WebsocketService;
    const service = new TargetingChoiceService(ws);
    service.init(game, () => [], () => [], () => 0, () => true);
    const casts = () => sent.filter(message => message.type === MessageType.PLAY_CARD);
    return { service, game, casts };
  }

  it('announces the number of chosen modes as X beside the repeated mode selection', () => {
    const { service, casts } = castService(doomsdayConfluence(), { B: 5 });
    service.playCard(0, () => true);
    expect(service.modeChoicesEqualX).toBe(true);

    service.toggleMode(1);
    service.toggleMode(1);
    service.confirmModes();

    // Repeated-mode encoding: -(((1 * 4) + 2) * 4 + 2) for "Dalek, Dalek" among three modes.
    expect(casts()).toEqual([expect.objectContaining({ cardIndex: 0, xValue: -26, modalXValue: 2 })]);
  });

  it('holds the cast back until the pool covers each {X} at the announced X', () => {
    const { service, game, casts } = castService(doomsdayConfluence(), { B: 4 });
    service.playCard(0, () => true);
    service.toggleMode(0);
    service.toggleMode(2);
    service.confirmModes();

    expect(service.payingForCast).toBe(true);
    expect(casts()).toEqual([]);

    game.set({ ...game(), manaPool: { B: 5 } } as Game);
    service.onGameStateUpdate();
    expect(casts()).toEqual([expect.objectContaining({ modalXValue: 2 })]);
  });

  it('announces X = 0 when no mode is chosen', () => {
    const { service, casts } = castService(doomsdayConfluence(), { B: 1 });
    service.playCard(0, () => true);
    service.confirmModes();

    expect(casts()).toEqual([expect.objectContaining({ xValue: -1, modalXValue: 0 })]);
  });
});

describe('TargetingChoiceService ordinary {X} modal spell', () => {
  const option = (label: string, needsTarget = false, targetCount = 0) =>
    ({ label, needsTarget, needsSpellTarget: false, targetCount, manaCost: null, handOnly: false });

  function alabasterPotion(): Card {
    return { id: 'potion', name: 'Alabaster Potion', type: 'INSTANT', manaCost: '{X}{W}{W}', keywords: [],
      activatedAbilities: [], modalChoicesRequired: 1, modalChoicesMax: 1, modalOptional: false,
      modalOptions: [option('Gain X life', true, 1), option('Prevent X damage', true, 1)] } as unknown as Card;
  }

  function untargetedXChooseOne(): Card {
    return { id: 'spasm', name: 'Untargeted Spell', type: 'INSTANT', manaCost: '{X}{W}{W}', keywords: [],
      activatedAbilities: [], modalChoicesRequired: 1, modalChoicesMax: 1, modalOptional: false,
      modalOptions: [option('First'), option('Second')] } as unknown as Card;
  }

  function heliodsIntervention(): Card {
    return { id: 'intervention', name: "Heliod's Intervention", type: 'INSTANT', manaCost: '{X}{W}{W}', keywords: [],
      activatedAbilities: [], modalChoicesRequired: 1, modalChoicesMax: 1, modalOptional: false,
      modalOptions: [option('Destroy X target artifacts and/or enchantments', true, 1000),
        option('Target player gains twice X life', true, 1)] } as unknown as Card;
  }

  function castService(manaPool: Record<string, number>) {
    const game: WritableSignal<Game> = signal({ ...gameWithPriority(), manaPool, hand: [] } as unknown as Game);
    const sent: any[] = [];
    const ws = { currentUser: { userId: ME }, send: (message: any) => sent.push(message) } as unknown as WebsocketService;
    const service = new TargetingChoiceService(ws);
    const totalMana = () => Object.values(game().manaPool ?? {}).reduce((sum, amount) => sum + amount, 0);
    service.init(game, () => [], () => [], totalMana, () => true);
    const casts = () => sent.filter(message => message.type === MessageType.PLAY_CARD);
    const holding = (card: Card) => game.set({ ...game(), hand: [card] } as Game);
    return { service, sent, casts, holding };
  }

  it('asks for X once the mode is chosen and sends it beside the mode selection', () => {
    const { service, casts, holding } = castService({ W: 5 });
    holding(untargetedXChooseOne());
    service.playCard(0, () => true);
    service.toggleMode(1);
    service.confirmModes();

    expect(service.choosingXValue).toBe(true);
    expect(service.xValueMaximum).toBe(3);
    expect(casts()).toEqual([]);

    service.xValueInput = 3;
    service.confirmXValue();

    expect(service.choosingXValue).toBe(false);
    expect(casts()).toEqual([expect.objectContaining({ cardIndex: 0, xValue: 1, modalXValue: 3 })]);
  });

  it('asks for the targets of the chosen mode after X, naming X in the valid-targets request', () => {
    const { service, sent, holding } = castService({ W: 5 });
    holding(alabasterPotion());
    service.playCard(0, () => true);
    service.toggleMode(0);
    service.confirmModes();
    service.xValueInput = 2;
    service.confirmXValue();

    expect(sent).toContainEqual(expect.objectContaining({ type: MessageType.VALID_TARGETS_REQUEST, cardIndex: 0,
      xValue: 0, modalXValue: 2 }));
  });

  it("asks for X before the \"X target\" mode's targets, so the server can offer that many", () => {
    const { service, sent, holding } = castService({ W: 5 });
    holding(heliodsIntervention());
    service.playCard(0, () => true);
    service.toggleMode(0);
    service.confirmModes();

    expect(sent.filter(message => message.type === MessageType.VALID_TARGETS_REQUEST)).toEqual([]);
    service.xValueInput = 2;
    service.confirmXValue();

    expect(sent).toContainEqual(expect.objectContaining({ type: MessageType.VALID_TARGETS_REQUEST, cardIndex: 0,
      xValue: 0, modalXValue: 2 }));
  });

  it('casts nothing when the X choice is cancelled, and asks again on the next cast', () => {
    const { service, casts, holding } = castService({ W: 5 });
    holding(untargetedXChooseOne());
    service.playCard(0, () => true);
    service.toggleMode(0);
    service.confirmModes();
    service.xValueInput = 2;
    service.cancelXValue();

    expect(service.choosingXValue).toBe(false);
    expect(casts()).toEqual([]);

    service.playCard(0, () => true);
    service.toggleMode(0);
    service.confirmModes();
    expect(service.choosingXValue).toBe(true);
    service.xValueInput = 1;
    service.confirmXValue();
    expect(casts()).toEqual([expect.objectContaining({ xValue: 0, modalXValue: 1 })]);
  });

  it('asks for X after the mode of a modal {X} spell cast from exile, and sends both with the exile cast', () => {
    const { service, casts } = castService({ W: 5 });
    service.startExilePlay(untargetedXChooseOne());
    service.toggleMode(1);
    service.confirmModes();

    expect(service.choosingXValue).toBe(true);
    service.xValueInput = 2;
    service.confirmXValue();

    expect(casts()).toEqual([expect.objectContaining({ fromExileCardId: 'spasm', xValue: 1, modalXValue: 2 })]);
  });
});

describe('TargetingChoiceService kicker and repeatable costs outside the hand', () => {
  function zoneService() {
    const sent: any[] = [];
    const ws = { currentUser: { userId: ME }, send: (message: any) => sent.push(message) } as unknown as WebsocketService;
    const service = new TargetingChoiceService(ws);
    service.init(signal(gameWithPriority()), () => [], () => [], () => 0);
    return { service, sent };
  }

  function warcaller(overrides: Partial<Card> = {}): Card {
    return { id: 'warcaller', name: 'Joraga Warcaller', type: 'CREATURE', manaCost: '{G}', keywords: [],
      activatedAbilities: [], repeatableCostOptions: [{ manaCost: '{1}{G}', maxPayments: 2, multikicker: true }],
      ...overrides } as unknown as Card;
  }

  it('asks how many times to pay a repeatable cost before casting from exile, and sends the payments', () => {
    const { service, sent } = zoneService();
    service.startExilePlay(warcaller());
    expect(service.choosingRepeatedCosts).toBe(true);
    expect(sent).toEqual([]);

    service.changeRepeatedCostCount(0, 1);
    service.changeRepeatedCostCount(0, 1);
    service.changeRepeatedCostCount(0, 1);
    expect(service.repeatedCostCounts).toEqual([2]);
    service.confirmRepeatedCosts();

    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.PLAY_CARD, fromExileCardId: 'warcaller',
      repeatedAdditionalCosts: ['{1}{G}', '{1}{G}'] });
    expect(service.choosingRepeatedCosts).toBe(false);
  });

  it('offers a mana kicker for a cast from the top of the library and sends it kicked', () => {
    const { service, sent } = zoneService();
    service.startLibraryTopPlay(warcaller({ kickerCost: '{4}', repeatableCostOptions: [] }));
    expect(service.choosingKicker).toBe(true);

    service.confirmKicker();

    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.PLAY_CARD, fromLibraryTop: true, kicked: true });
  });

  it('announces the kicker, then the repeated payments, of a graveyard cast', () => {
    const { service, sent } = zoneService();
    service.announceOptionalCosts(warcaller({ kickerCost: '{1}' }), () => service.playFromGraveyard(0));
    service.confirmKicker();
    expect(service.choosingRepeatedCosts).toBe(true);
    service.changeRepeatedCostCount(0, 1);
    service.confirmRepeatedCosts();

    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.PLAY_CARD, cardIndex: 0, flashback: true,
      kicked: true, repeatedAdditionalCosts: ['{1}{G}'] });
  });

  it('sends nothing when the payments are cancelled, and a later cast carries none of them', () => {
    const { service, sent } = zoneService();
    service.startExilePlay(warcaller());
    service.changeRepeatedCostCount(0, 1);
    service.cancelRepeatedCosts();
    expect(sent).toEqual([]);

    service.startExilePlay(warcaller({ repeatableCostOptions: [] }));
    expect(sent[sent.length - 1].fromExileCardId).toBe('warcaller');
    expect(sent[sent.length - 1].repeatedAdditionalCosts).toBeUndefined();
  });

  const sacrificeLandKicker = { label: 'Sacrifice a land', permanentCount: 1, tapsPermanents: false,
    handCardCount: 0, graveyardCardCount: 0, forage: false };
  const optionalPart = (group: 'KICKER' | 'BUYBACK' | 'REPEATED', part: number, action: CostAction,
                        slots: Partial<CostPartView> = {}): CostPartView =>
    ({ key: { group, part, alternative: -1 }, label: action === 'SACRIFICE' ? 'Sacrifice a land' : action, action,
      count: 1, permanents: 'NONE', handCards: 'NONE', graveyardCards: 'NONE', ...slots });
  const kickerSacrifice = optionalPart('KICKER', 0, 'SACRIFICE', { permanents: 'ONE' });

  it('offers a kicker that sacrifices a permanent on a graveyard cast and sends it apart from the cast\'s costs', () => {
    const { service, sent } = zoneService();
    service.announceOptionalCosts(warcaller({ kickerCost: 'Sacrifice a land', kickerObjects: sacrificeLandKicker,
      repeatableCostOptions: [], costParts: [kickerSacrifice] }), () => service.playFromGraveyard(0), 0);
    expect(service.choosingKicker).toBe(true);
    service.confirmKicker();
    expect(service.pickingOptionalCostObjects?.permanents).toBe(1);
    expect(service.canConfirmOptionalCostObjects()).toBe(false);

    service.toggleOptionalCostPermanent({ id: 'land', tapped: false } as Permanent);
    service.confirmOptionalCostObjects();

    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.PLAY_CARD, flashback: true, kicked: true,
      costPayments: [{ costId: kickerSacrifice.key, permanentIds: ['land'] }] });
    expect(paymentOf(sent[sent.length - 1], { group: 'ADDITIONAL', part: 0 })).toBeUndefined();
  });

  it('asks for no kicker objects when the kicker is declined', () => {
    const { service, sent } = zoneService();
    service.startExilePlay(warcaller({ kickerCost: 'Sacrifice a land', kickerObjects: sacrificeLandKicker,
      repeatableCostOptions: [], costParts: [kickerSacrifice] }));
    service.skipKicker();

    expect(service.pickingOptionalCostObjects).toBeNull();
    expect(sent[sent.length - 1].kicked).toBeUndefined();
    expect(paymentOf(sent[sent.length - 1], kickerSacrifice.key)).toBeUndefined();
  });

  it('asks for the graveyard cards each squad payment exiles, shifted past the card cast from the graveyard', () => {
    const { service, sent } = zoneService();
    service.announceOptionalCosts(warcaller({ repeatableCostOptions: [{ manaCost: '{0}', maxPayments: 2147483647,
      multikicker: false, graveyardCardsPerPayment: 2, handCardsPerPayment: 0 }],
      costParts: [optionalPart('REPEATED', 0, 'EXILE_FROM_GRAVEYARD', { count: 0, graveyardCards: 'ANY' })] }),
      () => service.playFromGraveyard(1), 1);
    service.changeRepeatedCostCount(0, 1);
    service.confirmRepeatedCosts();
    expect(service.pickingOptionalCostObjects?.graveyardCards).toBe(2);
    expect(service.isOptionalCostGraveyardCardSelectable(1)).toBe(false);

    service.toggleOptionalCostGraveyardCard(0);
    service.toggleOptionalCostGraveyardCard(2);
    service.confirmOptionalCostObjects();

    expect(sent[sent.length - 1]).toMatchObject({ flashback: true, repeatedAdditionalCosts: ['{0}'],
      costPayments: [{ costId: { group: 'REPEATED', part: 0, alternative: -1 }, graveyardCardIndices: [0, 1] }] });
  });

  it('asks for the hand cards squad discards on a cast from exile', () => {
    const { service, sent } = zoneService();
    service.startExilePlay(warcaller({ repeatableCostOptions: [{ manaCost: '{1}', maxPayments: 2147483647,
      multikicker: false, graveyardCardsPerPayment: 0, handCardsPerPayment: 1 }],
      costParts: [optionalPart('REPEATED', 0, 'DISCARD', { count: 0, handCards: 'ANY' })] }));
    service.changeRepeatedCostCount(0, 1);
    service.confirmRepeatedCosts();
    service.toggleOptionalCostHandCard(3);
    service.confirmOptionalCostObjects();

    expect(sent[sent.length - 1]).toMatchObject({ fromExileCardId: 'warcaller',
      costPayments: [{ costId: { group: 'REPEATED', part: 0, alternative: -1 }, handCardIndices: [3] }] });
  });

  it('a forage kicker takes either one Food or all its graveyard cards', () => {
    const { service } = zoneService();
    service.startExilePlay(warcaller({ kickerCost: 'Forage', repeatableCostOptions: [], kickerObjects: {
      label: 'Forage', permanentCount: 1, tapsPermanents: false, handCardCount: 0, graveyardCardCount: 3,
      forage: true },
      costParts: [optionalPart('KICKER', 0, 'FORAGE', { count: 0, permanents: 'ONE', graveyardCards: 'ANY' })] }));
    service.confirmKicker();

    service.toggleOptionalCostGraveyardCard(0);
    expect(service.canConfirmOptionalCostObjects()).toBe(false);
    service.toggleOptionalCostPermanent({ id: 'food', tapped: false } as Permanent);
    expect(service.optionalCostSelectedGraveyardIndices()).toEqual([]);
    expect(service.canConfirmOptionalCostObjects()).toBe(true);
  });

  it('cancelling the object choice sends nothing and forgets the announced costs', () => {
    const { service, sent } = zoneService();
    service.startExilePlay(warcaller({ kickerCost: 'Sacrifice a land', kickerObjects: sacrificeLandKicker,
      repeatableCostOptions: [], costParts: [kickerSacrifice] }));
    service.confirmKicker();
    service.cancelOptionalCostObjects();
    expect(sent).toEqual([]);

    service.startExilePlay(warcaller({ repeatableCostOptions: [] }));
    expect(sent[sent.length - 1].kicked).toBeUndefined();
    expect(paymentOf(sent[sent.length - 1], kickerSacrifice.key)).toBeUndefined();
  });
});

describe('TargetingChoiceService modal double-faced card cast', () => {
  const cost = (id: string, manaCost: string, faces: number[]) => ({ id, label: id, manaCost, lifePayment: 0,
    sacrificeCount: 0, tapCount: 0, returnCount: 0, exileHandCount: 0, exileHandLabel: null,
    discardsHandCard: false, revealsHandCard: false, faces });
  const face = (label: string) =>
    ({ label, needsTarget: false, needsSpellTarget: false, targetCount: 0, manaCost: null, handOnly: false });

  function mdfc(overrides: Partial<Card> = {}): Card {
    const alternativeCosts = (overrides.alternativeCosts ?? []) as ReturnType<typeof cost>[];
    const first = alternativeCosts[0];
    return { id: 'extus', name: 'Extus, Oriq Overlord', type: 'CREATURE', manaCost: '{1}{W}{B}{B}', keywords: [],
      activatedAbilities: [], modalDoubleFaced: true, modalChoicesRequired: 1, modalChoicesMax: 1,
      modalOptions: [face('Extus, Oriq Overlord'), face('Awaken the Blood Avatar')],
      hasAlternateCastingCost: first != null, alternateCostManaCost: first?.manaCost,
      alternateCostSacrificeCount: 0, alternateCostLifePayment: 0, alternateCostTapCount: 0,
      alternateCostReturnCount: 0, alternateCostExileHandCount: 0, ...overrides } as unknown as Card;
  }

  function castService(card: Card, manaPool: Record<string, number> = {}) {
    const sent: any[] = [];
    const ws = { currentUser: { userId: ME }, send: (message: any) => sent.push(message) } as unknown as WebsocketService;
    const service = new TargetingChoiceService(ws);
    service.init(signal({ ...gameWithPriority(), manaPool, hand: [card] } as unknown as Game),
      () => [], () => [], () => 10, () => true);
    const casts = () => sent.filter(message => message.type === MessageType.PLAY_CARD);
    return { service, casts };
  }

  function chooseFace(service: TargetingChoiceService, index: number): void {
    service.toggleMode(index);
    service.confirmModes();
  }

  it('asks for the face before any alternative cost', () => {
    const { service } = castService(mdfc({ alternativeCosts: [cost('web', '{G}{W}{U}', [0]),
      cost('discard', '{0}', [1])] as any }));

    service.playCard(0, () => true);

    expect(service.choosingMode).toBe(true);
    expect(service.modeOptions.map(option => option.label))
      .toEqual(['Extus, Oriq Overlord', 'Awaken the Blood Avatar']);
    expect(service.choosingAlternateCost).toBe(false);
  });

  it('offers only the chosen face\'s alternative cost, and casts that face for it', () => {
    const { service, casts } = castService(mdfc({ alternativeCosts: [cost('web', '{G}{W}{U}', [0]),
      cost('discard', '{0}', [1])] as any }));

    service.playCard(0, () => true);
    chooseFace(service, 1);

    expect(service.choosingAlternateCost).toBe(true);
    expect(service.alternativeCostOptions.map(option => option.id)).toEqual(['discard']);
    expect(service.alternateCostManaCost).toBe('{0}');
    service.choosePayAlternateCost();

    expect(service.choosingMode).toBe(false);
    expect(casts()).toHaveLength(1);
    expect(casts()[0]).toMatchObject({ cardIndex: 0, alternateCost: true, alternativeCostId: 'discard', xValue: 1 });
  });

  it('offers every alternative cost of the chosen face, and none of the other face\'s', () => {
    const { service } = castService(mdfc({ alternativeCosts: [cost('web', '{G}{W}{U}', [0]),
      cost('perpetual-0', '{R}', [0, 1]), cost('discard', '{0}', [1])] as any }));

    service.playCard(0, () => true);
    chooseFace(service, 1);

    expect(service.alternativeCostOptions.map(option => option.id)).toEqual(['perpetual-0', 'discard']);
  });

  it('skips the alternative cost prompt for a face that has none, and casts that face without asking again', () => {
    const { service, casts } = castService(mdfc({ alternativeCosts: [cost('discard', '{0}', [1])] as any }));

    service.playCard(0, () => true);
    chooseFace(service, 0);

    expect(service.choosingAlternateCost).toBe(false);
    expect(service.choosingMode).toBe(false);
    expect(casts()).toHaveLength(1);
    expect(casts()[0].xValue).toBe(0);
    expect(casts()[0].alternateCost).toBeFalsy();
    expect(casts()[0].alternativeCostId).toBeUndefined();
  });

  it('casts the chosen face for its mana cost after "Pay Mana" without asking for the face again', () => {
    const { service, casts } = castService(mdfc({ alternativeCosts: [cost('discard', '{0}', [1])] as any }));

    service.playCard(0, () => true);
    chooseFace(service, 1);
    service.choosePayMana();

    expect(service.choosingMode).toBe(false);
    expect(casts()).toHaveLength(1);
    expect(casts()[0].xValue).toBe(1);
    expect(casts()[0].alternativeCostId).toBeUndefined();
  });

  it('offers a free cast offered for the back face alone only for that face', () => {
    const offer = { freeCastOffered: false, freeCastOfferedFaces: [1] } as Partial<Card>;

    const front = castService(mdfc(offer));
    front.service.playCard(0, () => true);
    chooseFace(front.service, 0);
    expect(front.service.choosingFreeCast).toBe(false);
    expect(front.casts()).toHaveLength(1);
    expect(front.casts()[0].xValue).toBe(0);

    const back = castService(mdfc(offer));
    back.service.playCard(0, () => true);
    chooseFace(back.service, 1);
    expect(back.service.choosingFreeCast).toBe(true);
    back.service.chooseFreeCast();
    expect(back.casts()).toHaveLength(1);
    expect(back.casts()[0].xValue).toBe(1);
    expect(back.casts()[0].alternativeCostId).toBeUndefined();
  });

  it('forgets the chosen face when the face choice is cancelled', () => {
    const { service, casts } = castService(mdfc({ alternativeCosts: [cost('discard', '{0}', [1])] as any }));

    service.playCard(0, () => true);
    service.cancelModes();
    expect(service.choosingMode).toBe(false);

    service.playCard(0, () => true);
    expect(service.choosingMode).toBe(true);
    expect(casts()).toEqual([]);
  });

  function backFace(overrides: Partial<Card> = {}): Card {
    return { id: 'extus', name: 'Awaken the Blood Avatar', type: 'SORCERY', manaCost: '{6}{B}{R}', keywords: [],
      activatedAbilities: [], ...overrides } as unknown as Card;
  }

  it('asks for the face of an exile cast before its free-cast offer, and offers it only for its face', () => {
    const offer = { freeCastOffered: true, freeCastOfferedFaces: [0] } as Partial<Card>;

    const back = castService(mdfc(offer));
    back.service.startExilePlay(mdfc(offer));
    expect(back.service.choosingFreeCast).toBe(false);
    expect(back.service.choosingMode).toBe(true);
    chooseFace(back.service, 1);
    expect(back.service.choosingFreeCast).toBe(false);
    expect(back.casts()).toHaveLength(1);
    expect(back.casts()[0]).toMatchObject({ fromExileCardId: 'extus', xValue: 1 });

    const front = castService(mdfc(offer));
    front.service.startExilePlay(mdfc(offer));
    chooseFace(front.service, 0);
    expect(front.service.choosingFreeCast).toBe(true);
    front.service.chooseFreeCast();
    expect(front.service.choosingMode).toBe(false);
    expect(front.casts()).toHaveLength(1);
    expect(front.casts()[0]).toMatchObject({ fromExileCardId: 'extus', xValue: 0 });
  });

  it('asks for the face of a library-top cast before its free-cast offer', () => {
    const offer = { freeCastOffered: false, freeCastOfferedFaces: [1] } as Partial<Card>;
    const { service, casts } = castService(mdfc(offer));

    service.startLibraryTopPlay(mdfc(offer));
    expect(service.choosingMode).toBe(true);
    chooseFace(service, 1);
    expect(service.choosingFreeCast).toBe(true);
    service.declineFreeCast();

    expect(casts()).toHaveLength(1);
    expect(casts()[0]).toMatchObject({ fromLibraryTop: true, xValue: 1, alternativeCostId: 'mana-cost' });
  });

  it('offers the back face\'s kicker for an exile cast of that face, not the front face\'s', () => {
    const card = mdfc({ kickerCost: '{3}', backFace: backFace({ kickerCost: '{1}{R}' }) });
    const { service, casts } = castService(card);

    service.startExilePlay(card);
    chooseFace(service, 1);
    expect(service.choosingKicker).toBe(true);
    expect(service.kickerCost).toBe('{1}{R}');
    service.confirmKicker();

    expect(casts()[casts().length - 1]).toMatchObject({ fromExileCardId: 'extus', kicked: true, xValue: 1 });
  });

  it('holds a cast of the back face for that face\'s mana cost, not the front face\'s', () => {
    const offer = { freeCastOfferedFaces: [1], backFace: backFace({ manaCost: '{B}' }) } as Partial<Card>;

    const affordable = castService(mdfc(offer), { B: 1 });
    affordable.service.playCard(0, () => true);
    chooseFace(affordable.service, 1);
    affordable.service.declineFreeCast();
    expect(affordable.service.payingForCast).toBe(false);
    expect(affordable.casts()).toHaveLength(1);
    expect(affordable.casts()[0]).toMatchObject({ xValue: 1, alternativeCostId: 'mana-cost' });

    const unaffordable = castService(mdfc({ ...offer, manaCost: '{B}', backFace: backFace({ manaCost: '{6}{B}{R}' }) }),
      { B: 1 });
    unaffordable.service.playCard(0, () => true);
    chooseFace(unaffordable.service, 1);
    unaffordable.service.declineFreeCast();
    expect(unaffordable.service.payingForCast).toBe(true);
    expect(unaffordable.casts()).toEqual([]);
  });

  it('asks the back face\'s Phyrexian mana for a cast of that face, and the front face\'s for the front face', () => {
    const card = mdfc({ hasPhyrexianMana: true, phyrexianManaCount: 2,
      backFace: backFace({ hasPhyrexianMana: false, phyrexianManaCount: 0 }) });

    const back = castService(card);
    back.service.playCard(0, () => true);
    chooseFace(back.service, 1);
    expect(back.service.choosingPhyrexianPayment).toBe(false);
    expect(back.casts()).toHaveLength(1);

    const front = castService(card);
    front.service.playCard(0, () => true);
    chooseFace(front.service, 0);
    expect(front.service.choosingPhyrexianPayment).toBe(true);
    expect(front.service.phyrexianSymbolCount).toBe(2);

    const backPhyrexian = castService(mdfc({ backFace: backFace({ hasPhyrexianMana: true, phyrexianManaCount: 1 }) }));
    backPhyrexian.service.playCard(0, () => true);
    chooseFace(backPhyrexian.service, 1);
    expect(backPhyrexian.service.choosingPhyrexianPayment).toBe(true);
    expect(backPhyrexian.service.phyrexianSymbolCount).toBe(1);
  });

  it('offers the back face\'s kicker for a hand cast of that face, and checks its affordability against that face\'s cost', () => {
    const card = mdfc({ kickerCost: '{5}', backFace: backFace({ manaCost: '{B}', kickerCost: '{R}' }) });
    const { service, casts } = castService(card, { B: 1, R: 1 });

    service.playCard(0, () => true);
    chooseFace(service, 1);
    expect(service.choosingKicker).toBe(true);
    expect(service.kickerCost).toBe('{R}');
    service.confirmKicker();

    expect(service.payingForCast).toBe(false);
    expect(casts()).toHaveLength(1);
    expect(casts()[0]).toMatchObject({ xValue: 1, kicked: true });
  });

  it('offers the back face\'s buyback for a cast of that face, and none of the front face\'s', () => {
    const back = castService(mdfc({ buybackCost: '{3}', backFace: backFace({ buybackCost: '{2}{B}' }) }));
    back.service.playCard(0, () => true);
    chooseFace(back.service, 1);
    expect(back.service.choosingBuyback).toBe(true);
    expect(back.service.buybackCost).toBe('{2}{B}');

    const none = castService(mdfc({ buybackCost: '{3}', backFace: backFace() }));
    none.service.playCard(0, () => true);
    chooseFace(none.service, 1);
    expect(none.service.choosingBuyback).toBe(false);
    expect(none.casts()).toHaveLength(1);
  });

  it('asks for X when the back face being cast has {X} in its mana cost, not when only the front face has', () => {
    const back = castService(mdfc({ backFace: backFace({ manaCost: '{X}{B}{R}' }) }), { B: 5, R: 5 });
    back.service.playCard(0, () => true);
    chooseFace(back.service, 1);
    expect(back.service.choosingXValue).toBe(true);
    expect(back.casts()).toEqual([]);

    const front = castService(mdfc({ manaCost: '{X}{W}{B}', backFace: backFace({ manaCost: '{B}{R}' }) }),
      { B: 5, R: 5 });
    front.service.playCard(0, () => true);
    chooseFace(front.service, 1);
    expect(front.service.choosingXValue).toBe(false);
    expect(front.casts()).toHaveLength(1);
    expect(front.casts()[0]).toMatchObject({ xValue: 1 });
  });

  it('sends the X of an {X} face cast from exile or the top of a library beside the face it names', () => {
    const xFront = mdfc({ manaCost: '{X}{B}{B}{B}', backFace: backFace({ manaCost: '{B}{R}' }) });
    const front = castService(xFront);
    front.service.startExilePlay(xFront);
    chooseFace(front.service, 0);
    expect(front.service.choosingXValue).toBe(true);
    front.service.xValueInput = 3;
    front.service.confirmXValue();
    expect(front.casts()).toEqual([expect.objectContaining({ fromExileCardId: 'extus', xValue: 0, modalXValue: 3 })]);

    const top = castService(xFront);
    top.service.startLibraryTopPlay(xFront);
    chooseFace(top.service, 0);
    expect(top.service.choosingXValue).toBe(true);
    top.service.xValueInput = 3;
    top.service.confirmXValue();
    expect(top.casts()).toEqual([expect.objectContaining({ fromLibraryTop: true, xValue: 0, modalXValue: 3 })]);

    const xBack = mdfc({ backFace: backFace({ manaCost: '{X}{B}{R}' }) });
    const back = castService(xBack);
    back.service.startExilePlay(xBack);
    chooseFace(back.service, 1);
    expect(back.service.choosingXValue).toBe(true);
    back.service.xValueInput = 2;
    back.service.confirmXValue();
    expect(back.casts()).toEqual([expect.objectContaining({ fromExileCardId: 'extus', xValue: 1, modalXValue: 2 })]);
  });

  it('offers the back face\'s repeatable cost for a cast of that face, and none of the front face\'s', () => {
    const multikicker = (manaCost: string) => [{ manaCost, maxPayments: 2, multikicker: true }];
    const back = castService(mdfc({ repeatableCostOptions: multikicker('{1}{W}') as any,
      backFace: backFace({ repeatableCostOptions: multikicker('{1}{R}') as any }) }));
    back.service.playCard(0, () => true);
    chooseFace(back.service, 1);
    expect(back.service.choosingRepeatedCosts).toBe(true);
    expect(back.service.repeatedCostOptions.map(option => option.manaCost)).toEqual(['{1}{R}']);

    const none = castService(mdfc({ repeatableCostOptions: multikicker('{1}{W}') as any, backFace: backFace() }));
    none.service.playCard(0, () => true);
    chooseFace(none.service, 1);
    expect(none.service.choosingRepeatedCosts).toBe(false);
    expect(none.casts()).toHaveLength(1);
  });

  it('offers the back face\'s "[A] or [B]" additional cost for a cast of that face, and none of the front face\'s', () => {
    const alternative = (label: string): AdditionalCostAlternativeView => ({ kind: 'PAY_LIFE', label, payable: true,
      permanentIds: [], handCardIndices: [], graveyardCardIndices: [], count: 0, manaCost: null,
      key: { group: 'ADDITIONAL', part: 0, alternative: 0 } });
    const back = castService(mdfc({ additionalCostAlternatives: [alternative('Front A'), alternative('Front B')],
      backFace: backFace({ additionalCostAlternatives: [alternative('Back A'), alternative('Back B')] }) }));
    back.service.playCard(0, () => true);
    chooseFace(back.service, 1);
    expect(back.service.choosingCostAlternative).toBe(true);
    expect(back.service.costAlternativeOptions.map(option => option.label)).toEqual(['Back A', 'Back B']);

    const none = castService(mdfc({ additionalCostAlternatives: [alternative('Front A'), alternative('Front B')],
      backFace: backFace() }));
    none.service.playCard(0, () => true);
    chooseFace(none.service, 1);
    expect(none.service.choosingCostAlternative).toBe(false);
    expect(none.casts()).toHaveLength(1);
  });
});

describe('TargetingChoiceService permission costs', () => {
  const firstPart = { group: 'PERMISSION', part: 0, alternative: -1 } as const;
  const bear = { id: 'bear', tapped: false, summoningSick: false, counters: { PLUS_ONE_PLUS_ONE: 1 },
    card: { id: 'bear-card', name: 'Grizzly Bears', type: 'CREATURE',
      activatedAbilities: [] } } as unknown as Permanent;

  function service(graveyard: Card[]) {
    const sent: any[] = [];
    const ws = { currentUser: { userId: ME },
      send: (message: any) => sent.push(message) } as unknown as WebsocketService;
    const targeting = new TargetingChoiceService(ws);
    targeting.init(signal({ ...gameWithPriority(), graveyards: [graveyard, []] } as unknown as Game),
      () => [bear], () => [], () => 1);
    return { targeting, sent };
  }

  it('sends the creature harmonize taps under the key the server lists for that part', () => {
    const whisper = { id: 'whisper', name: 'Unending Whisper', type: 'SORCERY', manaCost: '{U}', keywords: [],
      activatedAbilities: [], needsTarget: false, hasHarmonize: true,
      costParts: [{ key: firstPart, label: 'Tap up to one untapped creature', action: 'TAP', count: 0,
        permanents: 'ONE', handCards: 'NONE', graveyardCards: 'NONE' }] } as unknown as Card;
    const { targeting, sent } = service([whisper]);

    targeting.startHarmonizeSelection(0, whisper);
    targeting.toggleHarmonizeCreature('bear');
    targeting.confirmHarmonize();

    const cast = sent[sent.length - 1];
    expect(cast).toMatchObject({ type: MessageType.PLAY_CARD, flashback: true });
    expect(paymentOf(cast, firstPart)?.permanentIds).toEqual(['bear']);
    expect(cast.costPayments).toHaveLength(1);
  });

  it('sends the creatures a cast from exile removes counters from under the key of its counter-removal part', () => {
    const exiled = { id: 'exiled', name: 'Champion of the Weird', type: 'CREATURE', manaCost: '{3}{B}',
      keywords: [], activatedAbilities: [], needsTarget: false, modalChoicesMax: 0, exileCastCounterCost: 1,
      costParts: [{ key: firstPart, label: 'Remove counters', action: 'REMOVE_COUNTERS', count: 0, permanents: 'ANY',
        handCards: 'NONE', graveyardCards: 'NONE' }] } as unknown as Card;
    const { targeting, sent } = service([]);

    targeting.startExilePlay(exiled);
    expect(targeting.selectingExileCounterCost).toBe(true);
    targeting.toggleExileCounterCostPermanent('bear');
    targeting.confirmExileCounterCost();

    const cast = sent[sent.length - 1];
    expect(cast).toMatchObject({ type: MessageType.PLAY_CARD, fromExileCardId: 'exiled' });
    expect(cast.costPayments).toEqual([{ costId: firstPart, permanentIds: ['bear'] }]);
  });

  it('sends the cards an escape exiles under its part\'s key, counted once the escaping card has left', () => {
    const exileKey = { group: 'PERMISSION', part: 1, alternative: -1 } as const;
    const oblivion = { id: 'oblivion', name: 'Sweet Oblivion', type: 'SORCERY', manaCost: '{1}{U}', keywords: [],
      activatedAbilities: [], needsTarget: false, graveyardCastExileCount: 2, graveyardCastExileLabel: 'other cards',
      costParts: [{ key: exileKey, label: 'Exile 2 other cards', action: 'EXILE_FROM_GRAVEYARD', count: 2,
        permanents: 'NONE', handCards: 'NONE', graveyardCards: 'ANY' }] } as unknown as Card;
    const other = { id: 'other', name: 'Forest', type: 'LAND' } as unknown as Card;
    const { targeting, sent } = service([other, oblivion, other]);

    targeting.startFlashbackTargeting(1, oblivion);
    expect(targeting.graveyardCastExilePrompt).toBe('Exile 2 other cards');
    targeting.toggleGraveyardCastExile(0);
    targeting.toggleGraveyardCastExile(2);
    targeting.confirmGraveyardCastExile();

    const cast = sent[sent.length - 1];
    expect(cast).toMatchObject({ type: MessageType.PLAY_CARD, flashback: true });
    expect(cast.costPayments).toEqual([{ costId: exileKey, graveyardCardIndices: [0, 1] }]);
  });

  it('sends a discard the flashback permission does not list under the card\'s own ADDITIONAL discard part', () => {
    const ownKey = { group: 'ADDITIONAL', part: 1, alternative: -1 } as const;
    const spell = { id: 'spell', name: 'Discarding Spell', type: 'SORCERY', manaCost: '{2}', keywords: [],
      activatedAbilities: [], needsTarget: false, graveyardCastRequiresDiscard: true, graveyardCastDiscardCount: 1,
      costParts: [{ key: ownKey, label: 'Discard a card', action: 'DISCARD', count: 1, permanents: 'NONE',
        handCards: 'ONE', graveyardCards: 'NONE' }] } as unknown as Card;
    const { targeting, sent } = service([spell]);

    targeting.startFlashbackTargeting(0, spell);
    expect(targeting.selectingGraveyardCastDiscard).toBe(true);
    targeting.selectGraveyardCastDiscardHandCard(2);

    const cast = sent[sent.length - 1];
    expect(cast).toMatchObject({ type: MessageType.PLAY_CARD, flashback: true });
    expect(cast.costPayments).toEqual([{ costId: ownKey, handCardIndices: [2] }]);
  });

  it('prompts once per graveyard-exile part and per discard part, each sent under its own key', () => {
    const key = (part: number) => ({ group: 'PERMISSION', part, alternative: -1 }) as const;
    const part = (index: number, label: string, action: string, count: number, hand: boolean) => ({
      key: key(index), label, action, count, permanents: 'NONE', handCards: hand ? 'ANY' : 'NONE',
      graveyardCards: hand ? 'NONE' : 'ANY' });
    const spell = { id: 'spell', name: 'Granted Spell', type: 'SORCERY', manaCost: '{2}', keywords: [],
      activatedAbilities: [], needsTarget: false, graveyardCastExileCount: 3, graveyardCastRequiresDiscard: true,
      graveyardCastDiscardCount: 3,
      costParts: [part(0, 'Exile 1 creature card', 'EXILE_FROM_GRAVEYARD', 1, false),
        part(1, 'Discard a card', 'DISCARD', 1, true),
        part(2, 'Exile 2 other cards', 'EXILE_FROM_GRAVEYARD', 2, false),
        part(3, 'Discard two cards', 'DISCARD', 2, true)] } as unknown as Card;
    const other = { id: 'other', name: 'Forest', type: 'LAND' } as unknown as Card;
    const { targeting, sent } = service([other, spell, other, other]);

    targeting.startFlashbackTargeting(1, spell);
    expect(targeting.graveyardCastExilePrompt).toBe('Exile 1 creature card');
    expect(targeting.graveyardCastExileCount).toBe(1);
    targeting.toggleGraveyardCastExile(3);
    targeting.confirmGraveyardCastExile();

    expect(targeting.graveyardCastExilePrompt).toBe('Exile 2 other cards');
    expect(targeting.graveyardCastExileChoices.map(choice => choice.index)).toEqual([0, 2]);
    targeting.toggleGraveyardCastExile(3);
    targeting.toggleGraveyardCastExile(0);
    targeting.toggleGraveyardCastExile(2);
    targeting.confirmGraveyardCastExile();

    expect(targeting.selectingGraveyardCastDiscard).toBe(true);
    expect(targeting.graveyardCastDiscardPrompt).toBe('Discard a card');
    targeting.selectGraveyardCastDiscardHandCard(4);
    expect(targeting.graveyardCastDiscardPrompt).toBe('Discard two cards');
    targeting.selectGraveyardCastDiscardHandCard(4);
    targeting.selectGraveyardCastDiscardHandCard(0);
    targeting.selectGraveyardCastDiscardHandCard(2);

    const cast = sent[sent.length - 1];
    expect(cast).toMatchObject({ type: MessageType.PLAY_CARD, flashback: true });
    expect(cast.costPayments).toEqual([
      { costId: key(1), handCardIndices: [4] },
      { costId: key(3), handCardIndices: [0, 2] },
      { costId: key(0), graveyardCardIndices: [2] },
      { costId: key(2), graveyardCardIndices: [0, 1] }
    ]);
  });
});
