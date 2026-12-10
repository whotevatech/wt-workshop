# 0.9.0-beta.1

- **Bows and crossbows:** built at the Tool Station from a bow limb, a handle (tough handle for crossbows) and a bowstring (string or leather). They level up, gain slots and take modifiers like other tools.
  - Draw time, arrow speed and power come from the parts and show on the tooltip. Heavy limbs hit harder but draw slower.
  - Haste draws faster, Sharpness adds power, Fiery lights arrows and Knockback adds Punch.
- **Custom arrows:** an arrow head, arrow shaft and fletching make 4 arrows. Heads set damage, shafts set damage and speed, fletching sets accuracy. They also work in vanilla bows and crossbows.
- New material: **Feather** (fletching and a light binding).
- New modifiers: **Multishot** (crossbow, prismarine), **Piercing** (crossbow, pointed dripstone, up to 4) and **Infinity** (bow, echo shard; not with Mending).
- Five new part patterns and casts: bow limb, bowstring, arrow head, arrow shaft, fletching.
- The Tool Station preview shows draw time, arrow speed and power for bows and crossbows, and damage, speed and spread for arrows.
- JEI/EMI show arrow assembly; the Workshop Guide has a new Ranged page.
- Internal: tools now share a `ModularTool` interface, so addons should check for it instead of `WorkshopTool`.
- Known gap: modifier accent overlays aren't drawn on bows and crossbows yet.
- Needs BeeBlock addon 0.3.0-beta.1 (0.2.x won't load with 0.9).

# BeeBlock addon 0.3.0-beta.1

- Works with WT Workshop 0.9.x. Royal Renewal now also repairs Workshop bows and crossbows.

# 0.8.4-beta.1

- **Recipe transfer:** the JEI "+" button and EMI's fill button now work on the Tool Station and Part Builder. Pick a tool assembly, modifier, expansion brace or part recipe and the station fills itself from your inventory. Shift-click to move a whole stack of modifier ingredients or part materials.
  - Assembly recipes accept any material for each part, not just the example shown.
  - Whatever was already in the station goes back to your inventory first; nothing is ever created or lost.
  - Needs WT Workshop on the server (as always) but works with JEI or EMI installed on the client only.
- Code tidy-up: removed leftover decompiler clutter (redundant casts, unused imports, odd loops) with no gameplay changes.
- Added GameTests for recipe filling, and client checks with real JEI and EMI.
- BeeBlock addon 0.2.2-beta.1 works with this version unchanged.

# 0.8.3-beta.1

- Renamed the honeycomb binding's trait from Waxed to **Honeyed**, so it no longer shares a name with the BeeBlock addon's Waxed modifier. The effect is unchanged (+5% mining speed per level), and existing tools update automatically.
- BeeBlock addon 0.2.2-beta.1 works with this version unchanged.

# BeeBlock addon 0.2.2-beta.1

- Fixed the WT Workshop version check. It now accepts any 0.8.x release (0.8.1 or newer) and refuses 0.9 test builds, which could change things the addon relies on. 0.2.1 would have loaded with an early 0.9 build.
- No gameplay changes. Existing tools, modifiers and configs carry over.

# 0.8.2-beta.1

Fixes
- Hammer and Excavator no longer destroy surrounding blocks they can't harvest. Before, a stone hammer could break nearby diamond ore and drop nothing.
- A smeltery fed by a hopper now melts properly. Topping up an input stack no longer resets its melting progress (only swapping to a different item does).
- The Broad Axe only fells natural trees. Log buildings and pillars with no natural leaves touching them are left standing.
- Breaking a smeltery keeps its molten contents on the item (shown in the tooltip); placing it again restores them.
- Casting progress is saved with the world.

Balance
- Lightweight (bamboo handle): +0.2 attack speed per level.
- Tanned (leather binding): +10% durability per level.
- Waxed (honeycomb binding): +5% mining speed per level.
- These three traits only showed on tooltips before; material base stats are unchanged.
- Clearer Enhanced trait description.

Other
- Added GameTests for all of the above.
- BeeBlock addon 0.2.1-beta.1 works with this version unchanged.

# 0.8.1-beta.1 + BeeBlock addon 0.2.1-beta.1

- Integrated the reviewed tool and part restyle, all 88 modifier overlays, and the eight new workstation textures.
- Added the Tool Station bench vise with a matching selection shape.
- Preserved grayscale material tinting, layered rendering, and the axe orientation fix.
- Added checksum-verified artwork masters restored after legacy texture generation.

# 0.8.0-beta.1 + BeeBlock addon 0.2.0-beta.1

- Added a self-contained Workshop Guide, accessible at the station or as a crafted book.
- Added free tool naming at the Tool Station, including restoring default names.
- Added three role-specific material traits with trade-offs: Balanced, Tempered and Flexible.
- Added a part comparison panel for material changes, traits, mining tier, attack rate and full durability values.
- BeeBlock 0.2.0: added Propolis Seal durability protection and Royal Renewal held-tool repair, with configurable ingredients and server settings.

# 0.7.1-beta.1 + BeeBlock addon 0.1.1-beta.1 (axe hotfix)

- Fixed the axe and broad axe blades facing backward when held; realigned handles, bindings, accents, broad axe head, pattern and cast art.

# 0.7.0-beta.1 + BeeBlock addon 0.1.0-beta.1 (first public beta)

- First public release on CurseForge and GitHub.

# 0.7.0-alpha.1 + BeeBlock addon 0.1.0-alpha.1

- Added a namespaced Java addon modifier API, optional per-tool art and automatic station/tooltip/viewer integration.
- Added persistent addon slot kinds so unavailable addons cannot silently free spent slots.
- Added crafting-container returns on station transactions.
- Added separate configurable Waxed durability protection and Honeybound melee slowing addon.
- Included optional Forestry/Productive Bees ingredients via tags, with vanilla fallbacks.
- Preserved existing tool saves, modifier IDs, expansions and quest milestones.

# 0.6.0-alpha.1

- Show exact station ingredient costs, slot changes, modifier descriptions and partial progress before taking results.
- Widen the comparison panel and provide full details on hover.
- Report actual upgrade/ability slots earned and configured stat bonuses at level-up, with persistent chat, action-bar text and sound.
- Preserve wear ratio when a level changes durability; ordinary XP does not alter wear.
- Add persistent server-side workshop milestones for real repairs and assembled-tool progress.
- Include an optional 13-quest BeeBlock chapter and guarded installer, with existing-tool catch-up.
- FTB Quests remains optional and is not bundled.

# 0.5.0-alpha.1

- Added three ordered, single-use expansion braces and crafting recipes.
- Added configurable upgrade/ability slot bonuses, alongside leveling.
- Added Siphoning melee life steal with health-damage accounting, cooldown, cap and PvP configuration.
- Added Sharpness, Reinforced, Fiery and Siphoning artwork; seven accent types now stack through additive model passes.
- Added native JEI/EMI expansion pages and updated modifier limits/descriptions.
- Preserved old tool saves; persisted expansions through saving, networking and tool data changes.
- Fixed station output leaving the original tool behind during modification, repairs, removal and swaps.
- Added engine regression coverage for expansion transactions, persistence and real combat healing.

# 0.4.0-alpha.1

- Added native JEI/EMI recipe lookup with seven categories and 466 default entries.
- Added searchable internal molten ingredients with exact amounts and reusable pattern/cast indicators.
- Added modifier costs, slot requirements, prerequisites and conflict information.
- Added example tool assembly pages.
- Added combined Redstone/Haste, Lapis/Luck and Diamond overlays for all eight tools.
- Retained compatibility with existing tools, saved state and material tints.
- Added engine checks for recipe display accuracy and overlay save/load behaviour.
- Recorded future modifier and slot-expansion ideas in ROADMAP.md.

# 0.3.0-alpha.3

- Redrawn axe, axe/shovel heads, sword blades, handles, guards and binding parts.
- Updated matching patterns and casts.
- Open wooden workstation models, distinct tabletop details and recessed smeltery basin.
- Warm wood/parchment menu styling and readable trait colours.
- Updated collision and selection shapes to match the new models.

# 0.3.0-alpha.2

- Fixed heavy tools triggering area mining before a canceled center-block break.
- Reset melting progress when changing inputs.
- Reset casting progress when changing molds.
- Redrew hoe, hammer, excavator and broad axe with matching parts, patterns and casts.
- Recovered a buildable source project from the supplied JAR.
