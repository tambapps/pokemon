// Cross-validation oracle: runs the REAL NCP-VGC-Damage-Calculator engine (damage_MASTER.js +
// damage_SV.js) directly, bypassing the jQuery/DOM UI layer, so we can compare its output
// against the Kotlin port for a curated set of scenarios.
//
// Usage: node tools/oracle.js tools/scenarios.json [path-to-NCP-VGC-Damage-Calculator]
// The calculator path defaults to ../../../NCP-VGC-Damage-Calculator relative to this file,
// same convention as generate_data.js.
const fs = require('fs');
const path = require('path');
const vm = require('vm');

// NCP_CALCULATOR_ROOT also works when this file is require()d by another script, whose arguments aren't ours
const CALCULATOR_ROOT = process.env.NCP_CALCULATOR_ROOT || process.argv[3] || path.join(__dirname, '..', '..', '..', 'NCP-VGC-Damage-Calculator');
const SRC = path.join(CALCULATOR_ROOT, 'script_res');

function deepExtend(t, ...s) {
  for (const src of s) {
    if (!src) continue;
    for (const k of Object.keys(src)) {
      const v = src[k];
      if (Array.isArray(v)) t[k] = deepExtend(Array.isArray(t[k]) ? t[k] : [], v);
      else if (v && typeof v === 'object') t[k] = deepExtend(t[k] && typeof t[k] === 'object' ? t[k] : {}, v);
      else t[k] = v;
    }
  }
  return t;
}
function jqExtend(...a) {
  let deep = false, start = 0;
  if (a[0] === true) { deep = true; start = 1; }
  const target = a[start];
  const sources = a.slice(start + 1);
  return deep ? deepExtend(target, ...sources) : Object.assign(target, ...sources);
}
// Fake jQuery: every selector returns a chainable stub whose checkboxes read as unchecked.
function fakeJQuery() {
  const stub = {
    is: () => false,
    prop: () => false,
    val: () => undefined,
    find: () => stub,
    text: () => '',
  };
  const $ = () => stub;
  $.extend = jqExtend;
  $.isEmptyObject = (o) => !o || Object.keys(o).length === 0;
  return $;
}

const sandbox = {
  console,
  $: fakeJQuery(),
  localStorage: { getItem: () => null },
  gen: 10,
  // how descriptions write stat investments: 'SPs' (the calculator UI's default), 'EVs' or 'raw'; set per scenario by calc()
  resultDisplayMode: 'SPs',
  mechanicsTests: {},
  isCustomMods: false,
  // UI globals the setup pass of CALCULATE_ALL_MOVES_SV reads or writes
  lastHighestStat: [-1, -1],
  manualProtoQuark: false,
};
vm.createContext(sandbox);
function load(file) {
  vm.runInContext(fs.readFileSync(path.join(SRC, file), 'utf8'), sandbox, { filename: file });
}
load('pokedex.js');
load('stat_data.js');
load('type_data.js');
load('nature_data.js');
load('ability_data.js');
load('item_data.js');
load('move_data.js');
load('damage_MASTER.js');
load('damage_SV.js');
load('ko_chance.js');

// the calculator's natdex Champions data (its dex switch), like the port's: the Pokémon, moves and items not legal yet
// too, the legal ones being the same
const { POKEDEX_ZA_NATDEX: POKEDEX_CHAMPIONS, MOVES_CHAMPIONS_NATDEX: MOVES_CHAMPIONS, NATURES, STATS_GSC, TYPE_CHART_SV } = sandbox;
sandbox.STATS = STATS_GSC;
sandbox.typeChart = TYPE_CHART_SV;
// Needed by additionalDamageCalcs (Parental Bond, multi-hit moves, Multiscale-breaks...), which
// re-attaches this to its deep-cloned Pokemon copies. Same definition as ap_calc.js's.
sandbox.setHasTypeFunc = function (...types) {
  for (const type of types) {
    if ([this.type1, this.type2].includes(type)) return true;
  }
  return false;
};
sandbox.moves = MOVES_CHAMPIONS;
sandbox.pokedex = POKEDEX_CHAMPIONS;
const [AT, DF, SA, SD, SP] = STATS_GSC;

function calcRawStat(base, statKey, statPoints, nature) {
  if (statKey === 'hp') {
    if (base === 1) return 1;
    return Math.floor((base * 2 + 31) * 50 / 100) + 50 + 10 + statPoints;
  }
  const natureMult = NATURES[nature][0] === statKey ? 1.1 : NATURES[nature][1] === statKey ? 0.9 : 1.0;
  return Math.floor((Math.floor((base * 2 + 31) * 50 / 100) + 5 + statPoints) * natureMult);
}

/**
 * spec: { name, ability, item, nature, statPoints:{hp,at,df,sa,sd,sp}, boosts:{at,df,sa,sd,sp}, status, toxicCounter, curHpFraction }
 */
function buildPokemon(spec) {
  const mon = POKEDEX_CHAMPIONS[spec.name];
  if (!mon) throw new Error('unknown species ' + spec.name);
  const statPoints = spec.statPoints || {};
  const boosts = spec.boosts || {};
  const rawStats = {};
  rawStats[AT] = calcRawStat(mon.bs.at, 'at', statPoints.at || 0, spec.nature);
  rawStats[DF] = calcRawStat(mon.bs.df, 'df', statPoints.df || 0, spec.nature);
  rawStats[SA] = calcRawStat(mon.bs.sa, 'sa', statPoints.sa || 0, spec.nature);
  rawStats[SD] = calcRawStat(mon.bs.sd, 'sd', statPoints.sd || 0, spec.nature);
  rawStats[SP] = calcRawStat(mon.bs.sp, 'sp', statPoints.sp || 0, spec.nature);
  const maxHP = calcRawStat(mon.bs.hp, 'hp', statPoints.hp || 0, spec.nature);

  const p = {
    name: spec.name,
    type1: mon.t1,
    type2: mon.t2 || '',
    tera_type: '',
    level: 50,
    maxHP,
    curHP: spec.curHpFraction !== undefined ? Math.round(maxHP * spec.curHpFraction) : maxHP,
    HPEVs: 0, HPIVs: 31, HPraw: maxHP, HPSPs: statPoints.hp || 0,
    isDynamax: false, gmax_factor: false, isTerastalize: false, isChild: false,
    rawStats,
    boosts: { [AT]: boosts.at || 0, [DF]: boosts.df || 0, [SA]: boosts.sa || 0, [SD]: boosts.sd || 0, [SP]: boosts.sp || 0 },
    stats: {},
    sps: { [AT]: statPoints.at || 0, [DF]: statPoints.df || 0, [SA]: statPoints.sa || 0, [SD]: statPoints.sd || 0, [SP]: statPoints.sp || 0 },
    evs: { [AT]: 0, [DF]: 0, [SA]: 0, [SD]: 0, [SP]: 0 },
    ivs: { [AT]: 31, [DF]: 31, [SA]: 31, [SD]: 31, [SP]: 31 },
    nature: spec.nature,
    ability: spec.ability || '',
    abilityOn: !!spec.abilityOn,
    supremeOverlord: spec.supremeOverlord || 0,
    rivalryGender: spec.rivalryGender || '',
    highestStat: -1,
    item: spec.item || '',
    status: spec.status || 'Healthy',
    // like ap_calc.js's Pokemon: the toxic counter select (1/16 by default) only counts when badly poisoned
    toxicCounter: spec.status === 'Badly Poisoned' ? (spec.toxicCounter || 1) : 0,
    moves: [null, null, null, null],
    glaiveRushMod: !!spec.glaiveRushMod,
    weight: mon.w,
    canEvolve: !!mon.canEvolve,
    isTransformed: false,
    // ap_calc.js's Pokemon uses this one, which takes any number of types (ko_chance.js checks three for sandstorm)
    hasType: sandbox.setHasTypeFunc,
  };
  for (const s of [AT, DF, SA, SD, SP]) p.stats[s] = sandbox.getModifiedStat(p.rawStats[s], p.boosts[s]);
  return p;
}

function buildMove(name, overrides) {
  const base = MOVES_CHAMPIONS[name];
  if (!base) throw new Error('unknown move ' + name);
  return Object.assign({}, base, {
    name,
    isCrit: false, isZ: false, hits: base.hitRange ? (Array.isArray(base.hitRange) ? base.hitRange[0] : base.hitRange) : 1,
    isDouble: 0, combinePledge: 0, timesAffected: 0, usedOppMoveIndex: 0,
    getsStellarBoost: false, isPlusMove: false,
  }, overrides || {});
}

function buildField(overrides) {
  return Object.assign({
    format: 'Doubles',
    weather: '', terrain: '', isGravity: false, isCharge: false,
    isForesight: false, isProtect: false, isNeutralizingGas: false,
    isFriendGuard: false, isBattery: false, isPowerSpot: false, isSteelySpirit: false,
    isHelpingHand: false, isReflect: false, isLightScreen: false, isAuroraVeil: false,
    isSR: false, isSteelsurge: false, spikes: 0, isIngrain: false,
    // the defender side's end-of-turn toggles the Champions UI shows, read by ko_chance.js
    isLeechSeed: false, isSaltCure: false, isCurse: false, isBinding: false, isAquaRing: false,
  }, overrides || {});
}

/**
 * The calculator UI's Field: the source of both sides, with the weather/terrain its setup pass can clear.
 * [attackerSide] is what the attacker's moves see (its field overrides, the defender's screens...), like getSide(1).
 * `attackerTailwind`/`defenderTailwind` are each side's own Tailwind, for the speeds.
 */
function buildUiField(attackerSide) {
  let weather = attackerSide.weather, terrain = attackerSide.terrain;
  const tailwind = [!!attackerSide.attackerTailwind, !!attackerSide.defenderTailwind];
  const otherSide = buildField({ format: attackerSide.format, isGravity: attackerSide.isGravity });
  return {
    getNeutralGas: () => false,
    getTailwind: (i) => tailwind[i],
    getWeather: () => weather,
    getTerrain: () => terrain,
    getSwamp: () => false,
    clearWeather: () => { weather = ''; },
    clearTerrain: () => { terrain = ''; },
    getSide: (i) => Object.assign({}, i === 1 ? attackerSide : otherSide, { weather, terrain, isTailwind: tailwind[i] }),
  };
}

const FILLER_MOVE = 'Protect';

/**
 * Runs the calculator's CALCULATE_ALL_MOVES_SV, like its UI does: its setup pass first (Trace, Cloud Nine, Klutz,
 * terrain seeds, Intimidate, speeds, Infiltrator, weights...), then GET_DAMAGE_SV. The attacker is the left Pokemon
 * using [moveName] as its first move; [counteredMove] is the defender's first move, the one Counter-like moves return.
 */
function calc(attackerSpec, defenderSpec, moveName, moveOverrides, fieldOverrides, displayMode, counteredMove) {
  const attacker = buildPokemon(attackerSpec);
  const defender = buildPokemon(defenderSpec);
  attacker.moves = [buildMove(moveName, moveOverrides), buildMove(FILLER_MOVE), buildMove(FILLER_MOVE), buildMove(FILLER_MOVE)];
  defender.moves = [buildMove(counteredMove || FILLER_MOVE), buildMove(FILLER_MOVE), buildMove(FILLER_MOVE), buildMove(FILLER_MOVE)];
  const field = buildUiField(buildField(fieldOverrides));
  sandbox.resultDisplayMode = displayMode || 'SPs';
  const result = sandbox.CALCULATE_ALL_MOVES_SV(attacker, defender, field)[0][0];
  // after the calc, like ap_calc.js's calculate(): on the Pokemon and move as the calc left them (e.g. Klutz's item,
  // Parental Bond's move.hits of 2), with the attacked side of the field (weather cleared by Cloud Nine...)
  const move = attacker.moves[0];
  result.koChanceText = koChanceText(result, attacker, defender, move, field.getSide(1));
  result.hits = move.hits;
  return result;
}

// The KO chance text ap_calc.js's calculate() shows under a move: getKOChanceText, except for the OHKO
// moves it replaces with a link reading 'is it a one-hit KO?!' (the Z-move/Dynamax exceptions don't exist
// in Champions, and no Champions damaging move has 0 BP, which it would replace with 'how').
function koChanceText(result, attacker, defender, move, field) {
  if (move.isOHKO) return 'is it a one-hit KO?!';
  return sandbox.getKOChanceText(result.damage, move, defender, field, attacker.ability === 'Bad Dreams', attacker.item === '');
}

module.exports = { calc, sandbox };

if (require.main === module) {
  const scenarios = JSON.parse(fs.readFileSync(process.argv[2], 'utf8'));
  const results = scenarios.map((s) => {
    const r = calc(s.attacker, s.defender, s.move, s.moveOverrides, s.field, s.displayMode, s.counteredMove);
    return { id: s.id, damage: r.damage, description: r.description, hits: r.hits, koChanceText: r.koChanceText };
  });
  console.log(JSON.stringify(results, null, 2));
}
