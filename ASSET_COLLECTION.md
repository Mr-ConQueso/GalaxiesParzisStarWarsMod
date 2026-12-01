# Asset collection integration

The audit compares the source archive in `asset-collection/resources` with the NeoForge port at `995ac2178`. The archive contains 10,893 paths spanning 6,840 unique exported blobs. Its `asset-inventory.csv` and `asset-versions.csv` preserve the Git provenance. The tables here group the files by usable game asset so that UV guides, layers, duplicates, and alternate export formats stay associated with their model.

The new content uses the source art and the port's existing NeoForge registries and renderers. The source archive remains outside the JAR. See [the port matrix](PORT_PARITY.md) for verification and the status of the original baselines.

## Vehicles

| Source under `models/vehicles` | Result in the port |
| --- | --- |
| `rz-1 awing/Paint` | The stock A-wing uses the Conceptor Classic paint and translucent cockpit. Phoenix 1, Phoenix 2, Phoenix Leader, and Trainer are additional Vehicles tab stacks. Their combined textures use the stock canopy region so the pilot stays visible. The grayscale pieces, decals, multiply layers, and `Paint/P` masks are the editable ingredients for making more liveries. |
| `zephyr_j speederbike` | Brown, gray, red, and white paints, plus the stock paint with the saddlebags overlay. |
| `74z speederbike/74_z.bbmodel` | `pswg:speederbike_74z` with Factory, Brown, White, Navy, Olive, Gray, Black, Light Gray, and Urban paint. Its authored spin is a showcase turntable. The bike uses the port's normal hover and steering controls. |
| `AvA-616 speederbike/AVA-6x6.bbmodel` | AvA-616, AvA-620, and AvA-626 use their corresponding groups and skins. The 626 has Outer Rim Garrison and Flaps liveries. The 620 uses the Sabine-specific geometry. |
| `TIE LN` | `pswg:tie_ln` uses the 6-series OBJ and `TIE_LN.png`. The fighter has throttle, banked flight, and one pilot seat. A future combat pass would need its own cannon sockets, convergence, engine sound, and wake points. |

Each vehicle livery is an item component and a tracked, saved ship value. Pick Block returns the matching spawner. Existing spawners and saved vehicles default to the stock paint when the component or value is absent.

| Remaining vehicle source | Missing pieces and implementation path |
| --- | --- |
| `t-65b xwing` and `xwing` update | The 512 px paint layers target a different UV layout from the current T-65B. Export the matching source hull, separate the four S-foils and the cockpit at their pivots, transfer the seat, cannon, and wake sockets, and composite the body, wing, engine, and canopy masks over the new base. Keep the existing P3D rig for stock ships. |
| `TIE IN` | The Interceptor's UV test sheet marks islands with diagnostic colors. Paint that atlas or transfer a matching finished texture, then export a flight mesh with a seated position and the desired emitters. |
| `Joben T85 speederbike` and the alternate `x-34 landspeeder` Blockbench project | The embedded references, UV guide, and flat placeholder swatch need finished maps. Once painted, the hover vehicles can use the existing steered flight and the source geometry to set the seat heights. |
| `Starcommuter 2000` | The model assigns a green placeholder to the hull. The alternate texture covers part of the layout. Finish the exterior and cabin below the current UVs, then export the hull, glazing, and boarding area. The source seat groups can supply additional passenger offsets. |
| `t-16 skyhopper`, `y wing2.bbmodel`, `f-14` | The Skyhopper Blender scene references a picture for modeling and has no mapped skin. The Y-wing has untextured meshes. The F-14 is reference geometry. A mapped skin, runtime mesh, pivot and seats are needed for a usable vehicle. |
