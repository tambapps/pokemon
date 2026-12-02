#!/usr/bin/env node
// Regenerates every generated file under champions-data from the real
// NCP-VGC-Damage-Calculator source: the Champions species/move/type-chart data,
// natdex included (embedded as JSON string constants), and the Ability/Item enums.
//
// Usage: node tools/generate_data.js [path-to-NCP-VGC-Damage-Calculator]
// Defaults to ../../../NCP-VGC-Damage-Calculator relative to this file, i.e. a
// sibling of the `pokemon` checkout -- pass the path explicitly if it lives
// somewhere else.
//
// Run this again whenever the source calculator ships a new Regulation set, then
// re-run the tests (in particular tools/oracle.js's cross-validation scenarios,
// mirrored in champions-engine's DamageCalculatorCrossValidationTest) to catch any
// mechanic that changed underneath the port.
const fs = require('fs');
const path = require('path');
const vm = require('vm');

const CALCULATOR_ROOT = process.argv[2] || path.join(__dirname, '..', '..', '..', 'NCP-VGC-Damage-Calculator');
const SRC = path.join(CALCULATOR_ROOT, 'script_res');
const DATA_MAIN = path.join(__dirname, '..', 'champions-data', 'src', 'commonMain', 'kotlin', 'com', 'tambapps', 'pokemon', 'champions', 'data');
const GENERATED_DIR = path.join(DATA_MAIN, 'generated');

// Placeholder dropdown entries in the source UI that aren't real, usable moves.
const NON_MOVES = new Set(['(No Move)']);

function deepExtend(target, ...sources) {
  for (const src of sources) {
    if (!src) continue;
    for (const key of Object.keys(src)) {
      const srcVal = src[key];
      if (Array.isArray(srcVal)) target[key] = deepExtend(Array.isArray(target[key]) ? target[key] : [], srcVal);
      else if (srcVal && typeof srcVal === 'object') target[key] = deepExtend(target[key] && typeof target[key] === 'object' ? target[key] : {}, srcVal);
      else target[key] = srcVal;
    }
  }
  return target;
}
function jqExtend(...args) {
  let deep = false, start = 0;
  if (args[0] === true) { deep = true; start = 1; }
  const target = args[start];
  const sources = args.slice(start + 1);
  return deep ? deepExtend(target, ...sources) : Object.assign(target, ...sources);
}

const sandbox = { console, $: { extend: jqExtend }, localStorage: { getItem: () => null } };
vm.createContext(sandbox);
function load(file) {
  vm.runInContext(fs.readFileSync(path.join(SRC, file), 'utf8'), sandbox, { filename: file });
}
for (const f of ['pokedex.js', 'stat_data.js', 'type_data.js', 'nature_data.js', 'ability_data.js', 'item_data.js', 'move_data.js']) {
  load(f);
}

// The species and moves are the source's "natdex" Champions data (its dex switch), not only the ones legal today: a
// regulation legalizing more of them (e.g. the Megas of Darkrai, Zeraora...) then needs no new version. The source
// builds its Champions dex and moves by picking from these, so the legal ones are the same. Which species and moves a
// regulation allows is up to the app. The items and abilities are the natdex ones too, the engine implementing the
// effects the source gives them (e.g. Choice Band, Gorilla Tactics).
const {
  POKEDEX_ZA_NATDEX: POKEDEX_CHAMPIONS,
  MOVES_CHAMPIONS_NATDEX: MOVES_CHAMPIONS,
  ITEMS_ZA_NATDEX: NATDEX_ITEMS,
  ABILITIES_CHAMPIONS_NATDEX,
  TYPE_CHART_SV, MEGA_STONE_USER_LOOKUP,
} = sandbox;
const ABILITIES_CHAMPIONS = [...new Set(ABILITIES_CHAMPIONS_NATDEX)];
const MEGA_STONE_ITEMS = NATDEX_ITEMS;
// the Z-Crystals of the natdex items, not in Champions (no Z-Moves)
const ITEMS = [...new Set(NATDEX_ITEMS)].filter((item) => !/ium Z$/.test(item));

// --- mega stones: the source only maps a stone to the base species using it (Charizardite X ->
// Charizard); which mega form it triggers is decided by its suffix, the same way the calculator's
// UI picks the default forme (X/Z/Y stones -> the form with that suffix, no suffix -> the plain mega). ---
const MEGA_SUFFIX = / ([XYZ])$/;
function megaStoneOf(megaFormName, baseSpeciesName) {
  const formSuffix = (megaFormName.match(MEGA_SUFFIX) || [])[1];
  const stones = MEGA_STONE_ITEMS.filter((item) => {
    const users = MEGA_STONE_USER_LOOKUP[item];
    if (!users || ![].concat(users).includes(baseSpeciesName)) return false;
    return (item.match(MEGA_SUFFIX) || [])[1] === formSuffix;
  });
  if (stones.length !== 1) {
    throw new Error(`expected exactly one Champions mega stone for "${megaFormName}" (base "${baseSpeciesName}"), got [${stones}]`);
  }
  return stones[0];
}

// --- species: name, types, base stats, weight, default ability, forms. Ability legality (the full
// list of abilities a species can have) is deliberately not modeled -- the calculator itself
// never restricts which ability a species can be given. "ab" is only the single ability the
// calculator pre-selects for a species, which is what defaultAbility carries.
// "formes" lists the forms a species switches between in battle (megas, Aegislash's stances);
// "isAlternateForme" marks the entries that only exist as another species' form. Regional forms,
// Rotom appliances etc. are separate species, not forms, the same way the calculator lists them. ---
// the Megas evolving without a stone (Rayquaza: with Dragon Ascent)
const STONELESS_MEGAS = new Set(['Mega Rayquaza']);
const baseSpeciesOfForm = {};
for (const [name, mon] of Object.entries(POKEDEX_CHAMPIONS)) {
  for (const form of mon.formes || []) {
    if (!(form in POKEDEX_CHAMPIONS)) throw new Error(`form "${form}" of "${name}" isn't in the Champions dex`);
    // several species can share a form (Meowstic and Meowstic-F -> Mega Meowstic), keep the first one
    if (form !== name && !(form in baseSpeciesOfForm)) baseSpeciesOfForm[form] = name;
  }
}
const species = {};
// the Megas whose ability isn't known yet: the source gives them none, they get their base species' meanwhile
const megasWithUnknownAbility = [];
for (const [name, mon] of Object.entries(POKEDEX_CHAMPIONS)) {
  let defaultAbility = mon.ab;
  if (defaultAbility === undefined && name.startsWith('Mega ') && POKEDEX_CHAMPIONS[baseSpeciesOfForm[name]]?.ab !== undefined) {
    defaultAbility = POKEDEX_CHAMPIONS[baseSpeciesOfForm[name]].ab;
    megasWithUnknownAbility.push(name);
  }
  if (defaultAbility === undefined) throw new Error(`species "${name}" has no default ability ("ab")`);
  const entry = {
    types: [mon.t1, mon.t2].filter(Boolean),
    baseStats: { hp: mon.bs.hp, atk: mon.bs.at, def: mon.bs.df, spa: mon.bs.sa, spd: mon.bs.sd, spe: mon.bs.sp },
    weightKg: mon.w,
    defaultAbility,
  };
  if (mon.formes) entry.forms = mon.formes;
  if (mon.isAlternateForme) entry.isAlternateForm = true;
  // for Eviolite
  if (mon.canEvolve) entry.canEvolve = true;
  if (name.startsWith('Mega ')) {
    if (!(name in baseSpeciesOfForm)) throw new Error(`mega "${name}" isn't a form of any species`);
    if (!STONELESS_MEGAS.has(name)) entry.megaStone = megaStoneOf(name, baseSpeciesOfForm[name]);
  }
  // for Knock Off, the source's cantRemoveItem: the item locking its form (LOCK_ITEM_LOOKUP: a Mega's stone, Origin
  // Giratina's Griseous Orb...) and the ones it Mega Evolves or Primal Reverts with (canMega: Charizard's Charizardites)
  const lockedItems = new Set([sandbox.LOCK_ITEM_LOOKUP[name]].filter(Boolean));
  for (const [item, users] of Object.entries(MEGA_STONE_USER_LOOKUP)) {
    if ([].concat(users).includes(name)) lockedItems.add(item);
  }
  if (lockedItems.size) entry.lockedItems = [...lockedItems];
  species[name] = entry;
}

// --- Showdown's names, for the species the source names otherwise: the app looks species up by the names of the
// teams and replays, which are Showdown's. Doesn't change any result, only the name a species is found by. ---
// the source's name -> Showdown's (Showdown's Curly Tatsugiri is the plain "Tatsugiri")
const SHOWDOWN_SPECIES_NAMES = { 'Tatsugiri-Curly': 'Tatsugiri' };
for (const [sourceName, showdownName] of Object.entries(SHOWDOWN_SPECIES_NAMES)) {
  if (!(sourceName in species)) throw new Error(`"${sourceName}" isn't in the source's dex anymore: update SHOWDOWN_SPECIES_NAMES`);
  if (showdownName in species) throw new Error(`"${showdownName}" is in the source's dex now: update SHOWDOWN_SPECIES_NAMES`);
}
const renamed = (name) => SHOWDOWN_SPECIES_NAMES[name] || name;
for (const name of Object.keys(species)) {
  const entry = species[name];
  if (entry.forms) entry.forms = entry.forms.map(renamed);
  if (renamed(name) !== name) {
    delete species[name];
    species[renamed(name)] = entry;
  }
}
// Showdown's species the source doesn't have, as a copy of the one with the same stats: Greninja-Bond is Greninja with
// Battle Bond (Gen 9's: boosts its stats after a KO, no Ash-Greninja form), which Mega Evolves into Mega Greninja too
const SHOWDOWN_ONLY_SPECIES = { 'Greninja-Bond': { from: 'Greninja', defaultAbility: 'Battle Bond' } };
for (const [name, { from, defaultAbility }] of Object.entries(SHOWDOWN_ONLY_SPECIES)) {
  if (name in species) throw new Error(`"${name}" is in the source's dex now: remove it from SHOWDOWN_ONLY_SPECIES`);
  const entry = { ...species[from], defaultAbility };
  // its forms are its source's, itself instead of its source (Greninja-Bond and Mega Greninja)
  if (entry.forms) entry.forms = entry.forms.map((form) => (form === from ? name : form));
  species[name] = entry;
}

// --- moves: only the fields the damage engine actually reads (accuracy, PP, secondary
// effect chances etc. are out of scope -- this is a damage calculator, not a simulator).
// Struggle is the games' one Typeless move; it's normal-typed in this static data and
// retyped dynamically by the engine (see effectiveTypeOf), so no move here needs a
// Typeless PokeType value to exist. ---
const MOVE_FIELDS = [
  'bp', 'type', 'category', 'makesContact', 'isSound', 'isBullet', 'isPulse',
  'isBite', 'isPunch', 'isSlice', 'isWind', 'isHealing', 'isSpread', 'isOHKO', 'hasSecondaryEffect',
  'ignoresBurn', 'ignoresDefenseBoosts', 'ignoresScreens', 'dealsPhysicalDamage',
  'hitRange', 'isTripleHit', 'alwaysCrit', 'canDouble', 'linearAddBP', 'isPriority',
  'recoilHP', 'hasCrash', 'statChange',
];
const moves = {};
for (const [name, mv] of Object.entries(MOVES_CHAMPIONS)) {
  if (NON_MOVES.has(name)) continue;
  // the Z-Moves and Max Moves of the natdex data, not in Champions: the generic ones have no category
  if (mv.category === undefined || mv.isSignatureZ) continue;
  const out = {};
  for (const f of MOVE_FIELDS) if (mv[f] !== undefined) out[f] = mv[f];
  // hitRange is either a plain number (a fixed hit count) or a [min, max] pair upstream;
  // normalize to always be [min, max] so the Kotlin side has one shape to parse.
  if (out.hitRange !== undefined && !Array.isArray(out.hitRange)) out.hitRange = [out.hitRange, out.hitRange];
  moves[name] = out;
}

// --- type chart: drop Stellar/???/Typeless (unreachable in Champions -- no
// Terastallization, no gen 1-3 support, and Struggle is handled by the engine directly). ---
const REAL_TYPES = ['Normal', 'Fire', 'Water', 'Electric', 'Grass', 'Ice', 'Fighting', 'Poison', 'Ground', 'Flying', 'Psychic', 'Bug', 'Rock', 'Ghost', 'Dragon', 'Dark', 'Steel', 'Fairy'];
const typeChart = {};
for (const atk of REAL_TYPES) {
  typeChart[atk] = {};
  for (const def of REAL_TYPES) typeChart[atk][def] = TYPE_CHART_SV[atk][def];
}

// The JVM limits a string constant to 65535 bytes (in modified UTF-8): a bigger JSON is split into several constants,
// joined at the first access
const MAX_CONST_BYTES = 60000;
function splitForConstants(json) {
  const parts = [];
  let start = 0;
  while (start < json.length) {
    let end = Math.min(json.length, start + MAX_CONST_BYTES);
    // a non-ASCII character taking more than a byte: cut earlier
    while (Buffer.byteLength(json.slice(start, end)) > MAX_CONST_BYTES) end -= 1000;
    parts.push(json.slice(start, end));
    start = end;
  }
  return parts;
}
function writeJsonConst(fileName, constName, value) {
  const escape = (json) => json.replace(/\$/g, "${'$'}");
  const parts = splitForConstants(JSON.stringify(value));
  const declarations = parts.length === 1
    ? `internal const val ${constName}: String = """${escape(parts[0])}"""`
    : parts.map((part, i) => `private const val ${constName}_${i}: String = """${escape(part)}"""`).join('\n\n')
      // joined at runtime: a concatenation of constants would be folded back into a single one
      + `\n\ninternal val ${constName}: String get() = listOf(${parts.map((_, i) => `${constName}_${i}`).join(', ')}).joinToString("")`;
  const content = `package com.tambapps.pokemon.champions.data.generated

// Generated by pokemon-champions-calculator/tools/generate_data.js from
// NCP-VGC-Damage-Calculator. Do not hand-edit -- regenerate instead.
${declarations}
`;
  fs.writeFileSync(path.join(GENERATED_DIR, fileName), content);
}
writeJsonConst('SpeciesJson.kt', 'SPECIES_JSON', species);
writeJsonConst('MoveJson.kt', 'MOVE_JSON', moves);
writeJsonConst('TypeChartJson.kt', 'TYPE_CHART_JSON', typeChart);

// --- Ability/Item enums: one Kotlin constant per Champions-legal ability/item name. ---
function toEnumConst(name) {
  let id = name.toUpperCase().replace(/[^A-Z0-9]+/g, '_').replace(/^_+|_+$/g, '');
  if (/^[0-9]/.test(id)) id = 'N' + id;
  return id;
}
// `sentinel`, when given, is a non-generated constant (e.g. NO_ABILITY) prepended before the
// real entries; `from()` then returns it instead of null for anything unrecognized. Every
// Pokemon has *some* ability, so this makes that "always present" property a real Kotlin type
// instead of a nullability convention -- unlike a held item, which a Pokemon genuinely can lack.
function writeEnum(fileName, className, wrapperType, names, doc, sentinel) {
  const seen = new Map();
  if (sentinel) seen.set(sentinel.id, `<${sentinel.id} sentinel>`);
  const lines = names.map((name) => {
    const id = toEnumConst(name);
    if (seen.has(id)) throw new Error(`enum constant collision: ${id} from "${name}" and "${seen.get(id)}"`);
    seen.set(id, name);
    return `  ${id}("${name.replace(/"/g, '\\"')}"),`;
  });
  const sentinelLine = sentinel ? `  /** ${sentinel.comment} */\n  ${sentinel.id}(""),\n` : '';
  const fromBody = sentinel
    ? `byNormalizedName[name.normalized.value] ?: ${sentinel.id}`
    : `byNormalizedName[name.normalized.value]`;
  const fromReturnType = sentinel ? className : `${className}?`;
  const fromDoc = sentinel
    ? `Resolves a general-purpose [${wrapperType}] to this closed set. Anything not legal in Champions (including an empty/unset name) resolves to [${sentinel.id}].`
    : `Resolves a general-purpose [${wrapperType}] to this closed set, or null if it isn't one of them.`;
  const content = `package com.tambapps.pokemon.champions.data

import com.tambapps.pokemon.${wrapperType}
import com.tambapps.pokemon.PokemonNormalizer

${doc}
enum class ${className}(val displayName: String) {
${sentinelLine}${lines.join('\n')}
  ;

  override fun toString() = displayName

  companion object {
    private val byNormalizedName: Map<String, ${className}> = entries.associateBy { PokemonNormalizer.normalize(it.displayName) }

    /** ${fromDoc} */
    fun from(name: ${wrapperType}): ${fromReturnType} = ${fromBody}
  }
}
`;
  fs.writeFileSync(path.join(DATA_MAIN, fileName), content);
}

const abilityDoc = `/**
 * Every ability of the Champions format, the ones not legal yet included (the source calculator's natdex abilities), as
 * a closed enum: a regulation legalizing one needs no new version, the engine implementing the effects the source
 * calculator gives them (e.g. Gorilla Tactics).
 *
 * Everywhere else in this project, an ability is an [com.tambapps.pokemon.AbilityName]: a
 * normalized wrapper around whatever string a pokepaste or replay log happens to contain,
 * because those sources can reference abilities this project doesn't otherwise model. The
 * damage engine needs something stricter: it exhaustively branches on "is this ability X" for
 * around ninety different mechanics, and a typo'd or since-removed ability name should fail to
 * compile when that logic is written, not silently do nothing. [from] bridges the two: given
 * the general-purpose [com.tambapps.pokemon.AbilityName] a caller actually has, resolve it to
 * this closed set once, up front. Every Pokemon has *some* ability, so unlike [Item] this has
 * no null case: an unrecognized name resolves to [NO_ABILITY], which the engine already treats
 * as "no special ability" -- by design, not by accident.
 */`;
const itemDoc = `/**
 * Every held item of the Champions format, the ones not legal yet included (the source calculator's natdex items, but
 * the Z-Crystals), as a closed enum: a regulation legalizing one needs no new version, the engine implementing the
 * effects the source calculator gives them (e.g. Choice Band).
 *
 * Everywhere else in this project, a held item is an [com.tambapps.pokemon.ItemName]: a
 * normalized wrapper around whatever string a pokepaste or replay log happens to contain,
 * because those sources can reference items this project doesn't otherwise model. The damage
 * engine needs something stricter: it exhaustively branches on "is this item X" for a few dozen
 * mechanics, and a typo'd or since-removed item name should fail to compile when that logic is
 * written, not silently do nothing. [from] bridges the two: given the general-purpose
 * [com.tambapps.pokemon.ItemName] a caller actually has, resolve it to this closed set once, up
 * front. An unrecognized name resolves to null, which the engine already treats as "no held
 * item effect" -- by design, not by accident. Unlike [Ability], null is the right shape here: a
 * Pokemon can genuinely hold nothing.
 */`;
writeEnum('Ability.kt', 'Ability', 'AbilityName', [...ABILITIES_CHAMPIONS].sort(), abilityDoc, {
  id: 'NO_ABILITY',
  comment: 'Every Pokemon has some ability; this stands in for one this engine doesn\'t recognize (unset, a typo, or a name the source calculator doesn\'t know) so the field never needs to be null.',
});
writeEnum('Item.kt', 'Item', 'ItemName', [...ITEMS].sort(), itemDoc);

console.log('species:', Object.keys(species).length);
if (megasWithUnknownAbility.length) console.log("megas with their base species' ability, theirs being unknown:", megasWithUnknownAbility.join(', '));
console.log('moves:', Object.keys(moves).length);
console.log('abilities:', ABILITIES_CHAMPIONS.length);
console.log('items:', ITEMS.length);
console.log('type chart attacking types:', Object.keys(typeChart).length);
console.log('\nRegenerated. Re-run ./gradlew build and check for new compile errors --');
console.log('an unresolved Ability/Item reference means a mechanic the engine implements');
console.log("relies on a name that changed or is no longer in Champions' legal list.");
