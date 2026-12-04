# Asset collection integration

The audit compares the source archive in `asset-collection/resources` with the NeoForge port at `995ac2178`. The archive contains 10,893 paths spanning 6,840 unique exported blobs. Its `asset-inventory.csv` and `asset-versions.csv` preserve the Git provenance. Comparing blob IDs against 5,155 baseline resource paths found 481 exact source-path matches across 374 distinct blobs. The family comparison also traces converted models, renamed assets, and texture layers whose bytes differ from the runtime files.

The new content uses the source art and the port's existing NeoForge registries and renderers. The source archive remains outside the JAR. See [the port matrix](PORT_PARITY.md) for verification and the status of the original baselines.

## Vehicles

| Source under `models/vehicles` | Result in the port |
| --- | --- |
| `rz-1 awing/Paint` | The stock A-wing uses the Conceptor Classic paint and translucent cockpit. Phoenix 1, Phoenix 2, Phoenix Leader, and Trainer are additional Vehicles tab stacks. Their combined textures use the stock canopy region so the pilot stays visible. The grayscale pieces, decals, multiply layers, and `Paint/P` masks are the editable ingredients for making more liveries. |
| `zephyr_j speederbike` | Brown, gray, red, and white paints, plus the stock paint with the saddlebags overlay. |
| `74z speederbike/74_z.bbmodel` | `pswg:speederbike_74z` with Factory, Brown, White, Navy, Olive, Gray, Black, Light Gray, and Urban paint. Its authored spin is a showcase turntable. The bike uses the port's normal hover and steering controls. |
| `AvA-616 speederbike/AVA-6x6.bbmodel` | AvA-616, AvA-620, and AvA-626 use their corresponding groups and skins. The 626 has Outer Rim Garrison and Flaps liveries. The 620 uses the Sabine-specific geometry. |
| `TIE LN` | `pswg:tie_ln` uses the 6-series OBJ and `TIE_LN.png`. The fighter has throttle, banked flight, and one pilot seat. Its first-person camera sits outside the opaque cockpit viewport. A cockpit-interior and combat pass would need interior geometry, glazing, cannon sockets, convergence, engine sound, and wake points. |

Each vehicle livery is an item component and a tracked, saved ship value. Pick Block returns the matching spawner. Existing spawners and saved vehicles default to the stock paint when the component or value is absent.

| Remaining vehicle source | Missing pieces and implementation path |
| --- | --- |
| `t-65b xwing` and `xwing` update | The 512 px paint layers target a different UV layout from the current T-65B. Export the matching source hull, separate the four S-foils and the cockpit at their pivots, transfer the seat, cannon, and wake sockets, and composite the body, wing, engine, and canopy masks over the new base. Keep the existing P3D rig for stock ships. |
| `TIE IN` | The Interceptor's UV test sheet marks islands with diagnostic colors. Paint that atlas or transfer a matching finished texture, then export a flight mesh with a seated position and the desired emitters. |
| `Joben T85 speederbike` and the alternate `x-34 landspeeder` Blockbench project | The embedded references, UV guide, and flat placeholder swatch need finished maps. Once painted, the hover vehicles can use the existing steered flight and the source geometry to set the seat heights. |
| `Starcommuter 2000` | The model assigns a green placeholder to the hull. The alternate texture covers part of the layout. Finish the exterior and cabin below the current UVs, then export the hull, glazing, and boarding area. The source seat groups can supply additional passenger offsets. |
| `t-16 skyhopper`, `y wing2.bbmodel`, `f-14` | The Skyhopper Blender scene references a picture for modeling and has no mapped skin. The Y-wing has untextured meshes. The F-14 is reference geometry. A mapped skin, runtime mesh, pivot and seats are needed for a usable vehicle. |

## Creatures and droids

| Source | Result in the port |
| --- | --- |
| `models/mobs/corellian hound` | Corellian Hound spawn egg, two skins and seven authored clips. It walks, runs when startled, sits, sniffs, and uses both idle cycles. |
| `models/mobs/pufferpig` | Puffer Pig spawn egg, the original skin, and the walk, run, idle, sniff, inflation and inflated clips. It inflates when hurt and reverses the expansion clip when returning to normal. |
| `models/mobs/tooka/lothcat.bbmodel` | Loth-cat spawn egg and the source model, six matching skins, and authored sitting pose. The port supplies a walk, run, and idle cycle for this rig. The older `Tooka-Lothcat.dcm` coats are for an alternate rig. |
| `models/mobs/bantha` and `models/mobs/sand skitter` | Existing models, textures and action clips were already present. The port now also selects the bundled idle and sprint clips based on movement. |
| `models/mobs/worrt`, `faa`, and `laa` | The existing Rabbit-based hop, fish movement, models and bucket behavior resolve to the restored port entities. The alternate Worrt attack and burp artwork needs goal and event triggers for the new poses. |

The three new creatures are available through the PSWG Spawn Eggs tab and `/summon`. Variant selection persists. The server tracks the timing of sit, sniff, alternate idle, and puff animations. Natural spawn placement, breeding, taming, and loot are separate gameplay decisions.

| Remaining source | Missing pieces and implementation path |
| --- | --- |
| Dewback, Eopie, Ronto, Massiff, Profogg, Sketto, Squill, Kreetle, Dune Lizard, See, and Tooke | Textured models; the few default `.new` entries have zero duration and no authored gait. Add timed movement on their named joints, then choose pathing, sizes, spawn rules and behaviors. For mounts the Bantha's ridden controls are a starting point. |
| Gorg and Gorg tadpole, Blackfish, Bluefish, and Blowfish | Textured meshes ready for fin or leg animation and movement rules. The Faa and Laa supply fish pathing and bucket behavior. Gorg additionally needs a saved growth or metamorphosis rule. |
| `models/droids/KX Security Droid`, `mouse droid`, and `power droids` | Textured KX, MSE and EG-6 meshes. KX needs animated stride, arms and head. MSE and EG-6 need movement clips or articulated wheel and foot transforms. Cargo and interactions can build on the current droid goals and menus. |
| `models/droids/r4 units`, `r5 units`, and the early R2 light overlays | The older assets provide meshes or separate stowed and deployed exports. Retarget the head, shoulders, legs and feet to the live Astromech joints before adding renderers. The 60×34 light overlays reference the old atlas and must be moved to the current 128×128 layout before adding an emissive pass. |

## Blocks and items

| Source | Result in the port |
| --- | --- |
| `models/Blocks/Antenna`, `Beds`, `Ceiling Light`, `ClothingRack`, `Dish`, and `Table&Chair` | Gray and brown antennas, the bunk, ceiling panel light, clothing rack, satellite dish, cantina table, chair, table set, centerpiece and workshop bench. |
| `models/Blocks/Imperial Console`, `Tall Console`, `Wall Consoles`, and `Vases` | Three Imperial consoles, two tall consoles, four wall consoles, seven standard vase models, and two smaller Vase 3 models. |
| Crate and utility models | Companion and Double Companion crates, Padded Crate, Mos Eisley Barrel and the Imperial Door. The Companion Crate and barrel each store 15 stacks. Both halves of the Double Companion Crate open the same 30-slot inventory. All three use the PSWG crate menu and support hoppers. |
| `models/items` and `textures/items/Paint Gun` | Bacta Bomb, C1 Personal Commlink, Commtech Reader, Electrobinoculars, Sonic Imploder, Tracking Fob, and one Paint Gun with 17 appearances. |
| `models/blasters` | The 15 distinct models are playable in Blasters. The A280C export maps to the existing A-280. See the [blaster profiles](#blasters). |

The 34 modeled blocks appear in Construction. They have placement rotation, modeled bounds, and drops. Wide or tall assemblies reserve their occupied cells and break as a unit. The modeled handhelds and props appear in Items, with the Bacta Bomb and Sonic Imploder in Gear alongside the other grenades. The Paint Gun uses the `pswg:paint_color` component for the 16 dye appearances and displays its original unpainted texture when the component is absent. For example, `/give @s pswg:paint_gun[pswg:paint_color="red"]` gives the red variant.

The bunk inherits vanilla bed placement, sleep, respawn, and breaking behavior. Its P3D head and foot match the vanilla bed states, and villagers can claim its head as a home. Right-click a Cantina Chair or either half of the Cantina Table Set to sit. Press Sneak to dismount. The table set seats one player facing the tabletop. The Imperial Door uses the sliding door’s ten-tick animation and collision, with a built-in panel that opens manually or by redstone. Wall consoles align with the clicked wall face and expose their buttons to the room.

The C1 Personal Commlink, CommTech Reader, and Tracking Fob retain their P3D models. The Fob also uses the three archived signal sprites. New derelicts contain a CommTech log with the signature of a separate Imperial salvage cache. The Reader decodes these chips and records eligible creatures in the field. The Commlink shares text and waypoints between paired players.

Both antennas are four blocks tall with a one-block-wide footprint. Their meshes use a 16 × 64 × 16 pixel grid with a centered, two-pixel mast. Pixel-aligned braces connect the upper fins to the mast. Placement checks all four cells and breaking any section removes the assembly. Re-place antennas from earlier builds to populate the two new upper sections.

| Remaining behavior or source | Missing pieces and implementation path |
| --- | --- |
| Padded Crate | The Padded Crate remains a decorative model and needs a storage capacity and an inventory implementation. |
| Antenna, dish, seismic sensor, consoles, and workshop bench | Decide the production recipes, signal range, redstone behavior, and/or UI. The existing cutter, mixer, and workbench provide placement and menu patterns. |
| Paint Gun | Paint application needs target validation and a way to acquire or spend paint. |
| Existing blocks and items with multiple exports | The plate, 23 servings, 33 current drink pairs, drills and parts, grenade piles, current workbenches, crates, repeller, lamp, scaffold, hangar and cluster lights, and cable coupling already have runtime models. The collected `.blend`, `.bbmodel`, OBJ, P3D, and identical aliases are useful to edit the same families. The EMP art is a sprite without a dedicated mesh or gameplay definition. |

## Blasters

The A280C OBJ matches the A-280 model after aligning the axes. Their textures are pixel-identical and their source muzzle sockets resolve to the same position. E-11D and E-22 have distinct meshes from the released E-11. The Galaar-15 has its own pistol preset and also supplies the art for the generic datapack blaster.

The PSWG Blasters tab supplies the new guns and both power packs. The 15 new items are Creative acquisitions. In survival, J starts a timed reload. Pulling the trigger on empty also starts one if the matching power pack is in the inventory. Left-click fires, right-click aims, Z changes mode, and R vents. The two packs have shapeless recipes. Copper and redstone yield two Small Power Packs, and two Small Power Packs plus an iron ingot yield one Heavy Power Pack.

| Blaster | Damage per bolt | Rounds per pack | Reload | Pack | Grip |
| --- | ---: | ---: | ---: | --- | --- |
| DC-17m | 7.4 | 32 | 1.90 s | Small | Two-handed |
| E-11D | 8.0 | 36 | 2.15 s | Small | Two-handed |
| E-22 | 8.8 | 44 | 2.40 s | Heavy | Two-handed |
| Galaar-15 | 4.8 | 18 | 1.05 s | Small | Pistol |
| WESTAR-35 | 5.6 | 16 | 1.20 s | Small | Pistol |
| WESTAR Carbine | 6.2 | 27 | 1.65 s | Small | Two-handed |
| BARM-ST12 | 9.2 | 14 | 1.85 s | Small | Two-handed |
| CR-2 | 4.4 | 40 | 1.45 s | Small | Two-handed |
| LL-30 | 6.7 | 12 | 1.35 s | Small | Pistol |
| SX-21 | 13.0 | 8 | 2.55 s | Heavy | Two-handed |
| CX-55 | 15.0 | 10 | 2.70 s | Small | Two-handed |
| Relby K-23 | 5.0 | 20 | 0.90 s | Small | Pistol |
| Relby V-10 | 10.1 | 22 | 2.25 s | Small | Two-handed |
| TL-50 | 7.1 | 60 | 2.85 s | Heavy | Two-handed |
| Z-6 | 3.8 | 90 | 3.20 s | Heavy | Two-handed |

The models use P3D meshes aligned at each trigger grip, with a muzzle socket and a support-hand socket where applicable. Both WESTAR meshes use the painted textures from `models/blasters/_Example`. The two-handed poses fit either firing hand when the other hand is empty. The old replica IDs resolve to the playable items, and an existing stack separates into individual blasters when carried.

## Wearables

| Models under `models/armor & clothing` | Result in the port |
| --- | --- |
| Empire | ISB Agent, Imperial Army Trooper with raised and lowered goggles, and four-piece Snowtrooper equipment. |
| Rebel | Hoth coat and hood, beige and white Hoth trooper equipment, four crew kits with visor positions, two beanies, seven vest models with their alternate palettes, and officer and specialist caps. |
| Republic | Clone Trooper with Phase I and II helmets, both Spec Ops helmets, Airborne helmet, Clone Commando, Senate Commando, Republic Honor Guard, and Jedi Commander gorget. The Clone Backpack fits the Curios Back slot. |
| Mandalorians | Three helmet styles and two armor palettes. The chest and leg items use the source arm and greave geometry. |
| Jetpacks and rockets | The CJ-32, Chrome JT-12, and White Z-6 use current jetpack flight. The MM9 and Z-6 A-V rockets have collectible models in Items. |

The 68 new armor pieces and four Back items appear in Gear. The new cloth and metal equipment use leather and iron attributes respectively. The body rigs map source parts to the port's G3D anchors, including distinct slim and wide sleeves where authored. When the source supplied only one sleeve width, the port fitted a counterpart. Editable G3D sources regenerate the bundled meshes and rigs through `runData`.

## Species

Mimbanese is selectable in the character editor on K and through `/species mimbanese`. The wizard offers four archived skin palettes, three eye colors, the shared humanoid wardrobe, and the original Mimbanese Insurgent underlayer, boots, and gloves.

The NEMi exporter reads the head and eye cubes from `species/Mimbanese/Mimbanese.bbmodel`. Aurek compiles the head override, and the NeoForge model inherits `pswg:species/humanoid_base` for the body and limbs. The four skin textures include matching paint for the inherited chest geometry. The wizard portrait uses the source face and the existing atlas badge. After compiling, set the root string `base` to `pswg:species/humanoid_base` and the `hat` expansion in X, Y, Z order to `(0.25, 0.20, 0.48)` so the outer headwear clears the raised eyes. [Mimbanese NEMi source](src/main/resources/assets/pswg/datagen/nemi/species/mimbanese.nemi)

Arcona is selectable on K and through `/species arcona`. Its eight authored palettes are available in both body variants, with six eye colors and ten eye shapes. Style 1 uses the open eyes in the base face. Styles 2–10 draw one of the original eyelid masks on the head. All 22 source PNGs are preserved. The shared wardrobe follows the inherited body, and the headwear texture is fitted separately to the broad brow and narrower jaw. The portrait uses the source face in wizard atlas slot 22.

The [Arcona NEMi source](src/main/resources/assets/pswg/datagen/nemi/species/arcona.nemi) exports the head, eyelid masks, and fitted cloth parts. Compile it in Aurek and add the root string `base` with value `pswg:species/humanoid_base`. Reapply the compiled cuboid expansion values in X, Y, Z order. In `head/children/headwear` use `(2.60, 0, -0.15)` for the brow and `(0.13, 0.90, -0.22)` for the jaw. In `hat` use `(2.75, 0.12, 0)` and `(0.26, 1.03, -0.05)` respectively.

Iktotchi is selectable on K and through `/species iktotchi`. The wizard offers Orange, Peach, Red, and Tan skin with Brown, Ochre, Charcoal, or Ash horns, the shared humanoid wardrobe, and the original portrait in atlas slot 17. The source supplies the head and horn paint. The port matches the Duros body and chest UVs to the four Iktotchi palettes for both body variants and preserves the source head texels and horn textures.

The [Iktotchi NEMi source](src/main/resources/assets/pswg/datagen/nemi/species/iktotchi.nemi) uses the later Blockbench model's UV offsets on the 150×150 runtime canvas. The export preserves the eight rotated crest and horn cuboids, including their pivots and mirrored UVs. Compile it in Aurek and set the compiled root string `base` to `pswg:species/humanoid_base`.

Kyuzo is selectable on K and through `/species kyuzo`. The wizard offers six skin palettes in both body variants, five eye colors, all ten archived respirator and wrap styles, and an uncovered face. The shared wardrobe includes fitted headwear. The new portrait uses the source face and respirator in wizard atlas slot 23.

The [Kyuzo NEMi source](src/main/resources/assets/pswg/datagen/nemi/species/kyuzo.nemi) uses the later `species/Kyuzo/Kyuzo.bbmodel` head and preserves the rotated filter straps. The head, eyes, and compact respirator UVs move 64 pixels right and 72 down on the 150×150 canvas to leave the shared clothing UVs free. Both body variants use paint mapped from the earlier `models/species/Kyuzo.bbmodel` body layout. Compile in Aurek, then set the compiled root string `base` to `pswg:species/humanoid_base`. Set the compiled cuboid expansion in X, Y, Z order to `(0.10, 0.10, 0.58)` for `head/children/headwear` and `(0.27, 0.27, 0.69)` for `hat`.

Mon Calamari is selectable on K and through `/species mon_calamari`. Both body variants have Orange, Blue, Navy, and Charcoal skin, nine eye colors, Narrow and Open eyes, 15 skin patterns, and 20 chin markings. The markings have a None option and take their tint from the active skin preset. The blue, navy, and charcoal shades come from the Blockbench examples, and the orange shades match the original wizard portrait in atlas slot 16. The wardrobe uses the shared humanoid layers and fitted headwear.

Export the head with the archived Blockbench NEMi plugin. Move the head UVs 48 pixels right and 80 down on the 150×150 runtime canvas. Use `eye_shapenarrow` and `eye_shapeopen` for the two eye groups. Compile in Aurek, then set the compiled root string `base` to `pswg:species/humanoid_base`. Set the cuboid expansion in X, Y, Z order to `(2.02, 0.64, 0.69)` for `head/children/headwear` and `(2.17, 0.78, 0.84)` for `hat`. Set the X expansion of each eye plane and the Z expansion of the mouth plane to `0.01` so each pair of textured faces has distinct depth. [Mon Calamari NEMi source](src/main/resources/assets/pswg/datagen/nemi/species/mon_calamari.nemi)

Trandoshan is selectable on K and through `/species trandoshan`. Both body variants have 13 skin palettes, six eye colors, independent eye clouding, three mouth options, two jaw shapes, and 16 crests. The body paint uses the eleven named palettes and the charcoal and indigo skins from the numbered archive. The wizard uses the original portrait in atlas slot 14. The wardrobe includes the shared clothing plus the Trandoshan yellow jumpsuit, ballistic vest, belt, and ankle band.

Export the head with the archived Blockbench NEMi plugin. Set the head pivot to Y 24 with neutral rotation and lower the head cubes and their rotation pivots by 3.025 units to meet the humanoid neck. Group the jaws as `head_shape1` and `head_shape2` and the crests as `horns1` through `horns16`. Export `Horns5` as a separate group alongside `Horns4`. Move the head UV rectangles at `(0, 0)` and `(70, 0)` to `(64, 76)` and `(64, 100)` on the 150×150 canvas. Compile in Aurek and set the root string `base` to `pswg:species/humanoid_base`. Set the compiled cuboid expansion in X, Y, Z order to `(0.18, 0.29, 0.80)` for `head/children/headwear` and `(0.34, 0.47, 0.98)` for `hat`. Remap the torso and limb faces to the shared wardrobe UVs and paint the chest from the remapped torso. [Trandoshan NEMi source](src/main/resources/assets/pswg/datagen/nemi/species/trandoshan.nemi)

The legacy wizard includes Gotal, Gran, Ongree, and Duros. The six additions from the asset collection bring the total to 22 selectable species.

Gotal's shared Eye Color control now tints the authored eye layer. Gran and Ongree fit the existing black, green, and orange goggles to their individual eyes. Their variant paths in `legacy.json` use the shared frame colors and lens tint at UV `(136, 138)`. In the NEM, each lens uses its eye cuboid's pivot and rotation. From the eye cuboid origin, move the new `4 × 4 × 1` lens box by `(-1, -1, -0.2)` and set its X and Y expansions to `-0.8`.

## Other source material

| Source | Missing pieces and implementation path |
| --- | --- |
| Wearable sprites and clothing layers | Texture-only outfits and hats need a matching worn anchor or a confirmed match to the wizard's layered body layout. Historical armor previews include hidden geometry and alternate poses. Finish the slot partitions and export each intended set before registration. A separate boot item for armor authored as full-length legs requires separating the boot surfaces from the greaves. |
| `textures/blocks`, `textures/items`, and `textures/particles` | Texture-only concepts need an assigned block/item model, recipe or creative entry, or a registered particle emitter. Existing atlas and item sprites are already loaded via the Core and Gadgets resources. The `_GENERATED`, UV and source layer files define how to rebuild their final maps. |
| Structures and terrain | Corellia and the CR90, Hammerhead, Imperial Star Destroyer, Nebulon-B, Venator, trees and hut are schematic or editor files. Convert their block palettes to 1.21.1 IDs and split large structures into sized templates. Decide whether to distribute each as a map, a structure-command template, or as worldgen with placement, biome tags, and loot. |
| UI packs, GUIs and example packs | The Cresh and Galaxy UI trees target several different Minecraft versions. Port the chosen version to the 1.21.1 sprite atlas and resource-pack layout. Archive mockups need screens, keybinds, and data if used in gameplay. Keep the example packs as integration examples until translated to the current datapack and resource schemas. |
| Audio, images, guides, printable meshes and tools | Audio for unimplemented content needs event assignments, runtime encoding, attenuation and subtitles. The image references, layered art, print meshes, helper binaries, exporter plugins, and editable terrain are production inputs. Their runtime output depends on the selected models and behaviors. |

## Verification

The Java 21 build and all 63 dedicated GameTests passed on NeoForge 21.1.93. Both repeat datagen passes left the 1,103 generated files byte-identical. The JAR contains the registered block, item, armor, creature and vehicle assets and the NeoForge metadata.

A packaged pilot used the Phoenix 2 spawner, and a second client rendered the resulting livery and sample worn kits. The local dedicated server restored the livery and hound skin after a restart. The final JAR also accepted TIE/LN flight input and rendered the held Tracking Fob. [In-game captures](run/client/screenshots/asset-collection)

The catalog update passed 66 dedicated GameTests on Java 21 and NeoForge 21.1.199. Two datagen passes left 1,103 generated files byte-identical. Two packaged clients rendered the archived blasters, including the offhand WESTAR Carbine, and verified the Z-6 reload and round counter. The paint swatches are visible in the inventory and in hand, and the sliding door renders its colored insert with the relocated mesh. [Catalog update captures](run/client/screenshots/catalog-update)

The furniture update passed 70 dedicated GameTests on Java 21 with NeoForge 21.1.93 and 21.1.199. Two datagen passes left all 1,103 generated files byte-identical. Two packaged clients checked both seats, sleeping in the bunk, the fixed Imperial Door, both sides of the rack, and the resized inventory icons. [Furniture captures](run/client/screenshots/functional-furniture)

The companion storage update passed 72 dedicated GameTests on Java 21 with NeoForge 21.1.93 and 21.1.199. Two datagen passes left all 1,103 generated files byte-identical. Two packaged clients opened opposite halves of one Double Companion Crate and saw the same change after a shift-click. The dedicated server restored the inventories of all three storage blocks after a restart. [Companion storage captures](run/client/screenshots/companion-storage)

The Mimbanese update passed all 73 dedicated GameTests on Java 21 with NeoForge 21.1.93 and 21.1.199. Both datagen passes preserved the 1,103 generated files. The packaged single-player client selected Mimbanese by command and saved a different skin and eye color through the wizard. Two packaged clients rendered the commoner clothes, the insurgent pieces, and both first-person hands. The dedicated restart preserved the player's variant and clothes and the separate mannequin and humanoid appearances. [Mimbanese captures](run/client/screenshots/mimbanese)

The Arcona update passed all 73 dedicated GameTests on Java 21 with NeoForge 21.1.93 and 21.1.199. Datagen preserved the 1,103 generated files. In-game captures distinguish all ten eye shapes and all six colors. Returning to Style 1 restores the open-eye pixels. Two packaged clients saw both body variants, first-person hands, and distinct eye choices. The dedicated server reloaded the player, mannequin, and humanoid appearances, and the packaged single-player client saved a non-default skin, eye color, and eye shape. [Arcona captures](run/client/screenshots/arcona)

The Iktotchi update passed all 73 dedicated GameTests on Java 21 with NeoForge 21.1.93 and 21.1.199. Both datagen passes preserved the 1,103 generated files. The packaged clients rendered all four skin and horn colors, both body variants, the shared wardrobe, and the original portrait. The dedicated restart restored the player, mannequin, and humanoid appearances. The single-player client saved a non-default skin and horn palette. [Iktotchi captures](run/client/screenshots/iktotchi)

The Kyuzo update passed all 73 dedicated GameTests on Java 21 with NeoForge 21.1.93 and 21.1.199. Both datagen passes preserved the 1,103 generated files. The packaged clients rendered all six skins, five eye colors, ten covers and the uncovered face, both body variants, first-person hands, and shared outfits including goggles and a hood. The dedicated restart restored the player, mannequin, and humanoid appearances. Single-player saved the chosen skin, eyes, and cover. [Kyuzo captures](run/client/screenshots/kyuzo)

The Mon Calamari update passed all 73 dedicated GameTests on Java 21 with NeoForge 21.1.93 and 21.1.199. Datagen preserved all 1,103 generated files. The wizard rendered every skin, eye, and marking choice with the original portrait. Two packaged clients checked both body variants, both first-person hands, and the shared wardrobe, including goggles and a hood. The dedicated restart restored the player, mannequin, and humanoid appearances. Single-player saved the selected skin, eyes, and markings. [Mon Calamari captures](run/client/screenshots/mon-calamari)

The Trandoshan update passed all 73 dedicated GameTests on Java 21 with NeoForge 21.1.93 and 21.1.199. Datagen preserved all 1,103 generated files. The wizard rendered every skin palette, eye and mouth choice, jaw shape, and crest. Two packaged clients checked both body variants, both first-person hands, the four archived clothing pieces, and the shared wardrobe. The dedicated restart restored the player, mannequin, and humanoid appearances. Single-player saved its selected appearance and vest. [Trandoshan captures](run/client/screenshots/trandoshan)

Two packaged NeoForge 21.1.199 clients selected both body variants of Arcona, Gotal, Gran, Mimbanese, Mon Calamari, Ongree, Duros, Iktotchi, Kyuzo, and Trandoshan through the wizard in one dedicated session. The server matched all twenty selections, and the other client rendered each outfit and appearance. Both clients rendered a lineup of all twenty mannequin appearances at once. After the dedicated restart, the two selected Trandoshan appearances rendered again. The run verified Gotal's custom eye tint and the fitted goggles for Gran, Ongree, and Mimbanese. All 73 GameTests passed on NeoForge 21.1.93 and 21.1.199, and datagen preserved all 1,103 generated files. [Multiplayer captures](run/client/screenshots/species-multiplayer)
